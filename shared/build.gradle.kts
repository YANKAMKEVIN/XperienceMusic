import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinxSerialization)
}

// Supabase project keys come from local.properties (git-ignored) or the environment (CI).
// Left empty, the app runs in offline demo mode.
val localProperties = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

// -PxmDemo (or ORG_GRADLE_PROJECT_xmDemo=true) builds the demo app even with keys, for screenshots.
val isDemoBuild = providers.gradleProperty("xmDemo").isPresent

fun supabaseSetting(property: String, env: String): String =
    if (isDemoBuild) "" else localProperties.getProperty(property) ?: System.getenv(env) ?: ""

val generateSupabaseConfig by tasks.registering {
    val url = supabaseSetting("supabase.url", "SUPABASE_URL")
    val key = supabaseSetting("supabase.publishableKey", "SUPABASE_PUBLISHABLE_KEY")
    val outputDir = layout.buildDirectory.dir("generated/supabaseConfig/kotlin")
    inputs.property("url", url)
    inputs.property("key", key)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("com/xperiencemusic/shared/data/remote/SupabaseConfig.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.xperiencemusic.shared.data.remote
            |
            |// Generated from local.properties by :shared:generateSupabaseConfig. Do not edit.
            |internal object SupabaseConfig {
            |    const val URL: String = "$url"
            |    const val PUBLISHABLE_KEY: String = "$key"
            |    val isConfigured: Boolean get() = URL.isNotBlank() && PUBLISHABLE_KEY.isNotBlank()
            |}
            |""".trimMargin(),
        )
    }
}

// The in-app help ("Aide", from "Mon compte") is generated from docs/aide/*.md: those Markdown files are its
// single source. Edit them, never the generated object. Blocks between <!-- hors-app --> and <!-- /hors-app -->
// stay on GitHub only (see HelpMarkdown).
val helpPages = mapOf(
    "MEMBERS" to rootProject.file("docs/aide/membres.md"),
    "LEADERS" to rootProject.file("docs/aide/responsable.md"),
)

val generateHelpPages by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/helpPages/kotlin")
    inputs.files(helpPages.values).withPropertyName("pages").withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(outputDir)
    val pages = helpPages
    doLast {
        fun literal(text: String): String = buildString {
            append('"')
            text.replace("\r", "").forEach { c ->
                when (c) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '$' -> append("\\$")
                    '\n' -> append("\\n")
                    else -> append(c)
                }
            }
            append('"')
        }
        val constants = pages.entries.joinToString("\n\n") { (name, file) ->
            "    /** docs/aide/${file.name} */\n    const val $name: String = ${literal(file.readText())}"
        }
        val file = outputDir.get().file("com/xperiencemusic/shared/data/help/HelpSources.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            "package com.xperiencemusic.shared.data.help\n\n" +
                "// Generated from docs/aide by :shared:generateHelpPages. Do not edit.\n" +
                "internal object HelpSources {\n$constants\n}\n",
        )
    }
}

kotlin {
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    androidLibrary {
        namespace = "com.xperiencemusic.shared"
        compileSdk = libs.versions.android.compileSdk.get().toInt()
        minSdk = libs.versions.android.minSdk.get().toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {}
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.music)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.ui.backhandler)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.compose.material.icons.core)
            implementation(libs.navigation.compose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
            implementation(project.dependencies.platform(libs.supabase.bom))
            implementation(libs.supabase.auth)
            implementation(libs.supabase.postgrest)
            implementation(libs.supabase.storage)
            // Remote images: the YouTube thumbnail of a song.
            implementation(libs.coil.compose)
            implementation(libs.coil.network.ktor)
        }
        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.activity.compose)
            implementation(libs.media3.exoplayer)
            implementation(libs.media3.session)
            implementation(libs.koin.android)
            // Looks for a new setlist from time to time while the app is closed.
            implementation(libs.androidx.work.runtime)
            // Push notifications: the phone's Firebase identifier, and the messages sent to it.
            implementation(project.dependencies.platform(libs.firebase.bom))
            implementation(libs.firebase.messaging)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
        commonMain {
            kotlin.srcDir(generateSupabaseConfig)
            kotlin.srcDir(generateHelpPages)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.client.mock)
        }
    }
}

apply(from = rootProject.file("gradle/check-ui-literals.gradle.kts"))

compose.resources {
    publicResClass = false
    packageOfResClass = "com.xperiencemusic.shared.resources"
}
