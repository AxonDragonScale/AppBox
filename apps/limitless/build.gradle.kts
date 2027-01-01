plugins {
    alias(libs.plugins.android.app.convention)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.axondragonscale.limitless"

    defaultConfig {
        applicationId = "com.axondragonscale.limitless"
        versionCode = 1
        versionName = "1.0"
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

appBox {
    devBuildTypes = setOf("debug")
    devDependencies(projects.core.devtools)
}

dependencies {
    implementation(projects.core.android)
    implementation(projects.core.common)
    implementation(projects.core.ui)
    implementation(projects.core.datastore)
    implementation(projects.core.room)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.splashscreen)
    implementation(libs.bundles.lifecycle.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.bundles.compose)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.bundles.compose.debug)

    // Koin
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.core)
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // DataStore
    implementation(libs.datastore.prefs)

    // Kotlin
    implementation(libs.bundles.coroutines)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.datetime)

    // MaterialKolor
    implementation(libs.materialkolor)

    // Glance widgets
    implementation(libs.bundles.glance)
}
