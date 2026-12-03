param(
    [ValidateSet('Start', 'Stop')][string]$Action = 'Start',
    [switch]$CheckOnly
)

$ErrorActionPreference = 'Stop'
if ($CheckOnly -and $Action -ne 'Start') { throw 'CheckOnly je dostupan samo za pokretanje.' }
$runtime = Join-Path $PSScriptRoot '../tmp/defense'
New-Item -ItemType Directory -Path $runtime -Force | Out-Null
$log = Join-Path $runtime 'desktop.log'
$desktopTitle = 'Studentske prakse'

function ShowMessage([string]$message, [System.Windows.Forms.MessageBoxIcon]$icon) {
    [System.Windows.Forms.MessageBox]::Show(
        $message, $desktopTitle, [System.Windows.Forms.MessageBoxButtons]::OK, $icon
    ) | Out-Null
}

Add-Type -AssemblyName System.Windows.Forms
try {
    $message = & (Join-Path $PSScriptRoot 'defense.ps1') -Action $Action 6>&1
    $message | Set-Content -LiteralPath $log -Encoding UTF8
    if ($Action -eq 'Stop') {
        $text = if ([string]$message -match 'Nema evidentiranih procesa') {
            'Nema procesa koje je ova skripta pokrenula za demonstraciju.'
        } else {
            'Projektne aplikacije su zaustavljene.'
        }
        if (-not $CheckOnly) { ShowMessage $text 'Information' }
        return
    }

    $portalUrls = @(
        'http://localhost:5173/',
        'http://localhost:8081/company-web/',
        'http://localhost:8081/faculty-web/'
    )
    if ($CheckOnly) {
        $portalUrls
        return
    }
    foreach ($url in $portalUrls) {
        $browser = [Diagnostics.ProcessStartInfo]::new($url)
        $browser.UseShellExecute = $true
        [Diagnostics.Process]::Start($browser) | Out-Null
    }
} catch {
    $_ | Out-String | Set-Content -LiteralPath $log -Encoding UTF8
    if ($CheckOnly) { throw }
    $reason = $_.Exception.Message
    $hint = switch -Regex ($reason) {
        '^MySQL' { 'Pokreni lokalni MySQL servis, pa klikni ponovo.'; break }
        '^Port (8081|8082|5173)' { 'Jedan od lokalnih portova je zauzet. Obrati paznju koji je broj naveden u zapisniku.'; break }
        'vec je u toku' { 'Pokretanje je vec u toku. Sacekaj trenutak.'; break }
        '^Nedostaje' { 'Nedostaje izgradjena aplikacija ili zavisnost. Pripremi projekat prema README-u.'; break }
        default { 'Postupak nije zavrsen. Detalji su u zapisniku.' }
    }
    ShowMessage "$hint`r`n`r`n$((Resolve-Path -LiteralPath $log).Path)" 'Error'
    exit 1
}
