import java.io.File
import java.net.URI
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("jacoco")
}

val localSigningSettings = Properties().apply {
    val settingsFile = rootProject.file("local.properties")
    if (settingsFile.isFile) settingsFile.inputStream().use(::load)
}
val configuredSigningPath = System.getenv("MPAZ_SIGNING_PROPERTIES")
    ?: localSigningSettings.getProperty("mpaz.signingProperties")
val signingPropertiesFile = configuredSigningPath
    ?.let { rootProject.file(it).takeIf(File::isFile) }
    ?: rootProject.file("app/release/signing.demo.properties").takeIf { it.isFile }
val releaseSigningProperties = Properties().apply {
    signingPropertiesFile?.inputStream()?.use(::load)
}
val hasReleaseSigning = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    .all { !releaseSigningProperties.getProperty(it).isNullOrBlank() }

val mpazBaseUrl = providers.gradleProperty("mpazBaseUrl")
    .orElse("http://10.0.2.2:8080/")
    .map { value ->
        val uri = URI(value.trim().trimEnd('/') + "/")
        require(
            uri.host != null && uri.rawUserInfo == null && uri.rawQuery == null &&
                uri.rawFragment == null && (uri.scheme == "https" ||
                (uri.scheme == "http" && uri.host in setOf("10.0.2.2", "127.0.0.1", "localhost")))
        ) { "mpazBaseUrl requiere HTTPS o una dirección HTTP local de demostración" }
        uri.toASCIIString()
    }
    .get()

android {
    namespace = "cl.duoc.m"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        // La variante de comprobación se instala como otra app y no borra el avance del usuario.
        applicationId = if (providers.gradleProperty("mpazIsolatedTests").orNull == "true")
            "cl.duoc.m.validation" else "cl.duoc.m"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "MPAZ_BASE_URL", "\"$mpazBaseUrl\"")
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseSigningProperties.getProperty("storeFile"))
                storePassword = releaseSigningProperties.getProperty("storePassword")
                keyAlias = releaseSigningProperties.getProperty("keyAlias")
                keyPassword = releaseSigningProperties.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            if (providers.gradleProperty("mpazDemoRelease").orNull == "true") {
                applicationIdSuffix = ".ev4demo"
            }
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

val coverageExclusions = listOf(
    "**/R.class",
    "**/R$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    "**/*Test*.*",
    "android/**/*.*"
)
val coverageIncludes = listOf(
    "cl/duoc/m/data/remote/**",
    "cl/duoc/m/model/**",
    "cl/duoc/m/repository/**",
    "cl/duoc/m/viewmodel/**"
)

tasks.withType<Test>().configureEach {
    extensions.configure<org.gradle.testing.jacoco.plugins.JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<org.gradle.testing.jacoco.tasks.JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
    val build = layout.buildDirectory
    classDirectories.setFrom(fileTree(build.dir("tmp/kotlin-classes/debug")) {
        include(coverageIncludes)
        exclude(coverageExclusions)
    })
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(fileTree(build) { include("jacoco/testDebugUnitTest.exec") })
}

dependencies {
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation(libs.junit)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("io.mockk:mockk:1.13.13")
    testImplementation("io.kotest:kotest-assertions-core-jvm:5.9.1")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.robolectric:robolectric:4.13")
    testImplementation("androidx.test:core:1.6.1")
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
