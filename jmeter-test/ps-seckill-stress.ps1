$TotalBuyers = 3000
$RampUpSeconds = 10
$Host = "http://localhost"
$GoodsId = 2026
$StartUserId = 10000
$BuyRoute = "/api/seckill/buy"
$ListRoute = "/api/seckill/list"
$StockRoute = "/api/seckill/stock-status?goodsId=$GoodsId"
$buyResults = New-Object Collections.Hashtable
$listResults = New-Object Collections.Hashtable
$buyLock = [System.Threading.Lock]::new()
$listLock = [System.Threading.Lock]::new()
function New-StressRunspace {
    $rs = [runspacefactory]::CreateRunspace()
    $rs.Open()
    return $rs
}
function Invoke-BuyOne {
    param([int]$userId,[string]$url)
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $body = "goodsId=$GoodsId&userId=$userId"
        $req = [System.Net.WebRequest]::Create($url)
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
                $resp = $_.Exception.Response
                $code = [int]$resp.StatusCode
                $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
                $text = $reader.ReadToEnd()
                $reader.Close()
                $resp.Close()
            } else {
                $code = 0
                $text = $_.Exception.Message
            }
        }
        $sw.Stop()
        $buyLock.Enter()
        $buyResults["total"]++
        $buyResults["elapsedSum"] += $sw.ElapsedMilliseconds
        $buyResults["elapsedMin"] = [Math]::Min($buyResults["elapsedMin"], $sw.ElapsedMilliseconds)
        $buyResults["elapsedMax"] = [Math]::Max($buyResults["elapsedMax"], $sw.ElapsedMilliseconds)
        if ($code -ge 200 -and $code -lt 400) { $buyResults["http2xx"]++ }
        elseif ($code -eq 429 -or $code -eq 503) { $buyResults["http503"]++ }
        elseif ($code -ge 500) { $buyResults["http5xx"]++ }
        elseif ($code -ge 400) { $buyResults["http4xx"]++ }
        if ($text -match '"code":0') { $buyResults["biz0"]++ }
        elseif ($text -match '"code":1') { $buyResults["biz1"]++ }
        elseif ($text -match '"code":3') { $buyResults["biz3"]++ }
        elseif ($text -match '"code":6') { $buyResults["biz6"]++ }
        else { $buyResults["bizOther"]++; if (-not $buyResults["firstOther"]) { $buyResults["firstOther"] = $text.Substring(0, [Math]::Min(200, $text.Length)) } }
        }
        if ($sw.ElapsedMilliseconds -le 10) { $buyResults["p10"]++ }
        if ($sw.ElapsedMilliseconds -le 50)  { $buyResults["p50"]++ }
        if ($sw.ElapsedMilliseconds -le 100) { $buyResults["p100"]++ }
        if ($sw.ElapsedMilliseconds -le 500) { $buyResults["p500"]++ }
        $buyLock.Exit()
    } catch {
        $buyLock.Enter()
        $buyResults["total"]++
        $buyResults["httpExc"]++
        $buyLock.Exit()
    }
}
function Invoke-ListOne {
    param([string]$url)
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $req = [System.Net.WebRequest]::Create($url)
        $req.Method = "GET"
        $req.KeepAlive = $true
        $req.Timeout = 10000
        try {
            $resp = $req.GetResponse()
            $code = [int]$resp.StatusCode
            $resp.Close()
        } catch {
            $code = 0
        }
        $sw.Stop()
        $listLock.Enter()
        $listResults["total"]++
        $listResults["elapsedSum"] += $sw.ElapsedMilliseconds
        $listResults["elapsedMin"] = [Math]::Min($listResults["elapsedMin"], $sw.ElapsedMilliseconds)
        $listResults["elapsedMax"] = [Math]::Max($listResults["elapsedMax"], $sw.ElapsedMilliseconds)
        if ($code -ge 200 -and $code -lt 400) { $listResults["http2xx"]++ }
        $listLock.Exit()
    } catch {}
}
function Invoke-SequentialSeckill {
    param([string]$host,[int]$total,[int]$rampUp,[string]$buyPath,[string]$listPath)
    $buyResults["total"] = 0
    $buyResults["elapsedSum"] = 0
    $buyResults["elapsedMin"] = 1000000
    $buyResults["elapsedMax"] = 0
    $buyResults["http2xx"] = 0
    $buyResults["http503"] = 0
    $buyResults["http4xx"] = 0
    $buyResults["http5xx"] = 0
    $buyResults["httpExc"] = 0
    $buyResults["biz0"] = 0
    $buyResults["biz1"] = 0
    $buyResults["biz3"] = 0
    $buyResults["biz6"] = 0
    $buyResults["bizOther"] = 0
    $buyResults["firstOther"] = ""
    $buyResults["p10"] = 0
    $buyResults["p50"] = 0
    $buyResults["p100"] = 0
    $buyResults["p500"] = 0
    $listResults["total"] = 0
    $listResults["elapsedSum"] = 0
    $listResults["elapsedMin"] = 1000000
    $listResults["elapsedMax"] = 0
    $listResults["http2xx"] = 0
    $buyUrl = "$host$buyPath"
    $listUrl = "$host$listPath"
    $rps = [math]::Round($total / $rampUp)
    $scriptBlock = Get-Content -Raw -Path $MyInvocation.MyCommand.Path | Select-Object -Skip 1
    $buyScript = { param($u) Invoke-BuyOne -userId $u -url $buyUrl }
    $listScript = { Invoke-ListOne -url $listUrl }
    $runspaces = @()
    $startTime = [DateTime]::UtcNow
    Write-Host "  Ramp-up $total buyers over ${rampUp}s at ~$rps RPS" -ForegroundColor Cyan
    for ($i = 0; $i -lt $total; $i++) {
        $userId = $StartUserId + $i
        $ps = [powershell]::Create().AddScript($buyScript).AddArgument($userId)
        $rs = $ps.BeginInvoke()
        $runspaces += , @($ps, $rs, [DateTime]::UtcNow)
        if ($i % 100 -eq 0 -and $i -gt 0) {
            $elapsed = ([DateTime]::UtcNow - $startTime).TotalSeconds
            $targetElapsed = ($i / $total) * $rampUp
            if ($elapsed -lt $targetElapsed) { Start-Sleep -Milliseconds ([int](($targetElapsed - $elapsed) * 1000)) }
        }
    }
    $adminTotal = 200
    for ($i = 0; $i -lt $adminTotal; $i++) {
        $ps = [powershell]::Create().AddScript($listScript)
        $rs = $ps.BeginInvoke()
        $runspaces += , @($ps, $rs, [DateTime]::UtcNow)
        Start-Sleep -Milliseconds 50
    }
    Write-Host "  All $total buyers + $adminTotal admin fired, waiting..." -ForegroundColor Cyan
    foreach ($tuple in $runspaces) {
        $ps = $tuple[0]
        $rs = $tuple[1]
        while (-not $rs.IsCompleted) { Start-Sleep -Milliseconds 20 }
        try { $ps.EndInvoke($rs) | Out-Null } catch {}
        $ps.Dispose()
    }
    $endTime = [DateTime]::UtcNow
    $wall = ($endTime - $startTime).TotalSeconds
    Write-Host ""
    Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
    Write-Host "  Target      : $host (Nginx 80 -> 8084 + 8085)"
    Write-Host "  Scenario    : $total concurrent buyers over ${rampUp}s"
    Write-Host "  Admin users : $adminTotal (list each 50ms)"
    Write-Host "  Wall time   : $([math]::Round($wall,2))s"
    Write-Host "================================================================"
    Write-Host "  BUY /buy" -ForegroundColor Yellow
    Write-Host ("    Total       : {0,6}" -f $buyResults["total"])
    Write-Host ("    HTTP 2xx    : {0,6} ({1,5:0}%)" -f $buyResults["http2xx"], (100*$buyResults["http2xx"]/[math]::Max($buyResults["total"],1)))
    Write-Host ("    HTTP 4xx    : {0,6}" -f $buyResults["http4xx"])
    Write-Host ("    HTTP 5xx    : {0,6}" -f $buyResults["http5xx"])
    Write-Host ("    HTTP 503/429: {0,6} ({1,5:0}%)  ← Nginx/flow limit" -f $buyResults["http503"], (100*$buyResults["http503"]/[math]::Max($buyResults["total"],1)))
    Write-Host ("    Exception   : {0,6}" -f $buyResults["httpExc"])
    Write-Host "  Business codes (HTTP 2xx only):"
    Write-Host ("    code=0  SUCCESS  : {0,6} ({1,5:0}%)  ← 秒杀成功，进入队列" -f $buyResults["biz0"], (100*$buyResults["biz0"]/[math]::Max($buyResults["http2xx"],1)))
    Write-Host ("    code=1  DUP      : {0,6} ({1,5:0}%)" -f $buyResults["biz1"], (100*$buyResults["biz1"]/[math]::Max($buyResults["http2xx"],1)))
    Write-Host ("    code=3  SOLD_OUT : {0,6} ({1,5:0}%)" -f $buyResults["biz3"], (100*$buyResults["biz3"]/[math]::Max($buyResults["http2xx"],1)))
    Write-Host ("    code=6  FLOW_LIM : {0,6} ({1,5:0}%)  ← 后端MQ通道饱和" -f $buyResults["biz6"], (100*$buyResults["biz6"]/[math]::Max($buyResults["http2xx"],1)))
    Write-Host ("    other            : {0,6}" -f $buyResults["bizOther"])
    if ($buyResults["firstOther"]) { Write-Host ("      first other: " + $buyResults["firstOther"]) }
    Write-Host "  Latency (ms):"
    Write-Host ("    min={0}  avg={1,5:0}  max={2}" -f $buyResults["elapsedMin"], ($buyResults["elapsedSum"]/[math]::Max($buyResults["total"],1)), $buyResults["elapsedMax"])
    Write-Host ("    <=10ms : {0,6} ({1,5:0}%)" -f $buyResults["p10"], (100*$buyResults["p10"]/[math]::Max($buyResults["total"],1)))
    Write-Host ("    <=50ms : {0,6} ({1,5:0}%)" -f $buyResults["p50"], (100*$buyResults["p50"]/[math]::Max($buyResults["total"],1)))
    Write-Host ("    <=100ms: {0,6} ({1,5:0}%)" -f $buyResults["p100"], (100*$buyResults["p100"]/[math]::Max($buyResults["total"],1)))
    Write-Host ("    <=500ms: {0,6} ({1,5:0}%)" -f $buyResults["p500"], (100*$buyResults["p500"]/[math]::Max($buyResults["total"],1)))
    Write-Host "  RPS (total wall): $([math]::Round($buyResults["total"] / [math]::Max($wall, 0.01),1))"
    Write-Host ""
    Write-Host "  LIST /list (cache hit)" -ForegroundColor Yellow
    Write-Host ("    Total       : {0,6}" -f $listResults["total"])
    Write-Host ("    HTTP 2xx    : {0,6} ({1,5:0}%)" -f $listResults["http2xx"], (100*$listResults["http2xx"]/[math]::Max($listResults["total"],1)))
    if ($listResults["total"] -gt 0) {
        Write-Host ("    min={0}  avg={1,5:0}  max={2}" -f $listResults["elapsedMin"], ($listResults["elapsedSum"]/$listResults["total"]), $listResults["elapsedMax"])
    }
    Write-Host "================================================================"
    Write-Host ""
    Write-Host "  Post-test stock status:"
    $stockResp = curl.exe -s "$Host$StockRoute" 2>&1
    Write-Host "    $stockResp"
}
Write-Host ""
Write-Host "======================================================" -ForegroundColor Green
Write-Host "  SEKILL FULL-CHAIN PRESS TEST" -ForegroundColor Green
Write-Host "  Nginx 80 -> xl_shop_goods (8084+8085 dual)" -ForegroundColor Green
Write-Host "======================================================" -ForegroundColor Green
Write-Host ""
$preStock = curl.exe -s "$Host$StockRoute" 2>&1
Write-Host "  Pre-test stock: $preStock"
Write-Host ""
Invoke-SequentialSeckill -host $Host -total $TotalBuyers -rampUp $RampUpSeconds -buyPath $BuyRoute -listPath $ListRoute
