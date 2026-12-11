package carpet;

import carpet.config.CarpetConfig;
import carpet.input.CarpetHotkeys;
import carpet.network.CarpetPacketHandler;
import carpet.util.FakePlayerTickListener;
import carpet.logging.LoggerRegistry;
import moddedmite.rustedironcore.api.event.Handlers;
import net.fabricmc.api.ModInitializer;
import net.xiaoyu233.fml.ModResourceManager;

public class CarpetMod implements ModInitializer {

    public static final String NAMESPACE = "carpet";

    public void onInitialize() {
        ModResourceManager.addResourcePackDomain(NAMESPACE);

        CarpetConfig.initialize();
        CarpetHotkeys.register();

        CarpetPacketHandler.registerAllPackets();
        LoggerRegistry.initialize();

        Handlers.Tick.register(new FakePlayerTickListener());

        Handlers.Command.register(FMLEvents::register);
    }
}
