plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.iammaplezeng.neversleep"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.iammaplezeng.neversleep"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        checkReleaseBuilds = false
    }
}

dependencies {
    compileOnly(files("libs/xposed-api-82-stub.jar"))
}
