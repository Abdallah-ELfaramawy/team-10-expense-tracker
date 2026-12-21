import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Read agent URL/token from local.properties (git-ignored) so secrets stay out of Git.
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.example.expensetracker"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.expensetracker"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        val agentApiBaseUrl = providers.gradleProperty("agentApiBaseUrl").orNull
            ?: localProps.getProperty("agentApiBaseUrl")
            ?: "http://10.0.2.2:8000"
        buildConfigField("String", "AGENT_API_BASE_URL", "\"$agentApiBaseUrl\"")
        val agentApiToken = providers.gradleProperty("agentApiToken").orNull
            ?: localProps.getProperty("agentApiToken")
            ?: ""
        buildConfigField("String", "AGENT_API_TOKEN", "\"$agentApiToken\"")
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Give the APK a recognizable filename when it is shared outside the app.
android.applicationVariants.all {
    outputs.all {
        val apkOutput = this as com.android.build.gradle.api.ApkVariantOutput
        apkOutput.outputFileName = "ExpenseTracker-${buildType.name}.apk"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")

    // Room (persistence #1)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore (persistence #2: user preferences)
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.14.2")
}
