package net.unfamily.iskalib;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.unfamily.iskalib.explosion.ExplosionSystem;
import net.unfamily.iskalib.gas.IskaLibGases;
import net.unfamily.iskalib.liquid.IskaLibLiquids;
import net.unfamily.iskalib.gas.GasJsonLoader;
import net.unfamily.iskalib.liquid.LiquidJsonLoader;
import net.unfamily.iskalib.shop.ShopCurrencyCatalog;
import net.unfamily.iskalib.stage.StageBootstrap;
import net.unfamily.iskalib.tool.ToolBehaviorLoader;

//change_hash
@Mod(IskaLib.MOD_ID)
public class IskaLib {
    public static final String MOD_ID = "iska_lib";
    public static final Logger LOGGER = LogUtils.getLogger();

    public IskaLib(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, IskaLibConfig.SPEC);
        if (ModList.get().isLoaded("ftbquests")) {
            try {
                Class.forName("net.unfamily.iskalib.integration.ftbquests.FtbQuestsIntegration")
                        .getMethod("init").invoke(null);
            } catch (Throwable t) {
                LOGGER.error("Failed to initialize FTB Quests integration", t);
            }
        }
        if (ModList.get().isLoaded("embersquesting")) {
            try {
                Class.forName("net.unfamily.iskalib.integration.emberquests.EmberQuestsIntegration")
                        .getMethod("init")
                        .invoke(null);
            } catch (Throwable error) {
                LOGGER.error("Failed to initialize Ember's Questing integration", error);
            }
        }
        if (ModList.get().isLoaded("ftbultimine")) {
            try {
                Class.forName("net.unfamily.iskalib.integration.ftbultimine.FtbUltimineIntegration")
                        .getMethod("init")
                        .invoke(null);
            } catch (Throwable error) {
                LOGGER.error("Failed to initialize FTB Ultimine integration", error);
            }
        }
        net.unfamily.iskalib.flux.IskaLibParticles.register(modEventBus);
        net.unfamily.iskalib.command.ClaimCoordArguments.register(modEventBus);
        IskaLibGases.initLibrary(modEventBus);
        IskaLibLiquids.initLibrary(modEventBus);
        // Hidden GUI-only blocks (half_sound): binds with the shared BLOCKS/ITEMS registers.
        net.unfamily.iskalib.client.gui.MachineGuiIcons.init();
        LiquidJsonLoader.bootstrapAndRegister(true);
        GasJsonLoader.bootstrapAndRegister(true);
        ToolBehaviorLoader.loadAllBootstrap();
        net.unfamily.iskalib.load.BootstrapDatapackLoads.flush();
        IskaLibCreativeTabs.registerIfNeeded(modEventBus);
        StageBootstrap.install();
        net.unfamily.iskalib.team.TeamBootstrap.install();
        net.unfamily.iskalib.claim.ClaimBootstrap.install();
        modEventBus.addListener(net.unfamily.iskalib.network.IskaLibNetworking::register);
        modEventBus.addListener(IskaLibGases::registerCapabilities);
        modEventBus.addListener(net.unfamily.iskalib.crafting.RecipeBundleBridgeHooks::onAddPackFinders);
        NeoForge.EVENT_BUS.register(ExplosionSystem.class);
        NeoForge.EVENT_BUS.register(net.unfamily.iskalib.claim.AdminClaimExplosionHooks.class);
        ShopCurrencyCatalog.bootstrapFromJar();
        ShopCurrencyCatalog.installAsDefaultListener();
        if (isPhysicalClient()) {
            try {
                Class.forName("net.unfamily.iskalib.client.marker.VanillaWorldMarkerClientHooks")
                        .getMethod("registerIfNeeded", IEventBus.class)
                        .invoke(null, NeoForge.EVENT_BUS);
            } catch (Throwable t) {
                LOGGER.error("Failed to register vanilla world marker client hooks", t);
            }
            try {
                Class.forName("net.unfamily.iskalib.client.claim.map.AdminClaimMapBootstrap")
                        .getMethod("hookOnce")
                        .invoke(null);
            } catch (Throwable t) {
                LOGGER.error("Failed to hook admin claim map overlays", t);
            }
        }
    }

    @EventBusSubscriber(modid = MOD_ID)
    public static final class ServerHooks {
        private ServerHooks() {}

        @SubscribeEvent
        public static void onServerStarting(ServerStartingEvent event) {
            try {
                net.unfamily.iskalib.team.TeamProviderRegistry.initAvailable();
            } catch (Throwable t) {
                LOGGER.error("Failed to initialize team providers", t);
            }
            try {
                net.unfamily.iskalib.claim.AdminClaimChunkloads.refresh(event.getServer());
            } catch (Throwable t) {
                LOGGER.error("Failed to apply admin claim chunkloads", t);
            }
        }

        @SubscribeEvent
        public static void onServerStopping(net.neoforged.neoforge.event.server.ServerStoppingEvent event) {
            try {
                net.unfamily.iskalib.claim.AdminClaimChunkloads.clear(event.getServer());
            } catch (Throwable t) {
                LOGGER.error("Failed to clear admin claim chunkloads", t);
            }
        }
    }

    /** Prefer FML dist — Class.forName(Minecraft) is unreliable under DistCleaner on dedicated. */
    public static boolean isPhysicalClient() {
        return FMLEnvironment.dist == Dist.CLIENT;
    }
}
