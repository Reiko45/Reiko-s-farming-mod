package io.github.reiko45.reikosfarming.hearth;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.proofing.BreadQuality;
import io.github.reiko45.reikosfarming.woodlot.HotFires;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * A Stone Hearth Oven's four spots on the hearth floor, the wood or charcoal stacked at the back, the fire and the heat of
 * the dome.
 *
 * <p>The fire burns its fuel a piece at a time, and while it burns the dome heats up ({@code hearthHeatRate} degrees a tick,
 * half as fast again on charcoal) to {@link HeatLevel#MAX}. When the fire is out the dome cools a degree every
 * {@code hearthCoolingTicks}, so a hot oven bakes on for minutes after. Each spot bakes what's on it once the dome is as hot
 * as its {@link HearthBakingRecipe} asks, keeping its progress while it's not; what's done stays on the hearth until it's
 * taken. A fire that went out on its own catches again from the coals when fuel goes in while the dome is still warm, but one
 * raked out with a shovel needs lighting again.
 */
public class HearthOvenBlockEntity extends BlockEntity {
    public static final int SPOTS = 4;
    public static final int FUEL = SPOTS;
    public static final int SLOTS = SPOTS + 1;
    /** How many pieces of fuel the back of the oven holds. */
    public static final int FUEL_CAPACITY = 16;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FUEL ? isFuel(stack) : bakes(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FUEL ? FUEL_CAPACITY : 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            if (slot < SPOTS) {
                // Whatever was on the spot has gone; what's there now starts afresh.
                done[slot] = false;
                progress[slot] = 0;
            } else {
                showFuel();
            }
            sync();
        }
    };
    private final IItemHandler fromAbove = new SideHandler(true, false, false);
    private final IItemHandler fromSide = new SideHandler(false, true, false);
    private final IItemHandler fromBelow = new SideHandler(false, false, true);
    private final IItemHandler everything = new SideHandler(true, true, true);

    private final boolean[] done = new boolean[SPOTS];
    private final int[] progress = new int[SPOTS];
    @SuppressWarnings("unchecked")
    private final RecipeManager.CachedCheck<SingleRecipeInput, HearthBakingRecipe>[] checks = new RecipeManager.CachedCheck[SPOTS];
    private int heat;
    private int burnTime;
    private int burnDuration;
    /** Whether the fuel burning now is charcoal, which heats the dome faster (see {@link HotFires}). */
    private boolean hotFire;
    /** Whether the fire was raked out with a shovel, so the coals don't light the next fuel by themselves. */
    private boolean raked;
    /** Ticks since the dome last lost a degree, with the fire out. */
    private int coolingTicks;

    public HearthOvenBlockEntity(BlockPos pos, BlockState state) {
        super(Hearth.HEARTH_OVEN_BLOCK_ENTITY.get(), pos, state);
        for (int spot = 0; spot < SPOTS; spot++) {
            checks[spot] = RecipeManager.createCheck(Hearth.HEARTH_BAKING_TYPE.get());
        }
    }

    public ItemStackHandler getItems() {
        return items;
    }

    /** Hoppers put what's to bake in from above and fuel from the sides, and take what's baked out from below. */
    public IItemHandler getItemHandler(@Nullable Direction side) {
        if (side == null) {
            return everything;
        }
        return switch (side) {
            case UP -> fromAbove;
            case DOWN -> fromBelow;
            default -> fromSide;
        };
    }

    /** Whether {@code stack} burns in a hearth: Firewood and charcoal ({@code #reikosfarming:hearth_fuels}). */
    public static boolean isFuel(ItemStack stack) {
        return stack.is(Hearth.HEARTH_FUELS) && stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /** Whether {@code stack} bakes on the hearth. */
    public boolean bakes(ItemStack stack) {
        return !stack.isEmpty() && level != null && recipeFor(stack, 0).isPresent();
    }

    private Optional<RecipeHolder<HearthBakingRecipe>> recipeFor(ItemStack stack, int spot) {
        return level == null ? Optional.empty() : checks[spot].getRecipeFor(new SingleRecipeInput(stack), level);
    }

    public int getHeat() {
        return heat;
    }

    /** Sets the dome's heat straight away, for tests. */
    public void setHeat(int heat) {
        this.heat = Math.clamp(heat, 0, HeatLevel.MAX);
        updateState();
    }

    public HeatLevel heatLevel() {
        return HeatLevel.of(heat);
    }

    public boolean isLit() {
        return burnTime > 0;
    }

    public boolean hasFuel() {
        return !items.getStackInSlot(FUEL).isEmpty();
    }

    public ItemStack spot(int spot) {
        return items.getStackInSlot(spot);
    }

    public boolean isDone(int spot) {
        return done[spot];
    }

    public int progress(int spot) {
        return progress[spot];
    }

    /** Stacks as much of {@code stack} at the back of the oven as fits. Returns how many went in. */
    public int addFuel(ItemStack stack, boolean keepStack) {
        ItemStack left = items.insertItem(FUEL, stack.copy(), false);
        int added = stack.getCount() - left.getCount();
        if (!keepStack) {
            stack.shrink(added);
        }
        return added;
    }

    /** Slides one of {@code stack} onto a free spot on the hearth. Returns whether there was room. */
    public boolean putOnHearth(ItemStack stack, boolean keepStack) {
        for (int spot = 0; spot < SPOTS; spot++) {
            if (items.getStackInSlot(spot).isEmpty()) {
                items.setStackInSlot(spot, stack.copyWithCount(1));
                if (!keepStack) {
                    stack.shrink(1);
                }
                return true;
            }
        }
        return false;
    }

    /** Takes everything that's done off the hearth. */
    public List<ItemStack> takeBaked() {
        List<ItemStack> taken = new ArrayList<>();
        for (int spot = 0; spot < SPOTS; spot++) {
            if (done[spot] && !items.getStackInSlot(spot).isEmpty()) {
                taken.add(items.getStackInSlot(spot).copy());
                items.setStackInSlot(spot, ItemStack.EMPTY);
            }
        }
        return taken;
    }

    /** Everything in it, for dropping when it's broken. */
    public List<ItemStack> contents() {
        List<ItemStack> all = new ArrayList<>();
        for (int slot = 0; slot < SLOTS; slot++) {
            all.add(items.getStackInSlot(slot));
        }
        return all;
    }

    // --- The fire and the baking

    public static void serverTick(Level level, BlockPos pos, BlockState state, HearthOvenBlockEntity oven) {
        oven.tick();
    }

    /** One tick: the fire burns (or a flint and steel or shovel has lit or raked it), the dome heats or cools, and each spot bakes. */
    public void tick() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        boolean stateLit = state.hasProperty(HearthOvenBlock.LIT) && state.getValue(HearthOvenBlock.LIT);
        if (stateLit && burnTime <= 0) {
            // Lit with flint and steel, a fire charge or a dispenser.
            raked = false;
            lightFire();
        } else if (!stateLit && burnTime > 0) {
            // Raked out with a shovel.
            burnTime = 0;
            raked = true;
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        if (burnTime > 0) {
            burnTime--;
            double rate = Config.HEARTH_HEAT_RATE.get() * (hotFire ? 1.0 + HotFires.brazierBonus() : 1.0);
            heat = Math.min(HeatLevel.MAX, heat + HotFires.extra(burnDuration - burnTime, 1, rate));
            if (burnTime <= 0) {
                // On to the next piece of fuel, if there's any.
                lightFire();
            }
        } else {
            // The dome cools a degree every hearthCoolingTicks, counted on its own clock so it cools steadily.
            if (heat > 0 && ++coolingTicks >= Math.max(1, Config.HEARTH_COOLING_TICKS.get())) {
                coolingTicks = 0;
                heat--;
            }
            // Fuel put on warm coals catches by itself, unless the fire was raked out.
            if (!raked && hasFuel() && heat >= HeatLevel.WARM.min()) {
                lightFire();
            }
        }
        bake();
        updateState();
        setChanged();
    }

    /** Burns the next piece of fuel, if there is one. Returns whether the fire is lit. */
    private boolean lightFire() {
        ItemStack fuel = items.getStackInSlot(FUEL);
        int time = isFuel(fuel) ? fuel.getBurnTime(RecipeType.SMELTING) : 0;
        if (time <= 0) {
            return false;
        }
        burnTime = time;
        burnDuration = time;
        hotFire = HotFires.isHotFuel(fuel);
        items.extractItem(FUEL, 1, false);
        return true;
    }

    private void bake() {
        HeatLevel now = heatLevel();
        for (int spot = 0; spot < SPOTS; spot++) {
            ItemStack stack = items.getStackInSlot(spot);
            if (stack.isEmpty() || done[spot]) {
                continue;
            }
            Optional<RecipeHolder<HearthBakingRecipe>> found = recipeFor(stack, spot);
            if (found.isEmpty()) {
                done[spot] = true; // nothing bakes it any more (a data pack reload); it can be taken out as it is
                sync();
                continue;
            }
            HearthBakingRecipe recipe = found.get().value();
            if (now.ordinal() < recipe.heat().ordinal()) {
                continue;
            }
            progress[spot]++;
            if (progress[spot] >= recipe.time()) {
                ItemStack result = io.github.reiko45.reikosfarming.cookie.Cookies.baked(io.github.reiko45.reikosfarming.pie.PieFillings.baked(
                        recipe.assemble(new SingleRecipeInput(stack), level.registryAccess()), List.of(stack)), List.of(stack));
                // Loaves from proofed dough come out bronze, silver or gold like the Bakery Oven's, with searing counting as roaring.
                float heatFraction = Math.min(1.0F, heat / (float) HeatLevel.SEARING.min());
                result = BreadQuality.bake(result, BreadQuality.judge(List.of(stack), heatFraction));
                // A potato dish of the potato best for it comes out silver.
                result = io.github.reiko45.reikosfarming.potato.PotatoDishes.cooked(result, List.of(stack));
                Staleness.stampFresh(result, level);
                // Set straight in, so the change doesn't clear what's just been marked done.
                items.setStackInSlot(spot, result);
                done[spot] = true;
                progress[spot] = 0;
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.25F, 1.8F);
                sync();
            }
        }
    }

    /** How far along the thing on {@code spot} is, from 0 to 1; 1 once it's done. */
    public float progressFraction(int spot) {
        if (done[spot]) {
            return 1.0F;
        }
        ItemStack stack = items.getStackInSlot(spot);
        return stack.isEmpty() ? 0.0F : recipeFor(stack, spot).map(recipe -> (float) progress[spot] / recipe.value().time()).orElse(0.0F);
    }

    /** Puts the block's look in step: the fire, the fuel stacked at the back, and the glow of the coals. */
    private void updateState() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(HearthOvenBlock.LIT)) {
            return;
        }
        BlockState updated = state.setValue(HearthOvenBlock.LIT, isLit())
                .setValue(HearthOvenBlock.FUELED, hasFuel())
                .setValue(HearthOvenBlock.HEAT, heatLevel().ordinal());
        if (updated != state) {
            level.setBlock(worldPosition, updated, Block.UPDATE_ALL);
        }
    }

    /** Shows the fuel stacked at the back, or not, as soon as it's put in or taken (only that: lighting it waits for the tick). */
    private void showFuel() {
        if (level == null || level.isClientSide()) {
            return;
        }
        BlockState state = getBlockState();
        if (state.hasProperty(HearthOvenBlock.FUELED) && state.getValue(HearthOvenBlock.FUELED) != hasFuel()) {
            level.setBlock(worldPosition, state.setValue(HearthOvenBlock.FUELED, hasFuel()), Block.UPDATE_ALL);
        }
    }

    /** How the oven is, in a line: "Hot (262°C), fire burning, 5 fuel. Baking 2, 1 done." */
    public Component describe() {
        int baking = 0;
        int ready = 0;
        for (int spot = 0; spot < SPOTS; spot++) {
            if (!items.getStackInSlot(spot).isEmpty()) {
                if (done[spot]) {
                    ready++;
                } else {
                    baking++;
                }
            }
        }
        String fire = isLit() ? "lit" : hasFuel() ? "unlit" : "out";
        return Component.translatable("block.reikosfarming.stone_hearth_oven.status", heatLevel().displayName(), HeatLevel.celsius(heat),
                Component.translatable("block.reikosfarming.stone_hearth_oven.fire." + fire), items.getStackInSlot(FUEL).getCount(),
                baking, ready);
    }

    /** Saves, and tells players nearby so the hearth shows what's on it. */
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putIntArray("Progress", progress.clone());
        byte[] doneBytes = new byte[SPOTS];
        for (int spot = 0; spot < SPOTS; spot++) {
            doneBytes[spot] = (byte) (done[spot] ? 1 : 0);
        }
        tag.putByteArray("Done", doneBytes);
        tag.putInt("Heat", heat);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
        tag.putBoolean("HotFire", hotFire);
        tag.putBoolean("Raked", raked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        loadSpots(tag);
        heat = tag.getInt("Heat");
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
        hotFire = tag.getBoolean("HotFire");
        raked = tag.getBoolean("Raked");
    }

    private void loadSpots(CompoundTag tag) {
        int[] savedProgress = tag.getIntArray("Progress");
        byte[] savedDone = tag.getByteArray("Done");
        for (int spot = 0; spot < SPOTS; spot++) {
            progress[spot] = spot < savedProgress.length ? savedProgress[spot] : 0;
            done[spot] = spot < savedDone.length && savedDone[spot] != 0;
        }
    }

    /** Players nearby only need what's on the hearth, to draw it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag spots = new ListTag();
        for (int spot = 0; spot < SPOTS; spot++) {
            CompoundTag entry = new CompoundTag();
            ItemStack stack = items.getStackInSlot(spot);
            if (!stack.isEmpty()) {
                entry.put("Item", stack.save(registries));
            }
            spots.add(entry);
        }
        tag.put("Spots", spots);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag spots = tag.getList("Spots", Tag.TAG_COMPOUND);
        for (int spot = 0; spot < SPOTS; spot++) {
            CompoundTag entry = spot < spots.size() ? spots.getCompound(spot) : new CompoundTag();
            shown[spot] = entry.contains("Item") ? ItemStack.parse(registries, entry.getCompound("Item")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        }
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection connection, ClientboundBlockEntityDataPacket packet, HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** On the client: what lies on each spot of the hearth. */
    private final ItemStack[] shown = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};

    public ItemStack shown(int spot) {
        return shown[spot];
    }

    /** A view of the oven for hoppers: what may go in where, and what may come out. */
    private final class SideHandler implements IItemHandler {
        private final boolean toHearth;
        private final boolean toFuel;
        private final boolean extract;

        SideHandler(boolean toHearth, boolean toFuel, boolean extract) {
            this.toHearth = toHearth;
            this.toFuel = toFuel;
            this.extract = extract;
        }

        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot == FUEL ? !toFuel : !toHearth) {
                return stack;
            }
            return items.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            // Only what's done comes out; dough stays on the hearth, and fuel at the back.
            if (!extract || slot >= SPOTS || !done[slot]) {
                return ItemStack.EMPTY;
            }
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            if (!simulate) {
                items.setStackInSlot(slot, ItemStack.EMPTY);
            }
            return stack.copy();
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return (slot == FUEL ? toFuel : toHearth) && items.isItemValid(slot, stack);
        }
    }
}
