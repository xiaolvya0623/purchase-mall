@echo off
chcp 65001 >nul
setlocal

set JMETER_HOME=D:\apache-jmeter-5.6.3\apache-jmeter-5.6.3
set JMX=%~dp0seckill-10k.jmx
set OUT=%~dp0results
set LOG=%~dp0jmeter-run.log

if not exist "%OUT%" mkdir "%OUT%"

echo ============================================
echo  秒杀压测 10000并发
echo  JMX : %JMX%
echo  OUT : %OUT%
echo ============================================
echo.

echo [1/3] 清理旧库存 goodsId=2026...
curl.exe -s -X POST "http://localhost:8084/api/seckill/init-stock?goodsId=2026&stockNum=10000"
echo.

echo [2/3] 预热 Redis
curl.exe -s -X POST "http://localhost:8084/api/seckill/buy?goodsId=2026&userId=0"
echo.

echo [3/3] JMeter 执行中，请稍候...
echo.

"%JMETER_HOME%\bin\jmeter.bat" -n -t "%JMX%" -l "%OUT%\raw.jtl" -e -o "%OUT%\html" -Jjmeter.save.saveservice.response_data=true 2>&1 | tee "%LOG%"

echo.
echo ============================================
echo  压测完成！结果：
echo   HTML 报告 : %OUT%\html\index.html
echo   JTL 原始  : %OUT%\raw.jtl
echo   日志      : %LOG%
echo ============================================
pause
