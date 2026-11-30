dependencies {
    testImplementation(project(":funnyguilds-core"))
    testImplementation(project(":funnyguilds-regions"))
    testImplementation(project(":funnyguilds-targets:fake-server"))

    testImplementation("org.assertj:assertj-core:3.27.7")
    testRuntimeOnly(libs.h2)
    testRuntimeOnly("ch.qos.logback:logback-classic:1.6.8")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter-api")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}
