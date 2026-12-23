package com.nova.client.module.impl;

import com.nova.client.module.Category;
import com.nova.client.module.Module;
import com.nova.client.setting.*;
import com.nova.client.util.Targets;
import net.minecraft.entity.Entity;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.c2s.play.*;

import java.util.concurrent.ConcurrentLinkedQueue;

/** Holds outgoing movement/combat packets and releases them in bursts. */
public class FakeLag extends Module {
    private record Held(Packet<?> packet, long time) {}

    private static final ConcurrentLinkedQueue<Held> QUEUE = new ConcurrentLinkedQueue<>();
    private static volatile ClientConnection conn;
    private static volatile boolean active;
    private static volatile boolean flushing;

    private final NumberSetting delay    = add(new NumberSetting("Delay (ms)", 150, 50, 1000, 10));
    private final BooleanSetting nearOnly = add(new BooleanSetting("Only near target", true));
    private final NumberSetting range    = add(new NumberSetting("Near range", 6.0, 3.0, 12.0, 0.5));
    private final BooleanSetting hostiles = add(new BooleanSetting("Hostiles", true));
    private final BooleanSetting players  = add(new BooleanSetting("Players", true));

    public FakeLag() { super("FakeLag", Category.NETWORK, "Delays outgoing packets, sends them in bursts"); }

    // ---- called from ClientConnectionMixin ----
    public static boolean shouldHold(Packet<?> p) {
        if (flushing || !active) return false;
        return p instanceof PlayerMoveC2SPacket
            || p instanceof PlayerInteractEntityC2SPacket
            || p instanceof PlayerInteractItemC2SPacket
            || p instanceof PlayerInteractBlockC2SPacket
            || p instanceof PlayerActionC2SPacket
            || p instanceof HandSwingC2SPacket
            || p instanceof ClientCommandC2SPacket
            || p instanceof UpdateSelectedSlotC2SPacket;
    }

    public static void hold(Packet<?> p, ClientConnection c) {
        conn = c;
        QUEUE.add(new Held(p, System.currentTimeMillis()));
    }

    public static void flush() {
        ClientConnection c = conn;
        if (c == null || !c.isOpen()) { QUEUE.clear(); return; }
        flushing = true;
        try {
            Held h;
            while ((h = QUEUE.poll()) != null) c.send(h.packet());
        } finally {
            flushing = false;
        }
    }

    public static void reset() {
        active = false;
        QUEUE.clear();
        conn = null;
    }

    // ---- module ----
    @Override
    public void onDisable() {
        active = false;
        flush();
    }

    @Override
    public void onTick() {
        boolean near = !nearOnly.get() || targetNearby();
        active = near;
        if (!near) { flush(); return; }

        Held first = QUEUE.peek();
        if (first != null && System.currentTimeMillis() - first.time() >= (long) delay.get()) flush();
    }

    private boolean targetNearby() {
        for (Entity e : mc.world.getEntities())
            if (Targets.valid(e, hostiles.get(), players.get()) && mc.player.distanceTo(e) <= range.get())
                return true;
        return false;
    }
}
