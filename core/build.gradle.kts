plugins {
    `java-library`
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

sourceSets.test {
    resources.srcDir(rootProject.file("assets/maps"))
}

dependencies {
    api(libs.gdx.core)
    api(libs.ktx.app)
    implementation(libs.gdx.box2d)
    implementation(libs.ktx.box2d)

    testImplementation(libs.junit)
    testImplementation(libs.gdx.headless)
    testRuntimeOnly(variantOf(libs.gdx.platform) { classifier("natives-desktop") })
    testRuntimeOnly(variantOf(libs.gdx.box2d.platform) { classifier("natives-desktop") })
}
