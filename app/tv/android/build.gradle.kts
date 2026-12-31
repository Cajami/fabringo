import java.util.Properties

plugins {
    id("com.android.application") version "9.0.1"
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
    namespace = "com.cajami.fabringotv"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.cajami.fabringotv"
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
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
        getByName("release") {
            if (releaseSigningReady) signingConfig = signingConfigs.getByName("playUpload")
        }
    }
    sourceSets["main"].apply {
        assets.srcDir("build/receiver/assets")
        res.srcDir("build/receiver/res")
    }
}

val receiver by tasks.registering(Exec::class) {
    workingDir("../web")
    commandLine("node", "build.mjs", "--android")
}
tasks.named("preBuild") { dependsOn(receiver) }
