import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.fragrush.android"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.fragrush"
        minSdk = 23
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions.jvmTarget = JvmTarget.JVM_17
}

dependencies {
    implementation(project(":core"))
    implementation(libs.gdx.android)
}

val nativeAbis = listOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64")
val extractLibGdxNatives = tasks.register<Sync>("extractLibGdxNatives") {
    into(layout.buildDirectory.dir("generated/libgdx-natives"))
}

// LibGDX publishes native .so files in classified JARs. AGP expects a directory per ABI.
for (abi in nativeAbis) {
    val nativeJars = configurations.create("libgdxNative-$abi") {
        isCanBeConsumed = false
    }
    dependencies {
        add(nativeJars.name, variantOf(libs.gdx.platform) { classifier("natives-$abi") })
        add(nativeJars.name, variantOf(libs.gdx.box2d.platform) { classifier("natives-$abi") })
    }
    extractLibGdxNatives.configure {
        from(nativeJars.elements.map { files -> files.map { zipTree(it.asFile) } }) {
            include("*.so")
            into(abi)
        }
    }
}

android.sourceSets.named("main") {
    assets.srcDir(rootProject.file("assets"))
    jniLibs.srcDir(layout.buildDirectory.dir("generated/libgdx-natives"))
}

tasks.named("preBuild") {
    dependsOn(extractLibGdxNatives)
}
