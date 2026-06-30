param([int]$Buyers=300, [int]$GoodsId=2026, [string]$Server="http://localhost")
$StartUserId = 90000
function Run-One([long]$gid,[long]$uid) {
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
                $reader.Close()
                $resp.Close()
            } else { $code = 0; $text = $_.Exception.Message }
        }
        $sw.Stop()
        return [pscustomobject]@{code=$code; ms=$sw.ElapsedMilliseconds; text=$text}
    } catch {
        return [pscustomobject]@{code=0; ms=0; text="ERR"}
    }
}
Write-Host ""
Write-Host "========================================================" -ForegroundColor Green
Write-Host "  SEKILL FULL-CHAIN PRESS TEST" -ForegroundColor Green
Write-Host "  Nginx 80 -> 8084 + 8085 | goods=$GoodsId buyers=$Buyers" -ForegroundColor Green
Write-Host "========================================================" -ForegroundColor Green
Write-Host ""
$pre = Run-One $GoodsId 0
Write-Host "  Pre-test stock: $($pre.text)"
Write-Host ""
Write-Host "  Firing $Buyers buyers..." -ForegroundColor Cyan
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$scriptBlock = { param($gid,$uid) Run-One -gid $gid -uid $uid }
$runspacePool = [runspacefactory]::CreateRunspacePool(1, [Math]::Min(150, $Buyers))
$runspacePool.Open()
$pipeList = @()
for ($i = 0; $i -lt $Buyers; $i++) {
    $uid = $StartUserId + $i
    $ps = [powershell]::Create().AddScript($scriptBlock).AddArgument($GoodsId).AddArgument($uid)
    $ps.RunspacePool = $runspacePool
    $pipeList += , @($ps.BeginInvoke(), $ps)
}
Write-Host "  All fired, collecting..." -ForegroundColor Cyan
$results = New-Object System.Collections.ArrayList
foreach ($pipe in $pipeList) {
    $ps = $pipe[1]
    $r = $ps.EndInvoke($pipe[0])
    [void]$results.Add($r)
    $ps.Dispose()
}
$runspacePool.Close()
$runspacePool.Dispose()
$sw.Stop()
$arr = @($results)
$total = [math]::Max($arr.Count, 1)
function P([int]$n,[int]$d){if($d-le 0){"  0.0%"}else{"{0,5:N1}%" -f (100.0*$n/$d)}}
$h2xx = @($arr | ? { $_.code -ge 200 -and $_.code -lt 400 }).Count
$h503 = @($arr | ? { $_.code -eq 503 -or $_.code -eq 429 }).Count
$h5xx = @($arr | ? { $_.code -ge 500 -and $_.code -ne 503 }).Count
$hExc = @($arr | ? { $_.code -eq 0 }).Count
$bc0 = @($arr | ? { $_.text -match '"code":0' -or $_.text -match '"result":"SUCCESS"' }).Count
$bc1 = @($arr | ? { $_.text -match '"code":1' }).Count
$bc3 = @($arr | ? { $_.text -match '"code":3' -or $_.text -match 'SOLD_OUT' }).Count
$bc6 = @($arr | ? { $_.text -match '"code":6' -or $_.text -match 'FLOW_LIM' }).Count
$bcOther = @($arr | ? { $_.text -notmatch '"code":0' -and $_.text -notmatch '"code":1' -and $_.text -notmatch '"code":3' -and $_.text -notmatch '"code":6' -and $_.text -notmatch 'SUCCESS' -and $_.text -notmatch 'SOLD_OUT' -and $_.text -notmatch 'FLOW_LIM' }).Count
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
Write-Host ""
Write-Host "==================== SEKILL PRESS RESULTS ====================" -ForegroundColor Magenta
Write-Host "  Target      : ${Server}/api/seckill/buy (Nginx 80)"
Write-Host "  Scenario    : $Buyers buyers (Runspace pool 150)"
Write-Host "  Wall time   : $([math]::Round($sw.Elapsed.TotalSeconds,2))s  RPS=$([math]::Round($Buyers/[math]::Max($sw.Elapsed.TotalSeconds,0.01),1))"
Write-Host "================================================================"
Write-Host "  BUY /buy" -ForegroundColor Yellow
Write-Host ("    HTTP 2xx    : {0,6} ({1})" -f $h2xx, (P $h2xx $total))
Write-Host ("    HTTP 503/429: {0,6} ({1})  <- Nginx rate limited" -f $h503, (P $h503 $total))
Write-Host ("    HTTP 5xx    : {0,6} ({1})" -f $h5xx, (P $h5xx $total))
Write-Host ("    Exception   : {0,6} ({1})" -f $hExc, (P $hExc $total))
$h2max1 = [math]::Max($h2xx, 1)
Write-Host "  Business (HTTP 2xx):"
Write-Host ("    SUCCESS         : {0,6} ({1})  <- Lua 扣库存+SADD" -f $bc0, (P $bc0 $h2max1))
Write-Host ("    DUP             : {0,6} ({1})" -f $bc1, (P $bc1 $h2max1))
Write-Host ("    SOLD_OUT        : {0,6} ({1})" -f $bc3, (P $bc3 $h2max1))
Write-Host ("    MQ FLOW_LIM     : {0,6} ({1})  <- MQ saturate" -f $bc6, (P $bc6 $h2max1))
Write-Host ("    other           : {0,6} ({1})" -f $bcOther, (P $bcOther $h2max1))
Write-Host "  Latency (ms):"
Write-Host ("    min={0,6}  avg={1,6}  p50={2,6}  p95={3,6}  p99={4,6}  max={5,6}" -f $min, $avg, $p50, $p95, $p99, $max)
Write-Host ("    <=10ms : {0,6} ({1})" -f $p10, (P $p10 $total))
Write-Host ("    <=50ms : {0,6} ({1})" -f $p50ms, (P $p50ms $total))
Write-Host ("    <=100ms: {0,6} ({1})" -f $p100, (P $p100 $total))
Write-Host ("    <=500ms: {0,6} ({1})" -f $p500, (P $p500 $total))
Write-Host "================================================================"
Write-Host ""
Write-Host "  Post-test stock & inflight_mq:"
$post = Run-One $GoodsId ([math]::Pow(2,62))
$ptext = $post.text -replace '.*stock.*redis1_stock.:."([0-9]+)".*inflight_mq.:.([0-9]+).*', 'stock=$1 inflight=$2'
Write-Host "    $ptext"
Write-Host ""
Write-Host "  Sample buy (new user):"
$sample = Run-One $GoodsId ($StartUserId + 9999)
Write-Host "    $($sample.text)"
Write-Host ""
Write-Host "  Duplicate buy (same user):"
$dup = Run-One $GoodsId ($StartUserId + 9999)
Write-Host "    $($dup.text)"
Write-Host ""
