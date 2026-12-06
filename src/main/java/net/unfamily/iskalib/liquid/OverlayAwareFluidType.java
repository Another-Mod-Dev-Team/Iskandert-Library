package net.unfamily.iskalib.liquid;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * {@link FluidType} that consults {@link LiquidBehaviorRegistry} overlays at runtime for
 * infinity ({@code canConvertToSource}) and loggable-driven hydrate / boating behaviour.
 * <p>
 * On NeoForge 26, custom fluids always apply their own travel (always {@code return true}) so
 * movement never no-ops when {@code isInWater()} is false. Default travel mirrors vanilla lava
 * including edge {@code jumpOutOfFluid}; optional {@link LiquidTypeProperties#fullWaterTravel()}
 * switches to water-style physics.
 */
public final class OverlayAwareFluidType extends FluidType {
    private final Identifier sourceFluidId;
    private final boolean registeredCanConvertToSource;
    private final boolean registeredCanHydrate;
    private final boolean registeredSupportsBoating;
    private final boolean fullWaterTravel;

    public OverlayAwareFluidType(
            Properties properties,
            Identifier sourceFluidId,
            boolean registeredCanConvertToSource,
            boolean registeredCanHydrate,
            boolean registeredSupportsBoating,
            boolean fullWaterTravel
    ) {
        super(properties);
        this.sourceFluidId = sourceFluidId;
        this.registeredCanConvertToSource = registeredCanConvertToSource;
        this.registeredCanHydrate = registeredCanHydrate;
        this.registeredSupportsBoating = registeredSupportsBoating;
        this.fullWaterTravel = fullWaterTravel;
    }

    public Identifier sourceFluidId() {
        return sourceFluidId;
    }

    @Override
    public boolean canConvertToSource(FluidState state, LevelReader reader, BlockPos pos) {
        return LiquidBehaviorRegistry.canConvertToSource(sourceFluidId, registeredCanConvertToSource);
    }

    @Override
    public boolean canConvertToSource(FluidStack stack) {
        return LiquidBehaviorRegistry.canConvertToSource(sourceFluidId, registeredCanConvertToSource);
    }

    @Override
    public boolean canHydrate(Entity entity) {
        return LiquidBehaviorRegistry.isLoggable(sourceFluidId, registeredCanHydrate);
    }

    @Override
    public boolean canHydrate(FluidState state, BlockGetter getter, BlockPos pos, BlockState source, BlockPos sourcePos) {
        return LiquidBehaviorRegistry.isLoggable(sourceFluidId, registeredCanHydrate);
    }

    @Override
    public boolean canHydrate(FluidStack stack) {
        return LiquidBehaviorRegistry.isLoggable(sourceFluidId, registeredCanHydrate);
    }

    @Override
    public boolean supportsBoating(AbstractBoat boat) {
        return LiquidBehaviorRegistry.isLoggable(sourceFluidId, registeredSupportsBoating);
    }

    @Override
    public boolean supportsBoating(FluidState state, AbstractBoat boat) {
        return LiquidBehaviorRegistry.isLoggable(sourceFluidId, registeredSupportsBoating);
    }

    @Override
    public boolean move(FluidState state, LivingEntity entity, Vec3 movementVector, double gravity) {
        return moveLiving(entity, movementVector, gravity);
    }

    /**
     * NeoForge 26.1+ overload used by {@code LivingEntity.moveInFluid(FluidType, ...)}.
     * Declared without {@code @Override} so the library still compiles against slightly older
     * 26.1.x where only the {@link FluidState} signature exists; at runtime on newer NeoForge
     * this method overrides the FluidType hook.
     */
    public boolean move(LivingEntity entity, Vec3 movementVector, double gravity) {
        return moveLiving(entity, movementVector, gravity);
    }

    private boolean moveLiving(LivingEntity entity, Vec3 movementVector, double gravity) {
        if (fullWaterTravel) {
            travelWaterLike(entity, movementVector, gravity);
        } else {
            travelLavaLike(entity, movementVector, gravity);
        }
        return true;
    }

    /** Mirrors vanilla {@code LivingEntity#travelInLava} including edge jump-out. */
    private static void travelLavaLike(LivingEntity entity, Vec3 movementVector, double gravity) {
        boolean falling = entity.getDeltaMovement().y <= 0.0D;
        double oldY = entity.getY();
        entity.moveRelative(0.02F, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 motion = entity.getDeltaMovement().multiply(0.5D, 0.8D, 0.5D);
        entity.setDeltaMovement(fluidFallingAdjusted(gravity, falling, motion));
        if (gravity != 0.0D) {
            entity.setDeltaMovement(entity.getDeltaMovement().add(0.0D, -gravity / 4.0D, 0.0D));
        }
        jumpOutOfFluid(entity, oldY);
    }

    /**
     * Mirrors vanilla {@code LivingEntity#travelInWater} (SWIM_SPEED, slowdown, climbable)
     * including edge jump-out. Used only when {@link LiquidTypeProperties#fullWaterTravel()} is on.
     */
    private static void travelWaterLike(LivingEntity entity, Vec3 movementVector, double gravity) {
        boolean falling = entity.getDeltaMovement().y <= 0.0D;
        double oldY = entity.getY();
        float slowDown = entity.isSprinting() ? 0.9F : 0.8F;
        float speed = 0.02F;
        float waterWalker = (float) entity.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);
        if (!entity.onGround()) {
            waterWalker *= 0.5F;
        }
        if (waterWalker > 0.0F) {
            slowDown += (0.54600006F - slowDown) * waterWalker;
            speed += (entity.getSpeed() - speed) * waterWalker;
        }
        if (entity.hasEffect(MobEffects.DOLPHINS_GRACE)) {
            slowDown = 0.96F;
        }
        speed *= (float) entity.getAttributeValue(NeoForgeMod.SWIM_SPEED);
        entity.moveRelative(speed, movementVector);
        entity.move(MoverType.SELF, entity.getDeltaMovement());
        Vec3 ladderMovement = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.onClimbable()) {
            ladderMovement = new Vec3(ladderMovement.x, 0.2D, ladderMovement.z);
        }
        ladderMovement = ladderMovement.multiply(slowDown, 0.8F, slowDown);
        entity.setDeltaMovement(fluidFallingAdjusted(gravity, falling, ladderMovement));
        jumpOutOfFluid(entity, oldY);
    }

    /** Mirrors vanilla {@code LivingEntity#jumpOutOfFluid}. */
    private static void jumpOutOfFluid(LivingEntity entity, double oldY) {
        Vec3 movement = entity.getDeltaMovement();
        if (entity.horizontalCollision && entity.isFree(movement.x, movement.y + 0.6F - entity.getY() + oldY, movement.z)) {
            entity.setDeltaMovement(movement.x, 0.3F, movement.z);
        }
    }

    /** Mirrors vanilla {@code LivingEntity#getFluidFallingAdjustedMovement} without calling protected API. */
    private static Vec3 fluidFallingAdjusted(double gravity, boolean falling, Vec3 delta) {
        if (gravity != 0.0D && falling) {
            double y = delta.y;
            double adjusted = y - gravity / 16.0D;
            if (Math.abs(y - 0.005D) >= 0.003D && Math.abs(y - gravity / 16.0D) < 0.003D) {
                adjusted = -0.003D;
            }
            return new Vec3(delta.x, adjusted, delta.z);
        }
        return delta.add(0.0D, -gravity / 16.0D, 0.0D);
    }
}
