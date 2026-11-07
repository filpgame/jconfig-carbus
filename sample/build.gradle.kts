plugins {
    alias(libs.plugins.android.application)
}

val useMock = providers.gradleProperty("carbus.mock").map { it.toBoolean() }.getOrElse(true)

android {
    namespace = "app.jconfig.carbus.sample"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.jconfig.carbus.sample"
        minSdk = 27
        targetSdk = 28
        versionCode = 1
        versionName = providers.gradleProperty("VERSION_NAME").get()
        buildConfigField("boolean", "USE_MOCK", useMock.toString())
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        buildConfig = true
    }
    lint {
        disable += "ExpiredTargetSdkVersion"
    }
}

dependencies {
    implementation(project(":carbus"))
    implementation(project(":catalog"))
    implementation(libs.kotlinx.coroutines.android)
}
