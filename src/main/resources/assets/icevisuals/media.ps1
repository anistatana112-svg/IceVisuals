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
'ICE_MEDIA:' + (@{ title=[string]$media.Title; artist=[string]$media.Artist; app=[string]$session.SourceAppUserModelId; state=$info.PlaybackStatus.ToString(); position=[long]$position; start=[long]$timeline.StartTime.TotalMilliseconds; end=[long]$timeline.EndTime.TotalMilliseconds; seek=[bool]$controls.IsPlaybackPositionEnabled; previous=[bool]$controls.IsPreviousEnabled; next=[bool]$controls.IsNextEnabled; toggle=[bool]($controls.IsPlayPauseToggleEnabled -or $controls.IsPauseEnabled -or $controls.IsPlayEnabled) } | ConvertTo-Json -Compress)
$cover = ''
if ($media.Thumbnail) {
    try {
        $stream = Await ($media.Thumbnail.OpenReadAsync()) $streamType
        try {
            $size = [long]$stream.Size
            if ($size -le 0 -or $size -gt 24000000) { throw 'Invalid thumbnail size' }
            try {
                # Read directly from the WinRT stream, avoiding System.Drawing and image codecs in PowerShell.
                $inputStream = $stream.GetInputStreamAt(0)
                $reader = $readerType::new($inputStream)
                try {
                    $loaded = Await ($reader.LoadAsync([uint32]$size)) ([uint32])
                    if ($loaded -ne $size) { throw 'Incomplete thumbnail' }
                    $bytes = New-Object byte[] ([int]$loaded)
                    $reader.ReadBytes($bytes)
                    $cover = [Convert]::ToBase64String($bytes)
                } finally { $reader.Dispose() }
            } catch {
                $net = [System.IO.WindowsRuntimeStreamExtensions]::AsStreamForRead($stream.GetInputStreamAt(0))
                try {
                    $buffer = [IO.MemoryStream]::new()
                    try {
                        $net.CopyTo($buffer)
                        if ($buffer.Length -ne $size) { throw 'Incomplete thumbnail' }
                        $cover = [Convert]::ToBase64String($buffer.ToArray())
                    } finally { $buffer.Dispose() }
                } finally { $net.Dispose() }
            }
        } finally { $stream.Dispose() }
    } catch { 'ICE_COVER_ERROR:' + $_.Exception.Message }
}
'ICE_COVER:' + $cover
