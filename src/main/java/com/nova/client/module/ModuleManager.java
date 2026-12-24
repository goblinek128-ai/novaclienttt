package com.nova.client.module;

import com.nova.client.module.impl.*;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final List<Module> MODULES = new ArrayList<>();
    private static long last = System.nanoTime();

    private ModuleManager() {}

    public static void init() {
        MODULES.add(new KillAura());
        MODULES.add(new AimAssist());
        MODULES.add(new TriggerBot());
        MODULES.add(new AutoTotem());
        MODULES.add(new FakeLag());
        MODULES.add(new Sprint());
        MODULES.add(new Speed());
        MODULES.add(new Flight());
        MODULES.add(new Esp());
        MODULES.add(new Fullbright());
        MODULES.add(new AutoRespawn());
        MODULES.add(new DeathCoords());
        MODULES.add(new HudModule());
        MODULES.add(new ClickGuiModule());
        get(HudModule.class).setEnabled(true);
    }

    public static <T extends Module> T get(Class<T> c) {
        for (Module m : MODULES) if (c.isInstance(m)) return c.cast(m);
        return null;
    }

    public static List<Module> in(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : MODULES) if (m.category == c) out.add(m);
        return out;
    }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (mc.currentScreen == null)
            for (Module m : MODULES) m.pollKey(mc.getWindow().getHandle());
        for (Module m : MODULES) if (m.isEnabled()) m.onTick();
    }

    public static void frame() {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
        last = now;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;
        for (Module m : MODULES) if (m.isEnabled()) m.onFrame(dt);
    }
}
