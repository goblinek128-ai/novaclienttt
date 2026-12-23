package com.nova.client.hud;

import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.Comparator;
import java.util.List;

public final class Hud {
    public static final int ACCENT = 0xFF7C5CFF;

    private Hud() {}

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        TextRenderer tr = mc.textRenderer;

        List<Module> on = ModuleManager.MODULES.stream()
            .filter(Module::isEnabled)
            .sorted(Comparator.comparingInt((Module m) -> -tr.getWidth(m.name)))
            .toList();

        int w = ctx.getScaledWindowWidth();
        int y = 4;
        for (Module m : on) {
            ctx.drawTextWithShadow(tr, m.name, w - tr.getWidth(m.name) - 4, y, ACCENT);
            y += 10;
        }
    }
}
