package hu.lyricshud;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class LyricsConfig {
    public static int color = 0xFFFF55;   // alapértelmezett: sárga
    public static int offsetMs = 0;       // szinkron eltolás (+ = a szöveg korábban jön)
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lyricshud.json");

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                JsonObject o = new Gson().fromJson(Files.readString(FILE), JsonObject.class);
                if (o == null) return;
                if (o.has("color")) color = o.get("color").getAsInt() & 0xFFFFFF;
                if (o.has("offsetMs")) offsetMs = o.get("offsetMs").getAsInt();
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    public static void save() {
        try {
            JsonObject o = new JsonObject();
            o.addProperty("color", color);
            o.addProperty("offsetMs", offsetMs);
            Files.writeString(FILE, new Gson().toJson(o));
        } catch (Exception e) { e.printStackTrace(); }
    }
}
