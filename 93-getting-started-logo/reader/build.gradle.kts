plugins {
    kotlin("jvm") version "@KOTLIN@"
    kotlin("plugin.compose") version "@KOTLIN@"
    id("org.jetbrains.compose") version "@COMPOSE@"
}

repositories {
    google()
    mavenCentral()
    maven("https://repo.fromcrackpot.com") {
        content { includeGroup("com.fromcrackpot") }
    }
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation("com.fromcrackpot:kintsugi-game-engine:@ENGINE@")
}

kotlin {
    jvmToolchain(25)
}

compose.desktop {
    application {
        mainClass = "logo.MainKt"
        jvmArgs += listOf("--enable-native-access=ALL-UNNAMED")
    }
}
