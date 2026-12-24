package com.nova.client.gui;

import com.nova.client.config.ConfigManager;
import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.module.ModuleManager;
import com.nova.client.module.impl.ClickGuiModule;
import com.nova.client.setting.*;
import com.nova.client.util.Theme;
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
 * One draggable window: category sidebar | module list | settings of the selected module.
 * LMB module = toggle + select, RMB module = select only. Just type to search. RShift / Esc closes.
 */
public class ClickGuiScreen extends Screen {
    private static final int WW = 500, WH = 316, SIDE = 98, TOP = 28, FOOT = 18;
    private static final int LISTW = 170, PAD = 8, ROWH = 20, GAP = 3;

    private static int wx = Integer.MIN_VALUE, wy;
    private static Category cat = Category.COMBAT;
    private static Module selected;
    private static float listScroll, setScroll, sideAnim = -1;
    private static final Map<Object, Float> ANIM = new HashMap<>();

    private record Key(Object o, int kind) {}
    private record Hit(int x, int y, int w, int h, Object target) {}
    private record ModRow(Module m) {}
    private record EnableRow(Module m) {}
    private record BindRow(Module m) {}
    private enum Ui { DRAG, SEARCH, CLOSE }

    private final List<Hit> hits = new ArrayList<>();
    private String search = "";
    private Module listening;
    private boolean dragging;
    private int dragOffX, dragOffY;
    private Hit sliderHit;
    private NumberSetting sliderSetting;
    private final long openedAt = System.currentTimeMillis();
    private int listMaxScroll, setMaxScroll;
    private final int[] listView = new int[4], setView = new int[4];
    private String hoverDesc = "";

    public ClickGuiScreen() { super(Text.literal("Nova ClickGUI")); }

    private static ClickGuiModule cfg() { return ModuleManager.get(ClickGuiModule.class); }

    @Override
    protected void init() {
        if (wx == Integer.MIN_VALUE) { wx = (width - WW) / 2; wy = (height - WH) / 2; }
        wx = MathHelper.clamp(wx, 0, Math.max(0, width - WW));
        wy = MathHelper.clamp(wy, 0, Math.max(0, height - WH));
        if (selected == null) {
            List<Module> l = ModuleManager.in(cat);
            if (!l.isEmpty()) selected = l.get(0);
        }
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ClickGuiModule g = cfg();
        if (g.background.is("Dim")) {
            ctx.fill(0, 0, width, height, 0x88000000);
        } else if (g.background.is("Gradient")) {
            int tint = (0x66 << 24) | (Theme.accent() & 0xFFFFFF);
            ctx.fillGradient(0, 0, width, height, 0x99000000, tint);
        }
    }

    // ---------- helpers ----------
    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private float anim(Object key, boolean on) {
        ClickGuiModule g = cfg();
        float t = on ? 1f : 0f;
        float a = ANIM.getOrDefault(key, t);
        if (g.animations.get()) {
            a += (t - a) * Math.min(0.9f, 0.06f * g.animSpeed.getI());
            if (Math.abs(t - a) < 0.01f) a = t;
        } else a = t;
        ANIM.put(key, a);
        return a;
    }

    private static int lerp(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    /** rounded rectangle from horizontal slices */
    private static void rr(DrawContext c, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { c.fill(x, y, x + w, y + h, color); return; }
        c.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * r - dy * dy));
            c.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            c.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    private static void drawSwitch(DrawContext c, int x, int y, float t, int acc) {
        int track = 0xFF000000 | Theme.mix(0x2C2C3A, acc & 0xFFFFFF, t);
        rr(c, x, y, 24, 10, 5, track);
        rr(c, x + 1 + (int) (t * 14), y + 1, 8, 8, 4, 0xFFFFFFFF);
    }

    private void addHit(int x, int y, int w, int h, Object target, int clipTop, int clipBottom) {
        int y1 = Math.max(y, clipTop), y2 = Math.min(y + h, clipBottom);
        if (y2 > y1) hits.add(new Hit(x, y1, w, y2 - y1, target));
    }

    private List<Category> visibleCats() {
        List<Category> out = new ArrayList<>();
        for (Category c : Category.values()) if (!ModuleManager.in(c).isEmpty()) out.add(c);
        return out;
    }

    private List<Module> filtered() {
        if (search.isEmpty()) return ModuleManager.in(cat);
        String q = search.toLowerCase(Locale.ROOT);
        List<Module> out = new ArrayList<>();
        for (Module m : ModuleManager.MODULES)
            if (m.name.toLowerCase(Locale.ROOT).contains(q) || m.description.toLowerCase(Locale.ROOT).contains(q))
                out.add(m);
        return out;
    }

    private static String keyName(int key) {
        if (key < 0) return "NONE";
        return InputUtil.fromKeyCode(key, 0).getLocalizedText().getString();
    }

    // ---------- render ----------
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        renderBackground(ctx, mx, my, delta);
        TextRenderer tr = MinecraftClient.getInstance().textRenderer;
        ClickGuiModule g = cfg();
        hits.clear();
        hoverDesc = "";
        int acc = Theme.accent();
        int r = g.radius.getI();

        float open = Math.min(1f, (System.currentTimeMillis() - openedAt) / 180f);
        open = 1f - (1f - open) * (1f - open);
        int ox = wx, oy = wy + (int) ((1f - open) * 14);

        // window + glow
        if (g.glow.get()) rr(ctx, ox - 1, oy - 1, WW + 2, WH + 2, r + 1, (0x55 << 24) | (acc & 0xFFFFFF));
        rr(ctx, ox, oy, WW, WH, r, Theme.bg(0x111118));

        // ----- sidebar -----
        int sideBg = Theme.bg(0x0B0B11);
        rr(ctx, ox, oy, SIDE, WH, r, sideBg);
        ctx.fill(ox + SIDE - r - 1, oy, ox + SIDE, oy + WH, sideBg);
        ctx.fill(ox + SIDE, oy + 8, ox + SIDE + 1, oy + WH - 8, 0x22FFFFFF);

        ctx.drawTextWithShadow(tr, "NOVA", ox + 14, oy + 10, acc);
        ctx.drawTextWithShadow(tr, "client", ox + 14 + tr.getWidth("NOVA "), oy + 10, 0xFF888899);
        ctx.fill(ox + 12, oy + 24, ox + SIDE - 12, oy + 25, (0x44 << 24) | (acc & 0xFFFFFF));
        hits.add(new Hit(ox, oy, SIDE, 28, Ui.DRAG));

        List<Category> cats = visibleCats();
        int idx = Math.max(0, cats.indexOf(cat));
        float relTarget = 34 + idx * 24;
        if (sideAnim < 0) sideAnim = relTarget;
        if (g.animations.get()) sideAnim += (relTarget - sideAnim) * 0.35f; else sideAnim = relTarget;
        int py = oy + (int) sideAnim;
        rr(ctx, ox + 8, py, SIDE - 16, 20, Math.max(0, r - 1), Theme.bg(Theme.mix(0x0B0B11, acc, 0.22f)));
        ctx.fill(ox + 8, py + 4, ox + 10, py + 16, acc);

        int totalOn = 0;
        for (Module m : ModuleManager.MODULES) if (m.isEnabled() && m.toggleable()) totalOn++;
        for (int i = 0; i < cats.size(); i++) {
            Category c = cats.get(i);
            int y = oy + 34 + i * 24;
            boolean hov = inside(mx, my, ox + 8, y, SIDE - 16, 20);
            boolean sel = c == cat;
            float hv = anim(new Key(c, 1), hov && !sel);
            if (hv > 0.01f) rr(ctx, ox + 8, y, SIDE - 16, 20, Math.max(0, r - 1), Theme.bg(Theme.mix(0x0B0B11, 0x20202C, hv)));
            ctx.drawTextWithShadow(tr, c.label, ox + 18, y + 6, sel ? 0xFFFFFFFF : lerp(0xFF8A8A9A, 0xFFDDDDEE, hv));
            int on = 0;
            for (Module m : ModuleManager.in(c)) if (m.isEnabled() && m.toggleable()) on++;
            if (on > 0) {
                String n = String.valueOf(on);
                ctx.drawTextWithShadow(tr, n, ox + SIDE - 14 - tr.getWidth(n), y + 6, acc);
            }
            hits.add(new Hit(ox + 8, y, SIDE - 16, 20, c));
        }
        ctx.drawTextWithShadow(tr, totalOn + " active", ox + 14, oy + WH - 14, 0xFF666677);

        // ----- top bar -----
        int cx = ox + SIDE + PAD;
        hits.add(new Hit(ox + SIDE, oy, WW - SIDE, TOP, Ui.DRAG));
        ctx.drawTextWithShadow(tr, search.isEmpty() ? cat.label : "Search", cx, oy + 10, 0xFFFFFFFF);

        int boxW = 150, boxX = ox + WW - PAD - 18 - boxW;
        rr(ctx, boxX, oy + 6, boxW, 16, Math.max(0, r - 1), Theme.bg(0x191924));
        boolean blink = (System.currentTimeMillis() / 500) % 2 == 0;
        if (search.isEmpty()) ctx.drawTextWithShadow(tr, "Type to search...", boxX + 6, oy + 10, 0xFF666677);
        else ctx.drawTextWithShadow(tr, tr.trimToWidth(search, boxW - 18) + (blink ? "_" : ""), boxX + 6, oy + 10, 0xFFFFFFFF);
        hits.add(new Hit(boxX, oy + 6, boxW, 16, Ui.SEARCH));

        int closeX = ox + WW - PAD - 14;
        boolean closeHov = inside(mx, my, closeX, oy + 6, 14, 16);
        ctx.drawTextWithShadow(tr, "x", closeX + 4, oy + 10, closeHov ? 0xFFFF6677 : 0xFF888899);
        hits.add(new Hit(closeX, oy + 6, 14, 16, Ui.CLOSE));

        // ----- viewports -----
        int cy0 = oy + TOP + 4;
        int viewH = WH - TOP - 4 - FOOT - 4;
        int sx0 = cx + LISTW + PAD;
        int sw = WW - SIDE - LISTW - PAD * 3;
        listView[0] = cx; listView[1] = cy0; listView[2] = LISTW; listView[3] = viewH;
        setView[0] = sx0; setView[1] = cy0; setView[2] = sw; setView[3] = viewH;

        rr(ctx, cx, cy0, LISTW, viewH, r, Theme.bg(0x15151F));
        rr(ctx, sx0, cy0, sw, viewH, r, Theme.bg(0x15151F));

        renderList(ctx, tr, mx, my, cx, cy0, viewH, acc, r);
        renderSettings(ctx, tr, mx, my, sx0, cy0, sw, viewH, acc, r);

        // ----- footer -----
        int fy = oy + WH - FOOT + 3;
        if (g.tooltips.get() && !hoverDesc.isEmpty())
            ctx.drawTextWithShadow(tr, hoverDesc, cx, fy, 0xFFBBBBCC);
        else if (g.helpBar.get())
            ctx.drawTextWithShadow(tr, "LMB toggle  |  RMB select  |  type to search  |  RShift close", cx, fy, 0xFF666677);
    }

    private void renderList(DrawContext ctx, TextRenderer tr, int mx, int my, int cx, int cy0, int viewH, int acc, int r) {
        List<Module> mods = filtered();
        int contentH = mods.size() * (ROWH + GAP) + 6;
        listMaxScroll = Math.max(0, contentH - viewH);
        listScroll = MathHelper.clamp(listScroll, 0, listMaxScroll);

        ctx.enableScissor(cx, cy0, cx + LISTW, cy0 + viewH);
        if (mods.isEmpty()) ctx.drawTextWithShadow(tr, "No modules found", cx + 10, cy0 + 10, 0xFF777788);
        int ry = cy0 + 3 - (int) listScroll;
        boolean inList = inside(mx, my, cx, cy0, LISTW, viewH);
        for (Module m : mods) {
            if (ry + ROWH >= cy0 && ry <= cy0 + viewH) {
                boolean hov = inList && inside(mx, my, cx + 3, ry, LISTW - 6, ROWH);
                boolean sel = m == selected;
                float hv = anim(new Key(m, 1), hov);
                float on = anim(new Key(m, 0), m.isEnabled());
                int base = Theme.mix(0x171722, 0x22222F, hv);
                if (sel) base = Theme.mix(base, acc, 0.16f);
                rr(ctx, cx + 3, ry, LISTW - 6, ROWH, Math.max(0, r - 1), Theme.bg(base));
                if (sel) ctx.fill(cx + 3, ry + 4, cx + 5, ry + ROWH - 4, acc);

                int nameCol = m.toggleable() ? lerp(0xFF9A9AA8, 0xFFFFFFFF, on) : acc;
                ctx.drawTextWithShadow(tr, m.name, cx + 11, ry + 6, nameCol);
                if (m.toggleable()) {
                    drawSwitch(ctx, cx + LISTW - 6 - 28, ry + 5, on, acc);
                    if (!search.isEmpty()) {
                        int tx = cx + LISTW - 6 - 28 - 6 - tr.getWidth(m.category.label);
                        ctx.drawTextWithShadow(tr, m.category.label, tx, ry + 6, 0xFF555566);
                    }
                } else ctx.drawTextWithShadow(tr, ">", cx + LISTW - 16, ry + 6, 0xFF666677);

                addHit(cx + 3, ry, LISTW - 6, ROWH, new ModRow(m), cy0, cy0 + viewH);
                if (hov) hoverDesc = m.description;
            }
            ry += ROWH + GAP;
        }
        ctx.disableScissor();
        drawScrollbar(ctx, cx + LISTW - 3, cy0 + 3, viewH - 6, viewH, contentH, listScroll, acc);
    }

    private void renderSettings(DrawContext ctx, TextRenderer tr, int mx, int my, int sx0, int cy0, int sw, int viewH, int acc, int r) {
        if (selected == null) {
            ctx.drawTextWithShadow(tr, "Select a module", sx0 + 12, cy0 + 12, 0xFF777788);
            setMaxScroll = 0;
            return;
        }
        Module m = selected;
        int rowX = sx0 + 6, rowW = sw - 12;
        boolean inSet = inside(mx, my, sx0, cy0, sw, viewH);
        int y = cy0 + 8 - (int) setScroll;
        int startY = y;

        ctx.enableScissor(sx0, cy0, sx0 + sw, cy0 + viewH);

        ctx.drawTextWithShadow(tr, m.name, rowX + 2, y, 0xFFFFFFFF);
        y += 12;
        ctx.drawTextWithShadow(tr, tr.trimToWidth(m.description, rowW - 4), rowX + 2, y, 0xFF888899);
        y += 14;
        ctx.fill(rowX, y, rowX + rowW, y + 1, (0x33 << 24) | (acc & 0xFFFFFF));
        y += 6;

        if (m.toggleable()) {
            boolean hov = inSet && inside(mx, my, rowX, y, rowW, 18);
            rr(ctx, rowX, y, rowW, 18, 3, Theme.bg(hov ? 0x222230 : 0x1A1A26));
            ctx.drawTextWithShadow(tr, "Enabled", rowX + 8, y + 5, 0xFFC8C8D0);
            drawSwitch(ctx, rowX + rowW - 32, y + 4, anim(new Key(m, 0), m.isEnabled()), acc);
            addHit(rowX, y, rowW, 18, new EnableRow(m), cy0, cy0 + viewH);
            y += 21;
        }

        {
            boolean hov = inSet && inside(mx, my, rowX, y, rowW, 18);
            rr(ctx, rowX, y, rowW, 18, 3, Theme.bg(hov ? 0x222230 : 0x1A1A26));
            ctx.drawTextWithShadow(tr, "Keybind", rowX + 8, y + 5, 0xFFC8C8D0);
            String kn = listening == m ? "press a key..." : keyName(m.key);
            ctx.drawTextWithShadow(tr, kn, rowX + rowW - 8 - tr.getWidth(kn), y + 5, acc);
            addHit(rowX, y, rowW, 18, new BindRow(m), cy0, cy0 + viewH);
            y += 21;
        }

        for (Setting s : m.settings) {
            if (s instanceof BooleanSetting b) {
                boolean hov = inSet && inside(mx, my, rowX, y, rowW, 18);
                rr(ctx, rowX, y, rowW, 18, 3, Theme.bg(hov ? 0x222230 : 0x1A1A26));
                ctx.drawTextWithShadow(tr, b.name, rowX + 8, y + 5, 0xFFC8C8D0);
                drawSwitch(ctx, rowX + rowW - 32, y + 4, anim(new Key(b, 0), b.get()), acc);
                addHit(rowX, y, rowW, 18, b, cy0, cy0 + viewH);
                y += 21;
            } else if (s instanceof NumberSetting n) {
                boolean hov = inSet && inside(mx, my, rowX, y, rowW, 28);
                rr(ctx, rowX, y, rowW, 28, 3, Theme.bg(hov ? 0x222230 : 0x1A1A26));
                ctx.drawTextWithShadow(tr, n.name, rowX + 8, y + 5, 0xFFC8C8D0);
                String v = n.display();
                ctx.drawTextWithShadow(tr, v, rowX + rowW - 8 - tr.getWidth(v), y + 5, 0xFFFFFFFF);
                int tx = rowX + 8, tw = rowW - 16;
                double pct = (n.get() - n.min) / (n.max - n.min);
                int fill = (int) (tw * pct);
                rr(ctx, tx, y + 19, tw, 4, 2, 0xFF2A2A38);
                if (fill > 0) rr(ctx, tx, y + 19, Math.max(4, fill), 4, 2, acc);
                rr(ctx, tx + fill - 3, y + 17, 6, 8, 3, 0xFFFFFFFF);
                addHit(rowX, y, rowW, 28, n, cy0, cy0 + viewH);
                y += 31;
            } else if (s instanceof ModeSetting ms) {
                boolean hov = inSet && inside(mx, my, rowX, y, rowW, 18);
                rr(ctx, rowX, y, rowW, 18, 3, Theme.bg(hov ? 0x222230 : 0x1A1A26));
                ctx.drawTextWithShadow(tr, ms.name, rowX + 8, y + 5, 0xFFC8C8D0);
                String v = "< " + ms.get() + " >";
                ctx.drawTextWithShadow(tr, v, rowX + rowW - 8 - tr.getWidth(v), y + 5, acc);
                addHit(rowX, y, rowW, 18, ms, cy0, cy0 + viewH);
                y += 21;
            }
        }
        ctx.disableScissor();

        int contentH = (y - startY) + 16;
        setMaxScroll = Math.max(0, contentH - viewH);
        setScroll = MathHelper.clamp(setScroll, 0, setMaxScroll);
        drawScrollbar(ctx, sx0 + sw - 3, cy0 + 3, viewH - 6, viewH, contentH, setScroll, acc);
    }

    private void drawScrollbar(DrawContext ctx, int x, int y, int trackH, int viewH, int contentH, float scroll, int acc) {
        if (contentH <= viewH) return;
        int barH = Math.max(12, (int) (trackH * (viewH / (float) contentH)));
        int barY = y + (int) ((trackH - barH) * (scroll / (contentH - viewH)));
        ctx.fill(x, barY, x + 2, barY + barH, (0x99 << 24) | (acc & 0xFFFFFF));
    }

    // ---------- input ----------
    private void applySlider(double mx) {
        if (sliderHit == null || sliderSetting == null) return;
        double x0 = sliderHit.x() + 8, w = sliderHit.w() - 16;
        double pct = MathHelper.clamp((mx - x0) / w, 0.0, 1.0);
        sliderSetting.set(sliderSetting.min + pct * (sliderSetting.max - sliderSetting.min));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = hits.size() - 1; i >= 0; i--) {
            Hit h = hits.get(i);
            if (!inside(mx, my, h.x(), h.y(), h.w(), h.h())) continue;
            Object t = h.target();

            if (t == Ui.DRAG) {
                if (button == 0) { dragging = true; dragOffX = (int) mx - wx; dragOffY = (int) my - wy; }
            } else if (t == Ui.CLOSE) {
                close();
            } else if (t == Ui.SEARCH) {
                // typing always goes to the search box
            } else if (t instanceof Category c) {
                cat = c;
                search = "";
                listScroll = 0;
                setScroll = 0;
                List<Module> l = ModuleManager.in(c);
                selected = l.isEmpty() ? null : l.get(0);
            } else if (t instanceof ModRow row) {
                if (selected != row.m()) setScroll = 0;
                selected = row.m();
                if (button == 0) row.m().toggle();
            } else if (t instanceof EnableRow e) {
                if (button == 0) e.m().toggle();
            } else if (t instanceof BindRow b) {
                if (button == 0) listening = b.m();
                else if (button == 1) b.m().key = -1;
            } else if (t instanceof BooleanSetting b) {
                if (button == 0) b.toggle();
            } else if (t instanceof NumberSetting n) {
                if (button == 0) { sliderHit = h; sliderSetting = n; applySlider(mx); }
            } else if (t instanceof ModeSetting ms) {
                ms.cycle(button == 1 ? -1 : 1);
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (button == 0) {
            if (sliderSetting != null) { applySlider(mx); return true; }
            if (dragging) {
                wx = MathHelper.clamp((int) mx - dragOffX, 0, Math.max(0, width - WW));
                wy = MathHelper.clamp((int) my - dragOffY, 0, Math.max(0, height - WH));
                return true;
            }
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = false;
        sliderHit = null;
        sliderSetting = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (inside(mx, my, listView[0], listView[1], listView[2], listView[3]))
            listScroll = MathHelper.clamp(listScroll - (float) vertical * 18f, 0, listMaxScroll);
        else if (inside(mx, my, setView[0], setView[1], setView[2], setView[3]))
            setScroll = MathHelper.clamp(setScroll - (float) vertical * 18f, 0, setMaxScroll);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (listening != null) return true;
        if (chr >= 32 && chr != 127 && search.length() < 24) {
            search += chr;
            listScroll = 0;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (listening != null) {
            listening.key = (keyCode == GLFW.GLFW_KEY_ESCAPE || keyCode == GLFW.GLFW_KEY_DELETE
                          || keyCode == GLFW.GLFW_KEY_BACKSPACE) ? -1 : keyCode;
            listening = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (!search.isEmpty()) { search = ""; return true; }
            close();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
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
