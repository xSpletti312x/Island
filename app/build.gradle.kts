plugins {
 id("com.android.application") version "8.10.1"
 id("org.jetbrains.kotlin.android") version "2.1.21"
}
android {
 namespace = "app.dynamicisland.overlay"
 compileSdk = 36
 defaultConfig {
  applicationId = "app.dynamicisland.overlay"
  minSdk = 30
  targetSdk = 36
  versionCode = 22
  versionName = "2.0.10"
 }
}

android {
 compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
 }
 buildTypes.getByName("debug") { applicationIdSuffix = ".debug" }
 sourceSets.getByName("test").java.srcDir("../tests")
}
kotlin { jvmToolchain(17) }
dependencies { testImplementation("junit:junit:4.13.2") }
