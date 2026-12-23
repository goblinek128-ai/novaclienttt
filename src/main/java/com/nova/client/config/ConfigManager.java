package com.nova.client.config;

import com.google.gson.*;
import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import com.nova.client.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Saves settings and keybinds. Enabled state is only saved for modules with persist = true (HUD). */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private ConfigManager() {}

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("novaclient.json"); }

    public static void save() {
        JsonObject root = new JsonObject();
        for (Module m : ModuleManager.MODULES) {
            JsonObject o = new JsonObject();
            o.addProperty("key", m.key);
            if (m.persist) o.addProperty("enabled", m.isEnabled());
            JsonObject s = new JsonObject();
            for (Setting st : m.settings) s.add(st.name, st.save());
            o.add("settings", s);
            root.add(m.name, o);
        }
        try { Files.writeString(file(), GSON.toJson(root)); } catch (IOException ignored) {}
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(f)).getAsJsonObject();
            for (Module m : ModuleManager.MODULES) {
                if (!root.has(m.name)) continue;
                JsonObject o = root.getAsJsonObject(m.name);
                if (o.has("key")) m.key = o.get("key").getAsInt();
                if (m.persist && o.has("enabled")) m.setEnabled(o.get("enabled").getAsBoolean());
                if (!o.has("settings")) continue;
                JsonObject s = o.getAsJsonObject("settings");
                for (Setting st : m.settings) {
                    try { if (s.has(st.name)) st.load(s.get(st.name)); } catch (Exception ignored) {}
                }
            }
        } catch (Exception ignored) {}
    }
}
