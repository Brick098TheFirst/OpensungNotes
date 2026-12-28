import java.io.File
import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing is read from a gitignored keystore.properties when present (CI passes the secrets as env vars).
// F-Droid builds without that file, producing an unsigned APK it verifies against
// the published (signed) binary for reproducible builds.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val hasReleaseSigning = keystorePropertiesFile.exists()
val keystoreProperties = Properties().apply {
    if (hasReleaseSigning) keystorePropertiesFile.inputStream().use { load(it) }
}

// --- bundled handwritten-maths OCR model -------------------------------------
// Math solver reads handwritten equations with the dedicated pix2text-mfr formula
// recogniser (MIT, ~120 MB) instead of relying on weak digit templates. The model is
// fetched once at build time and packaged into the GitHub/Play APKs; F-Droid builds
// stay model-free. CI has network access, so no large binaries live in git.
val mathModelAssets = layout.buildDirectory.dir("generated/mathModelAssets")
val mathModelRelease = "pix2text-mfr-v1.5"
val mathModelBase = "https://github.com/NeDDy3z/Sponka-Math-Models/releases/download/$mathModelRelease"
val mathModelFiles = listOf(
    "model.json" to "$mathModelBase/model.json",
    "encoder_model.onnx" to "$mathModelBase/encoder_model.onnx",
    "decoder_model.onnx" to "$mathModelBase/decoder_model.onnx",
    "tokenizer.json" to "$mathModelBase/tokenizer.json",
)
val downloadMathModel by tasks.registering {
    group = "build"
    description = "Downloads the bundled pix2text-mfr handwritten-maths model (~120 MB)"
    outputs.dir(mathModelAssets)
    doLast {
        val dir = mathModelAssets.get().asFile.resolve("math/models/pix2text-mfr").apply { mkdirs() }
        for ((name, url) in mathModelFiles) {
            val target = File(dir, name)
            if (target.length() > 0) continue
            val part = File(dir, "$name.part")
            val conn = URI(url).toURL().openConnection().apply {
                connectTimeout = 30_000
                readTimeout = 180_000
            }
            conn.getInputStream().use { input -> part.outputStream().use { input.copyTo(it) } }
            if (target.exists() && !target.delete()) error("cannot replace ${target.path}")
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            if (target.length() == 0L) error("downloaded empty $name from $url")
        }
    }
}

android {
    // Upstream code keeps its old lint errors here, so CI fails only on new ones.
    lint { baseline = file("lint-baseline.xml") }
    namespace = "com.xnotes"
    compileSdk = 36
    // Pinned toolchain for the vendored native builds (F-Droid reproducibility).
    ndkVersion = "27.0.12077973"

    defaultConfig {
        applicationId = "com.neddy.nnotes"
        minSdk = 26
        targetSdk = 36
        versionCode = 144
        versionName = "1.22.0"
        buildConfigField("String", "UPSTREAM_VERSION_NAME", "\"0.9.14\"")
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
        }
        externalNativeBuild {
            cmake {
                arguments += "-DANDROID_STL=c++_static"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    packaging {
        jniLibs {
            // The tree-sitter parser tables gzip ~6x: compressed packaging keeps the
            // APK at ~12MB instead of ~30MB, at the cost of extract-on-install.
            useLegacyPackaging = true
        }
    }

    // F-Droid rejects the AGP dependency-metadata block in the APK signing block.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: keystoreProperties.getProperty("storePassword")
                keyAlias = System.getenv("KEY_ALIAS") ?: keystoreProperties.getProperty("keyAlias")
                keyPassword = System.getenv("KEY_PASSWORD") ?: keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            // R8 shrinks/optimises release builds (see proguard-rules.pro for the few keeps). R8
            // output is reproducible (pinned AGP fixes the R8 version + mapping); the one
            // non-reproducible artefact, the baseline profile, is dropped below (see ArtProfile).
            isMinifyEnabled = true
            isShrinkResources = true
            // The release workflow builds before committing the version bump, so the recorded git revision never matches the tag F-Droid builds from.
            vcsInfo.include = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    // Only the github flavor has the self-updater and REQUEST_INSTALL_PACKAGES (src/github).
    flavorDimensions += "store"
    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "SELF_UPDATE", "true")
            buildConfigField("boolean", "OCR", "true")
            // The math OCR model and its ONNX Runtime are bundled so recognition works offline out of the box.
            buildConfigField("boolean", "MATH_RUNTIME_BUNDLED", "true")
        }
        // Play forbids downloading native code, so ONNX Runtime ships inside the APK here.
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "SELF_UPDATE", "false")
            buildConfigField("boolean", "OCR", "true")
            buildConfigField("boolean", "MATH_RUNTIME_BUNDLED", "true")
        }
        // F-Droid allows neither ML Kit (non-free) nor the downloaded ONNX Runtime, so OCR is left out.
        create("fdroid") {
            dimension = "store"
            buildConfigField("boolean", "SELF_UPDATE", "false")
            buildConfigField("boolean", "OCR", "false")
            buildConfigField("boolean", "MATH_RUNTIME_BUNDLED", "false")
        }
    }

    sourceSets {
        getByName("github").java.srcDirs("src/mlkit/java", "src/gms/java")
        getByName("play").java.srcDirs("src/mlkit/java", "src/gms/java", "src/play/java")
        getByName("fdroid").java.srcDir("src/noupdate/java")
        // Bundled math OCR model assets (downloaded into the build dir, not committed to git).
        getByName("github").assets.srcDir(mathModelAssets)
        getByName("play").assets.srcDir(mathModelAssets)
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Lists every values-* translation in the manifest so Android 13+ offers a per-app language.
    androidResources {
        generateLocaleConfig = true
    }
}

// Make every GitHub/Play asset merge depend on the model download (debug and release).
tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("Assets") && (name.contains("Github") || name.contains("Play"))) {
        dependsOn(downloadMathModel)
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        // LatexInternals suppresses INVISIBLE_REFERENCE on purpose; this only silences the warning about that.
        freeCompilerArgs.add("-Xdont-warn-on-error-suppression")
    }
}

// F-Droid runs verified builds: its from-source APK must byte-match the released one. AGP's
// auto-merged baseline profile (assets/dexopt/baseline.prof, built from the Compose/AndroidX
// library profiles) is not reproducible across build hosts, so omit it from release builds.
// Tradeoff: slightly slower first-run startup (no ART pre-warm profile).
tasks.configureEach {
    if (name.contains("ArtProfile")) enabled = false
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.pdfbox.android)
    implementation(libs.androidsvg)
    implementation(libs.argon2kt)
    implementation(libs.androidx.work.runtime)
    "githubImplementation"(libs.mlkit.digital.ink)
    "playImplementation"(libs.mlkit.digital.ink)
    "githubImplementation"(libs.play.services.auth)
    "playImplementation"(libs.play.services.auth)
    "playImplementation"(libs.play.app.update)
    implementation(libs.commonmark.autolink)
    implementation(libs.latex.base)
    implementation(libs.latex.parser)
    implementation(libs.latex.renderer)
    compileOnly(libs.onnxruntime.android)
    "githubImplementation"(libs.onnxruntime.android)
    "playImplementation"(libs.onnxruntime.android)
    implementation(libs.bundles.commonmark)
    implementation(libs.okhttp)
    debugImplementation(libs.androidx.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.kxml2)
}
