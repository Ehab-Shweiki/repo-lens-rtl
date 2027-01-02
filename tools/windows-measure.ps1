# قياس برنامج مثبَّت على ويندوز (P6.1، ADR-0018)، بالطريقة نفسها لتطبيقي ويندوز: Classic (Compose مع Chromium
# المضمَّن) وRepoLens RTL (Tauri مع WebView2). يُستورد بـ `. ./tools/windows-measure.ps1` من فحصيهما.
# الذاكرة لشجرة العمليات كلها: البرنامج وما شغّله (jcef_helper في Classic، وmsedgewebview2 في Tauri).

function Get-TreeIds([int]$Root) {
    $all = @(Get-CimInstance Win32_Process | Select-Object ProcessId, ParentProcessId)
    $ids = [System.Collections.Generic.List[int]]::new()
    $ids.Add($Root)
    $i = 0
    while ($i -lt $ids.Count) {
        $parent = $ids[$i]
        $i++
        foreach ($c in $all) {
            if ($c.ParentProcessId -eq $parent -and -not $ids.Contains([int]$c.ProcessId)) { $ids.Add([int]$c.ProcessId) }
        }
    }
    return $ids
}

# الذاكرة المستعملة (Working Set) والخاصة (Private Bytes) لشجرة عمليات [Root]، بالميغابايت
function Measure-Tree([int]$Root) {
    $procs = @(Get-Process -Id (Get-TreeIds $Root) -ErrorAction SilentlyContinue)
    [ordered]@{
        processes = $procs.Count
        workingSetMB = [math]::Round((($procs | Measure-Object WorkingSet64 -Sum).Sum) / 1MB, 1)
        privateMB = [math]::Round((($procs | Measure-Object PrivateMemorySize64 -Sum).Sum) / 1MB, 1)
        names = (($procs | Group-Object ProcessName | ForEach-Object { "$($_.Name) x$($_.Count)" }) -join ', ')
    }
}

function Measure-Folder([string]$Dir) {
    if (-not (Test-Path $Dir)) { return 0 }
    [math]::Round(((Get-ChildItem $Dir -Recurse -File -Force -ErrorAction SilentlyContinue | Measure-Object Length -Sum).Sum) / 1MB, 1)
}

# صورة الشاشة كلها، كما يراها المستخدم؛ تحذير لا فشل إن لم تكن للجلسة شاشة
function Save-Screen([string]$File) {
    try {
        Add-Type -AssemblyName System.Windows.Forms, System.Drawing
        $b = [System.Windows.Forms.Screen]::PrimaryScreen.Bounds
        $bmp = New-Object System.Drawing.Bitmap $b.Width, $b.Height
        $g = [System.Drawing.Graphics]::FromImage($bmp)
        $g.CopyFromScreen($b.Location, [System.Drawing.Point]::Empty, $b.Size)
        $bmp.Save($File, [System.Drawing.Imaging.ImageFormat]::Png)
        $g.Dispose()
        $bmp.Dispose()
        Write-Host "screen: $File"
    } catch {
        Write-Host "::warning::no screenshot: $_"
    }
}

# أسماء المواقع في سجلّ شبكة Chromium (--log-net-log)
function Get-NetHosts([string]$NetLog) {
    if (-not (Test-Path $NetLog)) { return @() }
    $text = Get-Content $NetLog -Raw
    @([regex]::Matches($text, '"url":"[a-z]+://([^/:"]+)') | ForEach-Object { $_.Groups[1].Value } | Sort-Object -Unique)
}

# القياس في ملف JSON بجانب الصور، وجدولاً في ملخّص الخطوة
function Write-Measure([string]$File, [string]$Title, $Measure) {
    $Measure | ConvertTo-Json -Depth 6 | Set-Content -Path $File -Encoding utf8
    Write-Host "measure: $(Get-Content $File -Raw)"
    if ($env:GITHUB_STEP_SUMMARY) {
        $rows = @("### $Title", "", "| | |", "| --- | --- |")
        foreach ($k in $Measure.Keys) {
            $v = $Measure[$k]
            if ($v -is [System.Collections.IDictionary]) { $v = ($v.Keys | ForEach-Object { "$($_): $($v[$_])" }) -join '; ' }
            elseif ($v -is [array]) { $v = $v -join ', ' }
            $rows += "| $k | $v |"
        }
        Add-Content -Path $env:GITHUB_STEP_SUMMARY -Value (($rows + "") -join "`n") -Encoding utf8
    }
}
