$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = [Text.UTF8Encoding]::new($false)
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$managerType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager,Windows.Media.Control,ContentType=WindowsRuntime]
$mediaType = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties,Windows.Media.Control,ContentType=WindowsRuntime]
$streamType = [Windows.Storage.Streams.IRandomAccessStreamWithContentType,Windows.Storage.Streams,ContentType=WindowsRuntime]
$readerType = [Windows.Storage.Streams.DataReader,Windows.Storage.Streams,ContentType=WindowsRuntime]
$asTask = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
    $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and
    $_.GetGenericArguments().Count -eq 1 -and $_.GetParameters().Count -eq 1 -and
    $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
} | Select-Object -First 1
function Await($operation, $type) {
    $task = $asTask.MakeGenericMethod($type).Invoke($null, @($operation))
    $task.Wait()
    return ,$task.Result
}
$manager = Await ($managerType::RequestAsync()) $managerType
$session = $manager.GetCurrentSession()
$requestedApp = $env:ICE_MEDIA_APP
$action = $env:ICE_MEDIA_ACTION
if ($action) {
    $session = @($manager.GetSessions() | Where-Object { $_.SourceAppUserModelId -eq $requestedApp }) | Select-Object -First 1
} else {
foreach ($candidate in $manager.GetSessions()) {
    if ($candidate.GetPlaybackInfo().PlaybackStatus.ToString() -ne 'Playing') { continue }
    if ($null -eq $session -or $session.GetPlaybackInfo().PlaybackStatus.ToString() -ne 'Playing') { $session = $candidate }
    if ($candidate.SourceAppUserModelId -match 'Yandex|Яндекс') { $session = $candidate; break }
}
}
if ($null -eq $session) {
    if ($action) { 'ICE_ACTION:false'; exit 0 }
    'ICE_MEDIA:' + (@{title='Нет активного трека';artist='';state=''} | ConvertTo-Json -Compress)
    'ICE_COVER:'
    exit 0
}
$media = Await ($session.TryGetMediaPropertiesAsync()) $mediaType
$info = $session.GetPlaybackInfo()
$timeline = $session.GetTimelineProperties()
$controls = $info.Controls
if ($action) {
    $ok = $false
    switch ($action) {
        'previous' { if ($controls.IsPreviousEnabled) { $ok = Await ($session.TrySkipPreviousAsync()) ([bool]) } }
        'next' { if ($controls.IsNextEnabled) { $ok = Await ($session.TrySkipNextAsync()) ([bool]) } }
        'toggle' { if ($controls.IsPlayPauseToggleEnabled) { $ok = Await ($session.TryTogglePlayPauseAsync()) ([bool]) } elseif ($info.PlaybackStatus.ToString() -eq 'Playing' -and $controls.IsPauseEnabled) { $ok = Await ($session.TryPauseAsync()) ([bool]) } elseif ($controls.IsPlayEnabled) { $ok = Await ($session.TryPlayAsync()) ([bool]) } }
        'seek' {
            if ($controls.IsPlaybackPositionEnabled -and $media.Title -eq $env:ICE_MEDIA_TITLE -and $media.Artist -eq $env:ICE_MEDIA_ARTIST) {
                $target = [long]$env:ICE_MEDIA_POSITION
                $target = [Math]::Max($timeline.MinSeekTime.Ticks,[Math]::Min($timeline.MaxSeekTime.Ticks,$target))
                $ok = Await ($session.TryChangePlaybackPositionAsync($target)) ([bool])
            }
        }
    }
    'ICE_ACTION:' + $ok.ToString().ToLowerInvariant()
    exit 0
}
$position = $timeline.Position.TotalMilliseconds
if ($info.PlaybackStatus.ToString() -eq 'Playing') {
    $elapsed = ([DateTimeOffset]::UtcNow - $timeline.LastUpdatedTime).TotalMilliseconds
    if ($elapsed -ge 0 -and $elapsed -lt 86400000) {
        $rate = 1.0
        if ($null -ne $info.PlaybackRate) { $rate = [double]$info.PlaybackRate }
        $position += $elapsed * $rate
    }
}
'ICE_MEDIA:' + (@{ title=[string]$media.Title; artist=[string]$media.Artist; album=[string]$media.AlbumTitle; app=[string]$session.SourceAppUserModelId; state=$info.PlaybackStatus.ToString(); position=[long]$position; start=[long]$timeline.StartTime.TotalMilliseconds; end=[long]$timeline.EndTime.TotalMilliseconds; seek=[bool]$controls.IsPlaybackPositionEnabled; previous=[bool]$controls.IsPreviousEnabled; next=[bool]$controls.IsNextEnabled; toggle=[bool]($controls.IsPlayPauseToggleEnabled -or $controls.IsPauseEnabled -or $controls.IsPlayEnabled) } | ConvertTo-Json -Compress)
# Convert a native Windows thumbnail to a bounded PNG when possible. The raw bytes
# remain a fallback for codecs that GDI+ cannot handle.
function Convert-Cover([byte[]]$bytes) {
    try {
        Add-Type -AssemblyName System.Drawing
        $source = [IO.MemoryStream]::new($bytes)
        try {
            $image = [Drawing.Image]::FromStream($source, $true, $true)
            try {
                if ($image.Width -lt 1 -or $image.Height -lt 1 -or $image.Width -gt 8192 -or $image.Height -gt 8192) { throw 'Invalid image dimensions' }
                $bitmap = [Drawing.Bitmap]::new(256,256)
                try {
                    $g = [Drawing.Graphics]::FromImage($bitmap)
                    try {
                        $g.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
                        $side = [Math]::Min($image.Width,$image.Height)
                        $x = [int](($image.Width-$side)/2)
                        $y = [int](($image.Height-$side)/2)
                        $g.DrawImage($image,[Drawing.Rectangle]::new(0,0,256,256),[Drawing.Rectangle]::new($x,$y,$side,$side),[Drawing.GraphicsUnit]::Pixel)
                    } finally { $g.Dispose() }
                    $png = [IO.MemoryStream]::new()
                    try { $bitmap.Save($png,[Drawing.Imaging.ImageFormat]::Png); return [Convert]::ToBase64String($png.ToArray()) }
                    finally { $png.Dispose() }
                } finally { $bitmap.Dispose() }
            } finally { $image.Dispose() }
        } finally { $source.Dispose() }
    } catch { return [Convert]::ToBase64String($bytes) }
}
function Get-Cover($thumbnail) {
    if ($null -eq $thumbnail) { return '' }
    $stream = Await ($thumbnail.OpenReadAsync()) $streamType
    try {
        $size = [long]$stream.Size
        if ($size -le 0 -or $size -gt 24000000) { throw 'Invalid thumbnail size' }
        $bytes = $null
        # The .NET wrapper is the most reliable route for IRandomAccessStream.
        try {
            $net = [System.IO.WindowsRuntimeStreamExtensions]::AsStream($stream)
            try {
                $buffer = [IO.MemoryStream]::new()
                try { $net.CopyTo($buffer); if ($buffer.Length -ne $size) { throw 'Incomplete thumbnail' }; $bytes = $buffer.ToArray() }
                finally { $buffer.Dispose() }
            } finally { $net.Dispose() }
        } catch {
            # Open a fresh WinRT stream if the first wrapper consumed or closed it.
            try { $stream.Dispose() } catch {}
            $stream = Await ($thumbnail.OpenReadAsync()) $streamType
            $inputStream = $stream.GetInputStreamAt(0)
            try {
                $reader = $readerType::new($inputStream)
                try {
                    $loaded = Await ($reader.LoadAsync([uint32]$size)) ([uint32])
                    if ($loaded -ne $size) { throw 'Incomplete thumbnail' }
                    $bytes = [byte[]]::new([int]$loaded)
                    $reader.ReadBytes($bytes)
                } finally { $reader.Dispose() }
            } finally { try { $inputStream.Dispose() } catch {} }
        }
        if ($null -eq $bytes -or $bytes.Length -eq 0) { return '' }
        return (Convert-Cover $bytes)
    } finally { try { $stream.Dispose() } catch {} }
}
$cover = ''
# Thumbnail metadata often arrives separately from the title on a track change.
# Retry the current session with freshly retrieved properties, and allow another
# session (including the same app) only when its track metadata matches.
function Same-Track($other) {
    return ($null -ne $other -and $other.Title -eq $media.Title -and $other.Artist -eq $media.Artist -and
        (-not $other.AlbumTitle -or -not $media.AlbumTitle -or $other.AlbumTitle -eq $media.AlbumTitle))
}
try { $cover = Get-Cover $media.Thumbnail } catch { 'ICE_COVER_ERROR:' + $_.Exception.Message }
if (-not $cover -and $media.Title) {
    foreach ($delay in @(150,400)) {
        Start-Sleep -Milliseconds $delay
        try {
            $fresh = Await ($session.TryGetMediaPropertiesAsync()) $mediaType
            if (-not (Same-Track $fresh)) { break }
            if ($fresh.Thumbnail) { $cover = Get-Cover $fresh.Thumbnail }
            if ($cover) { break }
        } catch { 'ICE_COVER_ERROR:' + $_.Exception.Message }
    }
}
if (-not $cover -and $media.Title) {
    foreach ($candidate in $manager.GetSessions()) {
        try {
            $other = Await ($candidate.TryGetMediaPropertiesAsync()) $mediaType
            if ((Same-Track $other) -and $other.Thumbnail) {
                $cover = Get-Cover $other.Thumbnail
                if ($cover) { break }
            }
        } catch {}
    }
}
if (-not $cover) { 'ICE_COVER_ERROR:No thumbnail supplied by media session' }
'ICE_COVER:' + $cover
