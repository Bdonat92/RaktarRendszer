#Requires -Version 5.1
param(
    [string]$Source = '',
    [string]$Dest = 'c:\bizt_mentes',
    [int]$MaxKb = 800,
    [switch]$NoRecurse
)

Add-Type -AssemblyName System.Drawing

$MaxBytes = $MaxKb * 1024
$ImageExts = @('.jpg', '.jpeg', '.png', '.gif', '.bmp', '.webp', '.tif', '.tiff', '.ico', '.heic', '.raw')
$LogFile = Join-Path $Dest '_copy_log.txt'
$ErrorLog = Join-Path $Dest '_copy_errors.txt'

$script:Processed = 0
$script:ImagesCompressed = 0
$script:ImagesCopiedAsIs = 0
$script:FilesCopied = 0
$script:Skipped = 0
$script:Errors = 0

function Write-Log([string]$Message) {
    $line = "$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss') [$Source] $Message"
    Add-Content -Path $LogFile -Value $line -Encoding UTF8
}

function Get-JpegCodec {
    [System.Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() |
        Where-Object { $_.MimeType -eq 'image/jpeg' } |
        Select-Object -First 1
}

function Save-JpegToStream([System.Drawing.Image]$Image, [System.IO.MemoryStream]$Stream, [int]$Quality) {
    $encoder = Get-JpegCodec
    if (-not $encoder) {
        throw 'JPEG encoder not found'
    }
    $encoderParams = New-Object System.Drawing.Imaging.EncoderParameters(1)
    $encoderParams.Param[0] = New-Object System.Drawing.Imaging.EncoderParameter(
        [System.Drawing.Imaging.Encoder]::Quality,
        [long]$Quality
    )
    $Image.Save($Stream, $encoder, $encoderParams)
}

function Get-JpegBytes([System.Drawing.Image]$Image, [int]$Quality) {
    $stream = New-Object System.IO.MemoryStream
    try {
        Save-JpegToStream -Image $Image -Stream $stream -Quality $Quality
        return ,@([byte[]]$stream.ToArray(), [int]$stream.Length)
    }
    finally {
        $stream.Dispose()
    }
}

function Find-BestJpeg([System.Drawing.Image]$Frame) {
    $low = 10
    $high = 92
    $bestBytes = $null
    $bestQuality = 10

    while ($low -le $high) {
        $mid = [int][Math]::Floor(($low + $high) / 2)
        $result = Get-JpegBytes -Image $Frame -Quality $mid
        $bytes = $result[0]
        $size = $result[1]

        if ($size -le $MaxBytes) {
            $bestBytes = $bytes
            $bestQuality = $mid
            $low = $mid + 1
        }
        else {
            $high = $mid - 1
        }
    }

    if ($bestBytes) {
        return @{
            Bytes = $bestBytes
            Quality = $bestQuality
            Size = $bestBytes.Length
        }
    }

    $fallback = Get-JpegBytes -Image $Frame -Quality 10
    return @{
        Bytes = $fallback[0]
        Quality = 10
        Size = $fallback[1]
    }
}

function Convert-ToBitmap([System.Drawing.Image]$Image) {
    if ($Image -is [System.Drawing.Bitmap]) {
        return [System.Drawing.Bitmap]$Image
    }

    $bitmap = New-Object System.Drawing.Bitmap($Image.Width, $Image.Height)
    $graphics = [System.Drawing.Graphics]::FromImage($bitmap)
    try {
        $graphics.Clear([System.Drawing.Color]::White)
        $graphics.DrawImage($Image, 0, 0, $Image.Width, $Image.Height)
    }
    finally {
        $graphics.Dispose()
    }
    return $bitmap
}

function Compress-ImageFile([string]$SourcePath, [string]$DestPath, [long]$SourceLength) {
    $image = $null
    $working = $null

    try {
        $image = [System.Drawing.Image]::FromFile($SourcePath)
        $working = Convert-ToBitmap $image

        $scale = 1.0
        if ($SourceLength -gt $MaxBytes) {
            $ratio = [Math]::Sqrt([double]$MaxBytes / [double]$SourceLength)
            $scale = [Math]::Min(1.0, [Math]::Max(0.25, $ratio * 1.15))
        }

        while ($true) {
            $width = [Math]::Max(1, [int][Math]::Round($working.Width * $scale))
            $height = [Math]::Max(1, [int][Math]::Round($working.Height * $scale))

            $resized = $null
            $resizedGraphics = $null
            $frame = $null

            try {
                if ($width -ne $working.Width -or $height -ne $working.Height) {
                    $resized = New-Object System.Drawing.Bitmap($width, $height)
                    $resizedGraphics = [System.Drawing.Graphics]::FromImage($resized)
                    $resizedGraphics.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                    $resizedGraphics.DrawImage($working, 0, 0, $width, $height)
                    $frame = $resized
                }
                else {
                    $frame = $working
                }

                $best = Find-BestJpeg -Frame $frame
                if ($best.Size -le $MaxBytes) {
                    [System.IO.File]::WriteAllBytes($DestPath, $best.Bytes)
                    return
                }

                if ($scale -le 0.25) {
                    [System.IO.File]::WriteAllBytes($DestPath, $best.Bytes)
                    return
                }

                $scale *= 0.82
            }
            finally {
                if ($resizedGraphics) { $resizedGraphics.Dispose() }
                if ($resized) { $resized.Dispose() }
            }
        }
    }
    finally {
        if ($working -and $working -ne $image) { $working.Dispose() }
        if ($image) { $image.Dispose() }
    }
}

function Get-DestinationImagePath([string]$RelativePath) {
    $dir = Split-Path $RelativePath -Parent
    $name = [System.IO.Path]::GetFileNameWithoutExtension($RelativePath)
    $newName = "$name.jpg"
    if ([string]::IsNullOrEmpty($dir)) {
        return $newName
    }
    return Join-Path $dir $newName
}

if ([string]::IsNullOrWhiteSpace($Source) -or -not (Test-Path -LiteralPath $Source)) {
    $resolved = Get-ChildItem -Path 'D:\' -Directory -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -like 'Priv*_dolgaim' } |
        Select-Object -First 1
    if ($resolved) {
        $Source = $resolved.FullName
    }
    elseif ([string]::IsNullOrWhiteSpace($Source)) {
        throw 'Source folder not found on D:\ (expected Priv*_dolgaim)'
    }
    else {
        throw "Source folder not found: $Source"
    }
}

New-Item -ItemType Directory -Path $Dest -Force | Out-Null
Write-Log "Started copy to $Dest (max ${MaxKb} KB per image)"

$files = if ($NoRecurse) {
    Get-ChildItem -LiteralPath $Source -File
}
else {
    Get-ChildItem -LiteralPath $Source -Recurse -File
}
$total = $files.Count
Write-Log "Found $total files"

foreach ($file in $files) {
    $script:Processed++
    $relative = $file.FullName.Substring($Source.Length).TrimStart('\')
    $ext = $file.Extension.ToLowerInvariant()

    try {
        if ($ImageExts -contains $ext) {
            $isJpeg = ($ext -eq '.jpg' -or $ext -eq '.jpeg')
            if ($isJpeg -and $file.Length -le $MaxBytes) {
                $relativeOut = $relative
                if ($ext -eq '.jpeg') {
                    $relativeOut = [System.IO.Path]::ChangeExtension($relative, '.jpg')
                }
            }
            else {
                $relativeOut = if ($isJpeg) {
                    if ($ext -eq '.jpeg') { [System.IO.Path]::ChangeExtension($relative, '.jpg') } else { $relative }
                }
                else {
                    Get-DestinationImagePath $relative
                }
            }

            $destPath = Join-Path $Dest $relativeOut
            if (Test-Path -LiteralPath $destPath) {
                $script:Skipped++
                continue
            }

            $destDir = Split-Path $destPath -Parent
            if (-not (Test-Path $destDir)) {
                New-Item -ItemType Directory -Path $destDir -Force | Out-Null
            }

            if ($isJpeg -and $file.Length -le $MaxBytes) {
                Copy-Item -LiteralPath $file.FullName -Destination $destPath -Force
                $script:ImagesCopiedAsIs++
            }
            else {
                Compress-ImageFile -SourcePath $file.FullName -DestPath $destPath -SourceLength $file.Length
                $script:ImagesCompressed++
            }

            if ($script:Processed % 500 -eq 0) {
                Write-Log "Progress: $script:Processed / $total (compressed: $script:ImagesCompressed, as-is: $script:ImagesCopiedAsIs, copied: $script:FilesCopied, skipped: $script:Skipped, errors: $script:Errors)"
            }
        }
        else {
            $destPath = Join-Path $Dest $relative
            if (Test-Path -LiteralPath $destPath) {
                $script:Skipped++
                continue
            }

            $destDir = Split-Path $destPath -Parent
            if (-not (Test-Path $destDir)) {
                New-Item -ItemType Directory -Path $destDir -Force | Out-Null
            }
            Copy-Item -LiteralPath $file.FullName -Destination $destPath -Force
            $script:FilesCopied++
        }
    }
    catch {
        $script:Errors++
        $msg = "ERROR [$relative]: $($_.Exception.Message)"
        Add-Content -Path $ErrorLog -Value $msg -Encoding UTF8
        Write-Log $msg

        try {
            $destPath = Join-Path $Dest $relative
            $destDir = Split-Path $destPath -Parent
            if (-not (Test-Path $destDir)) {
                New-Item -ItemType Directory -Path $destDir -Force | Out-Null
            }
            if (-not (Test-Path -LiteralPath $destPath)) {
                Copy-Item -LiteralPath $file.FullName -Destination $destPath -Force
                Write-Log "Fallback copy without compression: $relative"
            }
        }
        catch {
            Add-Content -Path $ErrorLog -Value "FALLBACK FAILED [$relative]: $($_.Exception.Message)" -Encoding UTF8
        }
    }
}

Write-Log "Finished. Processed=$script:Processed Compressed=$script:ImagesCompressed AsIs=$script:ImagesCopiedAsIs Copied=$script:FilesCopied Skipped=$script:Skipped Errors=$script:Errors"
Write-Host "Done. Processed=$script:Processed Compressed=$script:ImagesCompressed AsIs=$script:ImagesCopiedAsIs Copied=$script:FilesCopied Skipped=$script:Skipped Errors=$script:Errors"
Write-Host "Log: $LogFile"
