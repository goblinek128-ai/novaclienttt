package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;

public class DeathCoords extends Module {
    private boolean announced;

    public DeathCoords() { super("DeathCoords", Category.PLAYER, "Prints your coordinates in chat when you die"); }

    @Override
    public void onTick() {
        if (mc.currentScreen instanceof DeathScreen) {
            if (announced) return;
            announced = true;
            BlockPos b = mc.player.getBlockPos();
            String dim = mc.world.getRegistryKey().getValue().toString();
            mc.player.sendMessage(Text.literal("[Nova] Died at " + b.getX() + " " + b.getY() + " " + b.getZ() + " (" + dim + ")"), false);
        } else announced = false;
    }
}
