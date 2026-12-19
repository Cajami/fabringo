import java.util.Properties

plugins {
    id("com.android.application") version "9.0.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10"
}

val releasePropertiesFile = file(
    providers.environmentVariable("FABRINGO_SIGNING_PROPERTIES").orElse("key.properties").get(),
)
val releaseProperties = Properties().apply {
    if (releasePropertiesFile.isFile) releasePropertiesFile.inputStream().use { load(it) }
}
val releaseStoreFile = releaseProperties.getProperty("storeFile")
    ?.takeIf { it.isNotBlank() }
    ?.let { releasePropertiesFile.parentFile.resolve(it) }
val releaseSigningReady = releaseStoreFile?.isFile == true &&
    listOf("storePassword", "keyAlias", "keyPassword").all {
        !releaseProperties.getProperty(it).isNullOrBlank()
    }

android {
    namespace = "com.fabringo.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cajami.fabringo"
        minSdk = 24
        targetSdk = 36
        versionCode = 13
        versionName = "0.1.12"
    }

    buildFeatures { compose = true }

    signingConfigs {
        if (releaseSigningReady) {
            create("playUpload") {
                storeFile = releaseStoreFile
                storePassword = releaseProperties.getProperty("storePassword")
                keyAlias = releaseProperties.getProperty("keyAlias")
                keyPassword = releaseProperties.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-pruebas"
        }
        getByName("release") {
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("playUpload")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val verifyReleaseSigning by tasks.registering {
    doLast {
        check(releaseSigningReady) {
            "Configura FABRINGO_SIGNING_PROPERTIES o key.properties con un almacén de claves de subida válido."
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyReleaseSigning)
}

kotlin {
    jvmToolchain(21)
    compilerOptions.jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    constraints {
        implementation("androidx.fragment:fragment:1.9.1") {
            because("CameraX trae Fragment 1.1.0 mediante AppCompat y Google Play lo marca como obsoleto.")
        }
    }
    implementation(platform("androidx.compose:compose-bom:2025.08.00"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.2")
    implementation("com.google.zxing:core:3.5.3")
}
