package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A Golden Retriever: feathery, gentle, and never happier than with something in its mouth. Told to work beside a chest (or any other
 * store of nine slots or more, within {@value #CHEST_REACH} blocks of its spot), it picks up what's lying about
 * {@code retrieverRadius} blocks round, a mouthful at a time, and puts it in.
 */
public class GoldenRetrieverEntity extends PetDogEntity {
    /** How far from its spot its chest may be. */
    public static final int CHEST_REACH = 4;
    /** How long something must have lain there, in ticks: it doesn't snatch what you've only just dropped. */
    public static final int SETTLED = 60;
    private static final List<DogCoat> COATS = List.of(DogCoat.GOLDEN, DogCoat.CREAM, DogCoat.DARK_GOLDEN);

    private int fetched;

    public GoldenRetrieverEntity(EntityType<? extends GoldenRetrieverEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(24.0, 0.32, 3.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new GatherGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.retrieverRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.golden_retriever";
    }

    @Override
    protected Component workStatus() {
        return chest() == null ? Component.translatable("dog.reikosfarming.status.golden_retriever.no_chest", getDisplayName(), CHEST_REACH)
                : Component.translatable("dog.reikosfarming.status.golden_retriever", getDisplayName(), fetched);
    }

    /** How many things it has put away. */
    public int fetched() {
        return fetched;
    }

    // --- Tidying up

    /** The nearest store to its spot that it can put things in, or null. */
    @Nullable
    public BlockPos chest() {
        BlockPos home = getHome();
        if (home == null) {
            return null;
        }
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-CHEST_REACH, -1, -CHEST_REACH), home.offset(CHEST_REACH, 2, CHEST_REACH))) {
            if (level().getBlockState(pos).hasBlockEntity() && (best == null || pos.distSqr(home) < best.distSqr(home))) {
                IItemHandler store = store(pos);
                if (store != null && store.getSlots() >= 9) {
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    @Nullable
    private IItemHandler store(BlockPos pos) {
        return level().getCapability(Capabilities.ItemHandler.BLOCK, pos, Direction.UP);
    }

    /** The nearest thing lying about in its field that there's room for in {@code store}, or null. */
    @Nullable
    private ItemEntity litter(IItemHandler store) {
        return level().getEntitiesOfClass(ItemEntity.class, field(), item -> wants(item) && ItemHandlerHelper.insertItem(store, item.getItem().copyWithCount(1), true).isEmpty())
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean wants(ItemEntity item) {
        return item.isAlive() && item.onGround() && !item.hasPickUpDelay() && item.getAge() >= SETTLED && !item.getTags().contains(BallEntity.THROWN)
                && !isIgnored(item);
    }

    /** Puts what's in its mouth into the chest at {@code pos}. What doesn't fit it drops beside it. */
    private void putAway(BlockPos pos) {
        IItemHandler store = store(pos);
        ItemStack held = getMainHandItem();
        ItemStack left = store == null ? held : ItemHandlerHelper.insertItemStacked(store, held.copy(), false);
        fetched += held.getCount() - left.getCount();
        setItemSlot(EquipmentSlot.MAINHAND, left);
        level().playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.NEUTRAL, 0.6F, 1.0F);
        FetchBallGoal.drop(this, position());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Fetched", fetched);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fetched = tag.getInt("Fetched");
    }

    /** To what's lying about, and back to the chest with it. */
    private final class GatherGoal extends Goal {
        private static final int LOOK_INTERVAL = 30;
        private static final int WALK_TIME = 300;

        @Nullable
        private BlockPos chest;
        @Nullable
        private ItemEntity item;
        private int nextLook;
        private int walked;

        GatherGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isWorking()) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL);
            chest = chest();
            IItemHandler store = chest == null ? null : store(chest);
            if (store == null) {
                return false;
            }
            item = getMainHandItem().isEmpty() ? litter(store) : null;
            return item != null || !getMainHandItem().isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return isWorking() && chest != null && walked < WALK_TIME && (!getMainHandItem().isEmpty() || item != null && item.isAlive());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            walked = 0;
            workingAt(true);
        }

        @Override
        public void tick() {
            Vec3 at = getMainHandItem().isEmpty() ? item == null ? position() : item.position() : Vec3.atBottomCenterOf(chest);
            double reach = getMainHandItem().isEmpty() ? 1.2 : 1.9;
            getLookControl().setLookAt(at.x, at.y + 0.3, at.z, 30.0F, 40.0F);
            if (distanceToSqr(at) > reach * reach) {
                if (walked++ % 10 == 0 || getNavigation().isDone()) {
                    if (distanceToSqr(at) < 5.0) {
                        getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.2);
                    } else {
                        getNavigation().moveTo(at.x, at.y, at.z, 1.2);
                    }
                }
                return;
            }
            walked = 0;
            getNavigation().stop();
            if (!getMainHandItem().isEmpty()) {
                putAway(chest);
            } else if (item != null) {
                setItemSlot(EquipmentSlot.MAINHAND, item.getItem().copy());
                setGuaranteedDrop(EquipmentSlot.MAINHAND);
                take(item, item.getItem().getCount());
                item.discard();
                item = null;
            }
        }

        @Override
        public void stop() {
            if (walked >= WALK_TIME) {
                if (item != null) {
                    ignore(item, 1200);
                }
                FetchBallGoal.drop(GoldenRetrieverEntity.this, position()); // can't get back with it
            }
            item = null;
            nextLook = 0;
            workingAt(false);
            getNavigation().stop();
        }
    }

    /** Told to do something else, it lets go of what it was tidying away. */
    @Override
    public void setMode(Mode mode) {
        if (mode != Mode.WORK && !level().isClientSide() && !getMainHandItem().is(PetDogs.BALL.get())) {
            FetchBallGoal.drop(this, position());
        }
        super.setMode(mode);
    }
}
