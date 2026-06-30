$TotalBuyers = 1000
$RampUpSeconds = 5
$GoodsId = 2026
$StartUserId = 40000
function Do-Buy([int]$uid) {
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $cli = New-Object System.Net.WebClient
        $cli.Headers.Add("Content-Type","application/x-www-form-urlencoded")
        $cli.Encoding = [System.Text.Encoding]::UTF8
        $body = "goodsId=$GoodsId&userId=$uid"
        try {
            $text = $cli.UploadString("http://localhost/api/seckill/buy", "POST", $body)
            $code = 200
        } catch {
            if ($_.Exception.Response) { $code = [int]$_.Exception.Response.StatusCode.value__ } else { $code = 0 }
            $text = ""
        }
        $sw.Stop()
        [pscustomobject]@{ uid=$uid; code=$code; ms=$sw.ElapsedMilliseconds; text=$text }
    } catch {
        [pscustomobject]@{ uid=$uid; code=0; ms=0; text="ERR" }
    }
}
Write-Host "  Pre-test:"
curl.exe -s "http://localhost:8084/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host ""
Write-Host "  Start $TotalBuyers async buyers over ${RampUpSeconds}s via ThreadPool..."
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$results = New-Object System.Collections.Concurrent.ConcurrentBag[object]
$runlist = New-Object System.Collections.Generic.List[System.IAsyncResult]
$rampPerMs = [int](($RampUpSeconds * 1000.0) / $TotalBuyers)
for ($i = 0; $i -lt $TotalBuyers; $i++) {
    $uid = $StartUserId + $i
    $ar = [ThreadPool]::BeginInvoke({ param($u) $r = Do-Buy -uid $u; [void]$results.Add($r) }, @($uid), $null, $null)
    $runlist.Add($ar)
    if ($rampPerMs -gt 0 -and $i -gt 0 -and ($i % 50) -eq 0) { Start-Sleep -Milliseconds $rampPerMs * 50 }
}
Write-Host "  All fired, waiting ($TotalBuyers results expected)..." -ForegroundColor Cyan
$done = 0
while ($done -lt $runlist.Count) {
    Start-Sleep -Milliseconds 200
    $done = 0
    foreach ($ar in $runlist) { if ($ar.IsCompleted) { $done++ } }
    if ($done % 200 -eq 0 -and $done -ne 0) { Write-Host "    finished $done / $($runlist.Count)" }
}
$sw.Stop()
Write-Host ""
$rps = [math]::Round($TotalBuyers / [math]::Max($sw.Elapsed.TotalSeconds, 0.01), 1)
$all = @($results)
$sum = $all | Measure-Object -Property ms -Sum -Minimum -Maximum
$avg = [math]::Round($sum.Sum / [math]::Max($all.Count, 1), 0)
$sorted = $all | Sort-Object ms
$p50 = $sorted[[math]::Min([math]::Floor($all.Count * 0.50), $all.Count-1)].ms
$p95 = $sorted[[math]::Min([math]::Floor($all.Count * 0.95), $all.Count-1)].ms
$p99 = $sorted[[math]::Min([math]::Floor($all.Count * 0.99), $all.Count-1)].ms
$h2xx = @($all | Where-Object { $_.code -ge 200 -and $_.code -lt 400 }).Count
$h503 = @($all | Where-Object { $_.code -eq 503 -or $_.code -eq 429 }).Count
$h5xx = @($all | Where-Object { $_.code -ge 500 -and $_.code -ne 503 }).Count
$exc  = @($all | Where-Object { $_.code -eq 0 }).Count
$bc0  = @($all | Where-Object { $_.text -match '"code":0' }).Count
$bc1  = @($all | Where-Object { $_.text -match '"code":1' }).Count
$bc3  = @($all | Where-Object { $_.text -match '"code":3' }).Count
$bc6  = @($all | Where-Object { $_.text -match '"code":6' }).Count
$bco  = @($all | Where-Object { $_.text -notmatch '"code":0' -and $_.text -notmatch '"code":1' -and $_.text -notmatch '"code":3' -and $_.text -notmatch '"code":6' }).Count
function Pct([int]$n, [int]$d) { if ($d -le 0) { return "  0.0%" } ; return ("{0,5:N1}%" -f (100.0*$n/$d)) }
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
Write-Host "  Target      : Nginx 80 -> 8084 + 8085 dual"
Write-Host "  Scenario    : $TotalBuyers buyers over ${RampUpSeconds}s (ThreadPool)"
Write-Host "  Wall time   : $([math]::Round($sw.Elapsed.TotalSeconds,2))s  RPS=$rps"
Write-Host "================================================================"
Write-Host "  BUY /buy (POST via nginx)" -ForegroundColor Yellow
Write-Host ("    HTTP 2xx    : {0,6} ({1})" -f $h2xx, (Pct $h2xx $TotalBuyers))
Write-Host ("    HTTP 503/429: {0,6} ({1})  <- Nginx rate limit" -f $h503, (Pct $h503 $TotalBuyers))
Write-Host ("    HTTP 5xx    : {0,6} ({1})" -f $h5xx, (Pct $h5xx $TotalBuyers))
Write-Host ("    Exception   : {0,6} ({1})" -f $exc, (Pct $exc $TotalBuyers))
Write-Host "  Business (HTTP 2xx):"
Write-Host ("    code=0  SUCCESS  : {0,6} ({1})  <- Lua 扣库存+SADD 成功" -f $bc0, (Pct $bc0 [math]::Max($h2xx,1)))
Write-Host ("    code=1  DUP      : {0,6} ({1})" -f $bc1, (Pct $bc1 [math]::Max($h2xx,1)))
Write-Host ("    code=3  SOLD_OUT : {0,6} ({1})" -f $bc3, (Pct $bc3 [math]::Max($h2xx,1)))
Write-Host ("    code=6  FLOW_LIM : {0,6} ({1})  <- MQ 通道饱和" -f $bc6, (Pct $bc6 [math]::Max($h2xx,1)))
Write-Host ("    other            : {0,6} ({1})" -f $bco, (Pct $bco [math]::Max($h2xx,1)))
Write-Host "  Latency (ms):"
Write-Host ("    min={0,6}  avg={1,6:N0}  p50={2,6}  p95={3,6}  p99={4,6}  max={5,6}" -f $sum.Minimum, $avg, $p50, $p95, $p99, $sum.Maximum)
Write-Host "================================================================"
Write-Host ""
Write-Host "  Post-test stock & inflight_mq:"
curl.exe -s "http://localhost:8084/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host ""
Write-Host "  Sample:"
$sample = curl.exe -s -X POST "http://localhost/api/seckill/buy" -H "Content-Type: application/x-www-form-urlencoded" -d "goodsId=$GoodsId&userId=$($StartUserId+9999)"
Write-Host "    $sample"
Write-Host ""
Write-Host "  Done."
