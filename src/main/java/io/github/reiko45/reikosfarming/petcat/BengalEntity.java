package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * A Bengal: a leopard for the hearthrug, covered in rosettes, and mad about water. Near a pond or a river it sits on the bank, watches,
 * and hooks a fish out every {@code bengalFishTime} ticks or so, which it brings you if you're about and leaves on the bank if you aren't.
 */
public class BengalEntity extends PetCatEntity {
    /** How far off it smells water, in blocks, and how much water makes a fishing spot. */
    public static final int WATER_RANGE = 8;
    public static final int WATER_NEEDED = 9;
    /** How long it watches the water before it pounces, in ticks. */
    public static final int WATCH_TIME = 100;
    private static final List<String> COATS = List.of("brown", "snow", "silver");

    private int nextFish = 1200;
    private int fishCaught;

    public BengalEntity(EntityType<? extends BengalEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createCatAttributes(12.0, 0.34, 4.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(5, new FishGoal());
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && nextFish > 0) {
            nextFish--;
        }
    }

    /** How many fish it has caught. */
    public int fishCaught() {
        return fishCaught;
    }

    /** It's in the mood for fish now. */
    public void feelLikeFishing() {
        nextFish = 0;
    }

    /** The nearest bank to fish from: a dry spot with water beside it, and enough of it. */
    @Nullable
    public BlockPos bank() {
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), WATER_RANGE, 2, WATER_RANGE)) {
            if (level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().getFluidState(pos).isEmpty()
                    && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP) && water(pos) != null) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** The water beside {@code bank}, a step down from it, if there's enough of it for fish; or null. */
    @Nullable
    private BlockPos water(BlockPos bank) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = bank.below().relative(side);
            if (!level().getFluidState(beside).is(FluidTags.WATER) || !level().getBlockState(beside.above()).isAir()) {
                continue;
            }
            int water = 0;
            BlockPos middle = beside.relative(side);
            for (BlockPos near : BlockPos.betweenClosed(middle.offset(-1, -1, -1), middle.offset(1, 0, 1))) {
                if (level().getFluidState(near).is(FluidTags.WATER)) {
                    water++;
                }
            }
            if (water >= WATER_NEEDED) {
                return beside;
            }
        }
        return null;
    }

    /** Hooks a fish out of {@code water}. */
    public ItemStack catchFish(ServerLevel level, BlockPos water) {
        LootTable fish = level.getServer().reloadableRegistries().getLootTable(BuiltInLootTables.FISHING_FISH);
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(water))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY).create(LootContextParamSets.FISHING);
        List<ItemStack> caught = fish.getRandomItems(params);
        nextFish = PetCats.bengalFishTime() / 2 + random.nextInt(PetCats.bengalFishTime() + 1);
        fishCaught++;
        playSound(SoundEvents.FISHING_BOBBER_SPLASH, 0.4F, 1.3F);
        level.sendParticles(ParticleTypes.SPLASH, water.getX() + 0.5, water.getY() + 1.0, water.getZ() + 0.5, 14, 0.2, 0.1, 0.2, 0.1);
        return caught.isEmpty() ? ItemStack.EMPTY : caught.getFirst();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("NextFish", nextFish);
        tag.putInt("FishCaught", fishCaught);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextFish = tag.getInt("NextFish");
        fishCaught = tag.getInt("FishCaught");
    }

    /** To the bank, a long look, a pounce, and off to show you. */
    private final class FishGoal extends Goal {
        @Nullable
        private BlockPos bank;
        private ItemStack fish = ItemStack.EMPTY;
        private int nextLook;
        private int watched;
        private int ticks;

        FishGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || nextFish > 0 || PetCats.bengalFishTime() <= 0 || !isTame() || isBaby() || isOrderedToSit() || isPassenger() || isLeashed()) {
                return false;
            }
            nextLook = reducedTickDelay(80);
            bank = bank();
            return bank != null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 600 && !isOrderedToSit() && (bank != null || !fish.isEmpty());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            watched = 0;
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            if (!fish.isEmpty()) {
                bringHome();
                return;
            }
            BlockPos water = bank == null ? null : water(bank);
            if (water == null) {
                bank = null;
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(bank);
            if (distanceToSqr(at) > 0.6) {
                if (ticks % 10 == 1 || getNavigation().isDone()) {
                    if (distanceToSqr(at) < 4.0) {
                        getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8);
                    } else {
                        getNavigation().moveTo(at.x, at.y, at.z, 1.0);
                    }
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(water.getX() + 0.5, water.getY() + 0.5, water.getZ() + 0.5, 30.0F, 60.0F);
            setInSittingPose(watched < WATCH_TIME - 10);
            if (++watched >= WATCH_TIME) {
                swing(InteractionHand.MAIN_HAND);
                fish = catchFish(level, water);
                bank = null;
            }
        }

        /** Takes the fish to its owner, or leaves it here if they aren't about. */
        private void bringHome() {
            LivingEntity owner = ownerWithin(24.0);
            if (owner == null || distanceToSqr(owner) < 6.0) {
                ItemEntity item = new ItemEntity(level(), getX(), getY() + 0.3, getZ(), fish);
                item.setDefaultPickUpDelay();
                level().addFreshEntity(item);
                playSound(Voices.CAT_TRILL.get(), 1.0F, 1.0F);
                fish = ItemStack.EMPTY;
            } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(owner, 1.2);
            }
        }

        @Override
        public void stop() {
            if (!fish.isEmpty()) {
                spawnAtLocation(fish);
                fish = ItemStack.EMPTY;
            }
            bank = null;
            setInSittingPose(isOrderedToSit());
            getNavigation().stop();
        }
    }
}
