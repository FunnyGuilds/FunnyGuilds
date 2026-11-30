plugins {
    id("xyz.jpenilla.run-paper")
}

val minecraftVersion = "26.3"
val paperBuild = 270

dependencies {
    api(project(":funnyguilds-core"))
    implementation(project(":funnyguilds-regions"))

    compileOnly("io.papermc.paper:paper-api:$minecraftVersion.build.$paperBuild-stable")

    runtimeOnly(libs.h2)
}

tasks {
    shadowJar {
        dependencies {
            exclude(dependency("org.slf4j:slf4j-api:.*"))
        }
    }

    runServer {
        minecraftVersion(minecraftVersion)
        build(paperBuild)
    }
}
