plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.ksp)
}

// Production signing material is supplied by the release owner's OS-protected
// secret provider. Never commit a keystore or signing properties file.
val productionSigningStoreFile = providers.environmentVariable("SPENDLY_SIGNING_STORE_FILE").orNull
val productionSigningStorePassword = providers.environmentVariable("SPENDLY_SIGNING_STORE_PASSWORD").orNull
val productionSigningKeyAlias = providers.environmentVariable("SPENDLY_SIGNING_KEY_ALIAS").orNull
val productionSigningKeyPassword = providers.environmentVariable("SPENDLY_SIGNING_KEY_PASSWORD").orNull

val verifyPublicReleaseSigning = tasks.register("verifyPublicReleaseSigning") {
    group = "verification"
    description = "Checks that owner-managed signing inputs are available for publicRelease packaging."
    doLast {
        val values = mapOf(
            "SPENDLY_SIGNING_STORE_FILE" to productionSigningStoreFile,
            "SPENDLY_SIGNING_STORE_PASSWORD" to productionSigningStorePassword,
            "SPENDLY_SIGNING_KEY_ALIAS" to productionSigningKeyAlias,
            "SPENDLY_SIGNING_KEY_PASSWORD" to productionSigningKeyPassword
        )
        val missing = values.filterValues { it.isNullOrBlank() }.keys
        check(missing.isEmpty()) {
            "publicRelease requires owner-managed signing inputs: ${missing.joinToString()}. " +
                "Supply them through a secure environment provider; do not put values in Git or command history."
        }
        val configuredStoreFile = productionSigningStoreFile?.let { file(it).canonicalFile }
        check(configuredStoreFile?.isFile == true) {
            "The configured publicRelease keystore file does not exist or is not a file."
        }
        val repositoryRoot = rootProject.projectDir.canonicalFile.toPath()
        check(!configuredStoreFile!!.toPath().startsWith(repositoryRoot)) {
            "The publicRelease keystore must be stored outside the repository."
        }
    }
}

android {
    namespace = "com.spendly.app"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.spendly.app"
        minSdk = 24
        targetSdk = 36
        versionCode = 90704
        versionName = "0.9.7.4-beta"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("production") {
            // Missing values are diagnosed by verifyPublicReleaseSigning before
            // publicRelease packaging; ordinary debug and unsigned CI builds do not need them.
            productionSigningStoreFile?.let { storeFile = file(it) }
            storePassword = productionSigningStorePassword
            keyAlias = productionSigningKeyAlias
            keyPassword = productionSigningKeyPassword
        }
    }

    bundle.language.enableSplit = false

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        create("publicRelease") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("production")
            matchingFallbacks += listOf("release")
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// AGP creates this lifecycle task for the publicRelease build type. The guard
// keeps accidental unsigned publicRelease packaging from appearing successful.
tasks.matching { it.name == "prePublicReleaseBuild" }.configureEach {
    dependsOn(verifyPublicReleaseSigning)
}

ksp {
    arg("room.schemaLocation", layout.projectDirectory.dir("schemas").asFile.path)
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.mlkit.text)
    ksp(libs.androidx.room.compiler)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
