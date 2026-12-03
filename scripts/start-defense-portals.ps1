param(
    [string]$TomcatRoot = (Join-Path $env:LOCALAPPDATA 'Programs/ApacheTomcat/apache-tomcat-10.1.61'),
    [ValidateRange(1, 65535)][int]$BackendPort = 8082,
    [switch]$PrepareOnly
)

$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$TomcatRoot = (Resolve-Path -LiteralPath $TomcatRoot).Path

if (Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue) {
    throw 'Port 8081 je zauzet. Ugasite samo vlastitu instancu portala prije novog pokretanja.'
}
$status = Invoke-RestMethod -UseBasicParsing -Uri "http://127.0.0.1:$BackendPort/api/status" -TimeoutSec 5
if ($status.status -ne 'UP') { throw "Backend projekta nije spreman na portu $BackendPort." }

$sourceConfig = Join-Path $TomcatRoot 'conf/server.xml'
$serverConfig = [System.Xml.XmlDocument]::new()
$serverConfig.Load($sourceConfig)
$connector = $serverConfig.SelectSingleNode('/Server/Service/Connector[@port="8081"]')
if ($null -eq $connector) { throw 'Tomcat 10.1 treba da ima HTTP Connector na portu 8081.' }
$connector.SetAttribute('address', '127.0.0.1')
$serverConfig.DocumentElement.SetAttribute('port', '-1')
$runtimeDirectory = Join-Path $projectRoot 'tmp/defense'
New-Item -ItemType Directory -Path $runtimeDirectory -Force | Out-Null
$runtimeConfig = Join-Path $runtimeDirectory 'server.xml'
$serverConfig.Save($runtimeConfig)

foreach ($portal in @('company-web', 'faculty-web')) {
    $build = Join-Path $projectRoot "$portal/target/$portal.war"
    $deployed = Join-Path $TomcatRoot "webapps/$portal.war"
    if (-not (Test-Path -LiteralPath $build -PathType Leaf)) { throw "Prvo izgradite $portal." }
    if (-not (Test-Path -LiteralPath $deployed -PathType Leaf) -or
        (Get-FileHash -LiteralPath $build).Hash -ne (Get-FileHash -LiteralPath $deployed).Hash) {
        Copy-Item -LiteralPath $build -Destination $deployed -Force
    }
}

if (-not $env:JAVA_HOME) {
    $localJava = Join-Path $env:LOCALAPPDATA 'Programs/Java/jdk-17.0.20.1+1'
    if (Test-Path -LiteralPath (Join-Path $localJava 'bin/java.exe')) { $env:JAVA_HOME = $localJava }
}
$env:CATALINA_HOME = $TomcatRoot
$env:CATALINA_BASE = $TomcatRoot
$env:PRAKSE_BACKEND_URL = "http://127.0.0.1:$BackendPort"
$env:PRAKSE_DEMO_LOGIN = 'true'
if ($PrepareOnly) { return $runtimeConfig }
& (Join-Path $TomcatRoot 'bin/catalina.bat') run -config $runtimeConfig
if ($LASTEXITCODE -ne 0) { throw "Tomcat je zavrsio s izlaznim kodom $LASTEXITCODE." }
