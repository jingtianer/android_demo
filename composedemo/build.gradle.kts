import com.codingfeline.buildkonfig.compiler.FieldSpec
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.NativeBuildType
import java.util.Properties
import kotlin.math.min

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.native.cocoapods)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.android.application)
    alias(libs.plugins.buildkonfig.gradle.plugin)
    alias(libs.plugins.androidx.room)
//    id("org.jetb
//    rains.kotlinx.atomicfu") version "0.23.2"
}

// ======================== 版本常量管理 ========================
val configFile = project.file("app-config.properties")
val configProps = Properties()
if (configFile.exists()) {
	configFile.inputStream().use { configProps.load(it) }
} else {
	throw GradleException("配置文件 app-config.properties 不存在！")
}

// 应用配置
val appName = configProps.getProperty("APP_NAME")
val appVersion = configProps.getProperty("APP_VERSION")
val appAid = configProps.getProperty("AID")
val targetPlatform = configProps.getProperty("TARGET_PLATFORM")
val isRemote = configProps.getProperty("IS_REMOTE", "true").toBoolean()
val isDemo = configProps.getProperty("IS_DEMO", "false").toBoolean()

val isDesktop = targetPlatform.lowercase() == "desktop"
val isAndroid = targetPlatform.lowercase() == "android"
val isIOS = targetPlatform.lowercase() == "ios"

var isDebugBuild = if (isIOS) {
    configProps.getProperty("IS_IOS_DEBUG", "false").toBoolean()
} else {
    project.gradle.startParameter.taskNames.any { task ->
        task.contains("debug", ignoreCase = true) ||
                task.contains("assembleDebug") ||
                task.contains("linkDebug")
    }
}


// ======================== Kotlin 多平台配置 ========================
kotlin {
    jvmToolchain(21)

    androidTarget()

    iosArm64()

    applyDefaultHierarchyTemplate()

    cocoapods {
        version = appVersion
        summary = "ComposeDemo shared framework"
        homepage = "https://example.com"
        name = "ComposeDemoLib"
        podfile = project.file("ios/ComposeDemo/Podfile")
        framework {
            // Required properties
            // Framework name configuration. Use this property instead of deprecated 'frameworkName'
            baseName = "ComposeDemoFramework"

            // Optional properties
            // Specify the framework linking type. It's dynamic by default.
            isStatic = false
            binaryOption("bundleId", "com.jingtian.ComposeDemoFramework")
            // Dependency export
            // Uncomment and specify another project module if you have one:
            // export(project(":<your other KMP module>"))
            transitiveExport = false // This is default.
        }
        ios.deploymentTarget = "15.6"
        pod("NMSSHT7") { version = "2.9.1" }
        pod("TagLibIOS") { version = "0.3.0" }
        // Maps custom Xcode configuration to NativeBuildType
        xcodeConfigurationToNativeBuildType["Debug"] = NativeBuildType.DEBUG
        xcodeConfigurationToNativeBuildType["Release"] = NativeBuildType.RELEASE
    }

    jvm("desktop") {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_21)
        }
    }

    sourceSets {
        // 通用依赖 (CommonMain)
        val commonMain by getting {
            dependencies {
                // Compose 核心
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                // kmpalette-core's native KLIB requires icons-core, omitted from its published dependencies.
                implementation(libs.material.icons.core)
                implementation(compose.ui)
                implementation(compose.components.resources)

                // 协程核心
                implementation(libs.kotlinx.coroutines.core)

                // 数据库 - Room
                implementation(libs.androidx.room.runtime)

                // 生命周期
                implementation(libs.androidx.lifecycle.viewmodel.core)
                implementation(libs.androidx.lifecycle.viewmodel.compose)
                implementation(libs.androidx.lifecycle.runtime.compose)

                // 工具类
                implementation(libs.kotlinx.serialization.json)
                implementation(libs.kotlinx.io.core)
                implementation(libs.kotlinx.datetime)
                implementation(libs.navigation.compose)

                implementation(libs.haze)


                // 图片浏览库
                implementation(libs.image.viewer)
                // 大型图片支持（可选）
                implementation(libs.sampling.decoder)

                implementation(libs.composemediaplayer.video)
                implementation(libs.ui.backhandler)

                implementation(libs.ktor.client.core)

                implementation(libs.kmpalette.core)
                // 尝试了 precompose 并不是compose预加载
//                api("moe.tlaster:precompose:1.6.2")
//
//                api("moe.tlaster:precompose-molecule:1.6.2") // For Molecule intergration
//
//                api("moe.tlaster:precompose-viewmodel:1.6.2") // For ViewModel intergration
//
//                api("moe.tlaster:precompose-koin:1.6.2") // For Koin intergration

//                // Room 扩展
//                implementation(libs.androidx.room.rxjava2)
//                implementation(libs.androidx.room.paging)
//
//                // 生命周期扩展
//                implementation(libs.androidx.lifecycle.livedata.ktx)
//                implementation(libs.androidx.compose.runtime.livedata)
            }
        }

        // Android 平台依赖 (AndroidMain)
        val androidMain by getting {
            kotlin.exclude("composeResources/drawable")
            dependencies {
                // Android 核心
                implementation(libs.androidx.core.ktx)
                implementation(libs.androidx.appcompat)
                implementation(compose.uiTooling)
                implementation(libs.androidx.compose.ui.tooling.preview)

                // Android 协程
                implementation(libs.kotlinx.coroutines.android)

                // UI 组件
                implementation(libs.androidx.activity.compose)
                implementation(libs.androidx.recyclerview)
                implementation(libs.androidx.documentfile)
                implementation(libs.jsch)
                implementation(libs.jzlib)

                implementation(libs.androidx.biometric)
                implementation(libs.atomicfu)

                implementation(libs.ktor.client.engine.android)
                implementation(libs.androidx.media3.exoplayer)
                implementation("androidx.media3:media3-session:1.11.2")
                implementation("androidx.media3:media3-exoplayer:1.11.2")
            }
        }

        val iosMain by getting {
            dependencies {
                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.sqlite.bundled)
                implementation(libs.ktor.client.engine.darwin)
//              implementation(libs.androidx.room.runtime)
//              implementation(libs.androidx.room.ktx)
            }
        }

        val iosArm64Main by getting {
        }

        // Desktop 平台依赖 (DesktopMain)
        val desktopMain by getting {
            dependencies {
                // Compose Desktop 核心
                implementation(compose.desktop.currentOs)

                // 注解
                implementation(libs.annotations)

                // 工具类
                implementation(libs.androidx.sqlite.bundled)

                // 数据库 - Room (仅声明运行时，编译器通过 KSP 处理)
                implementation(libs.androidx.room.runtime)
                implementation(libs.androidx.room.ktx)

                // Desktop 协程
                implementation(libs.kotlinx.coroutines.swing)
                implementation(libs.kotlinx.coroutines.core)

                // 多媒体处理
                implementation(libs.javacv)
                implementation(libs.ffmpeg.platform)
                implementation(libs.jaudiotagger)

                implementation(libs.jsch)
                implementation(libs.jzlib)
                implementation(libs.ktor.client.engine.desktop)
                implementation(libs.atomicfu)

            }
        }
    }
    if (!isAndroid) {
        configurations {
            all {
                exclude(group = "org.jetbrains.kotlinx", module = "kotlinx-coroutines-android")
                exclude(group = "com.intellij", module = "annotations")
            }
        }
    }
}

buildkonfig {
    packageName = appAid

    defaultConfigs {
        buildConfigField(FieldSpec.Type.BOOLEAN, "isRemote", "$isRemote", const = true)
        buildConfigField(FieldSpec.Type.BOOLEAN, "isDemo", "$isDemo", const = true)
        buildConfigField(FieldSpec.Type.BOOLEAN, "isDesktop", "$isDesktop", const = true)
        buildConfigField(FieldSpec.Type.BOOLEAN, "isAndroid", "$isAndroid", const = true)
        buildConfigField(FieldSpec.Type.BOOLEAN, "isIOS", "$isIOS", const = true)
        buildConfigField(FieldSpec.Type.STRING, "appAid", appAid, const = true)
        buildConfigField(FieldSpec.Type.BOOLEAN, "isDebug", "$isDebugBuild", const = true)
    }

    targetConfigs {
        // names in create should be the same as target names you specified
        create("android") {
            buildConfigField(FieldSpec.Type.BOOLEAN, "isRemote", "$isRemote", const = true)
        }
    }
}

// ======================== Android 配置 ========================
android {
    namespace = appAid
    compileSdk = 36

    defaultConfig {
        applicationId = appAid
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = appVersion

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        val remoteSuffix = if (isRemote) {
            ".remote"
        } else {
            ""
        }
        debug {
            applicationIdSuffix = "$remoteSuffix.debug"
            resValue("string", "app_name", "${appName}$remoteSuffix.debug")
        }
        release {
            if (remoteSuffix.isNotBlank()) {
                applicationIdSuffix = "$remoteSuffix"
            }

            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            resValue("string", "app_name", "${appName}$remoteSuffix")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        viewBinding = true
    }

}

room {
    schemaDirectory("${layout.buildDirectory.get().asFile}/schemas")
}

// ======================== 全局依赖 ========================
dependencies {
    // Room 编译器 (KSP)
    // 仅在 JVM / Android 相关 target 上运行，避免在 iOS KSP 任务中解析依赖
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspDesktop", libs.androidx.room.compiler)

    if (isIOS) {
        // iOS 仅使用 Kotlin Inject 的 KSP，不运行 Room KSP，以避免 commonMain 中 JVM-only 类型（如 java.util.Date）导致 MissingType
        add("kspIosArm64", libs.kotlin.inject.compiler)
        add("kspIosArm64", libs.androidx.room.compiler)
    }

    // Compose 布局
    implementation(libs.androidx.constraintlayout.compose)

    // Compose UI 核心
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)

    // 测试依赖
//    testImplementation(libs.junit)
//    androidTestImplementation(libs.androidx.test.ext.junit)
//    androidTestImplementation(libs.androidx.test.espresso.core)
//    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
//    debugImplementation(libs.androidx.compose.ui.tooling)
//    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// ======================== Compose Desktop 配置 ========================
compose {
    resources {
        generateResClass = auto
    }

    desktop.application {
        mainClass = "com.jingtian.composedemo.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb, TargetFormat.Dmg)
            packageName = appName
            packageVersion = appVersion
            description = "Compose Desktop Demo App"
            includeAllModules = true
            copyright = "© 2778 jingtian.meow. All rights reserved."
            vendor = "jingtian.meow"

            windows {
                shortcut = true
                dirChooser = true
                perUserInstall = false
            }

            linux {}

            macOS {
                bundleID = appAid
            }
        }

        buildTypes {
            release {
                proguard {
                    isEnabled = false
                    obfuscate.set(true)
                    optimize.set(false)
                    configurationFiles.from(project.file("proguard-desktop.pro"))
                }
            }
        }
    }
}
