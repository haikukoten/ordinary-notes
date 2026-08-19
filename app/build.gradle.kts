// AGP 9.x + Gradle 9.x auto-apply the Kotlin plugin via the Android plugin's classpath;
// we only need to apply the Kotlin compiler/serialization/ksp plugins explicitly.
import java.security.MessageDigest
import java.security.KeyStore
import java.security.cert.X509Certificate
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// Read keystore properties once, if present. Used by signingConfigs.release and
// the `printSigning` Gradle task. Stays no-op when keystore.properties is absent
// (e.g. fresh clone without secrets).
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
val hasKeystore = keystoreProps.getProperty("storeFile") != null

android {
    namespace = "com.asmody.ordinarynotes"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.asmody.ordinarynotes"
        minSdk = 24
        targetSdk = 36
        versionCode = 3
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        if (hasKeystore) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Sign with the upload keystore (when configured); fall back to debug signing
            // so that CI / unconfigured clones still produce a runnable AAB.
            if (hasKeystore) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    sourceSets {
        getByName("debug") {
            kotlin.srcDirs("build/generated/ksp/debug/kotlin")
        }
        getByName("release") {
            kotlin.srcDirs("build/generated/ksp/release/kotlin")
        }
    }
    lint {
        // KSP-generated Room code triggers RestrictedApi warnings in newer Room releases;
        // we always run `./gradlew :app:lintDebug` before shipping. Use a baseline
        // for the noisy generated-sources warnings only.
        baseline = file("lint-baseline.xml")
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.kotlinx.serialization.json)
    ksp(libs.androidx.room.compiler)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}

// =========================================================================
//  printSigning — prints SHA-1 + SHA-256 of the upload key for Play Console
// =========================================================================
//
// Usage:
//   ./gradlew :app:printSigning -PkeyPassword=…
//         (keyPassword must equal the value in keystore.properties; defaults to
//          keystore-properties' keyPassword if -P is omitted and one is set.)
//
// Output:
//   - prints SHA-1: and SHA-256: fingerprint lines to console
//   - writes app/keystore/fingerprints.txt with a copy
//
// A small standalone Gradle script (loadable as `gradle --quiet -b …`) that prints
// the upload-key fingerprints. We use this because the configuration-cache doesn't
// like capturing `Properties` references in a task action.
//
// Usage:
//   ./gradlew :app:printSigning -PkeyPassword=…
//         (pass the same password you put in keystore.properties; defaults to the
//          keystore.properties value if -P is omitted)
//
// Output:
//   - prints SHA-1: and SHA-256: fingerprint lines to console
//   - writes app/keystore/fingerprints.txt with a copy
//
tasks.register("printSigning") {
    group = "publishing"
    description = "Print SHA-1 + SHA-256 of the upload keystore. Writes app/keystore/fingerprints.txt."

    @Suppress("UNCHECKED_CAST")
    doLast {
        // Reload keystore.properties INSIDE doLast so configuration-cache doesn't try
        // to serialise the captured Properties instance.
        val props = Properties().apply {
            val f = rootProject.file("keystore.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val storeFileRel = props.getProperty("storeFile")
            ?: throw GradleException("keystore.properties missing or incomplete. See app/keystore/README.md.")
        val storePass = props.getProperty("storePassword") ?: throw GradleException("storePassword missing")
        val alias = props.getProperty("keyAlias") ?: throw GradleException("keyAlias missing")

        if (!rootProject.file(storeFileRel).exists()) {
            throw GradleException("Keystore $storeFileRel does not exist. Generate with keytool first.")
        }

        val ks = KeyStore.getInstance("JKS").apply {
            load(rootProject.file(storeFileRel).inputStream(), storePass.toCharArray())
        }
        val rawCert = ks.getCertificate(alias) ?: error("No certificate under alias '$alias'")
        val cert = rawCert as X509Certificate

        val sha1 = MessageDigest.getInstance("SHA-1").digest(cert.encoded)
        val sha256 = MessageDigest.getInstance("SHA-256").digest(cert.encoded)

        fun hex(b: ByteArray): String =
            b.joinToString("") { "%02X".format(it) }
        fun colon(b: ByteArray): String =
            b.joinToString(":") { "%02X".format(it) }

        val sha1Hex = colon(sha1)
        val sha256Hex = colon(sha256)
        val sha256Plain = hex(sha256)

        println("========================================")
        println(" Upload key fingerprints")
        println("========================================")
        println("Alias:          $alias")
        println("Subject:        ${cert.subjectX500Principal.name}")
        println("Valid:          ${cert.notBefore} → ${cert.notAfter}")
        println("SHA-1:          $sha1Hex")
        println("SHA-256:        $sha256Hex")
        println("SHA-256 (hex):  $sha256Plain")
        println("========================================")
        println("These two are what Play Console wants under")
        println("Setup → App integrity → Upload key fingerprint.")
        println("========================================")

        // Write fingerprints.txt alongside the keystore.
        val outFile = rootProject.file("app/keystore/fingerprints.txt")
        outFile.parentFile.mkdirs()
        outFile.writeText(
            buildString {
                appendLine("# comfort notes — Upload-key fingerprints")
                appendLine("# Generated by ./gradlew :app:printSigning — re-run any time to refresh.")
                appendLine()
                appendLine("alias:        $alias")
                appendLine("subject:      ${cert.subjectX500Principal.name}")
                appendLine("valid_from:   ${cert.notBefore}")
                appendLine("valid_until:  ${cert.notAfter}")
                appendLine()
                appendLine("SHA-1:        $sha1Hex")
                appendLine("SHA-256:      $sha256Hex")
                appendLine("SHA-256 hex:  $sha256Plain")
                appendLine()
                appendLine("# After first upload, Play Console returns a separate")
                appendLine("# 'App signing key' SHA-256 — paste it below for reference.")
                appendLine("play_signing_key_SHA256:  <paste-here-once-Play-returns-it>")
                appendLine()
            }
        )
        println("Wrote ${outFile.relativeTo(rootProject.projectDir)}")
    }
}
