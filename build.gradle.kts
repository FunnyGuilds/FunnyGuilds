import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `java-library`
    application
    `maven-publish`
    kotlin("jvm") version "2.4.21"
    id("com.google.devtools.ksp") version "2.3.14" apply false
    id("com.gradleup.shadow") version "9.6.1"
    id("idea")
    id("xyz.jpenilla.run-paper") version "3.1.0" apply false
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
        mavenCentral()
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

    tasks.withType<ShadowJar>().configureEach {
        mergeServiceFiles()
        filesMatching(listOf("META-INF/services/**", "META-INF/*.kotlin_module")) {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }
}

subprojects {
    tasks.test {
        useJUnitPlatform()
    }
}
