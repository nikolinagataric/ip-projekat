param([ValidatePattern('^[A-Za-z0-9][A-Za-z0-9_-]*$')][string]$ArchiveName = "IP-Projekat-$(Get-Date -Format 'yyyyMMdd-HHmmss')")

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath (Join-Path $PSScriptRoot '..')).Path
$files = [System.Collections.Generic.List[string]]::new()

function Add-SourceTree([string]$relativePath, [string[]]$extensions) {
    $directory = Join-Path $root $relativePath
    foreach ($item in Get-ChildItem -LiteralPath $directory -Force) {
        if ($item.Attributes -band [IO.FileAttributes]::ReparsePoint) {
            throw "Veza u predajnom stablu: $relativePath/$($item.Name)"
        }
        if ($item.Name -match '^\.|^(target|dist|node_modules|tmp|test-artifacts|logs|student-cv-photos)$') { continue }
        $path = "$relativePath/$($item.Name)"
        if ($item.PSIsContainer) { Add-SourceTree $path $extensions }
        elseif ($item.Extension -in $extensions) { $files.Add($path) }
    }
}

foreach ($file in @(
    '.gitignore', 'README.md', 'scripts/package-submission.ps1', 'scripts/start-defense-portals.ps1',
    'docs/model-podataka.md', 'docs/dijagram-baze.md', 'docs/prezentacioni-podaci.md',
    'docs/studenti-primjer.csv',
    'scripts/defense.ps1', 'scripts/defense-desktop.ps1', 'scripts/defense-desktop.vbs',
    'backend/pom.xml', 'backend/application-local.properties.example', 'backend/demo-data.sql',
    'backend/src/main/resources/application.properties',
    'backend/src/main/resources/fonts/NotoSans.ttf', 'backend/src/main/resources/fonts/OFL.txt',
    'backend/presentation-data/content.json', 'backend/presentation-data/load.ps1',
    'backend/presentation-data/PresentationData.java',
    'company-web/pom.xml', 'faculty-web/pom.xml',
    'student-web/.env.example', 'student-web/index.html', 'student-web/package.json',
    'student-web/package-lock.json', 'student-web/vite.config.js'
)) { $files.Add($file) }

foreach ($module in 'backend', 'company-web', 'faculty-web') {
    Add-SourceTree "$module/src" @('.java', '.jsp', '.jspf', '.css', '.js', '.xml', '.sql')
    if ($module -ne 'backend') {
        Add-SourceTree "$module/src/main/resources" @('.properties')
    }
}
Add-SourceTree 'student-web/src' @('.js', '.jsx', '.css')
Add-SourceTree 'student-web/scripts' @('.mjs')
Add-SourceTree 'backend/scripts' @('.mjs')

$sourcePaths = @($files | Sort-Object -Unique)
$secretPatterns = @(
    '-----BEGIN (?:[A-Z ]+ )?PRIVATE KEY-----',
    'AIza[0-9A-Za-z_-]{35}|gsk_[0-9A-Za-z_-]{20,}|(?:gh[pousr]_|github_pat_)[0-9A-Za-z_]{30,}|sk-(?:proj-)?[0-9A-Za-z_-]{24,}',
    '\$2[aby]\$\d{2}\$[./A-Za-z0-9]{53}',
    '(?im)^[ \t]*(?:DB_PASSWORD|GEMINI_API_KEY|GROQ_API_KEY|(?:app\.ai\.(?:gemini|groq)\.)?api[-_.]?key|spring\.datasource\.password)[ \t]*[:=][ \t]*(?!\$\{)[^\s#]'
)
foreach ($path in $sourcePaths) {
    $file = Get-Item -LiteralPath (Join-Path $root $path) -Force
    if ($file.PSIsContainer -or ($file.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw "Ocekivana je obicna datoteka: $path"
    }
    if ($file.Extension -eq '.ttf' -or $path -eq 'scripts/package-submission.ps1') { continue }
    $source = [IO.File]::ReadAllText($file.FullName)
    foreach ($pattern in $secretPatterns) {
        if ($source -match $pattern) { throw "Moguca tajna u predajnom fajlu: $path" }
    }
}

$destination = Join-Path $root 'predaja'
if (Test-Path -LiteralPath $destination) {
    $directory = Get-Item -LiteralPath $destination -Force
    if (-not $directory.PSIsContainer -or ($directory.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
        throw 'Odrediste predaja mora biti obican direktorij u projektu.'
    }
} else { New-Item -ItemType Directory -Path $destination | Out-Null }

Add-Type -AssemblyName System.IO.Compression.FileSystem
$zipPath = Join-Path $destination "$ArchiveName.zip"
$stream = [IO.File]::Open($zipPath, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
try {
    $archive = [IO.Compression.ZipArchive]::new($stream, [IO.Compression.ZipArchiveMode]::Create, $true)
    try {
        foreach ($path in $sourcePaths) {
            [IO.Compression.ZipFileExtensions]::CreateEntryFromFile(
                $archive, (Join-Path $root $path), $path, [IO.Compression.CompressionLevel]::Optimal
            ) | Out-Null
        }
    } finally { $archive.Dispose() }
} finally { $stream.Dispose() }

$archive = [IO.Compression.ZipFile]::OpenRead($zipPath)
try {
    $entries = @($archive.Entries | ForEach-Object FullName | Sort-Object)
    if ($entries.Count -ne $sourcePaths.Count -or (Compare-Object $sourcePaths $entries -CaseSensitive)) {
        throw 'Sadrzaj ZIP-a ne odgovara listi dozvoljenih datoteka.'
    }
} finally { $archive.Dispose() }
Write-Output "ZIP: $zipPath ($($sourcePaths.Count) datoteka)"
