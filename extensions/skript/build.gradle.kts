repositories {
    exclusiveContent {
        forRepository { maven("https://repo.skriptlang.org/releases") }
        filter { includeModule("com.github.SkriptLang", "Skript") }
    }
}

dependencies {
    implementation(kotlin("stdlib"))
    // The host bundles this module at runtime. Neither host nor Skript belongs in its jar.
    compileOnly(project(":plugin"))
    val config = "eu.okaeri:okaeri-configs-core:6.0.0-beta.27"
    compileOnly(config)
    val skript = "com.github.SkriptLang:Skript:2.17.2"
    val paper = "io.papermc.paper:paper-api:1.21.5-R0.1-SNAPSHOT"
    compileOnly(skript) { isTransitive = false }
    compileOnly(paper)

    testImplementation(project(":plugin"))
    testImplementation(config)
    testImplementation(skript) { isTransitive = false }
    testImplementation(paper)
    testImplementation("org.assertj:assertj-core:3.27.6")
}
