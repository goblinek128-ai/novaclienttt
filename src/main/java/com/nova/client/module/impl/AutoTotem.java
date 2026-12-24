package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class AutoTotem extends Module {
    private final BooleanSetting always = add(new BooleanSetting("Always", true));
    private final NumberSetting health  = add(new NumberSetting("Below health", 10, 1, 20, 1));
    private final NumberSetting delay   = add(new NumberSetting("Delay (ms)", 100, 0, 500, 10));

    private long last;

    public AutoTotem() { super("AutoTotem", Category.COMBAT, "Keeps a Totem of Undying in your offhand"); }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (mc.interactionManager == null) return;
        if (mc.currentScreen != null && !(mc.currentScreen instanceof InventoryScreen)) return;
        if (p.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
        if (!always.get() && p.getHealth() + p.getAbsorptionAmount() > health.get()) return;

        long now = System.currentTimeMillis();
        if (now - last < (long) delay.get()) return;

        for (int i = 0; i < 36; i++) {
            if (!p.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) continue;
            int slot = i < 9 ? 36 + i : i;   // hotbar 0-8 -> 36-44, main 9-35 -> same
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, slot, 40, SlotActionType.SWAP, p);
            last = now;
            return;
        }
    }
}
