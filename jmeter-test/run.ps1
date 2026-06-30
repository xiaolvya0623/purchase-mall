param([int]$Buyers=500, [int]$GoodsId=2026, [string]$Server="http://localhost")
$StartUserId = 100000
function Invoke-Single([long]$gid,[long]$uid) {
    try {
        $sw = [System.Diagnostics.Stopwatch]::StartNew()
        $wc = New-Object System.Net.WebClient
        $wc.Headers.Add("Content-Type","application/x-www-form-urlencoded")
        $wc.Encoding = [System.Text.Encoding]::UTF8
        try {
            $body = "goodsId=$gid&userId=$uid"
            $text = $wc.UploadString("${Server}/api/seckill/buy", "POST", $body)
            $code = 200
        } catch [System.Net.WebException] {
            if ($_.Exception.Response) {
                $resp = $_.Exception.Response
                $code = [int]$resp.StatusCode
                $reader = New-Object System.IO.StreamReader($resp.GetResponseStream())
                $text = $reader.ReadToEnd()
                $reader.Close(); $resp.Close()
            } else { $code = 0; $text = $_.Exception.Message }
        }
        $sw.Stop()
        $biz = "OTHER"
        if ($text -match '"code":0') { $biz = "SUCCESS" }
        elseif ($text -match '"code":1') { $biz = "DUP" }
        elseif ($text -match '"code":3') { $biz = "SOLD_OUT" }
        elseif ($text -match '"code":6') { $biz = "FLOW_LIM" }
        return "$code|$($sw.ElapsedMilliseconds)|$biz"
    } catch {
        return "0|0|ERR"
    }
}
Write-Host ""
Write-Host "========================================================" -ForegroundColor Green
Write-Host "  SEKILL FULL-CHAIN PRESS TEST" -ForegroundColor Green
Write-Host "  Nginx 80 -> 8084 + 8085 | goods=$GoodsId buyers=$Buyers" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
$pre = curl.exe -s "${Server}/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "  Pre-test stock: $pre"
Write-Host ""
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$runspacePool = [runspacefactory]::CreateRunspacePool(1, 150)
$runspacePool.Open()
$pipeList = @()
$blockSize = [Math]::Min(150, $Buyers)
for ($i = 0; $i -lt $Buyers; $i++) {
    $uid = $StartUserId + $i
    $ps = [powershell]::Create().AddScript({ param($gid,$uid) Invoke-Single -gid $gid -uid $uid }).AddArgument($GoodsId).AddArgument($uid)
    $ps.RunspacePool = $runspacePool
    $pipeList += , @($ps.BeginInvoke(), $ps)
}
Write-Host "  All $Buyers buyers fired via runspace pool 150, collecting..." -ForegroundColor Cyan
$allLines = New-Object System.Collections.ArrayList
foreach ($pipe in $pipeList) {
    $r = $pipe[1].EndInvoke($pipe[0])
    [void]$allLines.Add($r)
    $pipe[1].Dispose()
}
$runspacePool.Close()
$runspacePool.Dispose()
$sw.Stop()
Write-Host "  Done in $([math]::Round($sw.Elapsed.TotalSeconds,2))s" -ForegroundColor Cyan
$arr = @($allLines)
$total = $arr.Count
$codes = @{}; $biz = @{}; $mss = New-Object System.Collections.ArrayList
foreach ($line in $arr) {
    $p = $line -split '\|'
    $c = [int]$p[0]; $ms = [long]$p[1]; $b = $p[2]
    if (-not $codes.ContainsKey($c)) { $codes[$c] = 0 }; $codes[$c]++
    if (-not $biz.ContainsKey($b)) { $biz[$b] = 0 }; $biz[$b]++
    [void]$mss.Add($ms)
}
$msarr = @($mss)
$sorted = $msarr | Sort-Object
$sum = ($msarr | Measure-Object -Sum).Sum
$min = ($msarr | Measure-Object -Minimum).Minimum
$max = ($msarr | Measure-Object -Maximum).Maximum
$avg = [math]::Round($sum / [math]::Max($total, 1), 0)
$p50 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.50), $sorted.Count-1)]
$p95 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.95), $sorted.Count-1)]
$p99 = $sorted[[math]::Min([math]::Floor($sorted.Count*0.99), $sorted.Count-1)]
$p10 = @($msarr | ? { $_ -le 10 }).Count
$p50ms = @($msarr | ? { $_ -le 50 }).Count
$p100 = @($msarr | ? { $_ -le 100 }).Count
$p500 = @($msarr | ? { $_ -le 500 }).Count
function P([int]$n,[int]$d){if($d-le 0){"  0.0%"}else{"{0,5:N1}%" -f (100.0*$n/$d)}}
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
Write-Host "  Target      : ${Server}/api/seckill/buy (Nginx 80)"
Write-Host "  Scenario    : $Buyers buyers (Runspace pool 150)"
Write-Host "  Wall time   : $([math]::Round($sw.Elapsed.TotalSeconds,2))s  RPS=$([math]::Round($Buyers/[math]::Max($sw.Elapsed.TotalSeconds,0.01),1))"
Write-Host "================================================================"
Write-Host "  HTTP Status Distribution" -ForegroundColor Yellow
foreach ($key in ($codes.Keys | Sort-Object)) {
    Write-Host ("    HTTP {0,-5} : {1,6} ({2})" -f $key, $codes[$key], (P $codes[$key] $total))
}
Write-Host "  Business Results (HTTP 2xx only):"
$h2xx = [math]::Max((if ($codes.ContainsKey(200)) { $codes[200] } else { 0 }), 1)
foreach ($key in ($biz.Keys | Sort-Object)) {
    Write-Host ("    {0,-10} : {1,6} ({2})" -f $key, $biz[$key], (P $biz[$key] $h2xx))
}
Write-Host "  Latency (ms):"
Write-Host ("    min={0,6}  avg={1,6}  p50={2,6}  p95={3,6}  p99={4,6}  max={5,6}" -f $min, $avg, $p50, $p95, $p99, $max)
Write-Host ("    <=10ms : {0,6} ({1})" -f $p10, (P $p10 $total))
Write-Host ("    <=50ms : {0,6} ({1})" -f $p50ms, (P $p50ms $total))
Write-Host ("    <=100ms: {0,6} ({1})" -f $p100, (P $p100 $total))
Write-Host ("    <=500ms: {0,6} ({1})" -f $p500, (P $p500 $total))
Write-Host "================================================================"
Write-Host ""
Write-Host "  Post-test:"
$post = curl.exe -s "${Server}/api/seckill/stock-status?goodsId=$GoodsId"
Write-Host "    stock/inflight_mq: $post"
$sample = curl.exe -s -X POST "${Server}/api/seckill/buy" -H "Content-Type: application/x-www-form-urlencoded" -d "goodsId=$GoodsId&userId=$($StartUserId+9999)"
Write-Host "    sample buyer (new): $sample"
$dup = curl.exe -s -X POST "${Server}/api/seckill/buy" -H "Content-Type: application/x-www-form-urlencoded" -d "goodsId=$GoodsId&userId=$($StartUserId+9999)"
Write-Host "    same again (dup): $dup"
Write-Host ""
