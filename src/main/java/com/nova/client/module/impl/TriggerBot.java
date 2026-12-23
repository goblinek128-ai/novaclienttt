package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Targets;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

public class TriggerBot extends Module {
    private final NumberSetting charge = add(new NumberSetting("Min charge", 0.9, 0.5, 1.0, 0.05));
    private final NumberSetting delay  = add(new NumberSetting("Delay (ms)", 0, 0, 500, 10));
    private final BooleanSetting hostiles   = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting players    = add(new BooleanSetting("Players", false));
    private final BooleanSetting animals    = add(new BooleanSetting("Animals", false));
    private final BooleanSetting weaponOnly = add(new BooleanSetting("Weapon only", false));

    private boolean armed;
    private long readyAt;

    public TriggerBot() { super("TriggerBot", Category.COMBAT, "Attacks what your crosshair is on"); }

    @Override public void onDisable() { armed = false; }

    @Override
    public void onTick() {
        ClientPlayerEntity p = mc.player;
        if (mc.currentScreen != null || mc.interactionManager == null || p.isUsingItem()) return;
        if (weaponOnly.get() && !Targets.weapon(p)) { armed = false; return; }

        HitResult hit = mc.crosshairTarget;
        if (hit == null || hit.getType() != HitResult.Type.ENTITY) { armed = false; return; }
        Entity e = ((EntityHitResult) hit).getEntity();
        if (!Targets.valid(e, hostiles.get(), players.get(), animals.get())) { armed = false; return; }

        long now = System.currentTimeMillis();
        if (!armed) { armed = true; readyAt = now + (long) delay.get(); }
        if (now < readyAt) return;
        if (p.getAttackCooldownProgress(0.5f) < charge.getF()) return;

        mc.interactionManager.attackEntity(p, e);
        p.swingHand(Hand.MAIN_HAND);
    }
}
