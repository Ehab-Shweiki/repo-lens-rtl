import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// توقيع الإصدار: مفتاح Google Play من keystore.properties أو متغيرات البيئة (لا يُرفع إلى المستودع).
// بدونه يُوقَّع الإصدار بمفتاح التثبيت المباشر (sideload.keystore) لتجربته على الهاتف فقط.
val releaseProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun releaseValue(key: String, env: String): String? = releaseProps.getProperty(key) ?: System.getenv(env)

android {
    namespace = "io.github.ehabshweiki.repolens"
    compileSdk = 36

    defaultConfig {
        applicationId = "io.github.ehabshweiki.docsreader"
        minSdk = 26
        targetSdk = 36
        versionCode = 10
        versionName = "0.3.6"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // معرّف تطبيق GitHub المسجَّل لتسجيل الدخول (علني، ليس سراً): docs/github-app.md. فارغ = الدخول برمز الوصول فقط
        buildConfigField("String", "GITHUB_CLIENT_ID", "\"${providers.gradleProperty("githubAppClientId").getOrElse("").trim()}\"")
        buildConfigField("String", "GITHUB_APP_SLUG", "\"${providers.gradleProperty("githubAppSlug").getOrElse("").trim()}\"")
    }

    signingConfigs {
        create("sideload") {
            storeFile = rootProject.file("app/sideload.keystore")
            storePassword = "sideload"
            keyAlias = "sideload"
            keyPassword = "sideload"
        }
        val storePath = releaseValue("storeFile", "RELEASE_STORE_FILE")
        if (storePath != null) {
            create("release") {
                storeFile = rootProject.file(storePath)
                storePassword = releaseValue("storePassword", "RELEASE_STORE_PASSWORD")
                keyAlias = releaseValue("keyAlias", "RELEASE_KEY_ALIAS")
                keyPassword = releaseValue("keyPassword", "RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("sideload")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            testProguardFiles("proguard-test-rules.pro")
            if (providers.gradleProperty("testBuildType").orNull == "release") proguardFiles("proguard-instrumented.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("sideload")
        }
    }

    // ./gradlew -PtestBuildType=release ... لتشغيل اختبارات الجهاز على نسخة R8
    testBuildType = providers.gradleProperty("testBuildType").getOrElse("debug")

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
                "META-INF/versions/9/OSGI-INF/MANIFEST.MF",
                "about.html",
                "plugin.properties",
                "OSGI-INF/**",
            )
        }
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

// بناء العارض (TypeScript) إلى assets/web قبل كل بناء. يُتخطّى بـ -PskipWeb
val buildWeb by tasks.registering(Exec::class) {
    val web = rootProject.file("web")
    workingDir = web
    // في ويندوز (تطبيق سطح المكتب يبنى هناك) بـ cmd، وفي غيره بـ sh
    if (System.getProperty("os.name").lowercase().startsWith("windows")) {
        commandLine("cmd", "/c", "(if not exist node_modules npm ci --no-audit --no-fund) & npm run build")
    } else {
        commandLine("sh", "-c", "[ -d node_modules ] || npm ci --no-audit --no-fund; npm run build")
    }
    inputs.dir(web.resolve("src"))
    inputs.dir(web.resolve("static"))
    inputs.file(web.resolve("package.json"))
    outputs.dir(layout.projectDirectory.dir("src/main/assets/web"))
    onlyIf { !project.hasProperty("skipWeb") }
}
tasks.named("preBuild") { dependsOn(buildWeb) }

// توافق JGit مع Android 8–12: انظر buildSrc/src/main/kotlin/JavaApiCompat.kt
androidComponents {
    onVariants { variant ->
        variant.instrumentation.transformClassesWith(JavaApiCompatFactory::class.java, InstrumentationScope.ALL) {}
        variant.instrumentation.setAsmFramesComputationMode(FramesComputationMode.COPY_FRAMES)
    }
}

dependencies {
    implementation(project(":core"))
    coreLibraryDesugaring(libs.desugar)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.webkit)
    implementation(libs.kotlinx.coroutines.android)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
}
