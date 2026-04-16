package com.inf1nlty.carpet.util;

import moddedmite.rustedironcore.api.event.listener.ITickListener;
import net.minecraft.server.MinecraftServer;

public final class FakePlayerTickListener implements ITickListener {

    @Override
    public void onServerTick(MinecraftServer server) {
        if (!TickController.shouldTickEntitiesThisServerTick()) return;
        FakePlayerController.tickFakePlayers();
    }
}
