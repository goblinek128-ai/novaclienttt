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
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

/**
 * Hold the keybind (default R): locks onto a target, chases it and hits it
 * every time the attack is charged and the hitbox is in reach.
 */
public class KillAura extends Module {
    private static final double BASE = 0.2806; // vanilla sprint speed, blocks/tick

    private final BooleanSetting hold   = add(new BooleanSetting("Hold key to use", true));
    private final NumberSetting reach   = add(new NumberSetting("Reach", 3.0, 1.0, 6.0, 0.1));
    private final NumberSetting search  = add(new NumberSetting("Search range", 8, 3, 16, 1));
    private final NumberSetting lose    = add(new NumberSetting("Lose range", 16, 6, 40, 1));
    private final BooleanSetting follow = add(new BooleanSetting("Follow target", true));
    private final NumberSetting followSpeed = add(new NumberSetting("Follow speed", 1.15, 1.0, 2.0, 0.05));
    private final NumberSetting stopDist    = add(new NumberSetting("Stop distance", 1.8, 1.0, 3.0, 0.1));
    private final BooleanSetting autoJump   = add(new BooleanSetting("Auto jump", true));
    private final BooleanSetting rotate     = add(new BooleanSetting("Rotate", true));
    private final NumberSetting predict     = add(new NumberSetting("Prediction", 1.0, 0.0, 5.0, 0.5));
    private final NumberSetting charge      = add(new NumberSetting("Min charge", 1.0, 0.5, 1.0, 0.05));
    private final ModeSetting   sort        = add(new ModeSetting("Sort", "Distance", "Distance", "Health", "Angle"));
    private final BooleanSetting players    = add(new BooleanSetting("Players", true));
    private final BooleanSetting hostiles   = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting animals    = add(new BooleanSetting("Animals", false));
    private final BooleanSetting los        = add(new BooleanSetting("Need LOS to hit", true));
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapon only", false));

    private LivingEntity locked;

    public KillAura() {
        super("KillAura", Category.COMBAT, "Hold its key: locks on, chases and hits the target");
        key = GLFW.GLFW_KEY_R;
    }

    @Override public boolean holdToActivate() { return hold.get(); }
    @Override public void onDisable() { locked = null; }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (mc.currentScreen != null || mc.interactionManager == null || !p.isAlive()) return;
        if (weaponOnly.get() && !Targets.weapon(p)) return;

        if (locked != null && !stillValid(p, locked)) locked = null;
        if (locked == null) locked = acquire(p);
        if (locked == null) return;
        LivingEntity t = locked;

        // where the target is going
        Vec3d vel = new Vec3d(t.getX() - t.prevX, 0, t.getZ() - t.prevZ);
        Vec3d aimAt = Targets.chest(t).add(vel.multiply(predict.get()));

        if (rotate.get()) {
            float[] r = Targets.rotations(p.getEyePos(), aimAt);
            p.setYaw(r[0]);
            p.setPitch(MathHelper.clamp(r[1], -90f, 90f));
        }

        if (follow.get()) chase(p, t, vel);

        // hit as soon as the attack is charged and the hitbox is in reach
        if (p.isUsingItem()) return;
        if (Targets.reach(p, t) > reach.get()) return;
        if (los.get() && !p.canSee(t)) return;
        if (p.getAttackCooldownProgress(0.5f) < charge.getF()) return;

        mc.interactionManager.attackEntity(p, t);
        p.swingHand(Hand.MAIN_HAND);
    }

    private boolean stillValid(ClientPlayerEntity p, LivingEntity t) {
        return Targets.valid(t, hostiles.get(), players.get(), animals.get())
            && p.distanceTo(t) <= lose.get();
    }

    private LivingEntity acquire(ClientPlayerEntity p) {
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (!Targets.valid(e, hostiles.get(), players.get(), animals.get())) continue;
            LivingEntity le = (LivingEntity) e;
            double d = Targets.reach(p, le);
            if (d > search.get()) continue;

            double score;
            if (sort.is("Health")) score = le.getHealth();
            else if (sort.is("Angle")) {
                float[] r = Targets.rotations(p.getEyePos(), Targets.chest(le));
                score = Math.hypot(MathHelper.wrapDegrees(r[0] - p.getYaw()), r[1] - p.getPitch());
            } else score = d;

            if (score < bestScore) { bestScore = score; best = le; }
        }
        return best;
    }

    private void chase(ClientPlayerEntity p, LivingEntity t, Vec3d vel) {
        double tx = t.getX() + vel.x * predict.get();
        double tz = t.getZ() + vel.z * predict.get();
        double dx = tx - p.getX(), dz = tz - p.getZ();
        double hd = Math.hypot(dx, dz);
        if (hd < 1.0E-4) return;

        Vec3d v = p.getVelocity();
        if (hd > stopDist.get()) {
            double sp = BASE * followSpeed.get();
            p.setVelocity(dx / hd * sp, v.y, dz / hd * sp);
            p.setSprinting(true);
            v = p.getVelocity();
        }
        if (autoJump.get() && p.horizontalCollision && p.isOnGround())
            p.setVelocity(v.x, 0.42, v.z);
    }
}
