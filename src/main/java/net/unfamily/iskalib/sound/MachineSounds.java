package net.unfamily.iskalib.sound;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.unfamily.iskalib.IskaLib;

/**
 * Shared machine work sounds for consumer mods (AI, Steam Edition, etc.).
 */
public final class MachineSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, IskaLib.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> CRUSHER_WORK = SOUND_EVENTS.register(
            "crusher_work",
            key -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "crusher_work")));

    /**
     * Shared work loop for induction-family machines ({@code induction_machines.ogg}).
     */
    public static final DeferredHolder<SoundEvent, SoundEvent> INDUCTION_MACHINES = SOUND_EVENTS.register(
            "induction_machines",
            key -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "induction_machines")));

    /** Heavy Press impact / work cue ({@code press.ogg}). */
    public static final DeferredHolder<SoundEvent, SoundEvent> PRESS_WORK = SOUND_EVENTS.register(
            "press_work",
            key -> SoundEvent.createVariableRangeEvent(
                    Identifier.fromNamespaceAndPath(IskaLib.MOD_ID, "press_work")));

    private MachineSounds() {}

    public static void register(IEventBus bus) {
        SOUND_EVENTS.register(bus);
    }
}
