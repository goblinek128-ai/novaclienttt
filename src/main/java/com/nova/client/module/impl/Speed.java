package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.MoveUtil;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

public class Speed extends Module {
    private final NumberSetting multiplier = add(new NumberSetting("Multiplier", 1.4, 1.0, 3.0, 0.05));
    private final BooleanSetting onlyGround = add(new BooleanSetting("Only on ground", true));

    private static final double BASE = 0.2806; // vanilla sprint speed, blocks/tick

    public Speed() { super("Speed", Category.MOVEMENT, "Moves faster than vanilla"); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (!MoveUtil.moving() || p.isSneaking() || p.isTouchingWater() || p.isClimbing()) return;
        if (onlyGround.get() && !p.isOnGround()) return;

        double[] d = MoveUtil.dir(p.getYaw());
        double sp = BASE * multiplier.get();
        Vec3d v = p.getVelocity();
        p.setVelocity(d[0] * sp, v.y, d[1] * sp);
    }
}
