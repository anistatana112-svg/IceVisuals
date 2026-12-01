package dev.icevisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.LoggerFactory;

public final class IceSettings {
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("icevisuals.json");
    public boolean watermark = true;
    public boolean customSky=false, music=false, trajectories=true;
    public int hudX=0,hudY=0; public float hudScale=1f;
    public boolean armor=true, target=true, cooldown=true, snow=true, fakeName=false;
    public String nickname="IcePlayer";
    public boolean updateNotifications = true;

    public static IceSettings load() {
        try {
            Files.createDirectories(FILE.getParent());
            if (Files.exists(FILE)) {
                IceSettings saved = JSON.fromJson(Files.readString(FILE), IceSettings.class);
                if (saved != null) return saved;
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("IceVisuals").warn("Unable to read config", e);
        }
        IceSettings settings = new IceSettings();
        settings.save();
        return settings;
    }
    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, JSON.toJson(this));
        } catch (Exception e) {
            LoggerFactory.getLogger("IceVisuals").warn("Unable to save config", e);
        }
    }
}
