import org.jetbrains.compose.desktop.application.dsl.TargetFormat

// تطبيق سطح المكتب (المرحلة 5، ADR-0009): Compose Multiplatform فوق core نفسه، والعارض نفسه
// (web/) في Chromium مضمَّن عبر JCEF.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

/** منصة ملفات Chromium الأصلية التي تُضمَّن في البناء: منصة الجهاز الذي يبني. */
val nativesPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = if (System.getProperty("os.arch").lowercase() in setOf("aarch64", "arm64")) "arm64" else "amd64"
    when {
        os.startsWith("windows") -> "windows-$arch"
        os.startsWith("mac") -> "macosx-$arch"
        else -> "linux-$arch"
    }
}

dependencies {
    implementation(project(":core"))
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.jcefmaven)
    // DPAPI في ويندوز: الرمز يُشفَّر بمفتاح حساب المستخدم في النظام (P5.3)
    implementation(libs.jna.platform)
    // ملفات Chromium داخل البناء: تُفكّ من مسار الأصناف عند أول تشغيل، فلا تنزيل من الشبكة
    runtimeOnly("me.friwi:jcef-natives-$nativesPlatform:${libs.versions.jcefNatives.get()}")
    runtimeOnly(libs.slf4j.nop)
    testImplementation(libs.junit)
}

// العارض المبني (web/ -> app/src/main/assets/web) موارد لتطبيق سطح المكتب تحت web/
val webResources = layout.buildDirectory.dir("web-resources")
val syncWeb by tasks.registering(Sync::class) {
    dependsOn(":app:buildWeb")
    from(rootProject.file("app/src/main/assets/web"))
    into(webResources.map { it.dir("web") })
}
sourceSets.main {
    resources.srcDir(webResources)
}
tasks.named("processResources") { dependsOn(syncWeb) }

// معرّف تطبيق GitHub العلني واسمه، كما في أندرويد (gradle.properties): الدخول برمز قصير. ليس سراً.
val buildConfigDir = layout.buildDirectory.dir("build-config")
val writeBuildConfig by tasks.registering {
    val clientId = providers.gradleProperty("githubAppClientId").orElse("")
    val slug = providers.gradleProperty("githubAppSlug").orElse("")
    inputs.property("clientId", clientId)
    inputs.property("slug", slug)
    val out = buildConfigDir.map { it.file("desktop/build.properties") }
    outputs.file(out)
    doLast {
        out.get().asFile.apply {
            parentFile.mkdirs()
            writeText("githubAppClientId=${clientId.get().trim()}\ngithubAppSlug=${slug.get().trim()}\n")
        }
    }
}
sourceSets.main { resources.srcDir(buildConfigDir) }
tasks.named("processResources") { dependsOn(writeBuildConfig) }

/** ما تحتاجه JCEF من داخل AWT في Java 17 وما بعدها (حزم lwawt في ماك وحده). */
val jcefJvmArgs = listOf("--add-opens", "java.desktop/sun.awt=ALL-UNNAMED") +
    if (nativesPlatform.startsWith("macosx")) {
        listOf("--add-opens", "java.desktop/sun.lwawt=ALL-UNNAMED", "--add-opens", "java.desktop/sun.lwawt.macosx=ALL-UNNAMED")
    } else {
        emptyList()
    }

/**
 * وحدات JDK في بيئة Java المقلَّصة للمثبّت (P5.6): ما يقترحه suggestRuntimeModules (jdeps)، وما يُحمَّل بالاسم فلا
 * يراه jdeps: التواريخ بالعربية (jdk.localedata)، وترميزات ويندوز ومنها العربي (jdk.charsets)، وقارئ الشاشة
 * (jdk.accessibility). ويضيف Compose من نفسه java.desktop وjava.logging وjdk.crypto.ec (TLS). java.net.http لنقل
 * PATCH (JdkTransport، P4.52): غاب عنها فسقط 0.3.5 في ويندوز عند التشغيل («Failed to launch JVM»).
 */
val runtimeModules = listOf(
    "java.instrument", "java.management", "java.net.http", "java.security.jgss", "java.sql", "jdk.unsupported",
    "jdk.charsets", "jdk.localedata", "jdk.accessibility",
)

compose.desktop {
    application {
        mainClass = "io.github.ehabshweiki.repolens.desktop.MainKt"
        jvmArgs += jcefJvmArgs
        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            // «RepoLens RTL Classic» (P6.1): الاسم «RepoLens RTL» لتطبيق Tauri (المرحلة 6) الذي يُثبَّت بجانبه.
            // معرّف الترقية ومجلد البيانات كما كانا، فيحلّ مثبّت Classic محلّ 0.3.6 ويقرأ بياناته
            packageName = "RepoLensRTLClassic"
            packageVersion = rootProject.file("app/build.gradle.kts").readLines()
                .first { "versionName" in it }.substringAfter('"').substringBefore('"')
            description = "RepoLens RTL Classic"
            vendor = "Ehab Shweiki"
            // بيئة Java مقلَّصة (P5.6): runtimeModules أدناه، ويفحصها checkRuntimeModules قبل كل حزمة
            modules(*runtimeModules.toTypedArray())
            // «فتح باستخدام» RepoLens RTL لملفات Markdown في ويندوز (P4.51): الملف يصل إلى التطبيق معاملاً في سطر
            // الأوامر، وإن كان يعمل أخذته نافذته (SingleInstance). لا يصير التطبيقَ الافتراضي لها إلا باختيار المستخدم
            fileAssociation(mimeType = "text/markdown", extension = "md", description = "Markdown")
            fileAssociation(mimeType = "text/markdown", extension = "markdown", description = "Markdown")
            windows {
                menu = true
                shortcut = true
                perUserInstall = true
                dirChooser = true
                // البرنامج في %LOCALAPPDATA%\RepoLens RTL، لا في %LOCALAPPDATA%\RepoLensRTL حيث بياناته
                // (DesktopDirs): فلا تمسّ إزالةُ البرنامج المستودعاتِ والتعليقات. ومجلد واحد لا مجلدان:
                // Programs\RepoLensRTL يرفضه WiX (ICE64: مجلد في ملف المستخدم لا يُحذف عند الإزالة)، فـ jpackage
                // في JDK 17 لا يضيف حذف المجلد الوسيط (فحص b807b49).
                // الاسم الجديد (ADR-0011، ADR-0012): معرّف الترقية لم يتغيّر، فيُزيل المثبّتُ الجديد البرنامجَ القديم
                // من «Docs RTL Reader» ويضع الجديد هنا؛ والبيانات تبدأ من جديد في RepoLensRTL
                // ومن P6.1 في %LOCALAPPDATA%\RepoLens RTL Classic، وقائمة ابدأ باسمه
                installationPath = "RepoLens RTL Classic"
                menuGroup = "RepoLens RTL Classic"
                // ثابت لكل الإصدارات: به يعرف مثبّت ويندوز أن الإصدار الجديد تحديث للقديم
                upgradeUuid = "6f3f0b0e-4e7a-4d61-9a0f-6c7f3c1d2a51"
            }
        }
    }
}

// المثبّت يسأل عن الاختصارين (P5.10): على سطح المكتب وفي قائمة ابدأ، مختارَين من قبل. لا خيار له في Compose،
// فيُمرَّر إلى jpackage كما هو؛ ولـ MSI وحده (صورة التطبيق لا تقبله). والتثبيت بلا أسئلة يضعهما كما كان.
tasks.withType<org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask>().configureEach {
    if (targetFormat == TargetFormat.Msi) freeArgs.add("--win-shortcut-prompt")
}

// كل وحدة JDK يستعملها التطبيق ومكتباته (jdeps، كما يفعل suggestRuntimeModules) في بيئة Java التي يُحزم بها، وإلا فشل
// البناء: وحدة غائبة لا يكشفها إلا تشغيل الجزء الذي يستعملها، وفي ويندوز بلا رسالة مفيدة. يُقرأ ما في البيئة المبنية
// نفسها (ملف release)، فيُحسب ما تجرّه الوحدات المذكورة معها
val checkRuntimeModules by tasks.registering {
    group = "verification"
    description = "Fails if the app uses a JDK module (by jdeps) that the packaged runtime leaves out"
    val jar = tasks.named<Jar>("jar")
    val classpath = configurations.runtimeClasspath
    val runtimeImage = tasks.named<org.jetbrains.compose.desktop.application.tasks.AbstractJLinkTask>("createRuntimeImage")
    inputs.files(jar, classpath)
    inputs.dir(runtimeImage.flatMap { it.destinationDir })
    doLast {
        val release = runtimeImage.get().destinationDir.get().asFile.resolve("release")
        val present = release.readLines().first { it.startsWith("MODULES=") }
            .substringAfter('=').trim('"').split(' ').filter { it.isNotBlank() }.toSet()
        val exe = if (System.getProperty("os.name").lowercase().startsWith("windows")) "jdeps.exe" else "jdeps"
        val jdeps = File(System.getProperty("java.home"), "bin/$exe")
        // من jar التطبيق وما يبلغه منه في المكتبات صنفاً صنفاً، لا كل صنف فيها (إشارات error_prone إلى java.compiler لا تُحمَّل)
        val app = jar.get().archiveFile.get().asFile
        val files = listOf(app) + classpath.get().files.filter { it.name.endsWith(".jar") }
        val command = listOf(jdeps.path, "--print-module-deps", "--ignore-missing-deps", "--multi-release", "17",
            "--class-path", files.joinToString(File.pathSeparator), app.path)
        val process = ProcessBuilder(command).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor() != 0) throw GradleException("jdeps failed:\n$output")
        val used = output.trim().lines().last().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        val missing = used.filter { it !in present }
        if (missing.isNotEmpty()) {
            throw GradleException("The packaged runtime lacks modules the app uses: $missing. Add them to runtimeModules in desktop/build.gradle.kts")
        }
        println("runtime modules: every module the app uses is there (${used.joinToString()})")
    }
}
tasks.withType<org.jetbrains.compose.desktop.application.tasks.AbstractJPackageTask>().configureEach {
    dependsOn(checkRuntimeModules)
}

// فحص آلي: يفتح الملف في العارض ويكتب ما أبلغ به العارض (وصورة النافذة إن طُلبت) ثم يخرج.
//   ./gradlew :desktop:smoke -Pargs="<git-dir-or-url> <path> [out.png]"
tasks.register<JavaExec>("smoke") {
    group = "verification"
    description = "Opens a file of a repository in the desktop viewer, reports what it drew, and exits"
    dependsOn("classes")
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("io.github.ehabshweiki.repolens.desktop.MainKt")
    jvmArgs(jcefJvmArgs + listOf("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"))
    // شاشة لينكس الوهمية (Xvfb) بلا OpenGL: رسم Compose بالمعالج مباشرة بدل محاولة فاشلة أولاً
    if (nativesPlatform.startsWith("linux")) systemProperty("skiko.renderApi", "SOFTWARE")
    args(listOf("--smoke") + (project.findProperty("args") as String? ?: "").split(' ').filter { it.isNotBlank() })
}
