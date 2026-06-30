param([int]$Buyers=500, [string]$Target="http://localhost", [int]$GoodsId=2026)
$StartUserId = 60000
$script:results = New-Object System.Collections.ArrayList
$script:lock = New-Object object
function Do-One([int]$idx) {
    $uid = $StartUserId + $idx
    $sw = [System.Diagnostics.Stopwatch]::StartNew()
    try {
        $wc = New-Object System.Net.WebClient
        $wc.Headers.Add("Content-Type","application/x-www-form-urlencoded")
        $wc.Encoding = [System.Text.Encoding]::UTF8
        try {
            $text = $wc.UploadString("${Target}/api/seckill/buy", "POST", "goodsId=$GoodsId&userId=$uid")
            $code = 200
        } catch {
            if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode } else { $code = 0 }
            $text = ""
        }
        $sw.Stop()
        return [pscustomobject]@{ code=$code; ms=$sw.ElapsedMilliseconds; text=$text }
    } catch {
        return [pscustomobject]@{ code=0; ms=0; text="ERR" }
    }
}
Write-Host ""
Write-Host "========================================================" -ForegroundColor Green
Write-Host "  SEKILL FULL-CHAIN PRESS TEST" -ForegroundColor Green
Write-Host "  Nginx 80 -> 8084 + 8085 | goods=$GoodsId buyers=$Buyers" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
Write-Host ""
$pre = curl.exe -s "${Target}/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "  Pre-test stock: $pre"
Write-Host ""
Write-Host "  Firing via Start-Job..." -ForegroundColor Cyan
$swTotal = [System.Diagnostics.Stopwatch]::StartNew()
$jobs = @()
$step = [math]::Max(20, [math]::Floor(2000 / [math]::Max([math]::Floor($Buyers/50), 1)))
for ($i = 0; $i -lt $Buyers; $i++) {
    $uid = $StartUserId + $i
    $j = Start-Job -ScriptBlock { param($u,$g)
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        try {
            $wc = New-Object System.Net.WebClient
            $wc.Headers.Add("Content-Type","application/x-www-form-urlencoded")
            $wc.Encoding = [System.Text.Encoding]::UTF8
            try {
                $t = $wc.UploadString("http://localhost/api/seckill/buy","POST","goodsId=$g&userId=$u")
                $c = 200
            } catch {
                if ($_.Exception.Response) { $c = [int]$_.Exception.Response.StatusCode } else { $c = 0 }
                $t = ""
            }
            $sw.Stop()
            [pscustomobject]@{ code=$c; ms=$sw.ElapsedMilliseconds; text=$t }
        } catch { [pscustomobject]@{ code=0; ms=0; text="ERR" } }
    } -ArgumentList $uid,$GoodsId
    $jobs += $j
    if ($i % 20 -eq 0 -and $i -gt 0) { Start-Sleep -Milliseconds $step }
}
Write-Host "  All $Buyers jobs fired, collecting..." -ForegroundColor Cyan
$all = New-Object System.Collections.ArrayList
$done = 0
$deadline = (Get-Date).AddSeconds(150)
while (($done -lt $jobs.Count) -and ((Get-Date) -lt $deadline)) {
    $done = 0
    foreach ($j in $jobs) {
        if ($j.State -eq "Completed") {
            $done++
        }
    }
    if ($done -gt 0 -and $done -ne $all.Count) {
        foreach ($j in @($jobs | Where-Object { $_.State -eq "Completed" -and -not $_.HasMoreData })) {
            $r = Receive-Job $j -Keep -ErrorAction SilentlyContinue
            if ($r) { [void]$all.Add($r) }
            Remove-Job $j -Force
        }
    }
    if ($all.Count % 100 -eq 0 -and $all.Count -ne 0) { Write-Host "    collected $($all.Count) / $($jobs.Count)" }
    Start-Sleep -Milliseconds 200
}
$swTotal.Stop()
$jobs | Remove-Job -Force -ErrorAction SilentlyContinue
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
$arr = @($all)
$total = [math]::Max($arr.Count, 1)
function Pct([int]$n, [int]$d) { if ($d -le 0) { return "  0.0%" } ; return ("{0,5:N1}%" -f (100.0*$n/$d)) }
$h2xx = @($arr | ? { $_.code -ge 200 -and $_.code -lt 400 }).Count
$h503 = @($arr | ? { $_.code -eq 503 -or $_.code -eq 429 }).Count
$h5xx = @($arr | ? { $_.code -ge 500 -and $_.code -ne 503 }).Count
$hExc = @($arr | ? { $_.code -eq 0 }).Count
$bc0 = @($arr | ? { $_.text -match '"code":0' }).Count
$bc1 = @($arr | ? { $_.text -match '"code":1' }).Count
$bc3 = @($arr | ? { $_.text -match '"code":3' }).Count
$bc6 = @($arr | ? { $_.text -match '"code":6' }).Count
$bcOther = @($arr | ? { $_.text -notmatch '"code":0' -and $_.text -notmatch '"code":1' -and $_.text -notmatch '"code":3' -and $_.text -notmatch '"code":6' }).Count
if ($arr.Count -gt 0) {
    $sum = ($arr | Measure-Object ms -Sum).Sum
    $min = ($arr | Measure-Object ms -Minimum).Minimum
    $max = ($arr | Measure-Object ms -Maximum).Maximum
    $avg = [math]::Round($sum / $arr.Count, 0)
    $sorted = $arr | Sort-Object ms
    $p50 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.50), $sorted.Count-1)].ms
    $p95 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.95), $sorted.Count-1)].ms
    $p99 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.99), $sorted.Count-1)].ms
    $p10 = @($arr | ? { $_.ms -le 10 }).Count
    $p50ms = @($arr | ? { $_.ms -le 50 }).Count
    $p100 = @($arr | ? { $_.ms -le 100 }).Count
    $p500 = @($arr | ? { $_.ms -le 500 }).Count
}
Write-Host "  Target      : ${Target}/api/seckill/buy (Nginx 80)"
Write-Host "  Scenario    : $Buyers buyers"
Write-Host "  Wall time   : $([math]::Round($swTotal.Elapsed.TotalSeconds,2))s  RPS=$([math]::Round($Buyers/[math]::Max($swTotal.Elapsed.TotalSeconds,0.01),1))"
Write-Host "================================================================"
Write-Host "  BUY /buy" -ForegroundColor Yellow
Write-Host ("    HTTP 2xx    : {0,6} ({1})" -f $h2xx, (Pct $h2xx $total))
Write-Host ("    HTTP 503/429: {0,6} ({1})  <- Nginx rate limited" -f $h503, (Pct $h503 $total))
Write-Host ("    HTTP 5xx    : {0,6} ({1})" -f $h5xx, (Pct $h5xx $total))
Write-Host ("    Exception   : {0,6} ({1})" -f $hExc, (Pct $hExc $total))
$h2max1 = [math]::Max($h2xx, 1)
Write-Host "  Business (HTTP 2xx):"
Write-Host ("    code=0  SUCCESS  : {0,6} ({1})  <- Lua 扣库存+SADD" -f $bc0, (Pct $bc0 $h2max1))
Write-Host ("    code=1  DUP      : {0,6} ({1})" -f $bc1, (Pct $bc1 $h2max1))
Write-Host ("    code=3  SOLD_OUT : {0,6} ({1})" -f $bc3, (Pct $bc3 $h2max1))
Write-Host ("    code=6  FLOW_LIM : {0,6} ({1})  <- MQ saturate" -f $bc6, (Pct $bc6 $h2max1))
Write-Host ("    other            : {0,6} ({1})" -f $bcOther, (Pct $bcOther $h2max1))
Write-Host "  Latency (ms):"
Write-Host ("    min={0,6}  avg={1,6:N0}  p50={2,6}  p95={3,6}  p99={4,6}  max={5,6}" -f $min, $avg, $p50, $p95, $p99, $max)
Write-Host ("    <=10ms : {0,6} ({1})" -f $p10, (Pct $p10 $total))
Write-Host ("    <=50ms : {0,6} ({1})" -f $p50ms, (Pct $p50ms $total))
Write-Host ("    <=100ms: {0,6} ({1})" -f $p100, (Pct $p100 $total))
Write-Host ("    <=500ms: {0,6} ({1})" -f $p500, (Pct $p500 $total))
Write-Host "================================================================"
Write-Host ""
Write-Host "  Post-test stock & inflight_mq:"
$post = curl.exe -s "${Target}/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "    $post"
Write-Host ""
$sample = curl.exe -s -X POST "${Target}/api/seckill/buy" -H "Content-Type: application/x-www-form-urlencoded" -d "goodsId=$GoodsId&userId=$($StartUserId+9999)"
Write-Host "  Sample last buyer buy: $sample"
Write-Host ""
