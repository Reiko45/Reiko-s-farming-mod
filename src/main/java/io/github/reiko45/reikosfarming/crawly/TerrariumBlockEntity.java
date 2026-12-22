package io.github.reiko45.reikosfarming.crawly;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/** Who lives in a {@link TerrariumBlock Terrarium}, what there is for it to eat, and what it has made of that. */
public class TerrariumBlockEntity extends BlockEntity {
    /** The first slot is its food; the others are what it makes. */
    public static final int FOOD = 0;
    public static final int SLOTS = 4;
    /** How often it feels for footsteps, in ticks. */
    private static final int FEEL = 4;
    /** Its string, molts and eggs: how many meals to a molt, and how likely an egg is with each. */
    public static final int MEALS_PER_MOLT = 3;
    public static final double EGG_CHANCE = 0.3;

    private ItemStack guest = ItemStack.EMPTY;
    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int digesting;
    private int meals;
    private boolean venom;
    private int steps;
    private final IItemHandler handler = new Handler();

    /** Client side: whoever's in it, for the renderer to draw. */
    private CrawlyEntity shown;

    public TerrariumBlockEntity(BlockPos pos, BlockState state) {
        super(Crawlies.TERRARIUM_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    /** Whoever lives in it, as an item, or nothing. */
    public ItemStack guest() {
        return guest;
    }

    public boolean hasVenom() {
        return venom;
    }

    public int meals() {
        return meals;
    }

    /** What's in slot {@code slot}. */
    public ItemStack item(int slot) {
        return items.get(slot);
    }

    /** Client side: it, to be drawn. Null if there's no one in. */
    public CrawlyEntity shown() {
        if (shown == null && !guest.isEmpty() && level != null) {
            shown = CrawlyItem.make(level, guest);
        }
        return guest.isEmpty() ? null : shown;
    }

    // --- In and out

    public void moveIn(ItemStack crawly) {
        guest = crawly;
        digesting = 0;
        meals = 0;
        venom = false;
        steps = 0;
        showGuest();
    }

    public ItemStack moveOut() {
        ItemStack out = guest;
        guest = ItemStack.EMPTY;
        venom = false;
        steps = 0;
        showGuest();
        return out;
    }

    /** Whether whoever lives in it eats {@code stack}. */
    public boolean eats(ItemStack stack) {
        return switch (TerrariumBlock.Guest.of(guest)) {
            case EMPTY -> false;
            case STICK_INSECT -> stack.is(Crawlies.STICK_INSECT_FOOD);
            default -> stack.is(Crawlies.CRAWLY_FOOD);
        };
    }

    /** A drop of the scorpion's venom, if it has any. */
    public boolean milk() {
        boolean had = venom;
        venom = false;
        changed();
        return had;
    }

    /** All it has made, but not its food. */
    public List<ItemStack> empty() {
        List<ItemStack> out = new ArrayList<>();
        for (int slot = FOOD + 1; slot < SLOTS; slot++) {
            if (!items.get(slot).isEmpty()) {
                out.add(items.get(slot));
                items.set(slot, ItemStack.EMPTY);
            }
        }
        changed();
        return out;
    }

    /** Whoever lives in it, with whatever it hasn't eaten yet: the next one in may not care for it. */
    List<ItemStack> packUp() {
        List<ItemStack> out = new ArrayList<>();
        if (!guest.isEmpty()) {
            out.add(guest);
        }
        if (!items.get(FOOD).isEmpty()) {
            out.add(items.get(FOOD));
            items.set(FOOD, ItemStack.EMPTY);
        }
        return out;
    }

    List<ItemStack> everything() {
        List<ItemStack> out = packUp();
        guest = ItemStack.EMPTY;
        out.addAll(empty());
        return out;
    }

    /** Puts {@code made} where there's room for it. If there's none, it's lost under the leaves. */
    private void make(ItemStack made) {
        for (int slot = FOOD + 1; slot < SLOTS; slot++) {
            ItemStack there = items.get(slot);
            if (there.isEmpty()) {
                items.set(slot, made);
                return;
            }
            if (ItemStack.isSameItemSameComponents(there, made) && there.getCount() + made.getCount() <= there.getMaxStackSize()) {
                there.grow(made.getCount());
                return;
            }
        }
    }

    // --- Each tick

    static void serverTick(Level level, BlockPos pos, BlockState state, TerrariumBlockEntity tank) {
        if (!(level instanceof ServerLevel here) || tank.guest.isEmpty()) {
            return;
        }
        if (tank.digesting > 0 && --tank.digesting == 0) {
            tank.digested(here.getRandom());
        }
        if (tank.digesting <= 0 && !tank.items.get(FOOD).isEmpty()) {
            tank.items.get(FOOD).shrink(1);
            tank.digesting = Crawlies.mealTime();
            tank.changed();
        }
        long time = here.getGameTime() + pos.asLong();
        TerrariumBlock.Guest who = state.getValue(TerrariumBlock.GUEST);
        if (who == TerrariumBlock.Guest.TARANTULA && time % FEEL == 0) {
            tank.feel(here);
        }
        if (who == TerrariumBlock.Guest.SCORPION && time % 20 == 0) {
            boolean glows = ScorpionEntity.glowsAt(here, pos) || ScorpionEntity.glowsAt(here, pos.above());
            if (state.getValue(TerrariumBlock.GLOWING) != glows) {
                here.setBlock(pos, state.setValue(TerrariumBlock.GLOWING, glows), Block.UPDATE_ALL);
            }
        }
    }

    /** A meal's gone down, and this is what comes of it. */
    private void digested(RandomSource random) {
        meals++;
        switch (TerrariumBlock.Guest.of(guest)) {
            case TARANTULA -> {
                make(new ItemStack(Items.STRING, 1 + random.nextInt(2)));
                if (meals % MEALS_PER_MOLT == 0) {
                    make(new ItemStack(Crawlies.TARANTULA_MOLT.get()));
                }
            }
            case SCORPION -> venom = true;
            case STICK_INSECT -> {
                make(new ItemStack(Crawlies.FRASS.get()));
                if (random.nextDouble() < EGG_CHANCE) {
                    make(StickInsectEggItem.of(((CrawlyItem) guest.getItem()).kind()));
                }
            }
            default -> {
            }
        }
        changed();
    }

    /** It has its feet on the ground, and feels whoever's walking on it: from 15, right beside it, to 1 at the edge. Creep, and it doesn't. */
    private void feel(ServerLevel level) {
        double radius = Crawlies.senseRadius();
        double nearest = radius;
        Vec3 middle = Vec3.atCenterOf(getBlockPos());
        for (LivingEntity one : level.getEntitiesOfClass(LivingEntity.class, new AABB(getBlockPos()).inflate(radius), one -> one.isAlive() && one.onGround() && !one.isSteppingCarefully()
                && !(one instanceof CrawlyEntity) && !(one instanceof Player player && player.isSpectator()))) {
            if (one.getKnownMovement().horizontalDistanceSqr() > 4.0E-4) {
                nearest = Math.min(nearest, middle.distanceTo(one.position()));
            }
        }
        int felt = nearest >= radius ? 0 : Math.max(1, 15 - (int) (nearest / radius * 15.0));
        if (felt != steps) {
            steps = felt;
            level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
        }
    }

    /** What a comparator makes of it: footsteps for a tarantula, venom for a scorpion, and what there is to take from a stick insect. */
    public int signal() {
        return switch (TerrariumBlock.Guest.of(guest)) {
            case EMPTY -> 0;
            case TARANTULA -> steps;
            case SCORPION -> venom ? 15 : 0;
            case STICK_INSECT -> Math.min(15, items.subList(FOOD + 1, SLOTS).stream().mapToInt(ItemStack::getCount).sum());
        };
    }

    /** How it's getting on. */
    Component report() {
        if (guest.isEmpty()) {
            return Component.translatable("block.reikosfarming.terrarium.empty");
        }
        return Component.translatable("block.reikosfarming.terrarium." + (digesting > 0 ? "fed" : "hungry"), guest.getHoverName());
    }

    // --- Saving, and showing it

    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide() && !isRemoved()) {
            level.updateNeighbourForOutputSignal(getBlockPos(), getBlockState().getBlock());
        }
    }

    private void showGuest() {
        changed();
        if (level != null && !level.isClientSide() && !isRemoved()) {
            BlockState state = getBlockState().setValue(TerrariumBlock.GUEST, TerrariumBlock.Guest.of(guest)).setValue(TerrariumBlock.GLOWING, false);
            level.setBlock(getBlockPos(), state, Block.UPDATE_ALL);
            level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        if (!guest.isEmpty()) {
            tag.put("Guest", guest.save(registries));
        }
        tag.putInt("Digesting", digesting);
        tag.putInt("Meals", meals);
        tag.putBoolean("Venom", venom);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int slot = 0; slot < SLOTS; slot++) {
            items.set(slot, ItemStack.EMPTY);
        }
        ContainerHelper.loadAllItems(tag, items, registries);
        guest = tag.contains("Guest") ? ItemStack.parseOptional(registries, tag.getCompound("Guest")) : ItemStack.EMPTY;
        shown = null;
        digesting = tag.getInt("Digesting");
        meals = tag.getInt("Meals");
        venom = tag.getBoolean("Venom");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!guest.isEmpty()) {
            tag.put("Guest", guest.save(registries));
        }
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Hoppers bring food, and take away what it makes. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.get(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack)) {
                return stack;
            }
            ItemStack there = items.get(FOOD);
            if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(there, stack)) {
                return stack;
            }
            int taken = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), 16) - there.getCount());
            if (taken <= 0) {
                return stack;
            }
            if (!simulate) {
                items.set(FOOD, stack.copyWithCount(there.getCount() + taken));
                changed();
            }
            return stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack there = items.get(slot);
            if (slot == FOOD || there.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack out = there.copyWithCount(Math.min(amount, there.getCount()));
            if (!simulate) {
                items.set(slot, there.copyWithCount(there.getCount() - out.getCount()));
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == FOOD ? 16 : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == FOOD && eats(stack);
        }
    }
}
