import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `java-library`
    application
    `maven-publish`
    kotlin("jvm") version "2.3.21"
    id("com.google.devtools.ksp") version "2.3.12"
    id("org.ajoberstar.grgit") version "4.1.1"
    id("com.gradleup.shadow") version "9.2.2"
    id("idea")
    id("xyz.jpenilla.run-paper") version "3.0.2"
}

idea {
    project.jdkName = "25"
}

allprojects {
    group = "net.dzikoysk.funnyguilds"
    version = "6.0.0"

    apply(plugin = "java-library")
    apply(plugin = "kotlin")
    apply(plugin = "application")
    apply(plugin = "com.gradleup.shadow")

    application {
        mainClass.set("net.dzikoysk.funnyguilds.FunnyGuilds")
    }

    repositories {
        /* Libs */
        mavenCentral()
        maven("https://oss.sonatype.org/content/repositories/snapshots")
        maven("https://maven.reposilite.com/releases")
    }

    java {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))

        withSourcesJar()
        withJavadocJar()
    }

    tasks.withType<Javadoc> {
        options {
            (this as CoreJavadocOptions).addStringOption("Xdoclint:none", "-quiet") // mute warnings
        }
    }

    tasks.withType<KotlinCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_25)
            jvmDefault.set(JvmDefaultMode.NO_COMPATIBILITY)
            javaParameters.set(true)
        }
    }
}

subprojects {
    tasks.test {
        useJUnitPlatform()
    }
}
