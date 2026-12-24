package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Theme;

public class ClickGuiModule extends Module {
    public final ModeSetting    theme      = add(new ModeSetting("Theme", "Purple", Theme.NAMES));
    public final ModeSetting    background = add(new ModeSetting("Background", "Dim", "Dim", "Gradient", "None"));
    public final NumberSetting  opacity    = add(new NumberSetting("Opacity", 0.94, 0.4, 1.0, 0.02));
    public final BooleanSetting animations = add(new BooleanSetting("Animations", true));
    public final NumberSetting  animSpeed  = add(new NumberSetting("Anim speed", 5, 1, 10, 1));
    public final NumberSetting  radius     = add(new NumberSetting("Corner radius", 5, 0, 8, 1));
    public final BooleanSetting glow       = add(new BooleanSetting("Window glow", true));
    public final BooleanSetting tooltips   = add(new BooleanSetting("Tooltips", true));
    public final BooleanSetting helpBar    = add(new BooleanSetting("Help bar", true));

    public ClickGuiModule() { super("ClickGUI", Category.CLIENT, "Look and feel of this menu"); }

    @Override public boolean toggleable() { return false; }
}
