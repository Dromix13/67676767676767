package hu.lyricshud;

import net.fabricmc.loader.api.FabricLoader;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Windows médiavezérlőből (SMTC) olvassa ki, mi szól a gépen: Spotify, vagy ha az nincs, az aktuális média. */
public class NowPlaying {
    private static final String SCRIPT = """
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
Add-Type -AssemblyName System.Runtime.WindowsRuntime
$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await($op, $type) { $t = $asTask.MakeGenericMethod($type).Invoke($null, @($op)); $t.Wait(-1) | Out-Null; $t.Result }
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType=WindowsRuntime]
[void][Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType=WindowsRuntime]
$mgr = Await ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager]::RequestAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager])
$inv = [Globalization.CultureInfo]::InvariantCulture
while ($true) {
  try {
    $s = $mgr.GetSessions() | Where-Object { $_.SourceAppUserModelId -like '*Spotify*' } | Select-Object -First 1
    if ($null -eq $s) { $s = $mgr.GetCurrentSession() }
    if ($null -eq $s) { Write-Output 'NONE' }
    else {
      $p = Await ($s.TryGetMediaPropertiesAsync()) ([Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties])
      $tl = $s.GetTimelineProperties()
      $st = $s.GetPlaybackInfo().PlaybackStatus.ToString()
      $pos = $tl.Position.TotalSeconds
      if ($st -eq 'Playing') { $pos += ([DateTimeOffset]::Now - $tl.LastUpdatedTime).TotalSeconds }
      $dur = $tl.EndTime.TotalSeconds
      Write-Output ($st + "`t" + $p.Title + "`t" + $p.Artist + "`t" + $pos.ToString($inv) + "`t" + $dur.ToString($inv))
    }
  } catch { Write-Output 'NONE' }
  Start-Sleep -Milliseconds 400
}
""";

    private static Process process;

    public static void start() {
        if (!System.getProperty("os.name", "").toLowerCase().contains("win")) {
            System.out.println("[LyricsHUD] Ez a verzió csak Windowson tudja kiolvasni a zenét.");
            return;
        }
        Thread t = new Thread(NowPlaying::run, "LyricsHUD-NowPlaying");
        t.setDaemon(true);
        t.start();
    }

    private static void run() {
        try {
            Path dir = FabricLoader.getInstance().getConfigDir().resolve("lyricshud");
            Files.createDirectories(dir);
            Path script = dir.resolve("nowplaying.ps1");
            Files.writeString(script, SCRIPT, StandardCharsets.UTF_8);

            ProcessBuilder pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass",
                    "-File", script.toString());
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            process = pb.start();
            Runtime.getRuntime().addShutdownHook(new Thread(() -> { if (process != null) process.destroyForcibly(); }));

            try (BufferedReader r = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    line = line.replace("\uFEFF", "");
                    String[] p = line.split("\t", -1);
                    if (p.length >= 5) {
                        try {
                            LyricsManager.update(p[0], p[1].trim(), p[2].trim(),
                                    Double.parseDouble(p[3]), Double.parseDouble(p[4]));
                        } catch (NumberFormatException ignored) { }
                    } else {
                        LyricsManager.clear();
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
