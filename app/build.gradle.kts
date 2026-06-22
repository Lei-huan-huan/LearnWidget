plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.lhh.imagenvideoprocessingapp"
    compileSdk {
        version = release(36)
    }

    defaultConfig {
        applicationId = "com.lhh.imagenvideoprocessingapp"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
                arguments += listOf(
                    "-DANDROID_STL=c++_shared",
                    "-DANDROID_ARM_NEON=TRUE",
                )
            }
        }
    }

    flavorDimensions += "market"
    productFlavors {
        create("china") {
            dimension = "market"
            buildConfigField("String", "MARKET", "\"china\"")
            buildConfigField("boolean", "USE_ML_KIT", "false")
            resValue("string", "market_label", "国内版")
        }
        create("global") {
            dimension = "market"
            applicationIdSuffix = ".global"
            versionNameSuffix = "-global"
            buildConfigField("String", "MARKET", "\"global\"")
            buildConfigField("boolean", "USE_ML_KIT", "true")
            resValue("string", "market_label", "Global")
        }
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":magicfilter"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.exifinterface)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)

    // MVVM + Navigation
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.kotlinx.coroutines.android)

    // Glide
    implementation(libs.glide)
    ksp(libs.glide.ksp)

    // CameraX
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.camera.video)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

val libJpegTurboPrebuilt = file("src/main/cpp/third_party/libjpeg-turbo/prebuilt/arm64-v8a/lib/libturbojpeg.a")

tasks.register<Exec>("buildLibJpegTurboArm64") {
    group = "native"
    description = "Cross-compile libjpeg-turbo for arm64-v8a using Android NDK"
    onlyIf { !libJpegTurboPrebuilt.exists() }
    workingDir = projectDir
    commandLine("bash", "scripts/build_libjpeg_turbo_arm64.sh")
}

tasks.named("preBuild").configure {
    dependsOn("buildLibJpegTurboArm64")
}
