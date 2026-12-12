// SPDX-FileCopyrightText: 2026 mObywatel-2.0 contributors
// SPDX-License-Identifier: EUPL-1.2
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Monotoniczny numer kompilacji wspólny dla lokalnych i CI buildów.
 // Pozwala instalatorowi Androida rozpoznać każdą kolejną kompilację jako aktualizację.
val buildEpochSeconds = providers.environmentVariable("OBYWATEL_BUILD_EPOCH")
    .map { value -> value.toLong().also { require(it in 700_000_001L..2_800_000_000L) } }
    .orElse(providers.provider { System.currentTimeMillis() / 1000L }).get()
val monotonicVersionCode = (buildEpochSeconds - 700_000_000L).toInt()
val nativeCompilerCacheEnabled = providers.environmentVariable("OBYWATEL_ENABLE_CCACHE").orNull == "1"

val fullIdentityArtworkDir = layout.buildDirectory.dir("generated/res/fullIdentity")

// Stable upload signing is supplied only through environment variables / CI secrets.
// The keystore itself is never stored in the repository.
val signingStorePath = System.getenv("ANDROID_KEYSTORE_FILE")
val signingStorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val signingKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val signingKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")
val hasStableSigning = listOf(
    signingStorePath, signingStorePassword, signingKeyAlias, signingKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "pl.gov.obywatel.android"
    compileSdk = 37
    ndkVersion = "29.0.13113456"

    defaultConfig {
        applicationId = "pl.gov.obywatel.android.prototype"
        minSdk = 26
        targetSdk = 35
        versionCode = monotonicVersionCode
        versionName = "0.3.$buildEpochSeconds"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        externalNativeBuild {
            cmake {
                // Limit only the new inference build; retain other libraries' ABIs.
                abiFilters += listOf("arm64-v8a", "x86_64")
                targets += "obywatel_llama"
                arguments += "-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON"
                arguments += "-DOBYWATEL_ENABLE_CCACHE=" + (if (nativeCompilerCacheEnabled) "ON" else "OFF")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/llama/CMakeLists.txt")
            version = "3.31.6"
        }
    }

    signingConfigs {
        if (hasStableSigning) {
            create("stableUpload") {
                storeFile = file(signingStorePath!!)
                storeType = "PKCS12"
                storePassword = signingStorePassword
                keyAlias = signingKeyAlias
                keyPassword = signingKeyPassword
            }
        }
    }

    buildTypes {
        getByName("debug") {
            buildConfigField("boolean", "MAIL_CONTENT_ENCRYPTION_ENABLED", "false")
            if (hasStableSigning) signingConfig = signingConfigs.getByName("stableUpload")
        }
        getByName("release") {
            // Explicit production activation only after certificate trust, interoperability and UI acceptance.
            buildConfigField("boolean", "MAIL_CONTENT_ENCRYPTION_ENABLED", "false")
            if (hasStableSigning) signingConfig = signingConfigs.getByName("stableUpload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true; buildConfig = true }

    // Do APK trafiają wyłącznie dwa pełne tła dokumentu tożsamości/cywilnego.
    // Nie dołączamy całego katalogu full-webp, bo zawiera duplikaty zasobów aplikacji.
    sourceSets.getByName("main").res.srcDir(fullIdentityArtworkDir.get().asFile)
    sourceSets.getByName("test").resources.srcDir(rootProject.file("bridge-contract"))

    // DSS/PDFBox dependencies contain duplicate informational Maven metadata.
    // DEPENDENCIES is not runtime code; exclude it from the APK merge.
    packaging {
        resources {
            excludes += "META-INF/DEPENDENCIES"
            // Preserve and concatenate third-party license texts instead of dropping them.
            merges += "META-INF/LICENSE.md"
            // Preserve the distinct upstream attribution notices in the packaged APK.
            merges += "META-INF/NOTICE.md"
            // JAXB build-time binding descriptors are not needed by the Android runtime.
            // Exclude duplicate metadata rather than concatenate invalid XML documents.
            excludes += "xsd/bindings.xml"
            // JAXB episode descriptors are build-time metadata and are not needed at runtime.
            excludes += "META-INF/sun-jaxb.episode"
            // DSS modules ship OASIS catalog entries at the same path; concatenate
            // catalogs so schema/public/system mappings from every module remain available.
            merges += "xsd/catalog.cat"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

val prepareFullIdentityArtwork by tasks.registering(Copy::class) {
    from(rootProject.file("../graphic-originals/full-webp/drawable-nodpi")) {
        include("doc_01_dowod_tozsamosci_obywatelski.webp", "bg_document_civic_identity.webp")
        rename { name ->
            when (name) {
                "doc_01_dowod_tozsamosci_obywatelski.webp" -> "identity_document_background_full.webp"
                else -> "civil_document_background_full.webp"
            }
        }
    }
    into(fullIdentityArtworkDir.map { it.dir("drawable-nodpi") })
}

tasks.named("preBuild").configure { dependsOn(prepareFullIdentityArtwork) }

// DSS 6.x supplies the current jdk18on Bouncy Castle artifacts. PDFBox-Android
// can also pull the legacy jdk15to18 line; packaging both creates duplicate classes
// and resources (for example CertPathReviewerMessages_*.properties).
configurations.configureEach {
    exclude(group = "org.bouncycastle", module = "bcprov-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcpkix-jdk15to18")
    exclude(group = "org.bouncycastle", module = "bcutil-jdk15to18")
}

dependencies {
    testImplementation("org.xerial:sqlite-jdbc:3.46.1.0")
    implementation(project(":pades-android"))
    implementation(project(":ppocr-sdk"))
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // PDF text-layer and embedded image extraction; raster OCR remains the fallback.
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.1")
    implementation("com.sun.mail:jakarta.mail:2.0.1")
    // Same Bouncy Castle jdk18on release as DSS 6.5.1; no legacy javax.mail S/MIME dependency.
    implementation("org.bouncycastle:bcpkix-jdk18on:1.86")
    implementation("com.googlecode.ez-vcard:ez-vcard:0.12.2")
    implementation("info.guardianproject:tor-android:0.4.9.14")
    implementation("com.google.zxing:core:3.5.3")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("com.caverock:androidsvg-aar:1.4")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.9.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
