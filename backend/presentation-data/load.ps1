param([switch]$VerifyOnly)
$ErrorActionPreference = 'Stop'
$backendDirectory = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$javaCommand = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java.exe' } else { (Get-Command java -ErrorAction Stop).Source }
$mavenRepository = Join-Path $env:USERPROFILE '.m2/repository'
$dependencies = @(
    'org/springframework/security/spring-security-crypto',
    'org/springframework/spring-jcl',
    'com/mysql/mysql-connector-j',
    'com/fasterxml/jackson/core/jackson-databind',
    'com/fasterxml/jackson/core/jackson-core',
    'com/fasterxml/jackson/core/jackson-annotations'
)
$jars = foreach ($dependency in $dependencies) {
    $jar = Get-ChildItem -LiteralPath (Join-Path $mavenRepository $dependency) -Filter '*.jar' -Recurse |
        Where-Object { $_.Name -notmatch '-(sources|javadoc|tests)\.jar$' } |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $jar) { throw "Nedostaje postojeca backend zavisnost: $dependency. Prvo izgradite backend." }
    $jar.FullName
}
Push-Location -LiteralPath $backendDirectory
try {
    $arguments = @('-Dfile.encoding=UTF-8', '-cp', ($jars -join ';'), 'presentation-data/PresentationData.java')
    if ($VerifyOnly) { $arguments += '--verify' }
    & $javaCommand @arguments
    if ($LASTEXITCODE -ne 0) { throw 'Priprema ili provjera prezentacionog skupa nije zavrsena.' }
} finally { Pop-Location }
