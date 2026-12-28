import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidHilt)
}

fun sdkRevision(module: String): String {
    val directory = rootProject.layout.projectDirectory.dir(module)
    if (!directory.file(".git").asFile.exists()) return ""
    return providers.exec {
        workingDir(directory)
        commandLine("git", "describe", "--tags", "--always")
    }.standardOutput.asText.get().trim()
}

android {
    namespace = "com.yasliks.easy_hiddify_vpn.data"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
        buildConfigField("String", "HIDDIFY_SDK_REVISION", groovy.json.JsonOutput.toJson(sdkRevision("easy_hiddify_lib")))
        buildConfigField("String", "SING_BOX_SDK_REVISION", groovy.json.JsonOutput.toJson(sdkRevision("easy_singbox_lib")))
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":business"))
    implementation(project(":database"))
    implementation(project(":easy_hiddify_lib"))
    implementation(project(":easy_singbox_lib"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.datastore.core)
    implementation(libs.hilt)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit)
}
