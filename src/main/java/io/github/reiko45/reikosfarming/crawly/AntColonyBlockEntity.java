package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.crawly.Surfaces.Foothold;
import io.github.reiko45.reikosfarming.crawly.Surfaces.Trail;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A colony of leafcutter ants, in the ground ({@link LeafcutterNestBlock}) or behind glass ({@link AntFarmBlock}). They don't eat the
 * leaves they bring in: they chew them up and grow a fungus on them, and that's what they live on.
 *
 * <ul>
 *   <li>{@value #LEAVES_PER_FUNGUS} pieces of leaf and {@code antFungusTime} make an Ant Fungus, and every other time there's a heap of
 *       old leaf too, which is Humus.</li>
 *   <li>The more fungus, the more workers, up to {@code leafcutterWorkers}.</li>
 *   <li>A nest sends its workers out by day, when it's dry, along one trail at a time, to leaves or flowers within
 *       {@code leafcutterReach} blocks. A colony behind glass has to be fed.</li>
 * </ul>
 */
public class AntColonyBlockEntity extends BlockEntity {
    public static final int LEAVES_PER_FUNGUS = 4;
    public static final int MOST_LEAVES = 32;
    public static final int MOST_FUNGUS = 8;
    public static final int MOST_REFUSE = 8;
    public static final int FIRST_WORKERS = 4;
    /** How many crops of fungus it takes to raise another worker. */
    private static final int FUNGUS_PER_WORKER = 2;
    /** How long between one ant setting off and the next, and between one look round for leaves and the next, in ticks. */
    public static final int SET_OFF = 22;
    private static final int LOOK_REST = 300;
    /** How many leaves they take from one place before they try somewhere else, and how many footholds they'll look over for it. */
    private static final int TRIPS = 30;
    private static final int MOST_FOOTHOLDS = 7000;
    /** How many soldiers come out at once. */
    public static final int SOLDIERS = 3;
    /** How far off they'll scent a stick insect's egg, in blocks. */
    private static final int EGG_REACH = 7;

    private int leaves;
    private int fungus;
    private int refuse;
    private int workers = FIRST_WORKERS;
    private int grown;
    private int growTicks;
    /** The stick insects' eggs down there: of what kind, and how long till each hatches. */
    private final List<int[]> eggs = new ArrayList<>();

    // Not saved.
    @Nullable
    private Trail trail;
    private int trips;
    private int nextLook = 40;
    private int setOff;
    private final List<LeafcutterAntEntity> out = new ArrayList<>();

    private final IItemHandler handler = new Handler();

    public AntColonyBlockEntity(BlockPos pos, BlockState state) {
        super(Crawlies.COLONY_BLOCK_ENTITY.get(), pos, state);
    }

    public IItemHandler handler() {
        return handler;
    }

    /** Whether there's anyone living here: an Ant Farm's empty till it's given a queen. */
    public boolean isLivedIn() {
        return !(getBlockState().getBlock() instanceof AntFarmBlock) || getBlockState().getValue(AntFarmBlock.COLONY);
    }

    public int leaves() {
        return leaves;
    }

    public int fungus() {
        return fungus;
    }

    public int refuse() {
        return refuse;
    }

    public int workers() {
        return workers;
    }

    public int eggs() {
        return eggs.size();
    }

    /** The ants that are out just now. */
    public List<LeafcutterAntEntity> out() {
        out.removeIf(LeafcutterAntEntity::isRemoved);
        return List.copyOf(out);
    }

    /** The way they're taking just now, or null. */
    @Nullable
    public Trail trail() {
        return trail;
    }

    // --- Leaves in, fungus out

    /** Takes in {@code pieces} of leaf. Returns whether there was room for them. */
    public boolean addLeaves(int pieces) {
        if (!isLivedIn() || leaves + pieces > MOST_LEAVES) {
            return false;
        }
        leaves += pieces;
        changed();
        return true;
    }

    /** All the fungus, or if there's none the Humus; nothing if there's neither. */
    public ItemStack harvest() {
        ItemStack out = fungus > 0 ? new ItemStack(Crawlies.ANT_FUNGUS.get(), fungus) : refuse > 0 ? new ItemStack(Greywater.HUMUS.get(), refuse) : ItemStack.EMPTY;
        if (fungus > 0) {
            fungus = 0;
        } else {
            refuse = 0;
        }
        changed();
        return out;
    }

    /** For setting a scene, and for a test in a hurry. */
    public void stock(int leaves, int fungus, int refuse, int workers) {
        this.leaves = leaves;
        this.fungus = fungus;
        this.refuse = refuse;
        this.workers = workers;
        changed();
    }

    /** They take in a stick insect's egg, and mind it till it hatches. */
    public boolean takeEgg(int kind) {
        if (!isLivedIn() || eggs.size() >= 8) {
            return false;
        }
        eggs.add(new int[] {kind, Crawlies.hatchTime()});
        setChanged();
        return true;
    }

    /** Saves, and shows how much fungus there is. */
    private void changed() {
        setChanged();
        if (level == null || level.isClientSide() || isRemoved()) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        int shown = Mth.positiveCeilDiv(fungus * 3, MOST_FUNGUS);
        if (state.hasProperty(LeafcutterNestBlock.FUNGUS) && state.getValue(LeafcutterNestBlock.FUNGUS) != shown) {
            level.setBlock(getBlockPos(), state.setValue(LeafcutterNestBlock.FUNGUS, shown), Block.UPDATE_ALL);
        }
        level.updateNeighbourForOutputSignal(getBlockPos(), state.getBlock());
    }

    // --- Each tick

    static void serverTick(Level level, BlockPos pos, BlockState state, AntColonyBlockEntity colony) {
        if (level instanceof ServerLevel here && colony.isLivedIn()) {
            colony.grow();
            colony.hatch(here);
            if (state.getBlock() instanceof LeafcutterNestBlock) {
                colony.forage(here);
            }
        }
    }

    private void grow() {
        if (leaves < LEAVES_PER_FUNGUS || fungus >= MOST_FUNGUS || ++growTicks < Crawlies.fungusTime()) {
            return;
        }
        growTicks = 0;
        leaves -= LEAVES_PER_FUNGUS;
        fungus++;
        grown++;
        if (grown % 2 == 0 && refuse < MOST_REFUSE) {
            refuse++;
        }
        if (grown % FUNGUS_PER_WORKER == 0 && workers < Crawlies.mostWorkers()) {
            workers++;
        }
        changed();
    }

    /** The ants wouldn't harm it: the little stick insect walks out of the front door. */
    private void hatch(ServerLevel level) {
        for (int i = eggs.size() - 1; i >= 0; i--) {
            int[] egg = eggs.get(i);
            if (--egg[1] > 0) {
                continue;
            }
            eggs.remove(i);
            setChanged();
            StickInsectEntity little = Crawlies.STICK_INSECT.get().create(level);
            if (little != null) {
                little.setKind(egg[0]);
                little.setBaby(true);
                little.setPersistenceRequired();
                little.moveTo(getBlockPos().getX() + 0.5, getBlockPos().getY() + (getBlockState().getBlock() instanceof AntFarmBlock ? 1.0 : 0.7),
                        getBlockPos().getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(little);
            }
        }
    }

    // --- Out and about

    /** By day, when it's dry, with someone somewhere near (there's no sense in marching about where no one sees it). */
    public boolean isAwake() {
        return level != null && level.isDay() && !level.isRainingAt(getBlockPos().above())
                && (level.players().isEmpty() || level.hasNearbyAlivePlayer(getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), 64.0));
    }

    private void forage(ServerLevel level) {
        if (!isAwake()) {
            return;
        }
        if (nextLook > 0) {
            nextLook--;
        }
        if (nextLook <= 0 && (trail == null || trips >= TRIPS) && leaves < MOST_LEAVES) {
            nextLook = LOOK_REST + level.getRandom().nextInt(LOOK_REST);
            Trail found = lookRound(level);
            trail = found == null && trail != null && plantAt(level, trail.end()) != null ? trail : found;
            trips = 0;
        }
        if (setOff > 0) {
            setOff--;
            return;
        }
        if (out().size() >= workers) {
            return;
        }
        setOff = SET_OFF + level.getRandom().nextInt(8);
        if (sendForEgg(level) || trail == null || leaves >= MOST_LEAVES) {
            return;
        }
        if (plantAt(level, trail.end()) == null) {
            trail = null;
            return;
        }
        trips++;
        send(level, trail, null);
    }

    private void send(ServerLevel level, Trail way, @Nullable ItemEntity errand) {
        LeafcutterAntEntity ant = Crawlies.LEAFCUTTER_ANT.get().create(level);
        if (ant != null) {
            ant.sendOut(this, way, errand);
            out.add(ant);
            level.addFreshEntity(ant);
        }
    }

    /** A way to some leaves or flowers: as a rule not the very nearest, so they get about. Crops only if there's nothing else. */
    @Nullable
    public Trail lookRound(ServerLevel level) {
        boolean[] seen = new boolean[1];
        var random = level.getRandom();
        Foothold[] fallback = new Foothold[1];
        Trail way = Surfaces.find(level, door(), Crawlies.antReach(), MOST_FOOTHOLDS, random, hold -> {
            BlockPos plant = plantAt(level, hold);
            if (plant == null) {
                return 0;
            }
            if (level.getBlockState(plant).getBlock() instanceof CropBlock) {
                return seen[0] ? 0 : 1;
            }
            if (!seen[0]) {
                seen[0] = true;
                fallback[0] = hold;
            }
            return random.nextInt(12) == 0 ? 2 : 0;
        });
        // Nothing took their fancy, but there was something: the nearest of it.
        return fallback[0] != null && (way == null || level.getBlockState(plantAt(level, way.end())).getBlock() instanceof CropBlock)
                ? Surfaces.find(level, door(), Crawlies.antReach(), MOST_FOOTHOLDS, random, hold -> hold.equals(fallback[0]) ? 2 : 0) : way;
    }

    private Foothold door() {
        return new Foothold(getBlockPos(), Direction.DOWN);
    }

    /** The plant there is to cut at {@code hold}: leaves it's standing on, or a flower or a crop it's at the foot of. Null if there's none. */
    @Nullable
    static BlockPos plantAt(Level level, Foothold hold) {
        if (level.getBlockState(hold.block()).is(BlockTags.LEAVES)) {
            return hold.block();
        }
        BlockState in = level.getBlockState(hold.cell());
        if (in.is(Crawlies.LEAFCUTTERS_CUT)) {
            return hold.cell();
        }
        return in.getBlock() instanceof CropBlock crop && Crawlies.antsCutCrops() && crop.getAge(in) > 0 && hold.face() == Direction.DOWN ? hold.cell() : null;
    }

    /** Someone's dropped a stick insect's egg near by: one's sent for it. */
    private boolean sendForEgg(ServerLevel level) {
        List<ItemEntity> near = level.getEntitiesOfClass(ItemEntity.class, new AABB(getBlockPos()).inflate(EGG_REACH),
                item -> item.isAlive() && item.onGround() && item.getItem().getItem() instanceof StickInsectEggItem);
        for (ItemEntity egg : near) {
            if (eggs.size() + out.stream().filter(ant -> !ant.isHomeward()).count() >= 8) {
                return false;
            }
            BlockPos at = egg.blockPosition();
            Trail way = Surfaces.find(level, door(), EGG_REACH + 2, MOST_FOOTHOLDS / 4, level.getRandom(), hold -> hold.face() == Direction.DOWN && hold.cell().equals(at) ? 2 : 0);
            if (way != null) {
                egg.setExtendedLifetime();
                send(level, way, egg);
                return true;
            }
        }
        return false;
    }

    /** {@code ant} is back. */
    void comeHome(LeafcutterAntEntity ant) {
        out.remove(ant);
        if (ant.getLoad() != null) {
            addLeaves(1);
        }
        if (ant.eggKind() >= 0) {
            takeEgg(ant.eggKind());
        }
    }

    /** {@code ant} won't be back. */
    void lost(LeafcutterAntEntity ant) {
        out.remove(ant);
        trail = null;
        nextLook = Math.max(nextLook, 60);
    }

    /** They've been disturbed: out come the soldiers, after {@code enemy}. */
    public void rouse(LivingEntity enemy) {
        if (!(level instanceof ServerLevel here) || !Crawlies.soldiersBite() || !isLivedIn() || !(getBlockState().getBlock() instanceof LeafcutterNestBlock)
                || enemy instanceof Player player && (player.isCreative() || player.isSpectator()) || out().stream().anyMatch(LeafcutterAntEntity::isSoldier)) {
            return;
        }
        for (int i = 0; i < SOLDIERS; i++) {
            LeafcutterAntEntity soldier = Crawlies.LEAFCUTTER_ANT.get().create(here);
            if (soldier == null) {
                return;
            }
            double round = here.getRandom().nextDouble() * Math.PI * 2.0;
            soldier.sendAfter(this, enemy, Vec3.atBottomCenterOf(getBlockPos()).add(Math.cos(round) * 0.62, 0.05, Math.sin(round) * 0.62));
            out.add(soldier);
            here.addFreshEntity(soldier);
        }
        here.playSound(null, getBlockPos(), Crawlies.ANT_SNIP.get(), SoundSource.NEUTRAL, 0.6F, 0.6F);
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Leaves", leaves);
        tag.putInt("Fungus", fungus);
        tag.putInt("Refuse", refuse);
        tag.putInt("Workers", workers);
        tag.putInt("Grown", grown);
        tag.putInt("GrowTicks", growTicks);
        ListTag list = new ListTag();
        for (int[] egg : eggs) {
            CompoundTag one = new CompoundTag();
            one.putInt("Kind", egg[0]);
            one.putInt("Ticks", egg[1]);
            list.add(one);
        }
        tag.put("Eggs", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        leaves = tag.getInt("Leaves");
        fungus = tag.getInt("Fungus");
        refuse = tag.getInt("Refuse");
        workers = tag.contains("Workers") ? tag.getInt("Workers") : FIRST_WORKERS;
        grown = tag.getInt("Grown");
        growTicks = tag.getInt("GrowTicks");
        eggs.clear();
        for (Tag one : tag.getList("Eggs", Tag.TAG_COMPOUND)) {
            eggs.add(new int[] {((CompoundTag) one).getInt("Kind"), ((CompoundTag) one).getInt("Ticks")});
        }
    }

    /** Hoppers put leaves in (the first slot), and take fungus and Humus out. */
    private final class Handler implements IItemHandler {
        @Override
        public int getSlots() {
            return 3;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 1 && fungus > 0 ? new ItemStack(Crawlies.ANT_FUNGUS.get(), fungus)
                    : slot == 2 && refuse > 0 ? new ItemStack(Greywater.HUMUS.get(), refuse) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (!isItemValid(slot, stack) || !isLivedIn()) {
                return stack;
            }
            int taken = Math.min(stack.getCount(), (MOST_LEAVES - leaves) / Crawlies.PIECES_PER_LEAF);
            if (taken <= 0) {
                return stack;
            }
            if (!simulate) {
                addLeaves(taken * Crawlies.PIECES_PER_LEAF);
            }
            return stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack out = getStackInSlot(slot);
            if (out.isEmpty() || amount <= 0) {
                return ItemStack.EMPTY;
            }
            out = out.copyWithCount(Math.min(amount, out.getCount()));
            if (!simulate) {
                if (slot == 1) {
                    fungus -= out.getCount();
                } else {
                    refuse -= out.getCount();
                }
                changed();
            }
            return out;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 0 && stack.is(Crawlies.LEAFCUTTER_LEAVES);
        }
    }
}
