package hu.lyricshud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LyricsManager {
    private record Line(long ms, String text) {}

    private static final Pattern TS = Pattern.compile("\\[(\\d+):(\\d+(?:\\.\\d+)?)]");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    private static volatile List<Line> lines = List.of();
    private static volatile String trackKey = "";
    private static volatile String display = "";
    private static volatile boolean playing;
    private static volatile double posSec;
    private static volatile long posStamp;

    static void update(String status, String title, String artist, double pos, double dur) {
        playing = status.equals("Playing");
        posSec = pos;
        posStamp = System.currentTimeMillis();
        String key = artist + "|" + title;
        if (!key.equals(trackKey)) {
            trackKey = key;
            display = artist.isEmpty() ? title : artist + " - " + title;
            lines = List.of();
            if (!title.isEmpty()) fetchAsync(key, title, artist, dur);
        }
    }

    static void clear() {
        playing = false;
        trackKey = "";
        lines = List.of();
    }

    private static void fetchAsync(String key, String title, String artist, double dur) {
        Thread t = new Thread(() -> {
            try {
                String base = "https://lrclib.net/api/";
                String q = "artist_name=" + enc(artist) + "&track_name=" + enc(title);
                String synced = null;
                String body = get(base + "get?" + q + (dur > 0 ? "&duration=" + Math.round(dur) : ""));
                if (body != null) synced = syncedOf(JsonParser.parseString(body).getAsJsonObject());
                if (synced == null) {
                    body = get(base + "search?" + q);
                    if (body != null) {
                        JsonArray arr = JsonParser.parseString(body).getAsJsonArray();
                        for (JsonElement e : arr) {
                            synced = syncedOf(e.getAsJsonObject());
                            if (synced != null) break;
                        }
                    }
                }
                if (synced != null && key.equals(trackKey)) lines = parse(synced);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }, "LyricsHUD-Fetch");
        t.setDaemon(true);
        t.start();
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static String get(String url) throws Exception {
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                .header("User-Agent", "LyricsHUD/1.0 (Minecraft Fabric mod)")
                .timeout(Duration.ofSeconds(8)).GET().build();
        HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return res.statusCode() == 200 ? res.body() : null;
    }

    private static String syncedOf(JsonObject o) {
        if (o.has("syncedLyrics") && !o.get("syncedLyrics").isJsonNull()) {
            String s = o.get("syncedLyrics").getAsString();
            if (!s.isBlank()) return s;
        }
        return null;
    }

    private static List<Line> parse(String lrc) {
        List<Line> out = new ArrayList<>();
        for (String l : lrc.split("\\R")) {
            Matcher m = TS.matcher(l);
            List<Long> times = new ArrayList<>();
            int end = 0;
            while (m.find() && m.start() == end) {
                times.add((long) ((Integer.parseInt(m.group(1)) * 60 + Double.parseDouble(m.group(2))) * 1000));
                end = m.end();
            }
            String text = l.substring(end).trim();
            for (long ms : times) out.add(new Line(ms, text));
        }
        out.sort((a, b) -> Long.compare(a.ms, b.ms));
        return out;
    }

    /** A most kiírandó sor, vagy null ha nem szól zene / szünet van a szövegben. */
    public static String currentText() {
        if (trackKey.isEmpty() || !playing) return null;
        List<Line> ls = lines;
        if (ls.isEmpty()) return "\u266A " + display;
        long t = (long) (posSec * 1000) + (System.currentTimeMillis() - posStamp) + LyricsConfig.offsetMs;
        String out = "";
        for (Line l : ls) {
            if (l.ms <= t) out = l.text; else break;
        }
        return out.isEmpty() ? null : out;
    }
}
