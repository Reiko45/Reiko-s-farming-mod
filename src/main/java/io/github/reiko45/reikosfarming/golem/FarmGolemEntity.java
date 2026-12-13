package io.github.reiko45.reikosfarming.golem;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * A Farm Golem: a hay-bale helper in a straw hat that tends the field round its home. It walks to the nearest ripe crop,
 * harvests and replants it just as right-click harvesting does (so quality produce, shiny hybrids and HarvestCraft's
 * crops all come out as they would for a player), and keeps the harvest in the basket on its back. When the basket is
 * full, or nothing's ripe, it carries the harvest to a chest, barrel or Produce Crate by its home.
 *
 * <ul>
 *   <li>Its home is where it was set down. It works the square {@code farmGolemRadius} blocks to each side of it, and
 *       {@value #FIELD_HEIGHT} up and down; it unloads into storage within {@value #STORAGE_REACH} blocks of it (blocks
 *       in {@code reikosfarming:farm_golem_storage}). With nothing to do it potters about by its home.</li>
 *   <li>On a lead it stops work. Where the lead comes off becomes its new home.</li>
 *   <li>A Farm Bell calls it home: it unloads its basket and waits by its home, until the bell sends it back to work.</li>
 *   <li>Right-click it to see its basket, and how the field is doing. Sneak and right-click with an empty hand to pick it
 *       up, basket and all. A hay bale mends it.</li>
 * </ul>
 */
public class FarmGolemEntity extends AbstractGolem {
    public static final int ROWS = 2;
    public static final int SLOTS = ROWS * 9;
    /** How far its storage may be from its home, to each side, in blocks. */
    public static final int STORAGE_REACH = 4;
    /** How far up and down from its home it looks for crops and storage. */
    public static final int FIELD_HEIGHT = 3;
    /** How close to its home it stays with nothing to do. */
    public static final int IDLE_RANGE = 3;
    /** The most produce that shows in the basket on its back. */
    public static final int BASKET_SHOWN = 4;
    /** Health a hay bale gives back. */
    public static final float HAY_HEALS = 10.0F;
    /** Ticks its arms take to swing down and back after it picks a crop. */
    public static final int WORK_ANIMATION = 10;

    private static final byte WORK_EVENT = 4;
    private static final double OPEN_REACH = 4.0;
    private static final EntityDataAccessor<ItemStack> DATA_BASKET_ITEM =
            SynchedEntityData.defineId(FarmGolemEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Integer> DATA_BASKET_COUNT =
            SynchedEntityData.defineId(FarmGolemEntity.class, EntityDataSerializers.INT);

    private final Basket basket = new Basket();
    @Nullable
    private BlockPos home;
    /** Called home by a Farm Bell: it picks nothing until the bell sends it back to work. */
    private boolean resting;
    private int workAnimation;

    public FarmGolemEntity(EntityType<? extends FarmGolemEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FarmGolemWorkGoal(this));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 0.8));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.5) {
            @Override
            public boolean canUse() {
                return !resting && super.canUse(); // resting, it stands by its home
            }
        });
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BASKET_ITEM, ItemStack.EMPTY);
        builder.define(DATA_BASKET_COUNT, 0);
    }

    // ---- its home and its field

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes {@code pos} its home: it works the field round it, and potters about there when there's nothing to do. */
    public void setHome(BlockPos pos) {
        home = pos.immutable();
        restrictTo(home, IDLE_RANGE);
    }

    /** How far its field reaches from its home, to each side. */
    public static int fieldRadius() {
        return Config.FARM_GOLEM_RADIUS.get();
    }

    /** True if {@code pos} is in the field round its home. */
    public boolean isInField(BlockPos pos) {
        int radius = fieldRadius();
        return home != null && Math.abs(pos.getX() - home.getX()) <= radius && Math.abs(pos.getZ() - home.getZ()) <= radius
                && Math.abs(pos.getY() - home.getY()) <= FIELD_HEIGHT;
    }

    /** Every ripe crop in its field that {@code allowed} lets through, nearest to it first. */
    public List<BlockPos> ripeCrops(Predicate<BlockPos> allowed) {
        List<BlockPos> ripe = new ArrayList<>();
        if (home == null) {
            return ripe;
        }
        Level level = level();
        int radius = fieldRadius();
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-radius, -FIELD_HEIGHT, -radius), home.offset(radius, FIELD_HEIGHT, radius))) {
            if (level.isLoaded(pos) && RightClickHarvest.isRipeHarvestableCrop(level.getBlockState(pos)) && allowed.test(pos)) {
                ripe.add(pos.immutable());
            }
        }
        Vec3 at = position();
        ripe.sort(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(at)));
        return ripe;
    }

    /** Chests, barrels and Produce Crates by its home that it unloads into, nearest to its home first. */
    public List<BlockPos> storage() {
        List<BlockPos> found = new ArrayList<>();
        if (home == null) {
            return found;
        }
        for (BlockPos pos : BlockPos.betweenClosed(home.offset(-STORAGE_REACH, -FIELD_HEIGHT, -STORAGE_REACH),
                home.offset(STORAGE_REACH, FIELD_HEIGHT, STORAGE_REACH))) {
            if (isStorage(pos)) {
                found.add(pos.immutable());
            }
        }
        found.sort(Comparator.comparingInt(pos -> pos.distManhattan(home)));
        return found;
    }

    /** True if {@code pos} holds storage it may unload into (wherever it is). */
    public boolean isStorage(BlockPos pos) {
        Level level = level();
        return level.isLoaded(pos) && level.getBlockState(pos).is(ModTags.Blocks.FARM_GOLEM_STORAGE) && handlerAt(pos) != null;
    }

    @Nullable
    private IItemHandler handlerAt(BlockPos pos) {
        return level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }

    /** True if the storage at {@code pos} has room for some of what's in its basket. */
    public boolean hasRoomFor(BlockPos pos) {
        IItemHandler handler = handlerAt(pos);
        if (handler == null) {
            return false;
        }
        for (ItemStack stack : basket.getItems()) {
            if (!stack.isEmpty() && ItemHandlerHelper.insertItemStacked(handler, stack.copy(), true).getCount() < stack.getCount()) {
                return true;
            }
        }
        return false;
    }

    /** True if it's close enough to {@code pos} to pick the crop there or open the chest there. */
    public boolean canReach(BlockPos pos, double reach) {
        Vec3 target = Vec3.atBottomCenterOf(pos);
        double dx = target.x - getX();
        double dz = target.z - getZ();
        return dx * dx + dz * dz <= reach * reach && Math.abs(target.y - getY()) <= 1.5;
    }

    // ---- the Farm Bell

    /** True while a Farm Bell has called it home: it unloads its basket, then waits by its home. */
    public boolean isResting() {
        return resting;
    }

    /** A Farm Bell calls it home: it stops picking, takes what it has to the chest, and waits by its home. */
    public void callHome() {
        if (!resting) {
            resting = true;
            getNavigation().stop();
        }
    }

    /** A Farm Bell sends it back to work in its field. */
    public void callToWork() {
        resting = false;
    }

    // ---- work

    /**
     * Harvests and replants the ripe crop at {@code pos}, if there is one and its basket has room, and swings its arms.
     * The harvest goes in its basket; anything that doesn't fit drops where the crop was.
     */
    public boolean harvest(BlockPos pos) {
        if (!(level() instanceof ServerLevel level) || !hasRoom()) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        boolean harvested = RightClickHarvest.harvest(level, pos, state, null, ItemStack.EMPTY, stack -> {
            ItemStack left = basket.addItem(stack);
            if (!left.isEmpty()) {
                Block.popResource(level, pos, left);
            }
        });
        if (harvested) {
            swingArms();
        }
        return harvested;
    }

    /**
     * Puts as much of its basket as fits in the storage at {@code pos}, then in the rest of the storage by its home.
     * Returns how many items went in.
     */
    public int unloadInto(BlockPos pos) {
        List<BlockPos> places = new ArrayList<>(storage());
        places.remove(pos);
        places.addFirst(pos);
        int moved = 0;
        for (BlockPos place : places) {
            IItemHandler handler = handlerAt(place);
            if (handler == null) {
                continue;
            }
            for (int slot = 0; slot < basket.getContainerSize(); slot++) {
                ItemStack stack = basket.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ItemStack left = ItemHandlerHelper.insertItemStacked(handler, stack.copy(), false);
                moved += stack.getCount() - left.getCount();
                basket.setItem(slot, left);
            }
        }
        if (moved > 0) {
            swingArms();
            level().playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.NEUTRAL, 0.8F, 1.0F);
        }
        return moved;
    }

    /** True while its basket has an empty slot, so the next crop's harvest will fit. */
    public boolean hasRoom() {
        for (ItemStack stack : basket.getItems()) {
            if (stack.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public SimpleContainer basket() {
        return basket;
    }

    private void swingArms() {
        workAnimation = WORK_ANIMATION;
        level().broadcastEntityEvent(this, WORK_EVENT);
    }

    /** Ticks left of its arms' swing, for drawing it. */
    public int getWorkAnimation() {
        return workAnimation;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WORK_EVENT) {
            workAnimation = WORK_ANIMATION;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (workAnimation > 0) {
            workAnimation--;
        }
        if (home == null && !level().isClientSide) {
            setHome(blockPosition()); // one made with a command or a spawner, not set down from its item
        }
    }

    // ---- what shows in its basket

    /** The kind of produce it carries most of, to show in its basket; empty when the basket's empty. */
    public ItemStack basketItem() {
        return entityData.get(DATA_BASKET_ITEM);
    }

    /** How many of {@link #basketItem()} show in its basket: 0 when it's empty, up to {@value #BASKET_SHOWN} when it's full. */
    public int basketCount() {
        return entityData.get(DATA_BASKET_COUNT);
    }

    private void updateBasket() {
        if (level().isClientSide) {
            return;
        }
        int used = 0;
        Map<Item, Integer> counts = new LinkedHashMap<>();
        Map<Item, ItemStack> samples = new LinkedHashMap<>();
        for (ItemStack stack : basket.getItems()) {
            if (!stack.isEmpty()) {
                used++;
                counts.merge(stack.getItem(), stack.getCount(), Integer::sum);
                samples.putIfAbsent(stack.getItem(), stack);
            }
        }
        ItemStack shown = counts.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(entry -> samples.get(entry.getKey()).copyWithCount(1)).orElse(ItemStack.EMPTY);
        if (!ItemStack.isSameItemSameComponents(shown, entityData.get(DATA_BASKET_ITEM))) {
            entityData.set(DATA_BASKET_ITEM, shown);
        }
        entityData.set(DATA_BASKET_COUNT, used == 0 ? 0 : Math.max(1, Math.round((float) used * BASKET_SHOWN / SLOTS)));
    }

    // ---- players

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(Items.HAY_BLOCK) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide) {
                heal(HAY_HEALS);
                held.consume(1, player);
                playSound(SoundEvents.GRASS_PLACE, 1.0F, 0.8F);
                ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 6, 0.3, 0.4, 0.3, 0.0);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive() && held.isEmpty()) {
            pickUp(player);
        } else {
            open(player);
        }
        return InteractionResult.CONSUME;
    }

    /** Opens its basket for {@code player}, in the vanilla chest screen (the harvest only comes out), and says how it's doing. */
    public void open(Player player) {
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new AttachmentMenu(MenuType.GENERIC_9x2, id, inventory, basket, ROWS, stack -> false), getDisplayName()));
        player.displayClientMessage(status(), true);
    }

    /** How it's doing: how much is ripe in its field, and where the harvest goes. */
    public Component status() {
        if (isLeashed()) {
            return Component.translatable("golem.reikosfarming.status.leashed");
        }
        if (resting) {
            return Component.translatable(basket.isEmpty() || storage().isEmpty() ? "golem.reikosfarming.status.resting"
                    : "golem.reikosfarming.status.resting_unloading");
        }
        int ripe = ripeCrops(pos -> true).size();
        Component field = ripe == 0 ? Component.translatable("golem.reikosfarming.status.none_ripe")
                : Component.translatable("golem.reikosfarming.status.ripe", ripe);
        List<BlockPos> storage = storage();
        Component harvest;
        if (storage.isEmpty()) {
            harvest = Component.translatable(hasRoom() ? "golem.reikosfarming.status.no_storage" : "golem.reikosfarming.status.full_no_storage",
                    STORAGE_REACH);
        } else if (!hasRoom() && storage.stream().noneMatch(this::hasRoomFor)) {
            harvest = Component.translatable("golem.reikosfarming.status.storage_full");
        } else {
            harvest = storage.size() == 1 ? Component.translatable("golem.reikosfarming.status.storage")
                    : Component.translatable("golem.reikosfarming.status.storages", storage.size());
        }
        return Component.translatable("golem.reikosfarming.status", field, harvest);
    }

    /**
     * Picks it up as an item, with its basket and name: into {@code player}'s inventory if there's room, otherwise it
     * drops where it stood.
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        if (isLeashed()) {
            dropLeash(true, player == null || !player.getAbilities().instabuild);
        }
        ItemStack stack = toItem();
        if (player == null || !player.getInventory().add(stack)) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.GRASS_BREAK, 1.0F, 0.9F);
        discard();
    }

    // ---- leads

    /** Where the lead comes off is its new home, so a player can lead it to another field. */
    @Override
    public void dropLeash(boolean broadcastPacket, boolean dropLeash) {
        boolean wasLeashed = isLeashed();
        super.dropLeash(broadcastPacket, dropLeash);
        if (wasLeashed && !isLeashed() && !level().isClientSide && !isRemoved()) {
            setHome(blockPosition());
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.0, getZ(), 6, 0.3, 0.4, 0.3, 0.0);
            }
        }
    }

    // ---- as an item

    /** Fills a new golem's basket, and names it, from its item. */
    public void loadFromItem(ItemStack stack) {
        stack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(basket.getItems());
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null) {
            setCustomName(name);
        }
        updateBasket();
    }

    /** Its item, with its basket and name kept. */
    public ItemStack toItem() {
        ItemStack stack = new ItemStack(FarmGolems.ITEM.get());
        if (!basket.isEmpty()) {
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(basket.getItems()));
        }
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        return stack;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(FarmGolems.ITEM.get());
    }

    // ---- the rest

    /** Hay doesn't stamp farmland flat. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    /** Spills its basket when it's broken. */
    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        basket.removeAllItems().forEach(this::spawnAtLocation);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.GRASS_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GRASS_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GRASS_STEP, 0.5F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (resting) {
            tag.putBoolean("Resting", true);
        }
        ContainerHelper.saveAllItems(tag, basket.getItems(), registryAccess());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Home").ifPresent(this::setHome);
        resting = tag.getBoolean("Resting");
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int slot = 0; slot < SLOTS; slot++) {
            basket.setItem(slot, items.get(slot));
        }
        updateBasket();
    }

    /** The basket on its back: open only while the player's close by, and it shows what's in it once that changes. */
    private final class Basket extends SimpleContainer {
        Basket() {
            super(SLOTS);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            updateBasket();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && player.canInteractWithEntity(FarmGolemEntity.this, OPEN_REACH);
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return false;
        }
    }
}
