plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("maven-publish")
}

android {
    namespace = "dev.questui"
    compileSdk = 36
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    sourceSets.getByName("main") {
        assets.srcDir(layout.buildDirectory.dir("questRime/assets"))
        jniLibs.srcDir(layout.buildDirectory.dir("questRime/jniLibs"))
    }
    androidResources {
        noCompress += listOf("onnx")
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    publishing { singleVariant("release") { withSourcesJar() } }
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }

dependencies {
    api(platform("androidx.compose:compose-bom:2026.02.01"))
    api("androidx.compose.material3:material3")
    implementation("androidx.activity:activity:1.12.4")
    implementation(fileTree(layout.buildDirectory.dir("questRime/libs")) { include("*.jar") })
}

afterEvaluate {
    val githubUser = providers.gradleProperty("QUESTUI_GITHUB_USER").orElse("Mashiro000").get()
    val githubRepo = providers.gradleProperty("QUESTUI_GITHUB_REPO").orElse("visionos-design-for-quest").get()
    val developerName = providers.gradleProperty("QUESTUI_DEVELOPER_NAME").orElse(githubUser).get()
    val repoUrl = "https://github.com/$githubUser/$githubRepo"

    publishing {
        publications {
            create<MavenPublication>("release") {
                groupId = System.getenv("GROUP")?.takeIf { it.isNotBlank() }
                    ?: providers.gradleProperty("QUESTUI_GROUP_ID").orElse("com.github.$githubUser").get()
                artifactId = providers.gradleProperty("QUESTUI_ARTIFACT_ID").orElse("quest-ui").get()
                version = System.getenv("VERSION")?.takeIf { it.isNotBlank() }
                    ?: providers.gradleProperty("QUESTUI_VERSION").orElse("0.1.0").get()
                from(components["release"])

                pom {
                    name.set("QuestUI")
                    description.set(
                        "A Kotlin / Jetpack Compose UI library bringing visionOS-style glassmorphism, " +
                            "specular edges, spatial controls, and a bilingual IME to Meta Quest (Horizon OS) 2D Android apps."
                    )
                    url.set(repoUrl)
                    licenses {
                        license {
                            name.set("GNU General Public License v3.0")
                            url.set("https://www.gnu.org/licenses/gpl-3.0.txt")
                            distribution.set("repo")
                        }
                    }
                    developers {
                        developer {
                            id.set(githubUser)
                            name.set(developerName)
                        }
                    }
                    scm {
                        url.set(repoUrl)
                        connection.set("scm:git:https://github.com/$githubUser/$githubRepo.git")
                        developerConnection.set("scm:git:ssh://git@github.com/$githubUser/$githubRepo.git")
                    }
                }
            }
        }
    }
}
