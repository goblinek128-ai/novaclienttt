package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

public class KillAura extends Module {
    private final NumberSetting range   = add(new NumberSetting("Range", 3.0, 1.0, 6.0, 0.1));
    private final NumberSetting charge  = add(new NumberSetting("Min charge", 1.0, 0.5, 1.0, 0.05));
    private final ModeSetting   sort    = add(new ModeSetting("Sort", "Distance", "Distance", "Health", "Angle"));
    private final BooleanSetting hostiles   = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting players    = add(new BooleanSetting("Players", false));
    private final BooleanSetting animals    = add(new BooleanSetting("Animals", false));
    private final BooleanSetting los        = add(new BooleanSetting("Need LOS", true));
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapon only", false));
    private final BooleanSetting rotate     = add(new BooleanSetting("Rotate", false));

    public KillAura() { super("KillAura", Category.COMBAT, "Auto-attacks targets in reach"); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (mc.currentScreen != null || mc.interactionManager == null) return;
        if (!p.isAlive() || p.isUsingItem()) return;
        if (weaponOnly.get() && !Targets.weapon(p)) return;
        if (p.getAttackCooldownProgress(0.5f) < charge.getF()) return;

        LivingEntity target = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!Targets.valid(e, hostiles.get(), players.get(), animals.get())) continue;
            LivingEntity le = (LivingEntity) e;
            double d = p.distanceTo(le);
            if (d > range.get()) continue;
            if (los.get() && !p.canSee(le)) continue;

            double score;
            if (sort.is("Health")) score = le.getHealth();
            else if (sort.is("Angle")) {
                float[] r = Targets.rotations(p.getEyePos(), Targets.chest(le));
                score = Math.hypot(MathHelper.wrapDegrees(r[0] - p.getYaw()), r[1] - p.getPitch());
            } else score = d;

            if (score < bestScore) { bestScore = score; target = le; }
        }
        if (target == null) return;

        if (rotate.get()) {
            float[] r = Targets.rotations(p.getEyePos(), target.getBoundingBox().getCenter());
            p.setYaw(r[0]);
            p.setPitch(r[1]);
        }

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
    }
}
