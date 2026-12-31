plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val buildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
val autoSdkFile = layout.projectDirectory.file("libs/aauto.aar")

// Use the upstream Fermata AAR at a fixed, verified commit.
// The previous Mola/Fermata fork URL no longer contained this file.
val downloadAutoSdk by tasks.registering {
    outputs.file(autoSdkFile)
    doLast {
        val target = autoSdkFile.asFile
        if (!target.exists()) {
            target.parentFile.mkdirs()
            val source = uri("https://raw.githubusercontent.com/AndreyPavlenko/Fermata/e69e405d2801301965fc94fa0aace122e41cfd09/fermata/lib/auto/aauto.aar").toURL()
            source.openStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
        }
    }
}

android {
    namespace = "com.kugadrive.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kugadrive.copper"
        minSdk = 28
        targetSdk = 34
        versionCode = buildNumber
        versionName = "0.1.$buildNumber"
    }

    buildTypes {
        debug { }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

tasks.named("preBuild").configure { dependsOn(downloadAutoSdk) }

dependencies {
    implementation(files("libs/aauto.aar"))
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.2.0")
    implementation("androidx.media:media:1.7.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
