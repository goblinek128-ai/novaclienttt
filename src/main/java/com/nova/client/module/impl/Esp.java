package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Targets;
import net.minecraft.entity.Entity;

import java.util.HashSet;
import java.util.Set;

/** Outline ESP using the vanilla glow outline (client-side only). */
public class Esp extends Module {
    private final BooleanSetting players  = add(new BooleanSetting("Players", true));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting animals  = add(new BooleanSetting("Animals", false));
    private final NumberSetting  range    = add(new NumberSetting("Range", 64, 8, 128, 4));

    private final Set<Integer> glowing = new HashSet<>();

    public Esp() { super("ESP", Category.RENDER, "Outlines entities through walls"); }

    @Override
    public void onTick() {
        for (Entity e : mc.world.getEntities()) {
            boolean want = Targets.valid(e, hostiles.get(), players.get(), animals.get())
                        && mc.player.distanceTo(e) <= range.get();
            if (want) { if (glowing.add(e.getId())) e.setGlowing(true); }
            else if (glowing.remove(e.getId())) e.setGlowing(false);
        }
    }

    @Override
    public void onDisable() {
        if (mc.world != null)
            for (Entity e : mc.world.getEntities())
                if (glowing.contains(e.getId())) e.setGlowing(false);
        glowing.clear();
    }
}
