package com.nova.client.gui;

import com.nova.client.config.ConfigManager;
import com.nova.client.hud.Hud;
import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import com.nova.client.setting.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.*;

/**
 * Panels per category. LMB header = drag, RMB header = collapse.
 * LMB module = toggle, RMB module = expand settings.
 * Expanded: click bool, click/RMB mode to cycle, drag slider, click "Bind" then press a key (ESC/DEL clears).
 */
public class ClickGuiScreen extends Screen {
    private static final int W = 130, HEAD = 18, ROW = 15, SET = 14;
    private static final int ACCENT = Hud.ACCENT;

    private static final List<Panel> PANELS = new ArrayList<>();
    private static final Set<Module> EXPANDED = new HashSet<>();
    private static final Map<Module, Float> ANIM = new HashMap<>();

    private static final class Panel {
        final Category cat; int x, y; boolean open = true;
        Panel(Category cat, int x, int y) { this.cat = cat; this.x = x; this.y = y; }
    }
    private record Hit(int x, int y, int w, int h, Object target) {}
    private record BindRow(Module module) {}

    private final List<Hit> hits = new ArrayList<>();
    private Panel dragPanel;
    private int offX, offY;
    private Hit sliderHit;
    private NumberSetting sliderSetting;
    private Module listening;

    public ClickGuiScreen() {
        super(Text.literal("Nova ClickGUI"));
        if (PANELS.isEmpty()) {
            int x = 16;
            for (Category c : Category.values()) {
                if (ModuleManager.in(c).isEmpty()) continue;
                PANELS.add(new Panel(c, x, 16));
                x += W + 12;
            }
        }
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0x88000000);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        hits.clear();
        for (Panel p : PANELS) renderPanel(ctx, tr, p, mx, my);
    }

    private void renderPanel(DrawContext ctx, TextRenderer tr, Panel p, int mx, int my) {
        int x = p.x, y = p.y;
        ctx.fill(x, y, x + W, y + HEAD, 0xF0141420);
        ctx.fill(x, y + HEAD - 1, x + W, y + HEAD, ACCENT);
        ctx.drawTextWithShadow(tr, p.cat.label, x + 6, y + 5, 0xFFFFFFFF);
        ctx.drawTextWithShadow(tr, p.open ? "-" : "+", x + W - 10, y + 5, 0xFFAAAAAA);
        hits.add(new Hit(x, y, W, HEAD, p));
        if (!p.open) return;

        int cy = y + HEAD;
        for (Module m : ModuleManager.in(p.cat)) {
            float a = ANIM.getOrDefault(m, 0f);
            float target = EXPANDED.contains(m) ? 1f : 0f;
            a += (target - a) * 0.3f;
            if (Math.abs(target - a) < 0.01f) a = target;
            ANIM.put(m, a);

            boolean hover = inside(mx, my, x, cy, W, ROW);
            int bg = m.isEnabled() ? (hover ? 0xF03A2F70 : 0xF02E2560) : (hover ? 0xF01E1E2C : 0xF0101018);
            ctx.fill(x, cy, x + W, cy + ROW, bg);
            if (m.isEnabled()) ctx.fill(x, cy, x + 2, cy + ROW, ACCENT);
            ctx.drawTextWithShadow(tr, m.name, x + 7, cy + 4, m.isEnabled() ? 0xFFFFFFFF : 0xFFB0B0B8);
            ctx.drawTextWithShadow(tr, a > 0.5f ? "v" : ">", x + W - 10, cy + 4, 0xFF777788);
            hits.add(new Hit(x, cy, W, ROW, m));
            cy += ROW;

            int full = (m.settings.size() + 1) * SET;
            int h = Math.round(full * a);
            if (h > 0) {
                boolean live = a >= 0.99f;
                ctx.enableScissor(x, cy, x + W, cy + h);
                int sy = cy;
                for (Setting s : m.settings) {
                    renderSetting(ctx, tr, s, x, sy, mx, my);
                    if (live) hits.add(new Hit(x, sy, W, SET, s));
                    sy += SET;
                }
                // bind row
                boolean bh = inside(mx, my, x, sy, W, SET);
                ctx.fill(x, sy, x + W, sy + SET, bh ? 0xF0181824 : 0xF0121219);
                ctx.drawTextWithShadow(tr, "Bind", x + 7, sy + 3, 0xFFC8C8D0);
                String kn = listening == m ? "..." : keyName(m.key);
                ctx.drawTextWithShadow(tr, kn, x + W - 6 - tr.getWidth(kn), sy + 3, ACCENT);
                if (live) hits.add(new Hit(x, sy, W, SET, new BindRow(m)));
                ctx.disableScissor();
                cy += h;
            }
        }
        ctx.fill(x, cy, x + W, cy + 1, ACCENT);
    }

    private void renderSetting(DrawContext ctx, TextRenderer tr, Setting s, int x, int y, int mx, int my) {
        boolean hover = inside(mx, my, x, y, W, SET);
        ctx.fill(x, y, x + W, y + SET, hover ? 0xF0181824 : 0xF0121219);
        int ty = y + 3;
        if (s instanceof BooleanSetting b) {
            ctx.drawTextWithShadow(tr, b.name, x + 7, ty, 0xFFC8C8D0);
            int bx = x + W - 14;
            ctx.fill(bx, y + 3, bx + 8, y + 11, 0xFF2A2A38);
            if (b.get()) ctx.fill(bx + 1, y + 4, bx + 7, y + 10, ACCENT);
        } else if (s instanceof NumberSetting n) {
            double pct = (n.get() - n.min) / (n.max - n.min);
            ctx.fill(x, y, x + (int) (W * pct), y + SET, 0xF03A2F70);
            ctx.drawTextWithShadow(tr, n.name, x + 7, ty, 0xFFC8C8D0);
            String v = n.display();
            ctx.drawTextWithShadow(tr, v, x + W - 6 - tr.getWidth(v), ty, 0xFFFFFFFF);
        } else if (s instanceof ModeSetting ms) {
            ctx.drawTextWithShadow(tr, ms.name, x + 7, ty, 0xFFC8C8D0);
            ctx.drawTextWithShadow(tr, ms.get(), x + W - 6 - tr.getWidth(ms.get()), ty, ACCENT);
        }
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static String keyName(int key) {
        if (key < 0) return "NONE";
        return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
    }

    private void applySlider(double mx) {
        if (sliderHit == null || sliderSetting == null) return;
        double pct = MathHelper.clamp((mx - sliderHit.x()) / (double) sliderHit.w(), 0.0, 1.0);
        sliderSetting.set(sliderSetting.min + pct * (sliderSetting.max - sliderSetting.min));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!inside(mx, my, h.x(), h.y(), h.w(), h.h())) continue;
            Object t = h.target();

            if (t instanceof Panel p) {
                if (button == 0) {
                    dragPanel = p; offX = (int) mx - p.x; offY = (int) my - p.y;
                    PANELS.remove(p); PANELS.add(p);   // bring to front
                } else if (button == 1) p.open = !p.open;
            } else if (t instanceof Module m) {
                if (button == 0) m.toggle();
                else if (button == 1 && !EXPANDED.remove(m)) EXPANDED.add(m);
            } else if (t instanceof BooleanSetting b) {
                if (button == 0) b.toggle();
            } else if (t instanceof NumberSetting n) {
                if (button == 0) { sliderHit = h; sliderSetting = n; applySlider(mx); }
            } else if (t instanceof ModeSetting ms) {
                ms.cycle(button == 1 ? -1 : 1);
            } else if (t instanceof BindRow br) {
                if (button == 0) listening = br.module();
                else if (button == 1) br.module().key = -1;
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0) {
            if (sliderSetting != null) { applySlider(mx); return true; }
            if (dragPanel != null) {
                dragPanel.x = Math.max(0, (int) mx - offX);
                dragPanel.y = Math.max(0, (int) my - offY);
                return true;
            }
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragPanel = null;
        sliderHit = null;
        sliderSetting = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            listening.key = (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE
                          || keyCode == GLFW.GLFW_KEY_BACKSPACE) ? -1 : keyCode;
            listening = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void removed() {
        ConfigManager.save();
        super.removed();
    }
}
