// Isolates the Minecraft 1.21.6+ Dialog API usage: this module compiles against a
// newer Paper API than common, and its classes are only loaded at runtime when the
// Dialog API is present (see MenuSearch in common).
plugins {
    id("java")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(21))
}

dependencies {
    compileOnly(project(":common"))
    compileOnly("io.papermc.paper:paper-api:1.21.7-R0.1-SNAPSHOT")
}
