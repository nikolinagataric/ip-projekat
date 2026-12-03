param([Parameter(Mandatory)][ValidateSet('Start', 'Stop')][string]$Action)

$ErrorActionPreference = 'Stop'
$project = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$runtime = Join-Path $project 'tmp/defense'
New-Item -ItemType Directory -Path $runtime -Force | Out-Null
$stateFile = Join-Path $runtime 'processes.json'
$logFolder = Join-Path $runtime 'logs'
$services = @(
    @{ Name = 'Backend'; Port = 8082; Url = 'http://127.0.0.1:8082/api/status' },
    @{ Name = 'Tomcat'; Port = 8081; Url = 'http://127.0.0.1:8081/company-web/login' },
    @{ Name = 'React'; Port = 5173; Url = 'http://127.0.0.1:5173/' }
)

function ProcessRecord([Diagnostics.Process]$process) {
    [pscustomobject]@{
        Id = $process.Id
        Started = $process.StartTime.ToUniversalTime().Ticks.ToString()
        Executable = $process.Path
    }
}

function FindOwnedProcess($record) {
    $process = Get-Process -Id $record.Id -ErrorAction SilentlyContinue
    if ($process -and $process.Path -eq $record.Executable -and
        $process.StartTime.ToUniversalTime().Ticks.ToString() -eq $record.Started) {
        $process
    }
}

function ChildProcesses([Diagnostics.Process]$parent) {
    $children = Get-CimInstance Win32_Process -Filter "ParentProcessId = $($parent.Id)"
    foreach ($child in $children) {
        $process = Get-Process -Id $child.ProcessId -ErrorAction SilentlyContinue
        if ($process -and $process.StartTime -ge $parent.StartTime) { $process }
    }
}

function StopOwnedTree($record) {
    $process = FindOwnedProcess $record
    if (-not $process) { return }
    foreach ($child in @(ChildProcesses $process)) { StopOwnedTree (ProcessRecord $child) }
    $process = FindOwnedProcess $record
    if ($process) {
        Stop-Process -InputObject $process
        if (-not $process.WaitForExit(5000)) { throw "Proces $($record.Id) nije zaustavljen." }
    }
}

function StopDefense($records) {
    for ($index = $records.Count - 1; $index -ge 0; $index--) { StopOwnedTree $records[$index] }
    if (Test-Path -LiteralPath $stateFile) { Remove-Item -LiteralPath $stateFile }
}

function SaveState {
    $json = ConvertTo-Json -InputObject @($script:records.ToArray()) -Compress
    $pending = "$stateFile.new"
    Set-Content -LiteralPath $pending -Value $json -Encoding UTF8
    Move-Item -LiteralPath $pending -Destination $stateFile -Force
}

function StartTrackedProcess($service, [string]$executable, [string[]]$arguments, [string]$directory) {
    $process = Start-Process -FilePath $executable -ArgumentList $arguments -WorkingDirectory $directory `
        -WindowStyle Hidden -PassThru `
        -RedirectStandardOutput (Join-Path $logFolder "$($service.Name).out.log") `
        -RedirectStandardError (Join-Path $logFolder "$($service.Name).err.log")
    $record = ProcessRecord $process
    $script:records.Add($record)
    SaveState
    $record
}

function WaitForService($service, $rootRecord) {
    $deadline = (Get-Date).AddSeconds(45)
    while ((Get-Date) -lt $deadline) {
        $rootProcess = FindOwnedProcess $rootRecord
        if (-not $rootProcess) { break }
        try {
            $response = Invoke-WebRequest -UseBasicParsing -Uri $service.Url -TimeoutSec 3
        } catch {
            Start-Sleep -Milliseconds 500
            continue
        }
        if ($response.StatusCode -eq 200) {
            $listeners = @(Get-NetTCPConnection -LocalPort $service.Port -State Listen -ErrorAction SilentlyContinue)
            $ownedIds = @($rootProcess.Id)
            foreach ($child in @(ChildProcesses $rootProcess)) {
                $ownedIds += $child.Id
                $ownedIds += @(ChildProcesses $child | ForEach-Object Id)
            }
            foreach ($listener in $listeners) {
                if ($listener.OwningProcess -notin $ownedIds) {
                    throw "Port $($service.Port) koristi drugi proces."
                }
                if ($listener.OwningProcess -ne $rootProcess.Id) {
                    $worker = Get-Process -Id $listener.OwningProcess
                    $script:records.Add((ProcessRecord $worker))
                    SaveState
                }
            }
            if ($listeners.Count) { return }
        }
    }
    throw "$($service.Name) nije spreman. Pogledaj logove u $logFolder."
}

function ShowAddresses {
    Write-Host ''
    Write-Host 'Student    http://localhost:5173/'
    Write-Host 'Kompanija  http://localhost:8081/company-web/'
    Write-Host 'Fakultet   http://localhost:8081/faculty-web/'
    Write-Host 'RSS        http://localhost:8082/api/rss'
    Write-Host ''
    Write-Host 'Na svakom portalu klikni Popuni podatke za odbranu, pa Prijava.'
}

function TestDefenseReady {
    $checks = @(
        @{ Url = 'http://127.0.0.1:8082/api/status'; Pattern = '"status"\s*:\s*"UP"' },
        @{ Url = 'http://127.0.0.1:8081/company-web/login'; Pattern = 'Studentske prakse / Kompanija' },
        @{ Url = 'http://127.0.0.1:8081/faculty-web/login'; Pattern = 'Studentske prakse / Fakultet' },
        @{ Url = 'http://127.0.0.1:5173/'; Pattern = '/src/main\.jsx' }
    )
    foreach ($check in $checks) {
        try {
            $response = Invoke-WebRequest -Uri $check.Url -UseBasicParsing -TimeoutSec 3
            if ($response.StatusCode -ne 200 -or $response.Content -notmatch $check.Pattern) { return $false }
        } catch { return $false }
    }
    return $true
}

$lockFile = Join-Path $runtime 'control.lock'
try {
    $lock = [IO.File]::Open($lockFile, 'OpenOrCreate', 'ReadWrite', 'None')
} catch [IO.IOException] {
    throw 'Pokretanje ili zaustavljanje demonstracije vec je u toku.'
}

try {
    $previous = @()
    if (Test-Path -LiteralPath $stateFile) {
        $savedRecords = Get-Content -LiteralPath $stateFile -Raw | ConvertFrom-Json
        $previous = @($savedRecords)
    }
    if ($Action -eq 'Stop') {
        if (-not $previous.Count) {
            Write-Host 'Nema evidentiranih procesa koje ova skripta moze zaustaviti.'
            return
        }
        StopDefense $previous
        Write-Host 'Procesi koje je pokrenula ova skripta su zaustavljeni.'
        return
    }
    if (TestDefenseReady) {
        Write-Host 'Demonstracija je vec pokrenuta.'
        ShowAddresses
        return
    }
    if ($previous.Count) { StopDefense $previous }

    foreach ($service in $services) {
        if (Get-NetTCPConnection -LocalPort $service.Port -State Listen -ErrorAction SilentlyContinue) {
            throw "Port $($service.Port) vec koristi proces izvan ove skripte. Nista nije zaustavljeno."
        }
    }
    if (-not (Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue)) {
        throw 'MySQL na portu 3306 nije pokrenut. Pokreni postojeci MySQL servis pa ponovi.'
    }

    $java = (Get-Command java.exe).Source
    $node = (Get-Command node.exe).Source
    $backendPackage = Get-ChildItem -LiteralPath (Join-Path $project 'backend/target') -Filter 'backend-0.0.1*.jar' -File |
        Where-Object { $_.Name -in @('backend-0.0.1.jar', 'backend-0.0.1-next.jar') } |
        Sort-Object LastWriteTimeUtc -Descending | Select-Object -First 1
    if (-not $backendPackage) { throw 'Nedostaje paket backenda. Prvo izgradi backend prema README-u.' }
    foreach ($file in @('company-web/target/company-web.war',
            'faculty-web/target/faculty-web.war', 'student-web/node_modules/vite/bin/vite.js')) {
        if (-not (Test-Path -LiteralPath (Join-Path $project $file) -PathType Leaf)) {
            throw "Nedostaje $file. Prvo pripremi aplikacije prema README-u."
        }
    }

    New-Item -ItemType Directory -Path $logFolder -Force | Out-Null
    $runtimeJar = Join-Path $runtime 'backend-runtime.jar'
    Copy-Item -LiteralPath $backendPackage.FullName -Destination $runtimeJar -Force
    $script:records = [Collections.Generic.List[object]]::new()
    try {
        Write-Host 'Pokrecem backend...'
        $backend = StartTrackedProcess $services[0] $java @('-jar', ('"' + $runtimeJar + '"'),
            '--server.port=8082', '--app.demo.seed-enabled=false') (Join-Path $project 'backend')
        WaitForService $services[0] $backend

        Write-Host 'Pokrecem kompanijski i fakultetski portal...'
        $portalsScript = Join-Path $PSScriptRoot 'start-defense-portals.ps1'
        $tomcatConfig = & $portalsScript -PrepareOnly
        $catalina = Join-Path $env:CATALINA_HOME 'bin/catalina.bat'
        $catalinaCommand = '""' + $catalina + '" run -config "' + $tomcatConfig + '""'
        $tomcat = StartTrackedProcess $services[1] $env:ComSpec @('/d', '/s', '/c', $catalinaCommand) $project
        WaitForService $services[1] $tomcat
        $faculty = Invoke-WebRequest -UseBasicParsing -Uri 'http://127.0.0.1:8081/faculty-web/login' -TimeoutSec 10
        if ($faculty.StatusCode -ne 200) { throw 'Fakultetski portal nije spreman.' }

        Write-Host 'Pokrecem studentski portal...'
        $env:VITE_API_BASE_URL = 'http://localhost:8082'
        $env:VITE_PRAKSE_DEMO_LOGIN = 'true'
        $react = StartTrackedProcess $services[2] $node @('node_modules/vite/bin/vite.js', '--host', '127.0.0.1', '--strictPort') (Join-Path $project 'student-web')
        WaitForService $services[2] $react
        ShowAddresses
    } catch {
        StopDefense $script:records.ToArray()
        throw
    }
} finally {
    $lock.Dispose()
}
