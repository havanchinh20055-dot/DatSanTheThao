plugins {
    alias(libs.plugins.android.application)
    // Đọc app/google-services.json để app biết kết nối tới project Firebase nào
    alias(libs.plugins.google.services)
}

android {
    namespace = "vn.edu.hau.sporthub"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "vn.edu.hau.sporthub"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Cho phép dùng java.time (LocalDate, LocalTime) trên Android 7 (API 24-25)
        isCoreLibraryDesugaringEnabled = true
    }

    testOptions {
        // Lớp lỗi của Firebase gọi vài hàm Android (TextUtils, SparseArray) khi khởi tạo.
        // Trong unit test, các hàm Android giả trả giá trị mặc định thay vì ném lỗi.
        unitTests.isReturnDefaultValues = true
    }
    lint {
        // Chuỗi viết cứng, chuỗi thiếu bản tiếng Anh và API quá mới đều là lỗi, không chỉ cảnh báo
        error += setOf("HardcodedText", "MissingTranslation", "NewApi")
        abortOnError = true
    }
}

dependencies {
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.fragment)
    implementation(libs.constraintlayout)
    implementation(libs.recyclerview)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.splashscreen)
    implementation(libs.glide)
    implementation(libs.zxing.core)
    implementation(libs.camera.camera2)
    implementation(libs.camera.lifecycle)
    implementation(libs.camera.view)
    implementation(libs.mlkit.barcode)
    implementation(libs.work.runtime)
    // Firebase BoM giữ các thư viện Firebase luôn cùng một bộ phiên bản tương thích
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    coreLibraryDesugaring(libs.desugar.jdk.libs)
    testImplementation(libs.junit)
}
