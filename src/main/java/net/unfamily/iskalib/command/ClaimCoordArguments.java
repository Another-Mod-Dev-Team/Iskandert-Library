package net.unfamily.iskalib.command;

import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.unfamily.iskalib.IskaLib;

/**
 * Registers {@link ClaimCoordArgument} so clients can tab-complete looked-at coordinates.
 */
public final class ClaimCoordArguments {
    private ClaimCoordArguments() {}

    public static final DeferredRegister<ArgumentTypeInfo<?, ?>> COMMAND_ARGUMENT_TYPES =
            DeferredRegister.create(Registries.COMMAND_ARGUMENT_TYPE, IskaLib.MOD_ID);

    static {
        COMMAND_ARGUMENT_TYPES.register(
                "claim_coord",
                () -> ArgumentTypeInfos.registerByClass(ClaimCoordArgument.class, ClaimCoordArgument.INFO));
    }

    public static void register(IEventBus modEventBus) {
        COMMAND_ARGUMENT_TYPES.register(modEventBus);
    }
}
