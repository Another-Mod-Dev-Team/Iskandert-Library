package net.unfamily.iskalib.liquid;

import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.neoforge.fluids.FluidType;
import org.jetbrains.annotations.Nullable;

/**
 * Mirrors NeoForge {@link FluidType.Properties} for library liquid registration.
 * <p>
 * {@link #fullWaterTravel()} is library-only (not a NeoForge FluidType property): when true,
 * {@link OverlayAwareFluidType} uses water-style movement; default is lava-like travel with
 * edge jump-out.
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
        boolean isWaterLike,
        @Nullable PathType pathType,
        @Nullable PathType adjacentPathType,
        Rarity rarity,
        int density,
        int temperature,
        int viscosity,
        boolean fullWaterTravel
) {
    /**
     * Water-like NeoForge defaults for custom fluids on 26+. Fall distance modifier matches
     * {@code NeoForgeMod.WATER_TYPE} ({@code 0}). Travel defaults to lava-like + jump-out unless
     * {@link #fullWaterTravel()} is enabled.
     */
    public static final LiquidTypeProperties DEFAULT = new LiquidTypeProperties(
            0.014D,
            true,
            true,
            true,
            0F,
            true,
            false,
            false,
            false,
            true,
            PathType.WATER,
            PathType.WATER_BORDER,
            Rarity.COMMON,
            1000,
            300,
            1000,
            false);

    /**
     * Molten metal convention: hot (lava-like burn via {@link DimensionTickLiquidBlock}),
     * moderately viscous (not glue), not swimmable. Temperature {@code >=} {@link #MOLTEN_BURN_TEMPERATURE}
     * with {@link PathType#LAVA} triggers ignite + lava hurt on contact.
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
            true,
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
                canConvertToSource, true, true, true, pathType, adjacentPathType, rarity, density, temperature,
                viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanConvertToSource(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                value, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withSupportsBoating(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, value, canHydrate, isWaterLike, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanHydrate(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, value, isWaterLike, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withIsWaterLike(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, value, pathType, adjacentPathType, rarity, density,
                temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withTemperature(int temperature) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withViscosity(int viscosity) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withDensity(int density) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanSwim(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, value, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanDrown(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, value, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    public LiquidTypeProperties withCanExtinguish(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, value,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, fullWaterTravel);
    }

    /** When true, {@link OverlayAwareFluidType} uses water-style travel instead of lava-like default. */
    public LiquidTypeProperties withFullWaterTravel(boolean value) {
        return new LiquidTypeProperties(
                motionScale, canPushEntity, canSwim, canDrown, fallDistanceModifier, canExtinguish,
                canConvertToSource, supportsBoating, canHydrate, isWaterLike, pathType, adjacentPathType, rarity,
                density, temperature, viscosity, value);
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
                .isWaterLike(isWaterLike)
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
