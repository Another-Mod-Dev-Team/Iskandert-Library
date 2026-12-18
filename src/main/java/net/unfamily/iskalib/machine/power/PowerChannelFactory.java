package net.unfamily.iskalib.machine.power;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.unfamily.iskalib.flux.IUnknownFluxStorage;
import net.unfamily.iskalib.machine.MachineStorage;
import net.unfamily.iskalib.machine.ResizableEnergyHandler;
import org.jetbrains.annotations.Nullable;

/** Builds live {@link MachinePowerChannel} instances from layout specs + storage. 
 * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public final class PowerChannelFactory {
    private PowerChannelFactory() {}

    public static List<MachinePowerChannel> create(
            MachineStorage storage, List<PowerChannelSpec> specs) {
        List<MachinePowerChannel> out = new ArrayList<>();
        if (storage == null || specs == null) {
            return List.copyOf(out);
        }
        for (PowerChannelSpec spec : specs) {
            MachinePowerChannel channel = createOne(storage, spec);
            if (channel != null) {
                out.add(channel);
            }
        }
        return List.copyOf(out);
    }

    @Nullable
    private static MachinePowerChannel createOne(MachineStorage storage, PowerChannelSpec spec) {
        if (spec == null) {
            return null;
        }
        return switch (spec.kind()) {
            case FE -> {
                ResizableEnergyHandler energy = storage.energy();
                yield energy == null
                        ? null
                        : new FePowerChannel(energy, spec.canInsert(), spec.canExtract());
            }
            case UF -> {
                IUnknownFluxStorage uf = storage.unknownFlux();
                yield uf == null ? null : new UfPowerChannel(uf, spec.canInsert(), spec.canExtract());
            }
            case FLUID_TANK, GAS_TANK -> {
                String bound = spec.boundSlotBlockId() != null ? spec.boundSlotBlockId() : spec.id();
                FluidStacksResourceHandler tank = storage.fluidHandler(bound);
                yield tank == null
                        ? null
                        : new TankPowerChannel(
                                bound,
                                spec.kind(),
                                tank,
                                spec.canInsert(),
                                spec.canExtract(),
                                Component.literal(bound));
            }
        };
    }
}
