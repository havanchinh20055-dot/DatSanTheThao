import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    // Đọc app/google-services.json để app biết kết nối tới project Firebase nào
    alias(libs.plugins.google.services)
}

// Mật khẩu ký bản release để trong keystore.properties ở gốc repo (đã gitignore, không commit).
// Máy không có file này vẫn build debug bình thường; bản release khi đó không được ký.
val keystoreFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystoreFile.exists()) {
        keystoreFile.inputStream().use { load(it) }
    }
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
        versionCode = 2
        versionName = "1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile")
                    ?: error("keystore.properties thiếu dòng storeFile (xem README, mục Build APK release)"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (keystoreFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }

    // App đổi ngôn ngữ ngay trong app, nên mọi bản dịch phải nằm sẵn trong gói (không tách theo ngôn ngữ khi đóng AAB).
    bundle {
        language {
            enableSplit = false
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
