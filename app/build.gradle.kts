import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Clé d'importation (upload key) : fournie UNIQUEMENT par le workflow de publication protégé
// (.github/workflows/release.yml, secrets GitHub). Sans ces variables, la release reste non signée
// (CI ordinaire, postes de développement). Aucune clé ni mot de passe n'est versionné.
val uploadKeystore: Provider<String> = providers.environmentVariable("FASO_UPLOAD_KEYSTORE")

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

android {
    // Paquet interne du code (classes, R). Indépendant de l'identifiant de l'application et
    // invisible pour les utilisateurs : conservé pour éviter un renommage massif (ADR 0005).
    namespace = "org.fasolauncher.app"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // Identifiant définitif choisi par le propriétaire le 29/11/2026 (ADR 0005). Il ne pourra
        // plus changer après la première publication sur Google Play.
        applicationId = "com.fasosoft.fasolauncher"
        minSdk = 26
        // Exigence Google Play depuis le 31/08/2026 : API 36.
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0-rc1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    signingConfigs {
        if (uploadKeystore.isPresent) {
            create("upload") {
                storeFile = file(uploadKeystore.get())
                storePassword = providers.environmentVariable("FASO_UPLOAD_STORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("FASO_UPLOAD_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("FASO_UPLOAD_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            // Pseudo-langues (en-XA : accents et allongement ; ar-XB : droite à gauche) pour vérifier
            // que tout texte vient des ressources et résiste à l'allongement. Jamais en release.
            isPseudoLocalesEnabled = true
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // Signée uniquement dans le workflow de publication protégé (voir en tête de fichier).
            if (uploadKeystore.isPresent) signingConfig = signingConfigs.getByName("upload")
        }
        // Variante de mesure : optimisée comme la release (R8, non débogable), signée avec la clé
        // de débogage locale uniquement pour l'installer sur émulateur. Jamais distribuée.
        create("benchmark") {
            initWith(getByName("release"))
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += listOf("release")
            applicationIdSuffix = ".benchmark"
            isDebuggable = false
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
        // Français initial ; une langue n'est ajoutée qu'avec une traduction complète relue par des
        // locuteurs natifs (docs/TRADUCTION.md). en-XA / ar-XB : pseudo-langues de test (debug).
        localeFilters += listOf("fr", "en-rXA", "ar-rXB")
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            isReturnDefaultValues = false
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = false
        checkDependencies = false
        // Les mises à jour de dépendances sont suivies manuellement (versions verrouillées).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
        // targetSdk 36 volontaire (exigence Play actuelle), voir ADR 0001.
        disable += "OldTargetApi"
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/LICENSE*", "DebugProbesKt.bin")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.foundation.ExperimentalFoundationApi",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.ui.ExperimentalComposeUiApi",
        )
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.profileinstaller)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.room.testing)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.test.uiautomator)
    androidTestImplementation(libs.kotlinx.coroutines.test)
}
