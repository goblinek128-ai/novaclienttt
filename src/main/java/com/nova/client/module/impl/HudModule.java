package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;

public class HudModule extends Module {
    public final BooleanSetting watermark  = add(new BooleanSetting("Watermark", true));
    public final BooleanSetting moduleList = add(new BooleanSetting("Module list", true));
    public final ModeSetting    listSide   = add(new ModeSetting("List side", "Right", "Right", "Left"));
    public final BooleanSetting fps        = add(new BooleanSetting("FPS", false));
    public final BooleanSetting coords     = add(new BooleanSetting("Coords", false));

    public HudModule() {
        super("HUD", Category.CLIENT, "On-screen info and module list");
        persist = true;
    }
}
