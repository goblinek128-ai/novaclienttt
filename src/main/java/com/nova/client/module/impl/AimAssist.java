package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public class AimAssist extends Module {
    private final NumberSetting range = add(new NumberSetting("Range", 4.5, 1.0, 8.0, 0.1));
    private final NumberSetting fov   = add(new NumberSetting("FOV", 90, 10, 360, 5));
    private final NumberSetting speed = add(new NumberSetting("Speed", 8, 1, 50, 1)); // % of remaining angle per tick
    private final ModeSetting   bone  = add(new ModeSetting("Aim at", "Chest", "Head", "Chest", "Feet"));
    private final BooleanSetting vertical   = add(new BooleanSetting("Vertical", true));
    private final BooleanSetting onlyAttack = add(new BooleanSetting("Only on attack", true));
    private final BooleanSetting los        = add(new BooleanSetting("Need LOS", true));
    private final BooleanSetting hostiles   = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting players    = add(new BooleanSetting("Players", false));
    private final BooleanSetting animals    = add(new BooleanSetting("Animals", false));

    public AimAssist() { super("AimAssist", Category.COMBAT, "Smoothly pulls your aim toward targets"); }

    @Override
    public void onFrame(float dt) {
        ClientPlayerEntity p = mc.player;
        if (!p.isAlive() || p.isUsingItem()) return;
        if (onlyAttack.get() && !mc.options.attackKey.isPressed()) return;

        Vec3d eye = p.getEyePos();
        float bestYaw = 0, bestPitch = 0;
        double bestAng = Double.MAX_VALUE;
        boolean found = false;

        for (Entity e : mc.world.getEntities()) {
            if (!Targets.valid(e, hostiles.get(), players.get(), animals.get())) continue;
            LivingEntity le = (LivingEntity) e;
            if (p.distanceTo(le) > range.get()) continue;
            if (los.get() && !p.canSee(le)) continue;

            float[] r = Targets.rotations(eye, Targets.aim(le, bone.get()));
            float dy = MathHelper.wrapDegrees(r[0] - p.getYaw());
            float dp = r[1] - p.getPitch();
            if (Math.abs(dy) > fov.get() / 2.0) continue;

            double ang = Math.hypot(dy, dp);
            if (ang < bestAng) { bestAng = ang; bestYaw = dy; bestPitch = dp; found = true; }
        }
        if (!found) return;

        // frame-rate independent exponential smoothing
        double s = speed.get() / 100.0;
        double f = 1.0 - Math.pow(1.0 - s, dt * 20.0);

        // changeLookDirection(dx, dy) multiplies by 0.15 internally and clamps pitch
        double dx = bestYaw * f / 0.15;
        double dyy = vertical.get() ? bestPitch * f / 0.15 : 0;
        p.changeLookDirection(dx, dyy);
    }
}
