package net.unfamily.iskalib.liquid;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

/**
 * Mirrors NeoForge {@link FluidType.Properties} for library liquid registration.
 * <p>
 * {@link #fullWaterTravel()} is API/JSON parity with 26+; on 1.21.1 travel still uses the
 * native water fallback when {@link FluidType#move} returns false (default).
 */
public record LiquidTypeProperties(
        double motionScale,
        boolean canPushEntity,
        boolean canSwim,
        boolean canDrown,
        float fallDistanceModifier,
        boolean canExtinguish,
        boolean canConvertToSource,
        boolean supportsBoating,
        boolean canHydrate,
        @Nullable PathType pathType,
        @Nullable PathType adjacentPathType,
        Rarity rarity,
        int density,
        int temperature,
        int viscosity,
        boolean fullWaterTravel
) {
    /** Water-like NeoForge defaults (extinguish on; travel still uses 1.21.1 water fallback). */
    public static final LiquidTypeProperties DEFAULT = new LiquidTypeProperties(
            0.014D,
            true,
            true,
            true,
            0.5F,
            true,
            false,
            false,
            false,
            PathType.WATER,
            PathType.WATER_BORDER,
            Rarity.COMMON,
            1000,
            300,
            1000,
            false);

    /**
     * Molten metal convention: lava path type, density/viscosity aligned with lava NeoForge values.
     * Temperature {@code >=} {@link #MOLTEN_BURN_TEMPERATURE} is the contact-burn threshold used by
     * library molten blocks on 26+; kept here for datapack/API parity.
     */
    public static final int MOLTEN_BURN_TEMPERATURE = 1000;

    public static final LiquidTypeProperties MOLTEN = new LiquidTypeProperties(
            0.014D,
            true,
            false,
            false,
            DEFAULT.fallDistanceModifier,
            false,
            false,
            false,
            false,
            PathType.LAVA,
            PathType.LAVA,
            DEFAULT.rarity,
            3000,
            1300,
            6000,
            false);

    /** Colossal gelid breezium: cold water-like movement. */
    public static final LiquidTypeProperties COLD_WATER_LIKE = new LiquidTypeProperties(
            DEFAULT.motionScale,
            true,
            true,
            true,
            DEFAULT.fallDistanceModifier,
            DEFAULT.canExtinguish,
            false,
            DEFAULT.supportsBoating,
            DEFAULT.canHydrate,
            DEFAULT.pathType,
            DEFAULT.adjacentPathType,
            DEFAULT.rarity,
            1000,
            260,
            1000,
            false);

    /**
     * When {@code loggable} is set on fluid JSON: water-like FluidType behaviour
     * (hydrate, boating, extinguish). Vanilla {@code SimpleWaterloggedBlock} only stores
     * {@link net.minecraft.world.level.material.Fluids#WATER}, so custom fluids cannot
     * occupy the WATERLOGGED blockstate; this is the supported “loggable” contract.
     */
    public LiquidTypeProperties withLoggableDefaults() {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, true,
                canConvertToSource, true, true, pathType, adjacentPathType, rarity, density, temperature,
                viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanConvertToSource(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                value, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density, temperature,
                viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withSupportsBoating(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, value, canHydrate, pathType, adjacentPathType, rarity, density, temperature,
                viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanHydrate(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, value, pathType, adjacentPathType, rarity, density, temperature,
                viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withTemperature(int temperature) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withViscosity(int viscosity) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withDensity(int density) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanSwim(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, value, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanDrown(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, value, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanExtinguish(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, value,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    /** API/JSON parity with 26+; unused by 1.21.1 travel (native water fallback). */
    public LiquidTypeProperties withFullWaterTravel(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, value);
    }

    FluidType.Properties build(String descriptionId, int lightLevel, LiquidSoundSet sounds) {
        FluidType.Properties props = FluidType.Properties.create()
                .descriptionId(descriptionId)
                .lightLevel(lightLevel)
                .motionScale(motionScale)
                .canPushEntity(canPushEntity)
                .canSwim(canSwim)
                .canDrown(canDrown)
                .fallDistanceModifier(fallDistanceModifier)
                .canExtinguish(canExtinguish)
                .canConvertToSource(canConvertToSource)
                .supportsBoating(supportsBoating)
                .canHydrate(canHydrate)
                .density(density)
                .temperature(temperature)
                .viscosity(viscosity)
                .rarity(rarity);
        if (pathType != null) {
            props.pathType(pathType);
        }
        if (adjacentPathType != null) {
            props.adjacentPathType(adjacentPathType);
        }
        for (var entry : sounds.sounds().entrySet()) {
            props.sound(entry.getKey(), entry.getValue());
        }
        return props;
    }
}
