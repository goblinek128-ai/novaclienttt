package com.nova.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;

public final class MoveUtil {
    private MoveUtil() {}

    public static float forward() {
        GameOptions o = MinecraftClient.getInstance().options;
        return (o.forwardKey.isPressed() ? 1 : 0) - (o.backKey.isPressed() ? 1 : 0);
    }

    /** +1 = left, -1 = right */
    public static float strafe() {
        GameOptions o = MinecraftClient.getInstance().options;
        return (o.leftKey.isPressed() ? 1 : 0) - (o.rightKey.isPressed() ? 1 : 0);
    }

    public static boolean moving() { return forward() != 0 || strafe() != 0; }

    /** normalized {x, z} direction of the current input relative to the player's yaw, or {0,0} */
    public static double[] dir(float yawDeg) {
        float f = forward(), s = strafe();
        if (f == 0 && s == 0) return new double[]{0, 0};
        double rad = Math.toRadians(yawDeg);
        double dx = -Math.sin(rad) * f + Math.cos(rad) * s;
        double dz =  Math.cos(rad) * f + Math.sin(rad) * s;
        double len = Math.hypot(dx, dz);
        return new double[]{dx / len, dz / len};
    }
}
