package com.nova.client.module;

import com.nova.client.setting.Setting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    protected static final MinecraftClient mc = MinecraftClient.getInstance();

    public final String name;
    public final Category category;
    public final List<Setting> settings = new ArrayList<>();
    public int key = -1;

    private boolean enabled;
    private boolean keyDown;

    protected Module(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    protected <T extends Setting> T add(T s) { settings.add(s); return s; }

    public boolean isEnabled() { return enabled; }
    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean v) {
        if (v == enabled) return;
        enabled = v;
        if (v) onEnable(); else onDisable();
    }

    public void pollKey(long window) {
        if (key < 0) { keyDown = false; return; }
        boolean now = InputUtil.isKeyPressed(window, key);
        if (now && !keyDown) toggle();
        keyDown = now;
    }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick() {}
    public void onFrame(float dt) {}
}
