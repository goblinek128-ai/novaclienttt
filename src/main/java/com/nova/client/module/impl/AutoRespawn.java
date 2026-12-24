package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.NumberSetting;
import net.minecraft.client.gui.screen.DeathScreen;

public class AutoRespawn extends Module {
    private final NumberSetting delay = add(new NumberSetting("Delay (ms)", 0, 0, 3000, 100));
    private long deadSince;

    public AutoRespawn() { super("AutoRespawn", Category.PLAYER, "Respawns automatically after dying"); }

    @Override
    public void onTick() {
        if (mc.currentScreen instanceof DeathScreen) {
            long now = System.currentTimeMillis();
            if (deadSince == 0) deadSince = now;
            if (now - deadSince >= (long) delay.get()) { mc.player.requestRespawn(); deadSince = 0; }
        } else deadSince = 0;
    }
}
