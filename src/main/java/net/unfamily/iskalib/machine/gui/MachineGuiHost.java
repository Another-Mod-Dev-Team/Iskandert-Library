package net.unfamily.iskalib.machine.gui;

import java.util.List;
import net.unfamily.iskalib.machine.MachineBlockEntity;
import net.unfamily.iskalib.machine.SideConfigMap;
import net.unfamily.iskalib.machine.factory.FactoryController;
import net.unfamily.iskalib.machine.lock.InputMarks;
import net.unfamily.iskalib.machine.lock.SlotLocks;
import net.unfamily.iskalib.machine.power.MachinePowerChannel;
import org.jetbrains.annotations.Nullable;

/**
 * SPI: what a machine BE exposes to shared {@code BaseMachineMenu}/{@code BaseMachineScreen}.
 * Consumer mods implement on their BE or adapt from {@link MachineBlockEntity}.
  * @apiNote <strong>BETA — machine engine 0.3.0.0.0.</strong> The machine engine is in beta:
 *     new features are still being added. Major breaking changes are unlikely but not guaranteed
 *     to never happen. For persisted machine data, schema migrations from previous versions are
 *     handled on our side where possible (machineDataVersion hook); data persisted by consumer
 *     code on top of the block entity is not covered and stays the consumer's responsibility.
 */
public interface MachineGuiHost {
    MachineBlockEntity asMachine();

    SideConfigMap sideConfigs();

    List<MachinePowerChannel> powerChannels();

    @Nullable
    default FactoryController asFactory() {
        return this instanceof FactoryController fc ? fc : null;
    }

    @Nullable
    default SlotLocks slotLocks() {
        FactoryController factory = asFactory();
        return factory == null ? null : factory.slotLocks();
    }

    @Nullable
    default InputMarks inputMarks() {
        FactoryController factory = asFactory();
        return factory == null ? null : factory.inputMarks();
    }
}
