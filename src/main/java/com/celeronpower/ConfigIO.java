package com.celeronpower;

import com.celeronpower.core.Presets;
import com.celeronpower.core.Settings;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.*;

public final class ConfigIO {
    private ConfigIO() {}
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("celeron_power.json"); }

    public static Settings load() {
        Path p = path();
        if (Files.exists(p)) {
            try (Reader r = Files.newBufferedReader(p)) {
                Settings s = GSON.fromJson(r, Settings.class);
                if (s != null) { s.validate(); return s; }
            } catch (Exception e) {
                CeleronPower.LOG.warn("Config unreadable, backing it up and using defaults: {}", e.toString());
                try { Files.move(p, p.resolveSibling("celeron_power.json.bak"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) { }
            }
        }
        Settings d = Presets.defaults();
        save(d);
        return d;
    }

    public static void save(Settings s) {
        Path p = path();
        Path tmp = p.resolveSibling("celeron_power.json.tmp");
        try {
            Files.createDirectories(p.getParent());
            try (Writer w = Files.newBufferedWriter(tmp)) { GSON.toJson(s, w); }
            try {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            CeleronPower.LOG.warn("Could not save config: {}", e.toString());
        }
    }
}
