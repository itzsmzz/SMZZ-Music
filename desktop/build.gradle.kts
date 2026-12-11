plugins {
    kotlin("jvm") version "2.1.20"
    id("org.jetbrains.compose") version "1.8.2"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.20"
}

group = "com.smzz.music"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
}

kotlin {
    jvmToolchain(17)
}

compose.desktop {
    application {
        mainClass = "com.smzz.music.MainKt"

        nativeDistributions {
            targetFormats(org.jetbrains.compose.desktop.application.dsl.TargetFormat.Exe)
            packageName = "SMZZ Music"
            packageVersion = "0.1.0"
            description = "SMZZ Music for Windows"
            vendor = "SMZZ Music"
            windows {
                menuGroup = "SMZZ Music"
                perUserInstall = true
                dirChooser = true
            }
        }
    }
}
