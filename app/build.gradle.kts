plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.pico.theelectricfactory.vibelab"
    compileSdk = 35

    defaultConfig {
        // The key the OS and the store tell apps apart by: never shared, and fixed once published.
        applicationId = "com.pico.theelectricfactory.vibelab.deartoday"
        minSdk = 35
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        ndk { abiFilters.add("arm64-v8a") }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    androidResources {
        // Without this the packed Spatial Editor bundle cannot be loaded at runtime.
        noCompress += listOf(".bundle")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

// The diary covers' textures live in the Spatial Editor project, but no scene uses them, so the
// bundle does not carry them. They are copied into the APK's assets as `covers/…` on every build,
// for DiaryCovers.kt to load — edit them in the Editor project, never in the build folder.
val syncDiaryCovers by tasks.registering(Sync::class) {
    from("../editor-asset/src/main/res3d/SpatialPackContent/Sources/Models/textures") {
        include("JR_Cover_*.png")
    }
    into(layout.buildDirectory.dir("generated/diaryCovers/covers"))
}
android.sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/diaryCovers"))
tasks.named("preBuild") { dependsOn(syncDiaryCovers) }

// The title's paper texture, out of its USDZ in the Editor project, for TitleEffects.kt to redraw with
// the entrance's reveal in its alpha.
val syncTitleTexture by tasks.registering(Sync::class) {
    from(zipTree("../editor-asset/src/main/res3d/SpatialPackContent/Sources/Models/titulo_dear_today.usdz")) {
        include("**/titulo_dear_today_papel.png")
        eachFile { path = name }
        includeEmptyDirs = false
    }
    into(layout.buildDirectory.dir("generated/titleTexture/title"))
}
android.sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/titleTexture"))
tasks.named("preBuild") { dependsOn(syncTitleTexture) }

dependencies {
    implementation(platform(libs.bom))
    implementation(libs.core)
    implementation(libs.platform)
    implementation(libs.foundation)
    implementation(libs.design)
    implementation(libs.androidx.activity.compose)
    implementation(project(":editor-asset"))
}

// Load-bearing: SpatialUI ships its own fork of compose.ui / compose.foundation under
// com.pico.spatial.ui:*. Letting AndroidX's versions onto the classpath causes duplicate-class
// failures. These excludes are also why app code can import androidx.compose.ui.* at all.
configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
