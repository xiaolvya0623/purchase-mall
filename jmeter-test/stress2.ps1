$TotalBuyers = 2000
$RampUpSeconds = 10
$Server = "http://localhost"
$GoodsId = 2026
$StartUserId = 30000
$buyResults = @{ total=0; elapsedSum=0; elapsedMin=1000000; elapsedMax=0; http2xx=0; http503=0; http4xx=0; http5xx=0; httpExc=0; biz0=0; biz1=0; biz3=0; biz6=0; bizOther=0; p10=0; p50=0; p100=0; p500=0 }
$listResults = @{ total=0; elapsedSum=0; elapsedMin=1000000; elapsedMax=0; http2xx=0 }
$buyLock = New-Object System.Threading.Mutex($false, "seckillBuyLock")
$listLock = New-Object System.Threading.Mutex($false, "seckillListLock")
function Invoke-Buy {
    param([int]$userId)
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $body = "goodsId=$GoodsId&userId=$userId"
        $req = [System.Net.WebRequest]::Create("${Server}/api/seckill/buy")
        $req.Method = "POST"
        $req.ContentType = "application/x-www-form-urlencoded"
        $req.KeepAlive = $true
        $req.Timeout = 15000
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($body)
        $req.ContentLength = $bytes.Length
        $stream = $req.GetRequestStream()
        $stream.Write($bytes, 0, $bytes.Length)
        $stream.Close()
        try {
            $resp = $req.GetResponse()
            $code = [int]$resp.StatusCode
            $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
            $text = $reader.ReadToEnd()
            $reader.Close()
            $resp.Close()
        } catch [System.Net.WebException] {
            if ($_.Exception.Response) {
                $r = $_.Exception.Response
                $code = [int]$r.StatusCode
                $reader = New-Object System.IO.StreamReader($r.GetResponseStream())
                $text = $reader.ReadToEnd()
                $reader.Close()
                $r.Close()
            } else { $code = 0; $text = $_.Exception.Message }
        }
        $sw.Stop()
        [void]$buyLock.WaitOne()
        $buyResults.total++
        $buyResults.elapsedSum += $sw.ElapsedMilliseconds
        if ($sw.ElapsedMilliseconds -lt $buyResults.elapsedMin) { $buyResults.elapsedMin = $sw.ElapsedMilliseconds }
        if ($sw.ElapsedMilliseconds -gt $buyResults.elapsedMax) { $buyResults.elapsedMax = $sw.ElapsedMilliseconds }
        if ($code -ge 200 -and $code -lt 400) { $buyResults.http2xx++ }
        elseif ($code -eq 429 -or $code -eq 503) { $buyResults.http503++ }
        elseif ($code -ge 500) { $buyResults.http5xx++ }
        elseif ($code -ge 400) { $buyResults.http4xx++ }
        if ($text -match '"code":0') { $buyResults.biz0++ }
        elseif ($text -match '"code":1') { $buyResults.biz1++ }
        elseif ($text -match '"code":3') { $buyResults.biz3++ }
        elseif ($text -match '"code":6') { $buyResults.biz6++ }
        else { $buyResults.bizOther++ }
        if ($sw.ElapsedMilliseconds -le 10) { $buyResults.p10++ }
        if ($sw.ElapsedMilliseconds -le 50)  { $buyResults.p50++ }
        if ($sw.ElapsedMilliseconds -le 100) { $buyResults.p100++ }
        if ($sw.ElapsedMilliseconds -le 500) { $buyResults.p500++ }
        [void]$buyLock.ReleaseMutex()
    } catch {
        [void]$buyLock.WaitOne()
        $buyResults.total++
        $buyResults.httpExc++
        [void]$buyLock.ReleaseMutex()
    }
}
function Invoke-List {
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $req = [System.Net.WebRequest]::Create("${Server}/api/seckill/list")
        $req.Method = "GET"
        $req.KeepAlive = $true
        $req.Timeout = 10000
        try { $resp = $req.GetResponse(); $code = [int]$resp.StatusCode; $resp.Close() } catch { $code = 0 }
        $sw.Stop()
        [void]$listLock.WaitOne()
        $listResults.total++
        $listResults.elapsedSum += $sw.ElapsedMilliseconds
        if ($sw.ElapsedMilliseconds -lt $listResults.elapsedMin) { $listResults.elapsedMin = $sw.ElapsedMilliseconds }
        if ($sw.ElapsedMilliseconds -gt $listResults.elapsedMax) { $listResults.elapsedMax = $sw.ElapsedMilliseconds }
        if ($code -ge 200 -and $code -lt 400) { $listResults.http2xx++ }
        [void]$listLock.ReleaseMutex()
    } catch {}
}
Write-Host ""
Write-Host "==================================================" -ForegroundColor Green
Write-Host "  SEKILL FULL-CHAIN PRESS TEST" -ForegroundColor Green
Write-Host "  Nginx 80 -> 8084 + 8085" -ForegroundColor Green
Write-Host "==================================================" -ForegroundColor Green
Write-Host ""
$pre = curl.exe -s "${Server}/api/seckill/stock-status?goodsId=$GoodsId" 2>&1
Write-Host "  Pre-test stock: $pre"
Write-Host ""
$rps = [math]::Round($TotalBuyers / $RampUpSeconds)
Write-Host "  Firing $TotalBuyers buyers over $RampUpSeconds s (target ~$rps RPS)" -ForegroundColor Cyan
$runspaces = @()
$start = [DateTime]::UtcNow
for ($i = 0; $i -lt $TotalBuyers; $i++) {
    $uid = $StartUserId + $i
    $ps = [powershell]::Create().AddScript({ param($u) Invoke-Buy -userId $u }).AddArgument($uid)
    $rs = $ps.BeginInvoke()
    $runspaces += , @($ps, $rs)
    if ($i % 100 -eq 0 -and $i -gt 0) {
        $elapsed = ([DateTime]::UtcNow - $start).TotalSeconds
        $targetElapsed = ($i / $TotalBuyers) * $RampUpSeconds
        if ($elapsed -lt $targetElapsed) { Start-Sleep -Milliseconds ([int](($targetElapsed - $elapsed) * 1000)) }
    }
}
$adminTotal = 200
Write-Host "  Firing $adminTotal admin (list every 50ms)..." -ForegroundColor Cyan
for ($i = 0; $i -lt $adminTotal; $i++) {
    $ps = [powershell]::Create().AddScript({ Invoke-List })
    $rs = $ps.BeginInvoke()
    $runspaces += , @($ps, $rs)
    Start-Sleep -Milliseconds 50
}
Write-Host "  Waiting for all threads (max 120s)..." -ForegroundColor Cyan
$timeout = $start.AddSeconds(150)
$done = 0
foreach ($tuple in $runspaces) {
    $ps = $tuple[0]
    $rs = $tuple[1]
    while (-not $rs.IsCompleted -and [DateTime]::UtcNow -lt $timeout) { Start-Sleep -Milliseconds 30 }
    try { $ps.EndInvoke($rs) | Out-Null } catch {}
    $ps.Dispose()
    $done++
    if ($done % 500 -eq 0) { Write-Host "    finished $done / $($runspaces.Count)" }
}
$wall = ([DateTime]::UtcNow - $start).TotalSeconds
$totalBuy = $buyResults["total"]
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
Write-Host "  Target      : ${Server} (Nginx 80 -> 8084 + 8085)"
Write-Host "  Scenario    : $TotalBuyers buyers over $RampUpSeconds s"
Write-Host "  Admin       : $adminTotal list calls"
Write-Host "  Wall time   : $([math]::Round($wall,2)) s"
Write-Host "  RPS (buy)   : $([math]::Round($totalBuy / [math]::Max($wall,0.01),1))"
Write-Host "================================================================"
Write-Host "  BUY /buy" -ForegroundColor Yellow
$bHttp2xx = 100.0 * $buyResults["http2xx"] / [math]::Max($totalBuy,1)
Write-Host ("    HTTP 2xx    : {0,6} ({1,5:N1}%)" -f $buyResults["http2xx"], $bHttp2xx)
Write-Host ("    HTTP 4xx    : {0,6}" -f $buyResults["http4xx"])
Write-Host ("    HTTP 5xx    : {0,6}" -f $buyResults["http5xx"])
$b503 = 100.0 * $buyResults["http503"] / [math]::Max($totalBuy,1)
Write-Host ("    HTTP 503    : {0,6} ({1,5:N1}%)  <- Nginx rate limited" -f $buyResults["http503"], $b503)
Write-Host ("    Exception   : {0,6}" -f $buyResults["httpExc"])
$h2xx = [math]::Max($buyResults["http2xx"], 1)
$bc0 = 100.0 * $buyResults["biz0"] / $h2xx
$bc1 = 100.0 * $buyResults["biz1"] / $h2xx
$bc3 = 100.0 * $buyResults["biz3"] / $h2xx
$bc6 = 100.0 * $buyResults["biz6"] / $h2xx
$bco = 100.0 * $buyResults["bizOther"] / $h2xx
Write-Host "  Business (HTTP 2xx):"
Write-Host ("    code=0  SUCCESS  : {0,6} ({1,5:N1}%)  <- Lua 扣库存+SADD" -f $buyResults["biz0"], $bc0)
Write-Host ("    code=1  DUP      : {0,6} ({1,5:N1}%)" -f $buyResults["biz1"], $bc1)
Write-Host ("    code=3  SOLD_OUT : {0,6} ({1,5:N1}%)" -f $buyResults["biz3"], $bc3)
Write-Host ("    code=6  FLOW_LIM : {0,6} ({1,5:N1}%)  <- MQ saturate" -f $buyResults["biz6"], $bc6)
Write-Host ("    other            : {0,6} ({1,5:N1}%)" -f $buyResults["bizOther"], $bco)
Write-Host "  Latency (ms):"
$avgB = $buyResults["elapsedSum"] / [math]::Max($totalBuy, 1)
Write-Host ("    min={0,6}  avg={1,6:N0}  max={2,6}" -f $buyResults["elapsedMin"], $avgB, $buyResults["elapsedMax"])
$p10p = 100.0 * $buyResults["p10"] / [math]::Max($totalBuy,1)
$p50p = 100.0 * $buyResults["p50"] / [math]::Max($totalBuy,1)
$p100p = 100.0 * $buyResults["p100"] / [math]::Max($totalBuy,1)
$p500p = 100.0 * $buyResults["p500"] / [math]::Max($totalBuy,1)
Write-Host ("    <=10ms : {0,6} ({1,5:N1}%)" -f $buyResults["p10"], $p10p)
Write-Host ("    <=50ms : {0,6} ({1,5:N1}%)" -f $buyResults["p50"], $p50p)
Write-Host ("    <=100ms: {0,6} ({1,5:N1}%)" -f $buyResults["p100"], $p100p)
Write-Host ("    <=500ms: {0,6} ({1,5:N1}%)" -f $buyResults["p500"], $p500p)
Write-Host ""
Write-Host "  LIST /list (cache hit)" -ForegroundColor Yellow
Write-Host ("    HTTP 2xx    : {0,6}" -f $listResults["http2xx"])
if ($listResults["total"] -gt 0) {
    $avgL = $listResults["elapsedSum"] / $listResults["total"]
    Write-Host ("    min={0,6}  avg={1,6:N0}  max={2,6}" -f $listResults["elapsedMin"], $avgL, $listResults["elapsedMax"])
}
Write-Host "================================================================"
Write-Host ""
Write-Host "  Post-test stock & inflight_mq:"
$post = curl.exe -s "${Server}/api/seckill/stock-status?goodsId=$GoodsId" 2>&1
Write-Host "    $post"
Write-Host ""
Write-Host "  Sample check: query one lucky buyer:"
$u = $StartUserId + 42
$sampleBuy = curl.exe -s -X POST "${Server}/api/seckill/buy" -H "Content-Type: application/x-www-form-urlencoded" -d "goodsId=$GoodsId&userId=$u" 2>&1
Write-Host "    buy(user=$u): $sampleBuy"
Write-Host ""
Write-Host "  Finished."
