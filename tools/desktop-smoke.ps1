# فحص تطبيق سطح المكتب الآلي في ويندوز (CI): يفتح README هذا المستودع في العارض، ويفشل إن لم يُرسم
# من اليمين إلى اليسار بعرض حقيقي، ثم يعرض من سجلّه ما غيّره آخر commit، ويفشل إن لم تظهر تغييرات
# أو لم ينتقل إلى أولها ولم تظهر نقاطها بجانب شريط التمرير،
# ثم يبحث في النص عن كلمة منه ويفتح سطرها، ويفشل إن لم يجد البحث داخل الملف تطابقاً،
# ثم يصدّره صفحة HTML وينسخه ملفاً محلياً يعرضه في الشجرة، ويفشل إن لم تكتمل الصفحة أو لم يُرسم الملف المحلي،
# ثم يعود إلى الملف ويكتب ملاحظة سريعة على كلمة يظلّلها، ويفشل إن لم تُحفظ أو لم تُرسم على عبارتها،
# ثم يحفظ رمزاً تجريبياً لـ GitHub ويقرؤه، ويفشل إن لم يعد كما هو أو ظهر نصه في الملف (DPAPI)،
# ثم يعرض صفحة Issue في العارض، ويفشل إن لم تُرسم من اليمين بعنوانها.
# ويفشل في أوله إن لم تُكتب سياسات Chrome، أو نقصت بيئةَ Java التواريخُ بالعربية أو الترميز العربي أو TLS.
# -Installed <msi>: يثبّت المثبّت بلا أسئلة ويشغّل الفحص من البرنامج المثبَّت (بيئة Java المقلَّصة فيه)، ثم يشغّله
#   كما يشغّله المستخدم (بلا --smoke) ويفشل إن لم تظهر نافذته أو كتب خطأ تشغيل، ثم يزيله.
# -NetLog <file>: يسجّل شبكة Chromium ويفشل إن سأل Google شيئاً.
# الطريقة في desktop/src/main/kotlin/.../Smoke.kt
param(
    [string]$Path = "README.md",
    [string]$Out = "out/desktop-smoke.png",
    [string]$Installed = "",
    [string]$NetLog = ""
)
. (Join-Path $PSScriptRoot "windows-measure.ps1")
$repo = (Get-Location).Path
# مسار مطلق: مهمة Gradle تعمل من مجلد desktop
$shot = Join-Path $repo $Out
New-Item -ItemType Directory -Force -Path (Split-Path $shot) | Out-Null
# بيانات منفصلة لكل تشغيل: لا حالة ولا ملفات Chromium من تشغيل سابق
$env:REPO_LENS_HOME = Join-Path $env:RUNNER_TEMP ("repo-lens-" + [guid]::NewGuid())
$net = $null
if ($NetLog) {
    $net = Join-Path $repo $NetLog
    New-Item -ItemType Directory -Force -Path (Split-Path $net) | Out-Null
    $env:REPO_LENS_CEF_ARGS = "--log-net-log=$net"
} else {
    Remove-Item Env:REPO_LENS_CEF_ARGS -ErrorAction SilentlyContinue
}
if ($Installed) {
    # تثبيت للمستخدم وحده بلا أسئلة، وسجلّه بجانب الصور إن فشل
    $msi = (Resolve-Path $Installed).Path
    $msiLog = Join-Path (Split-Path $shot) "msi-install.log"
    $p = Start-Process msiexec.exe -ArgumentList "/i `"$msi`" /qn /norestart /l*v `"$msiLog`"" -Wait -PassThru
    if ($p.ExitCode -ne 0) { Write-Host "::error::the installer exited with $($p.ExitCode) (see $msiLog)"; exit 1 }
    # اسم Classic من P6.1: «RepoLens RTL» لتطبيق Tauri
    $exe = Join-Path $env:LOCALAPPDATA "RepoLens RTL Classic\RepoLensRTLClassic.exe"
    if (-not (Test-Path $exe)) {
        $found = Get-ChildItem -Path $env:LOCALAPPDATA, $env:ProgramFiles -Filter RepoLensRTLClassic.exe -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
        Write-Host "::error::not installed at $exe (found: $($found.FullName))"; exit 1
    }
    Write-Host "installed: $exe"
    # البرنامج المثبَّت نافذة بلا طرفية: أسطر الفحص تُنسخ إلى ملف
    $log = Join-Path $env:RUNNER_TEMP ("smoke-installed-" + [guid]::NewGuid() + ".log")
    $env:REPO_LENS_SMOKE_LOG = $log
    # القياس (P6.1) كما في native-smoke.ps1: من بدء العملية إلى سطر الفحص الأول (README مرسوماً، بعد فكّ Chromium
    # في أول تشغيل)، وذاكرة شجرة العمليات عندئذ
    $measure = [ordered]@{ msiMB = [math]::Round((Get-Item $msi).Length / 1MB, 1); installedMB = Measure-Folder (Split-Path $exe) }
    $sw = [Diagnostics.Stopwatch]::StartNew()
    $p = Start-Process -FilePath $exe -ArgumentList @("--smoke", "`"$repo`"", $Path, "`"$shot`"") -PassThru
    $null = $p.Handle
    while (-not $p.HasExited -and $sw.Elapsed.TotalMinutes -lt 10) {
        if (-not $measure.Contains("firstStartToReadmeMs") -and (Test-Path $log) -and (Select-String -Path $log -Pattern '^SMOKE \{' -Quiet)) {
            $measure.firstStartToReadmeMs = $sw.ElapsedMilliseconds
            $measure.memoryWithReadme = Measure-Tree $p.Id
        }
        Start-Sleep -Milliseconds 50
    }
    if (-not $p.HasExited) { $p.Kill(); Write-Host "::error::the installed app did not finish"; exit 1 }
    $measure.dataMB = Measure-Folder $env:REPO_LENS_HOME
    $code = $p.ExitCode
    Remove-Item Env:REPO_LENS_SMOKE_LOG
    $lines = if (Test-Path $log) { Get-Content $log -Encoding utf8 } else { @() }
    Write-Host "installed run: exit $code, $(@($lines).Count) lines in $log"
    $lines | ForEach-Object { Write-Host $_ }
} else {
    ./gradlew --no-daemon -PskipWeb :desktop:smoke "-Pargs=$repo $Path $shot" 2>&1 | Tee-Object -Variable lines
    $code = $LASTEXITCODE
}
$probe = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE \{' } | Select-Object -Last 1
if ($code -ne 0) { Write-Host "::error::smoke exited with $code"; exit 1 }
if (-not $probe) { Write-Host "::error::no probe line"; exit 1 }
# ما طبّقه Chromium من السياسات يُذكر ولا يُشترط: ويندوز لم يطبّق بعضها، وما يلزم من الشبكة يُفحص أدناه
$prefs = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE chromium-prefs ' } | Select-Object -Last 1
Write-Host "prefs: $prefs"
# سياسات Chrome مكتوبة كلها حيث يقرؤها Chromium
$policies = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE policies \{' } | Select-Object -Last 1
if (-not $policies -or $policies -notmatch '"set":true' -or $policies -notmatch '"values":(\d+),"expected":\1\}') {
    Write-Host "::error::the Chrome policies were not written: $policies"; exit 1
}
Write-Host "ok: $policies"
# بيئة Java: التواريخ بالعربية، والترميز العربي، وTLS إلى GitHub؛ والمثبَّت يعمل على بيئته هو
$runtime = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE runtime \{' } | Select-Object -Last 1
if (-not $runtime -or $runtime -notmatch '"arabicDates":true' -or $runtime -notmatch '"cp1256":true' -or $runtime -notmatch '"http":true' -or $runtime -notmatch '"tls":true') {
    Write-Host "::error::the Java runtime lacks something: $runtime"; exit 1
}
if ($Installed -and $runtime -notmatch '"home":"runtime"') { Write-Host "::error::the installed app did not run on its own runtime: $runtime"; exit 1 }
Write-Host "ok: $runtime"
# شبكة Chromium: لا طلب إلى Google (يُذكر كل اسم سُئل عنه)
if ($net) {
    if (-not (Test-Path $net)) { Write-Host "::error::no network log at $net"; exit 1 }
    $text = Get-Content $net -Raw
    $hosts = [regex]::Matches($text, '"url":"[a-z]+://([^/:"]+)') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
    Write-Host "net: $($hosts -join ', ')"
    # كل عنوان بلا استعلامه: ما سأل عنه Chromium بالضبط
    $urls = [regex]::Matches($text, '"url":"([a-z]+://[^"?]+)') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique
    Write-Host "urls: $($urls -join ', ')"
    $google = $hosts | Where-Object { $_ -match '(^|\.)(google|googleapis|gstatic|gvt1|gvt2|googleusercontent|doubleclick|google-analytics|googlesyndication)\.com$' }
    if ($google) { Write-Host "::error::Chromium asked Google: $($google -join ', ')"; exit 1 }
    Write-Host "ok: no request to Google"
}
if ($probe -notmatch '"direction":"rtl"') { Write-Host "::error::not right to left: $probe"; exit 1 }
if ($probe -notmatch '"width":[1-9]') { Write-Host "::error::the viewer has no width: $probe"; exit 1 }
Write-Host "ok: $probe"
$diff = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE diff \{' } | Select-Object -Last 1
$history = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE history ' } | Select-Object -Last 1
if (-not $history) { Write-Host "::error::the history was not opened"; exit 1 }
if ($diff) {
    if ($diff -notmatch '"changes":[1-9]') { Write-Host "::error::the comparison shows no change: $diff"; exit 1 }
    Write-Host "ok: $diff"
    # التنقّل إلى أول تغيير، ونقاط التغييرات على جانب التمرير
    $change = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE change \{' } | Select-Object -Last 1
    if (-not $change) { Write-Host "::error::no change line"; exit 1 }
    if ($change -notmatch '"index":0,' -or $change -notmatch '"total":[1-9]' -or $change -notmatch '"dots":[1-9]' -or $change -notmatch '"current":[1-9]') {
        Write-Host "::error::moving to the first change failed: $change"; exit 1
    }
    Write-Host "ok: $change"
} else {
    Write-Host "no comparison: $history"
}
# البحث في النص عن كلمة من الملف، ثم سطرها مفتوحاً والبحث داخله جارٍ
$search = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE search ' } | Select-Object -Last 1
$find = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE find \{' } | Select-Object -Last 1
if ($search) {
    if (-not $find) { Write-Host "::error::the search hit was not opened: $search"; exit 1 }
    if ($find -notmatch '"found":[1-9]') { Write-Host "::error::the find bar found nothing: $find"; exit 1 }
    Write-Host "ok: $search; $find"
}
# التصدير صفحةً كاملة، ثم الملف المحلي مرسوماً من اليمين وظاهراً في الشجرة بشارته
if ($find) {
    $export = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE export \{' } | Select-Object -Last 1
    $local = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE local \{' } | Select-Object -Last 1
    $tree = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE tree \{' } | Select-Object -Last 1
    if (-not $export -or $export -notmatch '"bytes":[1-9]' -or $export -notmatch '"html":true' -or $export -notmatch '"title":true') { Write-Host "::error::the page was not exported: $export"; exit 1 }
    if (-not $local -or $local -notmatch '"direction":"rtl"' -or $local -notmatch '"width":[1-9]') { Write-Host "::error::the local file was not drawn: $local"; exit 1 }
    if (-not $tree -or $tree -notmatch '"local":true' -or $tree -notmatch '"shownLocal":true') { Write-Host "::error::the tree does not show the local file: $tree"; exit 1 }
    Write-Host "ok: $export; $tree"
    # ملاحظة سريعة على كلمة مظلَّلة: محفوظة في notes.json، ومرسومة على عبارتها بحالها
    $notes = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE notes \{' } | Select-Object -Last 1
    if (-not $notes -or $notes -notmatch '"stored":1' -or $notes -notmatch '"state":"same"' -or $notes -notmatch '"marks":[1-9]' -or $notes -notmatch '"badges":[1-9]') {
        Write-Host "::error::the quick note was not saved or drawn: $notes"; exit 1
    }
    Write-Host "ok: $notes"
    # رمز GitHub مشفَّراً بحساب ويندوز: يعود كما هو، ولا يُرى نصه في الملف
    $vault = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE vault \{' } | Select-Object -Last 1
    if (-not $vault -or $vault -notmatch '"roundTrip":true' -or $vault -notmatch '"plain":false' -or $vault -notmatch '"windows":true' -or $vault -notmatch '"cleared":true') {
        Write-Host "::error::the GitHub token was not kept encrypted: $vault"; exit 1
    }
    Write-Host "ok: $vault"
    # تعليق على فقرة بوضع التعليق: محفوظ في comments.json على الفرع، وشارته مرسومة، والنقر عليها يفتح لوحته
    $comments = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE comments \{' } | Select-Object -Last 1
    if (-not $comments -or $comments -notmatch '"selected":true' -or $comments -notmatch '"saved":true' -or $comments -notmatch '"stored":1' -or $comments -notmatch '"branch":"[^"]+"' -or $comments -notmatch '"badges":[1-9]' -or $comments -notmatch '"tapped":[1-9]') {
        Write-Host "::error::the comment was not written, saved or drawn: $comments"; exit 1
    }
    Write-Host "ok: $comments"
    # صفحة Issue: عنوانها أول عنوان فيها، ومن اليمين إلى اليسار
    $issue = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE issue \{' } | Select-Object -Last 1
    if (-not $issue -or $issue -notmatch '"direction":"rtl"' -or $issue -notmatch 'Smoke issue page' -or $issue -notmatch '"width":[1-9]') {
        Write-Host "::error::the issue page was not drawn: $issue"; exit 1
    }
    Write-Host "ok: $issue"
    # التحديث في الخلفية: أُخبر بملفين تغيّرا، وبقيا «جديداً» حتى فُتحت قائمتهما، ولا إشعار ثانٍ بلا جديد
    $background = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE background \{' } | Select-Object -Last 1
    if (-not $background -or $background -notmatch '"notice":true' -or $background -notmatch '"files":2' -or $background -notmatch '"unseen":true' -or $background -notmatch '"listed":2' -or $background -notmatch '"pane":true' -or $background -notmatch '"seen":true' -or $background -notmatch '"again":false') {
        Write-Host "::error::the background check did not tell what changed: $background"; exit 1
    }
    Write-Host "ok: $background"
    # أيقونة منطقة الإشعارات: تُذكر ولا تُشترط (جلسة CI قد لا تعرض منطقة الإشعارات)
    $tray = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE tray \{' } | Select-Object -Last 1
    Write-Host "tray: $tray"
    # النقر الأيمن على رابط في العارض: قائمته عند موضعه، و«نسخ الرابط» منها؛ وعرض الشريط الجانبي محفوظ في layout.json.
    # والاختصار والتركيز في العارض يُذكر ولا يُشترط: المفاتيح المرسَلة من الفحص قد لا تصل إلى نافذة Chromium الأصلية
    $keys = $lines | ForEach-Object { "$_" } | Where-Object { $_ -match '^SMOKE keys \{' } | Select-Object -Last 1
    if (-not $keys -or $keys -notmatch '"menu":true' -or $keys -notmatch '"copied":true' -or $keys -notmatch '"actions":"BROWSER,COPY_LINK"' -or $keys -notmatch '"sidebar":380') {
        Write-Host "::error::the link menu or the panel width did not work: $keys"; exit 1
    }
    Write-Host "ok: $keys"
    # قائمة منبثقة فوق العارض (P5.10): تظهر فوقه (ما تغيّر داخله) ولا تخفي باقي الواجهة (ما تغيّر خارجه)
    if ($keys -match '"outside":([0-9.-]+),"inside":([0-9.-]+)') {
        $outside = [double]::Parse($Matches[1], [Globalization.CultureInfo]::InvariantCulture)
        $inside = [double]::Parse($Matches[2], [Globalization.CultureInfo]::InvariantCulture)
        if ($outside -gt 0.25) { Write-Host "::warning::a popup menu hid the window around the viewer (outside $outside, inside $inside): $keys" }
        elseif ($inside -lt 0.001) { Write-Host "::warning::a popup menu did not show over the viewer (outside $outside, inside $inside): $keys" }
        elseif ($keys -notmatch '"restored":true') { Write-Host "::warning::the viewer did not come back after the popup menu closed: $keys" }
        else { Write-Host "::notice::popup menu over the viewer: outside $outside, inside $inside" }
    }
}
if ($Installed) {
    # التشغيل العادي، كما من قائمة ابدأ: تظهر النافذة ولا يُكتب startup-error.txt. سقط 0.3.5 هنا (java.net.http غائبة
    # عن بيئة Java المقلَّصة) والفحص أعلاه ناجح، لأنه يخرج قبل ذلك الجزء
    # بيانات الفحص نفسها: Chromium مفكوك من قبل، فهو تشغيل لاحق لا أول
    $startLog = Join-Path $env:RUNNER_TEMP ("start-installed-" + [guid]::NewGuid() + ".log")
    $env:REPO_LENS_SMOKE_LOG = $startLog
    Remove-Item Env:REPO_LENS_CEF_ARGS -ErrorAction SilentlyContinue
    $errorFile = Join-Path $env:REPO_LENS_HOME "startup-error.txt"
    $sw = [Diagnostics.Stopwatch]::StartNew()
    $p = Start-Process -FilePath $exe -PassThru
    $null = $p.Handle
    $started = $false
    $deadline = (Get-Date).AddMinutes(5)
    while ((Get-Date) -lt $deadline) {
        if ((Test-Path $startLog) -and (Select-String -Path $startLog -Pattern '^STARTED ' -Quiet)) { $started = $true; break }
        if ((Test-Path $errorFile) -or $p.HasExited) { break }
        Start-Sleep -Milliseconds 50
    }
    if ($started) {
        $measure.laterStartToWindowMs = $sw.ElapsedMilliseconds
        Start-Sleep -Seconds 8
        if (-not $p.HasExited) { $measure.memoryIdle = Measure-Tree $p.Id }
        Save-Screen (Join-Path (Split-Path $shot) "classic-start.png")
    }
    Remove-Item Env:REPO_LENS_SMOKE_LOG
    $exited = $p.HasExited
    if (-not $exited) { Stop-Process -Id $p.Id -Force -ErrorAction SilentlyContinue; $null = $p.WaitForExit(30000) }
    # عمليات Chromium المساعدة لهذا التشغيل: لا تُبقي ملفات البرنامج مفتوحة عند الإزالة
    Get-Process -Name jcef_helper -ErrorAction SilentlyContinue | Stop-Process -Force -ErrorAction SilentlyContinue
    Start-Sleep -Seconds 2
    $startLines = if (Test-Path $startLog) { Get-Content $startLog -Encoding utf8 } else { @() }
    $startLines | ForEach-Object { Write-Host "start: $_" }
    if (Test-Path $errorFile) {
        Get-Content $errorFile -Encoding utf8 | ForEach-Object { Write-Host $_ }
        Write-Host "::error::the installed app stopped with an error when started normally (above)"; exit 1
    }
    if (-not $started) {
        $how = if ($exited) { "it exited with $($p.ExitCode)" } else { "still no window after 5 minutes" }
        Write-Host "::error::the installed app did not show its window when started normally: $how"; exit 1
    }
    Write-Host "ok: the installed app started normally and showed its window"
    # الإزالة: بلا أسئلة، ولا يبقى البرنامج
    $p = Start-Process msiexec.exe -ArgumentList "/x `"$msi`" /qn /norestart" -Wait -PassThru
    if ($p.ExitCode -ne 0) { Write-Host "::error::uninstalling exited with $($p.ExitCode)"; exit 1 }
    if (Test-Path $exe) { Write-Host "::error::still there after uninstalling: $exe"; exit 1 }
    Write-Host "ok: installed, ran and uninstalled"
    Write-Measure (Join-Path (Split-Path $shot) "measure-classic.json") "RepoLens RTL Classic (Compose, Chromium)" $measure
}
