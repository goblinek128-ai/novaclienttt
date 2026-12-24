package com.nova.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Targets {
    private Targets() {}

    public static boolean valid(Entity e, boolean hostiles, boolean players) {
        return valid(e, hostiles, players, false);
    }

    public static boolean valid(Entity e, boolean hostiles, boolean players, boolean animals) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive()) return false;
        if (hostiles && le instanceof Monster) return true;
        if (animals && le instanceof AnimalEntity) return true;
        if (players && le instanceof PlayerEntity p) return !p.isSpectator();
        return false;
    }

    /** distance from the eyes of `from` to the closest point of `to`'s hitbox (what the server uses for reach) */
    public static double reach(Entity from, Entity to) {
        Vec3d eye = from.getEyePos();
        Box b = to.getBoundingBox();
        Vec3d c = new Vec3d(MathHelper.clamp(eye.x, b.minX, b.maxX),
                            MathHelper.clamp(eye.y, b.minY, b.maxY),
                            MathHelper.clamp(eye.z, b.minZ, b.maxZ));
        return eye.distanceTo(c);
    }

    public static boolean weapon(PlayerEntity p) {
        ItemStack s = p.getMainHandStack();
        return s.isIn(ItemTags.SWORDS) || s.isIn(ItemTags.AXES);
    }

    /** chest-height aim point */
    public static Vec3d chest(Entity e) {
        return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.75, e.getZ());
    }

    public static Vec3d aim(Entity e, String bone) {
        return switch (bone) {
            case "Head" -> new Vec3d(e.getX(), e.getEyeY(), e.getZ());
            case "Feet" -> new Vec3d(e.getX(), e.getY() + 0.2, e.getZ());
            default -> chest(e);
        };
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
