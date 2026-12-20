package dev.jackstar.foliage;

import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

final class Settings {
    static final java.nio.file.Path FILE = FabricLoader.getInstance().getConfigDir().resolve("betterfoliage_remastered.json");
    static final com.google.gson.Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    static final Settings INSTANCE = load();

    boolean enabled = true;
    boolean stableReload = true;
    boolean speciesVariation = true;
    boolean snow = true;
    float snowAmount = .75f;
    float density = 1;
    float size = 1;
    float variation = 1;
    boolean leafWind = true;
    boolean travelingWind = true;
    boolean kelpCurrent = true;
    float flowStrength = 1;
    boolean hangingDetail = true;
    boolean bambooDetail = true;
    boolean grassWind = true;
    boolean flowerWind = true;
    boolean seaCurrent = true;
    boolean grassDetail = true;
    boolean flowerDetail = true;
    boolean saplingDetail = true;
    boolean saplingWind = true;
    boolean potDetail = true;
    boolean potWind = true;
    boolean shelter = true;
    boolean seaWithShaders = true;
    boolean distanceDetail = true;
    int detailDistance = 80;
    boolean weather = true;
    boolean deferToShaders = true;
    float windStrength = 1;
    float windSpeed = 1;
    float currentSpeed = 1;

    static com.google.gson.JsonObject readJson() {
        try {
            var json = com.google.gson.JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
            JSON.fromJson(json, Settings.class);
            return json;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    static Settings load() {
        var path = FILE;
        var gson = JSON;
        try {
            if (Files.notExists(path)) {
                var defaults = new Settings();
                Files.createDirectories(path.getParent());
                Files.writeString(path, gson.toJson(defaults) + "\n", StandardOpenOption.CREATE_NEW);
                return defaults;
            }
            var s = gson.fromJson(Files.readString(path), Settings.class);
            if (s == null) throw new IllegalArgumentException("Empty configuration");
            s.detailDistance = Math.clamp(s.detailDistance, 32, 224);
            s.snowAmount = limit(s.snowAmount, 0, 1.25f);
            s.density = limit(s.density, 0, 1);
            s.size = limit(s.size, .25f, 1.35f);
            s.variation = limit(s.variation, 0, 1);
            s.windStrength = limit(s.windStrength, 0, 2);
            s.windSpeed = limit(s.windSpeed, .1f, 3);
            s.flowStrength = limit(s.flowStrength, 0, 2);
            s.currentSpeed = limit(s.currentSpeed, .1f, 3);
            return s;
        } catch (RuntimeException | IOException error) {
            LoggerFactory.getLogger("betterfoliage_remastered").warn("Using defaults, check {}", path, error);
            return new Settings();
        }
    }

    private static float limit(float value, float min, float max) {
        return Float.isFinite(value) ? Math.clamp(value, min, max) : 1;
    }
}
