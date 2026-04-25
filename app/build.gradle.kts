plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
    id("org.jetbrains.kotlin.android") version "1.9.23"
    id("org.jetbrains.kotlin.kapt") version "1.9.23"

}

android {
    namespace = "com.example.calendarfamely"
    compileSdk = 35


    defaultConfig {
        applicationId = "com.example.calendarfamely"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "2.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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

    buildFeatures {
        viewBinding = true
        dataBinding = true
    }

    applicationVariants.all {
        outputs.forEach { output ->
            // В Kotlin нужно приведение типов, чтобы увидеть свойство outputFileName
            val outputImpl = output as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
            outputImpl?.outputFileName = "FamilyCalendar.apk"
        }
    }

}

// Эта настройка заменяет compileOptions и исправляет ошибку JVM-target
kotlin {
    jvmToolchain(17)
}

dependencies {
    // Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:34.0.0"))
    implementation("com.google.firebase:firebase-analytics")
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.firebase:firebase-database")
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.firebase:firebase-functions")
    implementation("com.google.firebase:firebase-messaging")
    implementation("com.google.firebase:firebase-storage-ktx:21.0.0")
    implementation("com.google.firebase:firebase-appcheck-debug:17.3.0")

    // Основные библиотеки Android (из Version Catalog)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.core)
    implementation(libs.recyclerview)
    implementation(libs.core.animation)
    implementation(libs.foundation.android)
    implementation(libs.navigation.fragment)
    implementation(libs.swiperefreshlayout)


    // Тестовые зависимости
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

    // Room (база данных)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1") // Используем kapt

    // Glide (загрузка изображений)
    implementation ("com.github.bumptech.glide:glide:4.16.0")
    kapt ("com.github.bumptech.glide:compiler:4.16.0") // Используем kapt
    implementation ("com.firebaseui:firebase-ui-storage:8.0.2") // Интеграция Glide + Firebase

    // Coroutines & Lifecycle
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.0")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.0")

    // UI и Утилиты
    implementation("androidx.cardview:cardview:1.0.0")
    implementation("de.hdodenhof:circleimageview:3.1.0")
    implementation("com.airbnb.android:lottie:6.5.2") // Lottie (одна версия)
    implementation("com.google.android.exoplayer:exoplayer:2.19.1")
    implementation("com.google.android.exoplayer:exoplayer-hls:2.19.1")
    implementation("com.google.android.exoplayer:exoplayer-dash:2.19.1")
    implementation("org.apache.poi:poi:5.2.5")
    implementation("org.apache.poi:poi-ooxml:5.2.5")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.google.code.gson:gson:2.10.1") // Gson (одна версия)
    implementation("com.facebook.shimmer:shimmer:0.5.0")
    implementation("androidx.viewpager2:viewpager2:1.0.0")
    implementation("com.onesignal:OneSignal:[5.1.6, 5.1.99]")
    implementation ("com.kizitonwose.calendar:view:2.5.0")
    implementation("com.github.Dimezis:BlurView:version-3.1.0")
    implementation ("androidx.core:core-splashscreen:1.0.1")

    // Debug
    //debugImplementation ("com.squareup.leakcanary:leakcanary-android:2.12")
    implementation ("com.github.PhilJay:MPAndroidChart:v3.1.0")
    implementation("com.google.android.flexbox:flexbox:3.0.0")

    implementation("com.github.bumptech.glide:glide:4.16.0")
    annotationProcessor ("com.github.bumptech.glide:compiler:4.16.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("com.jaredrummler:colorpicker:1.1.0")

    implementation("com.google.firebase:firebase-messaging:23.4.0")
    implementation("jp.wasabeef:glide-transformations:4.3.0")
}