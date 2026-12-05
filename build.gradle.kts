plugins {
    id("java")
    application
}

group = "dev.chernet.edra"
version = "1.0-SNAPSHOT"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    mavenCentral()
}

// JavaFX ships a separate native build per operating system, so pick the one for this machine.
val javafxPlatform = System.getProperty("os.name").lowercase().let { os ->
    val arm = System.getProperty("os.arch") == "aarch64"
    when {
        os.contains("mac") -> if (arm) "mac-aarch64" else "mac"
        os.contains("win") -> "win"
        else -> if (arm) "linux-aarch64" else "linux"
    }
}

dependencies {
    implementation("com.fasterxml.jackson.core:jackson-databind:2.18.2")
    implementation("com.hierynomus:sshj:0.38.0")
    implementation("org.xerial:sqlite-jdbc:3.45.1.0")
    for (module in listOf("base", "graphics", "controls")) {
        implementation("org.openjfx:javafx-$module:25:$javafxPlatform")
    }
    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass = "dev.chernet.edra.Main"
    // SQLite and JavaFX load native code, which Java 25 now asks permission for.
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.test {
    useJUnitPlatform()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}