param([int]$Buyers=300)
$GoodsId = 2026
$StartUserId = 70000
function Run-One([string]$args) {
    $p = New-Object System.Diagnostics.Process
    $p.StartInfo.FileName = "curl.exe"
    $p.StartInfo.Arguments = $args
    $p.StartInfo.UseShellExecute = $false
    $p.StartInfo.RedirectStandardOutput = $true
    $null = $p.Start()
    $p.WaitForExit()
    return ($p.StandardOutput.ReadToEnd().Trim())
}
Write-Host "========================================================" -ForegroundColor Green
Write-Host "  SEKILL PRESS (curl parallel)" -ForegroundColor Green
Write-Host "  Nginx 80 -> 8084+8085 | goods=$GoodsId buyers=$Buyers" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
$pre = Run-One "-s http://localhost:8084/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "  Pre-test: $pre"
Write-Host ""
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$procs = @()
$argsList = @()
for ($i = 0; $i -lt $Buyers; $i++) {
    $uid = $StartUserId + $i
    $a = "-s -o NUL -w '%{http_code} %{time_total}%n' -X POST http://localhost/api/seckill/buy -H 'Content-Type: application/x-www-form-urlencoded' -d 'goodsId=$GoodsId&userId=$uid'"
    $argsList += $a
}
$step = [math]::Max(20, [math]::Floor(3000 / [math]::Max([math]::Floor($Buyers/50), 1)))
Write-Host "  Firing $Buyers curl processes..." -ForegroundColor Cyan
for ($i = 0; $i -lt $Buyers; $i++) {
    $p = New-Object System.Diagnostics.Process
    $p.StartInfo.FileName = "curl.exe"
    $p.StartInfo.Arguments = $argsList[$i]
    $p.StartInfo.UseShellExecute = $false
    $p.StartInfo.RedirectStandardOutput = $true
    $null = $p.Start()
    $procs += $p
    if ($i % 10 -eq 0 -and $i -gt 0) { Start-Sleep -Milliseconds $step }
}
Write-Host "  All fired, collecting..." -ForegroundColor Cyan
$results = New-Object System.Collections.ArrayList
foreach ($p in $procs) {
    $p.WaitForExit()
    $t = $p.StandardOutput.ReadToEnd().Trim()
    if ($t -match '^(\d+) ([0-9.]+)$') {
        $code = [int]$Matches[1]
        $ms = [math]::Round(([double]$Matches[2]) * 1000)
        [void]$results.Add([pscustomobject]@{code=$code;ms=$ms})
    }
}
$sw.Stop()
$arr = @($results)
$total = [math]::Max($arr.Count, 1)
function Pct([int]$n,[int]$d){if($d-le 0){"  0.0%"}else{"{0,5:N1}%" -f (100.0*$n/$d)}}
$h2xx = @($arr | ? { $_.code -ge 200 -and $_.code -lt 400 }).Count
$h503 = @($arr | ? { $_.code -eq 503 -or $_.code -eq 429 }).Count
$h5xx = @($arr | ? { $_.code -ge 500 -and $_.code -ne 503 }).Count
$hExc = @($arr | ? { $_.code -eq 0 -or $null -eq $_.code }).Count
if ($arr.Count -gt 0) {
    $sum = ($arr | Measure-Object ms -Sum).Sum
    $min = ($arr | Measure-Object ms -Minimum).Minimum
    $max = ($arr | Measure-Object ms -Maximum).Maximum
    $avg = [math]::Round($sum / $arr.Count, 0)
    $sorted = @($arr | Sort-Object ms)
    $p50 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.50), $sorted.Count-1)].ms
    $p95 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.95), $sorted.Count-1)].ms
    $p99 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.99), $sorted.Count-1)].ms
    $p10 = @($arr | ? { $_.ms -le 10 }).Count
    $p50ms = @($arr | ? { $_.ms -le 50 }).Count
    $p100 = @($arr | ? { $_.ms -le 100 }).Count
    $p500 = @($arr | ? { $_.ms -le 500 }).Count
}
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
Write-Host "  Target      : Nginx 80 -> 8084 + 8085 dual"
Write-Host "  Scenario    : $Buyers buyers"
Write-Host "  Wall time   : $([math]::Round($sw.Elapsed.TotalSeconds,2))s  RPS=$([math]::Round($Buyers/[math]::Max($sw.Elapsed.TotalSeconds,0.01),1))"
Write-Host "================================================================"
Write-Host "  BUY /buy (POST)" -ForegroundColor Yellow
Write-Host ("    HTTP 2xx    : {0,6} ({1})" -f $h2xx, (Pct $h2xx $total))
Write-Host ("    HTTP 503/429: {0,6} ({1})  <- Nginx rate limited" -f $h503, (Pct $h503 $total))
Write-Host ("    HTTP 5xx    : {0,6} ({1})" -f $h5xx, (Pct $h5xx $total))
Write-Host ("    Exception   : {0,6} ({1})" -f $hExc, (Pct $hExc $total))
Write-Host "  Latency (ms):"
Write-Host ("    min={0,6}  avg={1,6}  p50={2,6}  p95={3,6}  p99={4,6}  max={5,6}" -f $min, $avg, $p50, $p95, $p99, $max)
Write-Host ("    <=10ms : {0,6} ({1})" -f $p10, (Pct $p10 $total))
Write-Host ("    <=50ms : {0,6} ({1})" -f $p50ms, (Pct $p50ms $total))
Write-Host ("    <=100ms: {0,6} ({1})" -f $p100, (Pct $p100 $total))
Write-Host ("    <=500ms: {0,6} ({1})" -f $p500, (Pct $p500 $total))
Write-Host "================================================================"
Write-Host ""
$post = Run-One "-s http://localhost:8084/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "  Post-test: $post"
$sampleUid = $StartUserId + 9999
$sample = Run-One "-s -X POST http://localhost/api/seckill/buy -H 'Content-Type: application/x-www-form-urlencoded' -d 'goodsId=$GoodsId&userId=$sampleUid'"
Write-Host "  Sample user ${sampleUid}: $sample"
Write-Host ""
