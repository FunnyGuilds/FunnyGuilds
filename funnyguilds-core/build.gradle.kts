plugins {
    id("com.google.devtools.ksp")
}

dependencies {
    api(project(":funnyguilds-server-api"))
    implementation(platform(kotlin("bom")))

    ksp(libs.sqiffy.processor)
    api(libs.sqiffy.core)
    api(libs.expressible)
    runtimeOnly(libs.sqlite)

    constraints {
        api("com.zaxxer:HikariCP:7.1.0")
    }
}
