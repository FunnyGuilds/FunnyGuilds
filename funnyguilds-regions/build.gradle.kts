plugins {
    id("com.google.devtools.ksp")
}

dependencies {
    api(project(":funnyguilds-core"))
    ksp(libs.sqiffy.processor)
}
