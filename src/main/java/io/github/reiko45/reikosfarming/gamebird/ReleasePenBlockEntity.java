package io.github.reiko45.reikosfarming.gamebird;

import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * What's in a Release Pen: seeds in the feeder, a clutch of eggs setting in the nest, the poults growing up on the straw (kept as
 * they were saved, so each comes out just as it was), and the eggs the pen's hens have laid in the tray.
 *
 * <p>Every second: the clutch sets a second longer, and once it has set for {@code releasePenHatchTime} the eggs hatch, as many as
 * there's room for ({@code releasePenCapacity}). The poults grow up while there are seeds in the feeder (each eats one a minute),
 * in {@code releasePenGrowTime}; grown, each is let out over the side to live round the pen.
 */
public class ReleasePenBlockEntity extends BlockEntity {
    /** How many seeds the feeder holds. */
    public static final int FEEDER_SIZE = 64;
    /** How many eggs the nest takes. */
    public static final int CLUTCH_SIZE = 12;
    /** How many stacks of eggs the tray holds: 32 eggs. */
    public static final int TRAY_SLOTS = 2;
    /** How often, in ticks, the pen is seen to. */
    public static final int TICK_INTERVAL = 20;
    /** How often each poult eats a seed, in ticks. */
    public static final int POULT_MEAL_INTERVAL = 1200;

    /** A poult as the client sees it, to draw: what kind of bird, its plumage, and how far grown, from 0 to 1. */
    public record Shown(ResourceLocation type, String variant, float grown) {
    }

    private final List<CompoundTag> poults = new ArrayList<>();
    private int setTime;
    private int mealTime;
    private final List<Shown> shown = new ArrayList<>();
    private int shownEggs;
    private int shownSeeds;
    private int shownClutch;
    private ItemStack shownClutchEgg = ItemStack.EMPTY;
    private ItemStack shownTrayEgg = ItemStack.EMPTY;

    private final ItemStackHandler feeder = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(GameBirds.FOOD);
        }

        @Override
        public int getSlotLimit(int slot) {
            return FEEDER_SIZE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final ItemStackHandler clutch = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(GameBirds.PEN_EGGS) && ChickenCoop.hatchesInto(stack) != null;
        }

        @Override
        public int getSlotLimit(int slot) {
            return CLUTCH_SIZE;
        }

        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final ItemStackHandler tray = new ItemStackHandler(TRAY_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            changed();
        }
    };
    private final IItemHandler itemHandler = new PenHandler();

    public ReleasePenBlockEntity(BlockPos pos, BlockState state) {
        super(GameBirds.RELEASE_PEN_BLOCK_ENTITY.get(), pos, state);
    }

    /** For hoppers and pipes: seeds go into the feeder, eggs into the nest, and the laid eggs come out of the tray. */
    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- The feeder

    public int seedCount() {
        return level != null && level.isClientSide() ? shownSeeds : feeder.getStackInSlot(0).getCount();
    }

    /** Puts what it can of {@code stack} (seeds) in the feeder. Returns what's left. */
    public ItemStack addSeeds(ItemStack stack) {
        return feeder.insertItem(0, stack, false);
    }

    /** A grown bird that lives round the pen eats a seed from the feeder. Returns whether there was one. */
    public boolean feedBird() {
        return !feeder.extractItem(0, 1, false).isEmpty();
    }

    // --- The nest

    /** How many eggs are setting in the nest. */
    public int clutchCount() {
        return level != null && level.isClientSide() ? shownClutch : clutch.getStackInSlot(0).getCount();
    }

    /** The eggs setting in the nest. */
    public ItemStack clutchEggs() {
        return level != null && level.isClientSide() ? shownClutchEgg : clutch.getStackInSlot(0);
    }

    /** How long the clutch has set, in ticks. */
    public int setTime() {
        return setTime;
    }

    /** Sets what it can of {@code stack} (game bird eggs, all of one kind) in the nest. Returns what's left. */
    public ItemStack addEggs(ItemStack stack) {
        return clutch.insertItem(0, stack, false);
    }

    /** Takes the eggs back out of the nest, before they hatch. */
    public ItemStack takeClutch() {
        ItemStack eggs = clutch.extractItem(0, CLUTCH_SIZE, false);
        if (!eggs.isEmpty()) {
            setTime = 0;
        }
        return eggs;
    }

    /**
     * The clutch hatches: as many eggs as there's room for become poults ({@code releasePenCapacity}), each to grow up in
     * {@code releasePenGrowTime}. Returns how many hatched.
     */
    public int hatch(ServerLevel level) {
        ItemStack eggs = clutch.getStackInSlot(0);
        EntityType<?> type = eggs.isEmpty() ? null : ChickenCoop.hatchesInto(eggs);
        int room = GameBirds.penCapacity() - poults.size();
        if (type == null || room <= 0) {
            return 0;
        }
        int hatched = 0;
        for (int i = 0; i < Math.min(room, eggs.getCount()); i++) {
            Entity made = type.create(level);
            if (!(made instanceof GameBirdEntity poult)) {
                if (made != null) {
                    made.discard();
                }
                break;
            }
            poult.moveTo(Vec3.atBottomCenterOf(worldPosition));
            poult.finalizeSpawn(level, level.getCurrentDifficultyAt(worldPosition), MobSpawnType.BREEDING, null);
            poult.setAge(-GameBirds.growTime());
            poult.setPenReared(true);
            poult.setPen(worldPosition);
            CompoundTag saved = new CompoundTag();
            boolean ok = poult.save(saved);
            poult.discard();
            if (!ok) {
                break;
            }
            poults.add(saved);
            hatched++;
        }
        if (hatched > 0) {
            clutch.extractItem(0, hatched, false);
            setTime = 0;
            level.playSound(null, worldPosition, SoundEvents.TURTLE_EGG_HATCH, SoundSource.NEUTRAL, 0.7F, 1.4F);
            changed();
        }
        return hatched;
    }

    // --- The poults

    public int poultCount() {
        return level != null && level.isClientSide() ? shown.size() : poults.size();
    }

    /** The poults as the client draws them (and as the server sees them too). */
    public List<Shown> shown() {
        return shown;
    }

    /** Puts the poult saved as {@code data} in the pen. Returns false, changing nothing, if the pen is full. */
    public boolean addPoult(CompoundTag data) {
        if (poults.size() >= GameBirds.penCapacity()) {
            return false;
        }
        poults.add(data);
        changed();
        return true;
    }

    /**
     * {@code ticks} of growing up: the poults grow while there are seeds in the feeder, each eating one every
     * {@value #POULT_MEAL_INTERVAL} ticks. Returns whether they grew.
     */
    public boolean grow(int ticks) {
        if (poults.isEmpty()) {
            mealTime = 0;
            return false;
        }
        if (feeder.getStackInSlot(0).isEmpty()) {
            return false;
        }
        mealTime += ticks;
        if (mealTime >= POULT_MEAL_INTERVAL) {
            mealTime -= POULT_MEAL_INTERVAL;
            feeder.extractItem(0, poults.size(), false);
        }
        for (CompoundTag poult : poults) {
            int age = poult.getInt("Age");
            int now = Math.min(0, age + ticks);
            poult.putInt("Age", now);
            // How grown each looks only changes the drawing now and then.
            if ((age * 8 / Math.max(1, GameBirds.growTime())) != (now * 8 / Math.max(1, GameBirds.growTime()))) {
                changed();
            }
        }
        return true;
    }

    /** Lets out every grown poult over a side of the pen that's clear. Returns those let out. */
    public List<GameBirdEntity> releaseGrown(ServerLevel level) {
        List<GameBirdEntity> out = new ArrayList<>();
        for (Iterator<CompoundTag> it = poults.iterator(); it.hasNext(); ) {
            CompoundTag poult = it.next();
            if (poult.getInt("Age") < 0) {
                continue;
            }
            GameBirdEntity bird = letOut(level, poult);
            if (bird != null) {
                it.remove();
                out.add(bird);
            }
        }
        if (!out.isEmpty()) {
            changed();
        }
        return out;
    }

    /** Lets out every poult, grown or not, wherever there's room (the pen is being broken). */
    public List<GameBirdEntity> releaseAll(ServerLevel level) {
        List<GameBirdEntity> out = new ArrayList<>();
        for (CompoundTag poult : poults) {
            GameBirdEntity bird = letOut(level, poult);
            if (bird != null) {
                bird.setPen(null);
                out.add(bird);
            }
        }
        poults.clear();
        changed();
        return out;
    }

    @Nullable
    private GameBirdEntity letOut(ServerLevel level, CompoundTag data) {
        CompoundTag saved = data;
        if (saved.hasUUID("UUID") && level.getEntity(saved.getUUID("UUID")) != null) {
            saved = saved.copy();
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof GameBirdEntity bird)) {
            if (entity != null) {
                entity.discard();
            }
            return null;
        }
        Vec3 spot = outside(level, bird);
        bird.moveTo(spot.x, spot.y, spot.z, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.addFreshEntity(bird)) {
            return null;
        }
        bird.setPenReared(true);
        bird.setPen(worldPosition);
        return bird;
    }

    /** Where a bird let out comes down: just over a side whose ground is clear, or on top of the pen if none is. */
    private Vec3 outside(Level level, Entity bird) {
        List<Direction> sides = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        java.util.Collections.shuffle(sides, new java.util.Random(level.random.nextLong()));
        for (Direction side : sides) {
            BlockPos at = worldPosition.relative(side);
            if (level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                    && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) {
                return Vec3.atBottomCenterOf(at);
            }
        }
        return Vec3.atBottomCenterOf(worldPosition.above());
    }

    // --- The tray

    /** Lays {@code egg} in the tray, if there's room. Returns whether it went in. */
    public boolean lay(ItemStack egg) {
        ItemStack left = egg.copy();
        for (int slot = 0; slot < TRAY_SLOTS && !left.isEmpty(); slot++) {
            left = tray.insertItem(slot, left, false);
        }
        return left.isEmpty();
    }

    public int eggCount() {
        if (level != null && level.isClientSide()) {
            return shownEggs;
        }
        int count = 0;
        for (int slot = 0; slot < TRAY_SLOTS; slot++) {
            count += tray.getStackInSlot(slot).getCount();
        }
        return count;
    }

    /** One of the eggs in the tray, to draw (or none). */
    public ItemStack trayEgg() {
        if (level != null && level.isClientSide()) {
            return shownTrayEgg;
        }
        for (int slot = 0; slot < TRAY_SLOTS; slot++) {
            if (!tray.getStackInSlot(slot).isEmpty()) {
                return tray.getStackInSlot(slot);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Takes all the eggs out of the tray. */
    public List<ItemStack> takeEggs() {
        List<ItemStack> taken = new ArrayList<>();
        for (int slot = 0; slot < TRAY_SLOTS; slot++) {
            ItemStack stack = tray.extractItem(slot, 64, false);
            if (!stack.isEmpty()) {
                taken.add(stack);
            }
        }
        return taken;
    }

    /** Everything in the pen, to drop when it's broken. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>();
        all.add(feeder.getStackInSlot(0).copy());
        all.add(clutch.getStackInSlot(0).copy());
        for (int slot = 0; slot < TRAY_SLOTS; slot++) {
            all.add(tray.getStackInSlot(slot).copy());
        }
        all.removeIf(ItemStack::isEmpty);
        return all;
    }

    // --- Ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, ReleasePenBlockEntity pen) {
        if ((level.getGameTime() + pos.asLong()) % TICK_INTERVAL == 0 && level instanceof ServerLevel serverLevel) {
            pen.tick(serverLevel, TICK_INTERVAL);
        }
    }

    /** {@code ticks} of the pen's life: the clutch sets and hatches, the poults eat and grow, and the grown ones go out. */
    public void tick(ServerLevel level, int ticks) {
        if (!clutch.getStackInSlot(0).isEmpty() && poults.size() < GameBirds.penCapacity()) {
            setTime += ticks;
            if (setTime >= GameBirds.hatchTime()) {
                hatch(level);
            }
            setChanged();
        } else if (clutch.getStackInSlot(0).isEmpty()) {
            setTime = 0;
        }
        if (grow(ticks)) {
            setChanged();
        }
        releaseGrown(level);
    }

    private void changed() {
        updateShown();
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void updateShown() {
        shown.clear();
        int growTime = Math.max(1, GameBirds.growTime());
        for (CompoundTag poult : poults) {
            float grown = 1.0F + Math.min(0, poult.getInt("Age")) / (float) growTime;
            shown.add(new Shown(ResourceLocation.parse(poult.getString("id")), poult.getString("Variant"), Math.max(0.0F, Math.round(grown * 8.0F) / 8.0F)));
        }
        shownEggs = eggCount();
        shownSeeds = feeder.getStackInSlot(0).getCount();
        shownClutch = clutch.getStackInSlot(0).getCount();
        shownClutchEgg = clutch.getStackInSlot(0).copyWithCount(1);
        shownTrayEgg = ItemStack.EMPTY;
        for (int slot = 0; slot < TRAY_SLOTS && shownTrayEgg.isEmpty(); slot++) {
            shownTrayEgg = tray.getStackInSlot(slot).copyWithCount(1);
        }
    }

    // --- Saving and syncing

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        poults.forEach(poult -> list.add(poult.copy()));
        tag.put("Poults", list);
        tag.put("Feeder", feeder.serializeNBT(registries));
        tag.put("Clutch", clutch.serializeNBT(registries));
        tag.put("Tray", tray.serializeNBT(registries));
        tag.putInt("SetTime", setTime);
        tag.putInt("MealTime", mealTime);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Poults")) {
            poults.clear();
            for (Tag entry : tag.getList("Poults", Tag.TAG_COMPOUND)) {
                poults.add((CompoundTag) entry);
            }
            CompoundTag savedFeeder = tag.getCompound("Feeder");
            savedFeeder.putInt("Size", 1);
            feeder.deserializeNBT(registries, savedFeeder);
            CompoundTag savedClutch = tag.getCompound("Clutch");
            savedClutch.putInt("Size", 1);
            clutch.deserializeNBT(registries, savedClutch);
            CompoundTag savedTray = tag.getCompound("Tray");
            savedTray.putInt("Size", TRAY_SLOTS);
            tray.deserializeNBT(registries, savedTray);
            setTime = tag.getInt("SetTime");
            mealTime = tag.getInt("MealTime");
            updateShown();
        }
        if (tag.contains("Shown")) {
            // What the client gets: just what to draw.
            shown.clear();
            for (Tag entry : tag.getList("Shown", Tag.TAG_COMPOUND)) {
                CompoundTag poult = (CompoundTag) entry;
                shown.add(new Shown(ResourceLocation.parse(poult.getString("Type")), poult.getString("Variant"), poult.getFloat("Grown")));
            }
            shownEggs = tag.getInt("EggCount");
            shownSeeds = tag.getInt("SeedCount");
            shownClutch = tag.getInt("ClutchCount");
            shownClutchEgg = tag.contains("ClutchEgg")
                    ? ItemStack.parseOptional(registries, tag.getCompound("ClutchEgg")) : ItemStack.EMPTY;
            shownTrayEgg = tag.contains("TrayEgg") ? ItemStack.parseOptional(registries, tag.getCompound("TrayEgg")) : ItemStack.EMPTY;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Shown poult : shown) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Type", poult.type().toString());
            entry.putString("Variant", poult.variant());
            entry.putFloat("Grown", poult.grown());
            list.add(entry);
        }
        tag.put("Shown", list);
        tag.putInt("EggCount", shownEggs);
        tag.putInt("SeedCount", shownSeeds);
        tag.putInt("ClutchCount", shownClutch);
        if (!shownClutchEgg.isEmpty()) {
            tag.put("ClutchEgg", shownClutchEgg.save(registries));
        }
        if (!shownTrayEgg.isEmpty()) {
            tag.put("TrayEgg", shownTrayEgg.save(registries));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Seeds go in the feeder (slot 0) and eggs in the nest (slot 1); laid eggs come out of the tray (slots 2 and 3). */
    private final class PenHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2 + TRAY_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return switch (slot) {
                case 0 -> feeder.getStackInSlot(0);
                case 1 -> clutch.getStackInSlot(0);
                default -> tray.getStackInSlot(slot - 2);
            };
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return switch (slot) {
                case 0 -> feeder.insertItem(0, stack, simulate);
                case 1 -> clutch.insertItem(0, stack, simulate);
                default -> stack;
            };
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot >= 2 ? tray.extractItem(slot - 2, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return switch (slot) {
                case 0 -> FEEDER_SIZE;
                case 1 -> CLUTCH_SIZE;
                default -> tray.getSlotLimit(slot - 2);
            };
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 ? stack.is(GameBirds.FOOD) : slot == 1 && clutch.isItemValid(0, stack);
        }
    }
}
