plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.androidx.room)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

// Só o workflow de release informa a versão, lida da tag. Ex.: -PreleaseVersion=0.2.0
val releaseVersion = providers.gradleProperty("releaseVersion").orNull

// 1.2.3 vira 10203. O Android só aceita atualizar para um código igual ou maior.
fun versionCodeOf(version: String): Int {
    val parts = version.split(".").map { it.toIntOrNull() ?: -1 }
    require(parts.size == 3 && parts.all { it >= 0 } && parts[1] < 100 && parts[2] < 100) {
        "Versão inválida: $version. Use X.Y.Z, com Y e Z até 99."
    }
    return parts[0] * 10_000 + parts[1] * 100 + parts[2]
}

// Sem estas variáveis, o release sai sem assinatura.
val keystorePath = providers.environmentVariable("RELEASE_KEYSTORE").orNull
val keystorePassword = providers.environmentVariable("RELEASE_KEYSTORE_PASSWORD").orNull

android {
    namespace = "io.github.brnocorreia.dontcallme"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.brnocorreia.dontcallme"
        minSdk = 34
        targetSdk = 36
        versionCode = releaseVersion?.let(::versionCodeOf) ?: 1
        versionName = releaseVersion ?: "0.0.0-dev"
    }

    signingConfigs {
        if (keystorePath != null) {
            create("release") {
                storeFile = file(keystorePath)
                storePassword = keystorePassword
                keyAlias = "dontcallme"
                keyPassword = keystorePassword
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Lista os idiomas de res/values-* nas configurações do Android, para trocar só o do app.
    androidResources {
        generateLocaleConfig = true
    }
}

// Versionado para escrever as migrações: a lista não pode se perder em uma atualização.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
}
