plugins {
    kotlin("jvm") version "2.0.21"
    application
}

group = "io.github.mikedabike1"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.0.21")
    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

application {
    mainClass.set("io.github.mikedabike1.kcrap.MainKt")
}

tasks.test {
    useJUnitPlatform()
}
