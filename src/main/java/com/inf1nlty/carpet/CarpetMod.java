package com.inf1nlty.carpet;

import com.inf1nlty.carpet.config.CarpetConfig;
import com.inf1nlty.carpet.input.CarpetHotkeys;
import com.inf1nlty.carpet.network.CarpetPacketHandler;
import com.inf1nlty.carpet.util.FakePlayerTickListener;
import fi.dy.masa.malilib.config.ConfigManager;
import moddedmite.rustedironcore.api.event.Handlers;
import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;
import net.xiaoyu233.fml.reload.event.MITEEvents;

public class CarpetMod implements ModInitializer {

    public static final String NAMESPACE = "carpet";

    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(NAMESPACE);

        CarpetConfig.getInstance().load();
        ConfigManager.getInstance().registerConfig(CarpetConfig.getInstance());
        CarpetHotkeys.register();

        CarpetPacketHandler.registerAllPackets();

        Handlers.Tick.register(new FakePlayerTickListener());

        MITEEvents.MITE_EVENT_BUS.register(new FMLEvents());
    }
}