param(
    [string]$Target = "http://192.168.150.102",
    [int]$Total = 500,
    [int]$Concurrency = 100,
    [int]$StartUserId = 4000000
)
$ProgressPreference = 'SilentlyContinue'
$results = New-Object System.Collections.Concurrent.ConcurrentBag[object]
$queue  = New-Object System.Collections.Concurrent.ConcurrentQueue[int]
for ($i = 0; $i -lt $Total; $i++) { [void]$queue.Enqueue($i) }
$sw = [System.Diagnostics.Stopwatch]::StartNew()
$runBlock = {
    param($q, $r, $base, $start)
    try {
        while ($true) {
            $idx = 0
            if (-not $q.TryDequeue([ref]$idx)) { break }
            $uid = $start + $idx
            try {
                $bodyStr = "goodsId=2026&userId=$uid"
                $s2 = [System.Diagnostics.Stopwatch]::StartNew()
                $resp = Invoke-WebRequest -Uri "$base/api/seckill/buy" -Method POST -Body $bodyStr -ContentType "application/x-www-form-urlencoded" -TimeoutSec 8 -UseBasicParsing
                $s2.Stop()
                $biz = "?"
                if ($resp.Content -match '"code":(\d+)') { $biz = $Matches[1] }
                [void]$r.Add([pscustomobject]@{
                    ms     = $s2.Elapsed.TotalMilliseconds
                    code   = $biz
                    status = [int]$resp.StatusCode
                })
            } catch {
                $status = 0
                $msg = ""
                if ($_.Exception.Response -and $_.Exception.Response.StatusCode) {
                    $status = [int]$_.Exception.Response.StatusCode.value__
                    try { $msg = $_.ErrorDetails.Message.Substring(0, [Math]::Min(50, $_.ErrorDetails.Message.Length)) } catch { $msg = $_.Exception.Message.Substring(0, [Math]::Min(50, $_.Exception.Message.Length)) }
                } else { $msg = $_.Exception.Message.Substring(0, [Math]::Min(50, $_.Exception.Message.Length)) }
                [void]$r.Add([pscustomobject]@{ ms = -1; code = $msg; status = $status })
            }
        }
    } catch {}
}
$pool = [RunspaceFactory]::CreateRunspacePool(1, $Concurrency)
$pool.Open()
$runspaces = @()
for ($t = 0; $t -lt $Concurrency; $t++) {
    $rs = [PowerShell]::Create().AddScript($runBlock).AddArgument($queue).AddArgument($results).AddArgument($Target).AddArgument($StartUserId)
    $rs.RunspacePool = $pool
    $runspaces += @{ PS = $rs; Handle = $rs.BeginInvoke() }
}
foreach ($r in $runspaces) { $r.PS.EndInvoke($r.Handle); $r.PS.Dispose() }
$pool.Close()
$sw.Stop()

$all  = @($results)
$ok   = @($all  | Where-Object { $_.status -eq 200 })
$bad  = @($all  | Where-Object { $_.status -ne 200 })
$ms   = @($ok   | ForEach-Object { $_.ms } | Sort-Object)

Write-Host ""
Write-Host "==================== STRESS: CentOS7 nginx epoll -> localhost Spring Boot ====================" -ForegroundColor Cyan
Write-Host "Target  : $Target  total=$Total  concurrency=$Concurrency"
Write-Host "Took    : $([math]::Round($sw.Elapsed.TotalSeconds,2))s  RPS=$([math]::Round($Total/$sw.Elapsed.TotalSeconds,1))"
Write-Host "HTTP 200: $($ok.Count)  Non-200: $($bad.Count)"
if ($ms.Count -gt 0) {
    $avgMs = ($ms | Measure-Object -Average).Average
    Write-Host ("Latency(ms):  min={0}  avg={1}  p50={2}  p90={3}  p95={4}  p99={5}  max={6}" -f `
      [math]::Round($ms[0],1), [math]::Round($avgMs,1), `
      [math]::Round($ms[[int]($ms.Count*0.50)],1), [math]::Round($ms[[int]($ms.Count*0.90)],1), `
      [math]::Round($ms[[int]($ms.Count*0.95)],1), [math]::Round($ms[[int]($ms.Count*0.99)],1), [math]::Round($ms[-1],1))
}
$b0=0;$b1=0;$b2=0;$b3=0;$b4=0;$b5=0;$b6=0
foreach($m in $ms){
    if     ($m -lt  10) { $b0++ }
    elseif ($m -lt  20) { $b1++ }
    elseif ($m -lt  30) { $b2++ }
    elseif ($m -lt  50) { $b3++ }
    elseif ($m -lt 100) { $b4++ }
    elseif ($m -lt 200) { $b5++ }
    else                  { $b6++ }
}
$den = [math]::Max($ms.Count, 1)
Write-Host ("Dist    : <10ms={0} ({1}%)  10-20={2} ({3}%)  20-30={4} ({5}%)  30-50={6} ({7}%)  50-100={8} ({9}%)  100-200={10} ({11}%)  >200={12} ({13}%)" -f `
  $b0,[math]::Round($b0*100.0/$den,1),$b1,[math]::Round($b1*100.0/$den,1),$b2,[math]::Round($b2*100.0/$den,1),$b3,[math]::Round($b3*100.0/$den,1),$b4,[math]::Round($b4*100.0/$den,1),$b5,[math]::Round($b5*100.0/$den,1),$b6,[math]::Round($b6*100.0/$den,1))
Write-Host "Status  : $(($all | Group-Object status | Sort-Object Count -Desc | ForEach-Object { "HTTP=$($_.Name)=$($_.Count)" }) -join '  ')"
Write-Host "BizCode : $(($ok  | Group-Object code   | Sort-Object Count -Desc | ForEach-Object { "code=$($_.Name)=$($_.Count)"  }) -join '  ')"
if ($bad.Count -gt 0) {
    Write-Host "Bad:"
    $bad | Select-Object -First 5 | ForEach-Object {
        Write-Host ("  status={0} ms={1} {2}" -f $_.status, [math]::Round($_.ms,1), $_.code)
    }
}
