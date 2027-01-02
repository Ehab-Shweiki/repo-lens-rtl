# فحص تطبيق Tauri على ويندوز (P6.1، ADR-0018): يثبّت المثبّت للمستخدم بلا أسئلة، ويشغّل البرنامج المثبَّت بفحص
# يفتح هذا المستودع ويرسم README في العارض، ويفشل إن لم يُرسم من اليمين إلى اليسار بعرض حقيقي. مرتين: بأول تشغيل
# (بيانات WebView2 جديدة وسجلّ شبكته) ثم بتشغيل لاحق. ثم يشغّله كما يشغّله المستخدم ويفشل إن لم تظهر نافذته،
# ثم يزيله. ويقيس ما يقيسه فحص Classic (tools/desktop-smoke.ps1 -Installed) بالطريقة نفسها (windows-measure.ps1):
# حجم المثبّت والبرنامج، والوقت إلى README مرسوماً، وذاكرة شجرة العمليات، وما سأل عنه WebView2 من الشبكة.
# الطريقة في desktop-native/ui/main.ts (probeViewer) وdesktop-native/src-tauri/src/lib.rs (--smoke).
param(
    [Parameter(Mandatory = $true)][string]$Setup,
    [string]$OutDir = "out"
)
. (Join-Path $PSScriptRoot "windows-measure.ps1")
$repo = (Get-Location).Path
$out = Join-Path $repo $OutDir
New-Item -ItemType Directory -Force -Path $out | Out-Null
$setupFile = (Resolve-Path $Setup).Path
$measure = [ordered]@{ setupMB = [math]::Round((Get-Item $setupFile).Length / 1MB, 1) }

# التثبيت: للمستخدم وحده، بلا صلاحيات المدير ولا أسئلة
$p = Start-Process -FilePath $setupFile -ArgumentList "/S" -Wait -PassThru
if ($p.ExitCode -ne 0) { Write-Host "::error::the installer exited with $($p.ExitCode)"; exit 1 }
$dir = Join-Path $env:LOCALAPPDATA "RepoLens RTL"
$exe = Get-ChildItem -Path $dir -Filter *.exe -ErrorAction SilentlyContinue | Where-Object { $_.Name -ne "uninstall.exe" } | Select-Object -First 1
if (-not $exe) {
    $found = Get-ChildItem -Path $env:LOCALAPPDATA, $env:ProgramFiles -Filter "uninstall.exe" -Recurse -ErrorAction SilentlyContinue | Where-Object { $_.FullName -match 'RepoLens' } | Select-Object -First 1
    Write-Host "::error::not installed in $dir (found: $($found.FullName))"; exit 1
}
$exe = $exe.FullName
Write-Host "installed: $exe"
$measure.installedMB = Measure-Folder $dir

# الفحص: [run] اسم التشغيل، و[data] ما يُبنى منه مجلد بيانات WebView2 (<out>.webview)، فالتشغيل الثاني بالاسم نفسه
# تشغيل لاحق لا أول. يُقاس الوقت من بدء العملية إلى كتابة النتيجة، والذاكرة بعدها والبرنامج ما زال يعرض README
function Invoke-Smoke([string]$Run, [string]$Data, [string]$NetLog) {
    $report = Join-Path $out "$Data.json"
    Remove-Item $report -ErrorAction SilentlyContinue
    $arguments = @("--smoke", "`"$repo`"", "`"$report`"", "--hold", "5000")
    if ($NetLog) { $arguments += @("--net-log", $NetLog) }
    $sw = [Diagnostics.Stopwatch]::StartNew()
    $p = Start-Process -FilePath $exe -ArgumentList $arguments -PassThru
    $null = $p.Handle
    while (-not (Test-Path $report) -and -not $p.HasExited -and $sw.Elapsed.TotalSeconds -lt 150) { Start-Sleep -Milliseconds 50 }
    $wall = $sw.ElapsedMilliseconds
    if (-not (Test-Path $report)) {
        if (-not $p.HasExited) { Stop-Process -Id $p.Id -Force }
        Write-Host "::error::$($Run): no result after $wall ms (exit $($p.ExitCode))"; exit 1
    }
    Start-Sleep -Milliseconds 1500
    $memory = Measure-Tree $p.Id
    Save-Screen (Join-Path $out "native-$Run.png")
    if (-not $p.WaitForExit(30000)) { Stop-Process -Id $p.Id -Force; Write-Host "::error::$($Run): did not close after its result"; exit 1 }
    $text = Get-Content $report -Raw -Encoding utf8
    Write-Host "$($Run): $text"
    if ($p.ExitCode -ne 0) { Write-Host "::error::$($Run): exited with $($p.ExitCode)"; exit 1 }
    if ($text -match '"error"') { Write-Host "::error::$($Run): $text"; exit 1 }
    if ($text -notmatch '"direction":"rtl"') { Write-Host "::error::$($Run): not right to left: $text"; exit 1 }
    if ($text -notmatch '"width":[1-9]') { Write-Host "::error::$($Run): the viewer has no width: $text"; exit 1 }
    if ($text -notmatch '"headings":[1-9]') { Write-Host "::error::$($Run): no headings drawn: $text"; exit 1 }
    $drawn = if ($text -match '"firstDrawnMs":(\d+)') { [int]$Matches[1] } else { $null }
    [ordered]@{ resultMs = $wall; drawnInAppMs = $drawn; memory = $memory; probe = ($text | ConvertFrom-Json).probe }
}

$net = Join-Path $out "netlog-native.json"
$first = Invoke-Smoke "first" "native-smoke" $net
$later = Invoke-Smoke "later" "native-smoke" ""
$measure.firstStartToReadmeMs = $first.resultMs
$measure.firstStartDrawnInAppMs = $first.drawnInAppMs
$measure.laterStartToReadmeMs = $later.resultMs
$measure.laterStartDrawnInAppMs = $later.drawnInAppMs
$measure.memoryWithReadme = $later.memory
$measure.webviewDataMB = Measure-Folder (Join-Path $out "native-smoke.json.webview")
$measure.netHosts = Get-NetHosts $net
$measure.probe = $later.probe
Write-Host "net: $($measure.netHosts -join ', ')"

# التشغيل العادي، كما من قائمة ابدأ: تظهر النافذة وتبقى
$sw = [Diagnostics.Stopwatch]::StartNew()
$p = Start-Process -FilePath $exe -PassThru
$null = $p.Handle
$window = $null
while (-not $p.HasExited -and $sw.Elapsed.TotalSeconds -lt 60) {
    $p.Refresh()
    if ($p.MainWindowHandle -ne 0) { $window = $sw.ElapsedMilliseconds; break }
    Start-Sleep -Milliseconds 50
}
if ($null -eq $window) { Write-Host "::error::the installed app did not show its window when started normally (exited: $($p.HasExited))"; exit 1 }
Start-Sleep -Seconds 8
if ($p.HasExited) { Write-Host "::error::the installed app closed by itself with $($p.ExitCode)"; exit 1 }
$measure.startToWindowMs = $window
$measure.memoryIdle = Measure-Tree $p.Id
Save-Screen (Join-Path $out "native-start.png")
Stop-Process -Id $p.Id -Force
$null = $p.WaitForExit(30000)
Start-Sleep -Seconds 2
Write-Host "ok: the installed app started normally and showed its window"

# الإزالة: بلا أسئلة، ولا يبقى البرنامج (مُزيل NSIS ينسخ نفسه ويعمل من النسخة، فيُنتظر اختفاء البرنامج)
$p = Start-Process -FilePath (Join-Path $dir "uninstall.exe") -ArgumentList "/S" -Wait -PassThru
if ($p.ExitCode -ne 0) { Write-Host "::error::uninstalling exited with $($p.ExitCode)"; exit 1 }
$deadline = (Get-Date).AddSeconds(60)
while ((Test-Path $exe) -and (Get-Date) -lt $deadline) { Start-Sleep -Milliseconds 500 }
if (Test-Path $exe) { Write-Host "::error::still there after uninstalling: $exe"; exit 1 }
Write-Host "ok: installed, ran and uninstalled"

Write-Measure (Join-Path $out "measure-native.json") "RepoLens RTL (Tauri, WebView2)" $measure
