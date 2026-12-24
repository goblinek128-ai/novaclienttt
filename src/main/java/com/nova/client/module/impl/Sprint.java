package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.BooleanSetting;
import com.nova.client.util.MoveUtil;
import net.minecraft.client.network.ClientPlayerEntity;

public class Sprint extends Module {
    private final BooleanSetting omni = add(new BooleanSetting("All directions", false));

    public Sprint() { super("Sprint", Category.MOVEMENT, "Keeps you sprinting while you move"); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        boolean moving = omni.get() ? MoveUtil.moving() : MoveUtil.forward() > 0;
        if (moving && !p.isSneaking() && !p.horizontalCollision && !p.isUsingItem()
                && p.getHungerManager().getFoodLevel() > 6) {
            p.setSprinting(true);
        }
    }
}
