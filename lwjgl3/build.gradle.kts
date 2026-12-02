plugins {
    application
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass = "com.fragrush.lwjgl3.DesktopLauncherKt"
    if (System.getProperty("os.name").startsWith("Mac")) {
        applicationDefaultJvmArgs = listOf("-XstartOnFirstThread")
    }
}

sourceSets.main {
    resources.srcDir(rootProject.file("assets"))
}

dependencies {
    implementation(project(":core"))
    implementation(libs.gdx.lwjgl3)
    runtimeOnly(variantOf(libs.gdx.platform) { classifier("natives-desktop") })
    runtimeOnly(variantOf(libs.gdx.box2d.platform) { classifier("natives-desktop") })
}
