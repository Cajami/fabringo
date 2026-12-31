import java.util.Properties
import groovy.json.JsonSlurper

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

var releaseTvConfigured = false
android {
    namespace = "com.fabringo.mobile"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.cajami.fabringo"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        minSdk = 24
        targetSdk = 36
        versionCode = 19
        versionName = "0.1.18"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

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
        configureEach {
            val config = file("src/$name/google-services.json")
            val json = if (config.exists()) JsonSlurper().parse(config) as Map<*, *> else emptyMap<Any, Any>()
            val clients = json["client"] as? List<*>
            val pkg = "com.cajami.fabringo" + if (name == "debug") ".debug" else ""
            val client = clients?.filterIsInstance<Map<*, *>>()?.find {
                val info = it["client_info"] as? Map<*, *>
                (info?.get("android_client_info") as? Map<*, *>)?.get("package_name") == pkg
            }
            val info = json["project_info"] as? Map<*, *>
            val appId = (client?.get("client_info") as? Map<*, *>)?.get("mobilesdk_app_id")
            val key = ((client?.get("api_key") as? List<*>)?.firstOrNull() as? Map<*, *>)?.get("current_key")
            val tvFields = mapOf("TV_APP" to appId, "TV_KEY" to key,
                "TV_PROJECT" to info?.get("project_id"), "TV_DB" to info?.get("firebase_url"))
            if (name == "release") releaseTvConfigured = tvFields.values.all { it is String && it.isNotBlank() }
            for ((field, value) in tvFields) {
                buildConfigField("String", field, "\"${value ?: ""}\"")
            }
        }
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
    val tvConfigured = releaseTvConfigured
    doLast {
        check(tvConfigured) {
            "Falta la configuración de TV para com.cajami.fabringo en src/release/google-services.json."
        }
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
    implementation("com.google.android.gms:play-services-cast-framework:22.3.1")
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation(platform("com.google.firebase:firebase-bom:34.7.0"))
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-database")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.08.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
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
    implementation("com.google.mlkit:text-recognition:16.0.1")
}
