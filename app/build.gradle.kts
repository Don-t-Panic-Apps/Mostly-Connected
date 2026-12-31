import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// La firma non sta nel repository: da un file locale firma.properties, oppure dalle variabili d'ambiente nella CI.
// Senza, il pacchetto di rilascio si costruisce lo stesso, ma non firmato.
val signing = Properties().apply { rootProject.file("firma.properties").takeIf { it.exists() }?.inputStream()?.use(::load) }
fun signing(name: String, variable: String): String? = signing.getProperty(name) ?: System.getenv(variable)?.takeIf { it.isNotBlank() }
val keyFile = signing("file", "FIRMA_FILE")

android {
    namespace = "com.dontpanicapps.mostlyconnected"
    compileSdk = 36

    defaultConfig {
        // Identificativo definitivo dopo la prima pubblicazione sul Play Store: confermarlo prima.
        applicationId = "com.dontpanicapps.mostlyconnected"
        minSdk = 26
        targetSdk = 36
        // Ogni pacchetto caricato sul Play Store vuole un numero più alto: ./gradlew -PversionCode=2 …
        versionCode = (findProperty("versionCode") as String?)?.toInt() ?: 1
        versionName = "0.1.1"
        // Pubblicità predisposta e spenta in tutte le varianti: vedi DECISIONS.md.
        buildConfigField("boolean", "ADS_ENABLED", "false")
    }

    signingConfigs {
        if (keyFile != null) create("rilascio") {
            storeFile = rootProject.file(keyFile)
            storePassword = signing("password", "FIRMA_PASSWORD")
            keyAlias = signing("alias", "FIRMA_ALIAS") ?: "caricamento"
            keyPassword = signing("password", "FIRMA_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("rilascio")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "wav"
    }

    // Tutte le lingue in ogni installazione: la scelta nelle impostazioni deve funzionare senza scaricare nulla.
    bundle {
        language {
            enableSplit = false
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.maxHeapSize = "3g"
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                it.systemProperty("robolectric.pixelCopyRenderMode", "hardware")
                it.systemProperty("roborazzi.test.record", "true")
                it.testLogging {
                    exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
                }
            }
        }
    }

    lint {
        abortOnError = true
        textReport = true
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

dependencies {
    implementation(project(":engine"))
    implementation(project(":content"))
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.datastore.preferences)
    implementation(libs.core.ktx)
    implementation(libs.core.splashscreen)
    implementation(libs.play.games)
    implementation(libs.zxing)
    implementation(libs.scanner)
    implementation(libs.work)

    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.compose.ui.test)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.test.core)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
