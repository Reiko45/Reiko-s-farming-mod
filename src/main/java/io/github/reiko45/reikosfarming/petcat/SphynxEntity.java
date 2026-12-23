package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A Sphynx: no fur, all wrinkles and ears, and warm as a hot water bottle. It feels the cold: it curls up by any fire, furnace or stove
 * it finds. Knit it a {@link PetCats#CAT_SWEATER Cat Sweater}, in any colour of yarn, and it wears it (shears take it off). Beside you
 * it keeps you warm in the cold.
 */
public class SphynxEntity extends PetCatEntity {
    /** How near you it must be to warm you, in blocks, and how far off it feels a fire. */
    public static final double WARMS_WITHIN = 3.0;
    public static final int FEELS_FIRE = 8;
    private static final List<String> COATS = List.of("pink", "patched", "grey");
    private static final EntityDataAccessor<ItemStack> DATA_SWEATER = SynchedEntityData.defineId(SphynxEntity.class, EntityDataSerializers.ITEM_STACK);

    public SphynxEntity(EntityType<? extends SphynxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(10.0, 0.31, 3.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(7, new BaskByFireGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SWEATER, ItemStack.EMPTY);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    // --- Its sweater

    /** What it's wearing, or empty. */
    public ItemStack getSweater() {
        return entityData.get(DATA_SWEATER);
    }

    public void setSweater(ItemStack sweater) {
        entityData.set(DATA_SWEATER, sweater);
    }

    /** The colour of the sweater it has on. */
    public int sweaterColor() {
        return DyedItemColor.getOrDefault(getSweater(), PetCats.SWEATER_COLOR);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean on = held.is(PetCats.CAT_SWEATER.get()) && !ItemStack.isSameItemSameComponents(held, getSweater());
        boolean off = held.is(Tags.Items.TOOLS_SHEAR) && !getSweater().isEmpty();
        if (!isTame() || !isOwnedBy(player) || isBaby() || !on && !off) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            if (!getSweater().isEmpty()) {
                spawnAtLocation(getSweater().copy());
            }
            setSweater(on ? held.copyWithCount(1) : ItemStack.EMPTY);
            if (on) {
                held.consume(1, player);
                playSound(Voices.CAT_TRILL.get(), 1.0F, 1.0F);
            }
            playSound(on ? SoundEvents.ARMOR_EQUIP_LEATHER.value() : SoundEvents.SHEEP_SHEAR, 1.0F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!getSweater().isEmpty()) {
            spawnAtLocation(getSweater());
        }
    }

    // --- Warm

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || tickCount % 40 != 0 || !isTame() || isBaby()) {
            return;
        }
        LivingEntity owner = ownerWithin(WARMS_WITHIN);
        if (owner != null) {
            // As long as it's beside you, and a little after.
            owner.addEffect(new MobEffectInstance(Knitting.WARMTH, 100, 0, true, false, true), this);
        }
    }

    /** The nearest fire within {@value #FEELS_FIRE} blocks that it could curl up by, or null. */
    @Nullable
    public BlockPos nearestFire() {
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), FEELS_FIRE, 2, FEELS_FIRE)) {
            if (ColdWeather.isBurning(level().getBlockState(pos))) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Where to lie by the fire at {@code fire}: a step off it, on the floor, not in it. */
    @Nullable
    private BlockPos hearth(BlockPos fire) {
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(fire.offset(-2, -1, -2), fire.offset(2, 0, 2))) {
            int off = Math.max(Math.abs(pos.getX() - fire.getX()), Math.abs(pos.getZ() - fire.getZ()));
            if (off >= 1 && level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && !ColdWeather.isBurning(level().getBlockState(pos))
                    && level().getFluidState(pos).isEmpty() && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)
                    && !ColdWeather.isBurning(level().getBlockState(pos.below())) && (best == null || pos.distSqr(blockPosition()) < best.distSqr(blockPosition()))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (!getSweater().isEmpty()) {
            tag.put("Sweater", getSweater().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        HolderLookup.Provider registries = registryAccess();
        setSweater(tag.contains("Sweater") ? ItemStack.parseOptional(registries, tag.getCompound("Sweater")) : ItemStack.EMPTY);
    }

    /** Off to the fire, and curl up in front of it. */
    private final class BaskByFireGoal extends Goal {
        private static final int LOOK_INTERVAL = 100;
        private static final int NAP = 1200;

        @Nullable
        private BlockPos fire;
        @Nullable
        private BlockPos bed;
        private int nextLook;
        private int ticks;

        BaskByFireGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isTame() || isOrderedToSit() || isPassenger() || isLeashed() || BarnCats.isHoused(SphynxEntity.this) || isInLove()) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL);
            fire = nearestFire();
            bed = fire == null ? null : hearth(fire);
            return bed != null && ownerNear();
        }

        /** It won't stay by a fire while you walk off without it. */
        private boolean ownerNear() {
            LivingEntity owner = getOwner();
            return owner == null || owner.level() != level() || distanceToSqr(owner) < 144.0;
        }

        @Override
        public boolean canContinueToUse() {
            return bed != null && ticks < NAP && !isOrderedToSit() && !isLeashed() && !isInLove() && hurtTime == 0 && ownerNear()
                    && (ticks % 20 != 0 || ColdWeather.isBurning(level().getBlockState(fire)));
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks += 2;
            Vec3 at = Vec3.atBottomCenterOf(bed);
            if (distanceToSqr(at) > 0.7) {
                setLying(false);
                if (distanceToSqr(at) < 4.0) {
                    getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8); // a path may stop a step short of it
                } else if (ticks % 20 == 2 || getNavigation().isDone()) {
                    getNavigation().moveTo(at.x, at.y, at.z, 1.0);
                }
                if (ticks > 300 && !isLying()) {
                    ticks = NAP; // can't get there
                }
                return;
            }
            getNavigation().stop();
            setLying(true);
        }

        @Override
        public void stop() {
            setLying(false);
            bed = null;
            nextLook = reducedTickDelay(LOOK_INTERVAL * 2);
        }
    }
}
