plugins {
    id("com.android.application") version "9.1.1" apply false
    id("com.android.library") version "9.1.1" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.10" apply false
}

// CI validation must actually execute tests, including the DOCX fixture generator.
// This does not disable caching of compile tasks or dependency transforms.
subprojects {
    tasks.withType<org.gradle.api.tasks.testing.Test>().configureEach {
        if (providers.environmentVariable("CI").orNull == "true") {
            outputs.upToDateWhen { false }
            outputs.doNotCacheIf("CI executes tests and regenerates fixtures") { true }
        }
    }
}
