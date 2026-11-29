# Rabbit 生产/消费追踪造数（SCA demo）。需 RabbitMQ + 网关/order/user + insight-server；宿主机网关默认 8080
$ErrorActionPreference = "Stop"
$base = if ($env:GATEWAY_BASE) { $env:GATEWAY_BASE } else { "http://localhost:8080" }
Write-Host "Gateway base: $base"
Write-Host "--- roundtrip (produce + consume, same Trace) ---"
curl.exe -sS "$base/call-rabbit-roundtrip"
Write-Host ""
Write-Host "--- publish only ---"
curl.exe -sS "$base/call-rabbit-publish"
Write-Host ""
Write-Host "--- consume error ---"
curl.exe -sS "$base/call-rabbit-error"
Write-Host ""
Write-Host "约 5 秒后打开 http://localhost:9966/ ：在链路中找该请求 Trace，应见 order CLIENT 与 user CONSUMER（同 TraceId）"
