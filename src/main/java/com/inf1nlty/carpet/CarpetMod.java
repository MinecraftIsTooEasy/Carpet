package com.inf1nlty.carpet;

import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;
import net.xiaoyu233.fml.reload.event.MITEEvents;

public class CarpetMod implements ModInitializer {

    public static final String NAMESPACE = "carpet";

    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(NAMESPACE);
        MITEEvents.MITE_EVENT_BUS.register(new FMLEvents());
    }
}