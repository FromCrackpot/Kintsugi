import org.jetbrains.dokka.gradle.DokkaExtension
import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier
import org.jetbrains.dokka.gradle.engine.plugins.DokkaHtmlPluginParameters
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.compose.multiplatform) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kotlin.multiplatform.library) apply false
    alias(libs.plugins.dokka)
}

dependencies {
    dokka(project(":cga"))
    dokka(project(":scene-graph"))
    dokka(project(":compose"))
    dokka(project(":svg"))
    dokka(project(":game-engine"))
    dokka(project(":audio"))
    dokka(project(":bfxr"))
}

dokka {
    moduleName.set("Kintsugi")
}

fileTree("gradle/private") { include("*.gradle.kts"); exclude("*.init.gradle.kts") }.forEach { apply(from = it) }

allprojects {
    plugins.withId("org.jetbrains.dokka") {
        val logo = rootProject.file("dokka/logo-icon.svg")
        val css = rootProject.file("dokka/kintsugi.css")
        val templates = rootProject.file("dokka/templates")
        extensions.configure<DokkaExtension> {
            dokkaSourceSets.configureEach {
                documentedVisibilities(VisibilityModifier.Public, VisibilityModifier.Protected)
            }
            pluginsConfiguration.withType<DokkaHtmlPluginParameters>().configureEach {
                customAssets.from(logo)
                customStyleSheets.from(css)
                templatesDir.set(templates)
                homepageLink.set("https://kintsugi-engine.com/")
            }
        }
    }
}

subprojects {
    tasks.withType<KotlinCompilationTask<*>>().configureEach {
        compilerOptions.allWarningsAsErrors.set(true)
        compilerOptions.extraWarnings.set(true)
    }

    val moduleName = name
    plugins.withId("maven-publish") {
        // published .module files name each file after its archive → archives carry the kintsugi- prefix too
        plugins.withType<BasePlugin> {
            extensions.configure<BasePluginExtension> { archivesName.set("kintsugi-$moduleName") }
        }
        // KGP names the iOS klibs itself, ignoring archivesName
        tasks.withType<Zip>().matching { it.name.startsWith("ios") && it.name.endsWith("Klib") }.configureEach {
            archiveBaseName.set("kintsugi-$moduleName-${name.removeSuffix("Klib").lowercase()}")
        }
        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "release"
                    url = uri(rootProject.layout.buildDirectory.dir("release-repo"))
                }
            }
            publications.withType<MavenPublication>().configureEach {
                if (name == "kotlinMultiplatform") artifactId = "kintsugi-$moduleName"
                pom {
                    name.set("kintsugi-$moduleName")
                    url.set("https://kintsugi-engine.com")
                    licenses {
                        license {
                            name.set("Kintsugi Engine Community License 1.0")
                            url.set("https://kintsugi-engine.com/licenses/community/1.0")
                        }
                    }
                    developers {
                        developer {
                            id.set("fromcrackpot")
                            name.set("fromcrackpot")
                            organization.set("fromcrackpot")
                        }
                    }
                }
            }
        }
        plugins.withId("org.jetbrains.kotlin.multiplatform") {
            extensions.configure<KotlinMultiplatformExtension> {
                // KGP assigns target artifactIds after publications.configureEach runs; mavenPublication {} runs after that
                targets.configureEach {
                    mavenPublication {
                        if (!artifactId.startsWith("kintsugi-")) artifactId = "kintsugi-$artifactId"
                    }
                }
            }
        }
    }
}
