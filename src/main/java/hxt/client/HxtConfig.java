package hxt.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class HxtConfig {
    public enum Anim { VANILLA, SPIN, STAB, SLAM, SWIPE, OLD_SCHOOL }

    public enum Sky {
        VANILLA(0), PURPLE(0xFF6A2CB8), PINK(0xFFFF7EC4), MIDNIGHT(0xFF070B2A),
        CYAN(0xFF22D3EE), CRIMSON(0xFF8B0A1F), SUNSET(0xFFFF7A3D), RAINBOW(0);
        public final int color;
        Sky(int color) { this.color = color; }
    }

    public Anim animation = Anim.VANILLA;
    public float itemScale = 1.0f;
    public float itemX = 0, itemY = 0, itemZ = 0;
    public Sky sky = Sky.VANILLA;
    public boolean extraStars = false;
    public boolean skinSelf = true;
    public boolean skinOthers = true;
    public int skinDistance = 12;   // blocks
    public int skinMaxPlayers = 8;  // other players drawn in 3D at once

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static HxtConfig instance = new HxtConfig();

    public static HxtConfig get() { return instance; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("hxtclient.json");
    }

    public static void load() {
        try {
            if (Files.exists(file())) {
                HxtConfig loaded = GSON.fromJson(Files.readString(file()), HxtConfig.class);
                if (loaded != null) instance = loaded;
            }
        } catch (Exception e) {
            System.err.println("[HXT] Bad config, using defaults: " + e);
        }
        if (instance.animation == null) instance.animation = Anim.VANILLA;
        if (instance.sky == null) instance.sky = Sky.VANILLA;
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(instance));
        } catch (Exception e) {
            System.err.println("[HXT] Could not save config: " + e);
        }
    }
}
