package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.NumberSetting;
import com.nova.client.util.MoveUtil;
import net.minecraft.client.network.ClientPlayerEntity;

public class Flight extends Module {
    private final NumberSetting speed    = add(new NumberSetting("Speed", 1.0, 0.1, 5.0, 0.1));
    private final NumberSetting vertical = add(new NumberSetting("Vertical", 1.0, 0.1, 5.0, 0.1));

    public Flight() { super("Flight", Category.MOVEMENT, "Fly: Space = up, Shift = down"); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        double vy = 0;
        if (mc.options.jumpKey.isPressed()) vy += vertical.get() * 0.4;
        if (mc.options.sneakKey.isPressed()) vy -= vertical.get() * 0.4;

        double[] d = MoveUtil.dir(p.getYaw());
        double sp = speed.get() * 0.4;
        p.setVelocity(d[0] * sp, vy, d[1] * sp);
    }
}
