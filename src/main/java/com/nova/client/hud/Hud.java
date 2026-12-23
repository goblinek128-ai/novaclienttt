package com.nova.client.hud;

import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import com.nova.client.module.impl.HudModule;
import com.nova.client.util.Theme;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class Hud {
    private Hud() {}

    public static void render(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        HudModule h = ModuleManager.get(HudModule.class);
        if (h == null || !h.isEnabled() || mc.options.hudHidden || mc.player == null) return;
        TextRenderer tr = mc.textRenderer;

        // top-left block
        int ly = 4;
        if (h.watermark.get()) {
            ctx.drawTextWithShadow(tr, "Nova", 4, ly, Theme.accent());
            ctx.drawTextWithShadow(tr, "Client", 4 + tr.getWidth("Nova "), ly, 0xFFFFFFFF);
            ly += 11;
        }
        if (h.fps.get()) {
            ctx.drawTextWithShadow(tr, "FPS: " + mc.getCurrentFps(), 4, ly, 0xFFDDDDDD);
            ly += 10;
        }
        if (h.coords.get()) {
            String c = String.format(Locale.ROOT, "XYZ: %.1f %.1f %.1f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ());
            ctx.drawTextWithShadow(tr, c, 4, ly, 0xFFDDDDDD);
            ly += 10;
        }

        // module list
        if (h.moduleList.get()) {
            List<Module> on = ModuleManager.MODULES.stream()
                .filter(m -> m.isEnabled() && m.toggleable() && m != h)
                .sorted(Comparator.comparingInt((Module m) -> -tr.getWidth(m.name)))
                .toList();
            boolean right = h.listSide.is("Right");
            int w = ctx.getScaledWindowWidth();
            int y = right ? 4 : (ly > 4 ? ly + 4 : 4);
            int i = 0;
            for (Module m : on) {
                int tw = tr.getWidth(m.name);
                int x = right ? w - tw - 4 : 4;
                ctx.drawTextWithShadow(tr, m.name, x, y, Theme.accent(i++));
                y += 10;
            }
        }
    }
}
