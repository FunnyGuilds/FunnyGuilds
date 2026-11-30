plugins {
    id("com.google.devtools.ksp")
}

dependencies {
    api(project(":funnyguilds-server-api"))
    implementation(platform(kotlin("bom")))

    val sqiffy = "1.0.0-alpha.82"
    ksp("com.dzikoysk.sqiffy:sqiffy-symbol-processor:$sqiffy")
    api("com.dzikoysk.sqiffy:sqiffy:$sqiffy")

    constraints {
        api("com.zaxxer:HikariCP:7.1.0")
    }
}
