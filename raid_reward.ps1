# Prérequis : module ImportExcel
# Install-Module ImportExcel -Scope CurrentUser -Force

$ErrorActionPreference = "Stop"

$projectRoot = (Get-Location).Path
$inputDir = Join-Path $projectRoot "common\src\main\generated\data\cobblemonraiddens\loot_table\raid\tier"
$outputPath = Join-Path $projectRoot "raid_reward.xlsx"

# ---------------------------
# Load FR translations
# ---------------------------
$translations = @{}

function Merge-Translations($map) {
  foreach ($k in $map.Keys) {
    if (-not $translations.ContainsKey($k)) {
      $translations[$k] = $map[$k]
    }
  }
}

# Local resources
$localLangPath = Join-Path $projectRoot "common\src\main\resources\assets"
Get-ChildItem -Recurse -Path $localLangPath -Filter "fr_fr.json" -ErrorAction SilentlyContinue | ForEach-Object {
  try {
    $map = Get-Content -Raw $_.FullName | ConvertFrom-Json
    Merge-Translations $map
  } catch {}
}

# Gradle cache jars (peut prendre un peu de temps)
$gradleJarRoot = Join-Path $env:USERPROFILE ".gradle\caches\modules-2\files-2.1"
if (Test-Path $gradleJarRoot) {
  Add-Type -AssemblyName System.IO.Compression.FileSystem
  Get-ChildItem -Recurse -Path $gradleJarRoot -Filter "*.jar" -ErrorAction SilentlyContinue | ForEach-Object {
    try {
      $zip = [System.IO.Compression.ZipFile]::OpenRead($_.FullName)
      foreach ($entry in $zip.Entries) {
        if ($entry.FullName -match "^assets/[^/]+/lang/fr_fr.json$") {
          $reader = New-Object System.IO.StreamReader($entry.Open())
          $json = $reader.ReadToEnd()
          $reader.Close()
          $map = $json | ConvertFrom-Json
          Merge-Translations $map
        }
      }
      $zip.Dispose()
    } catch {}
  }
}

function Get-ItemFrName {
  param([string]$itemId)

  if ([string]::IsNullOrWhiteSpace($itemId)) { return "" }
  $parts = $itemId.Split(":", 2)
  if ($parts.Count -ne 2) { return $itemId }

  $ns = $parts[0]
  $path = $parts[1].Replace("/", ".")

  $keys = @(
    "item.$ns.$path",
    "block.$ns.$path"
  )

  foreach ($k in $keys) {
    if ($translations.ContainsKey($k)) {
      return $translations[$k]
    }
  }

  return $itemId
}

# ---------------------------
# Loot parsing
# ---------------------------
function Get-LootRows {
  param([string]$jsonPath)

  $json = Get-Content -Raw -Path $jsonPath | ConvertFrom-Json
  $rows = @()

  foreach ($pool in $json.pools) {
    foreach ($entry in $pool.entries) {
      $itemId = $entry.name
      $chance = $null
      $min = $null
      $max = $null

      if ($entry.functions) {
        foreach ($fn in $entry.functions) {
          if ($fn.function -eq "minecraft:set_count") {
            if ($fn.count.PSObject.Properties.Name -contains "min") {
              $min = $fn.count.min
              $max = $fn.count.max
            } else {
              $min = $fn.count
              $max = $fn.count
            }
          }
          if ($fn.function -eq "minecraft:set_probability") {
            $chance = [math]::Round($fn.probability * 100, 2)
          }
        }
      }

      if ($chance -eq $null -and $entry.weight -ne $null -and $pool.rolls -ne $null) {
        $totalWeight = ($pool.entries | Measure-Object -Property weight -Sum).Sum
        if ($totalWeight -gt 0) {
          $chance = [math]::Round(($entry.weight / $totalWeight) * 100, 2)
        }
      }

      $rows += [pscustomobject]@{
        Item     = $itemId
        "Item FR" = (Get-ItemFrName $itemId)
        "Chance %" = $chance
        Min      = $min
        Max      = $max
      }
    }
  }

  return $rows
}

# ---------------------------
# Export Excel
# ---------------------------
if (Test-Path $outputPath) { Remove-Item $outputPath -Force }

$tierOrder = @(
  @{ Base="tier_one";   Sheet="T1" },
  @{ Base="tier_two";   Sheet="T2" },
  @{ Base="tier_three"; Sheet="T3" },
  @{ Base="tier_four";  Sheet="T4" },
  @{ Base="tier_five";  Sheet="T5" },
  @{ Base="tier_six";   Sheet="T6" },
  @{ Base="tier_seven"; Sheet="T7" }
)

foreach ($t in $tierOrder) {
  $file = Join-Path $inputDir ($t.Base + ".json")
  if (-not (Test-Path $file)) { continue }

  $rows = Get-LootRows -jsonPath $file
  $rows | Export-Excel -Path $outputPath -WorksheetName $t.Sheet -AutoSize -BoldTopRow -Append
}

Write-Host "Created: $outputPath"
