package com.nova.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public final class Targets {
    private Targets() {}

    public static boolean valid(Entity e, boolean hostiles, boolean players) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive()) return false;
        if (hostiles && le instanceof Monster) return true;
        if (players && le instanceof PlayerEntity p) return !p.isSpectator();
        return false;
    }

    /** chest-height aim point */
    public static Vec3d chest(Entity e) {
        return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.75, e.getZ());
    }

    /** {yaw, pitch} in MC convention (yaw 0 = +Z, pitch + = down) */
    public static float[] rotations(Vec3d from, Vec3d to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        double flat = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, flat));
        return new float[]{yaw, pitch};
    }
}
