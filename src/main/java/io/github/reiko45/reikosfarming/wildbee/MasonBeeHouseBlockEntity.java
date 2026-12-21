package io.github.reiko45.reikosfarming.wildbee;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * A Mason Bee House: its Nesting Tubes, the mason bees living in it, and the cocoons waiting to hatch (see {@link WildBees}).
 *
 * <ul>
 *   <li>Mason Bee Cocoons put in it hatch after {@code masonBeeHatchTime} ticks, and each grown bee then lives
 *       {@code masonBeeLifespan} ticks.</li>
 *   <li>On fine days, while it has empty tubes, something in flower within {@code masonBeeRadius} blocks and mud (a block of mud or
 *       clay) within {@value #MUD_REACH} blocks, its bees fill their tubes: each bee fills and walls up one every
 *       {@code masonBeeNestTime} ticks of work.</li>
 *   <li>A sealed tube's cocoons are spun after {@code masonBeeCocoonTime} ticks; then it can be taken out (sneak and right-click
 *       with an empty hand, or a hopper) as a Sealed Nesting Tube and opened for {@code masonBeeCocoonsPerTube} clean cocoons.
 *       Left in the house as long again, the bees hatch on their own, but only {@value #BEES_LEFT_TO_HATCH} come out, and the
 *       spoiled tube is no use again.</li>
 *   <li>While its bees are about, every {@code masonBeeFlowerTime} ticks one of the small flowers round it may seed itself next to
 *       itself, until there are {@code masonBeeFlowerLimit} of them in reach: the early flowers spread.</li>
 *   <li>By day a few of its bees ({@value #MAX_FORAGERS} at most) are out at the flowers.</li>
 * </ul>
 *
 * <p>Hoppers take ready Sealed Nesting Tubes out of slot 0, and put Nesting Tubes and cocoons in through slot 1.
 */
public class MasonBeeHouseBlockEntity extends BlockEntity {
    public static final int TICK = 20;
    public static final int FORAGER_INTERVAL = 100;
    public static final int MAX_FORAGERS = 3;
    public static final int MAX_TUBES = 6;
    public static final int MAX_BEES = 8;
    public static final int MAX_COCOONS = 16;
    /** How far from the house its bees fetch mud. */
    public static final int MUD_REACH = 4;
    /** How many bees hatch out of a sealed tube nobody took out and cleaned. */
    public static final int BEES_LEFT_TO_HATCH = 2;
    /** How often it looks round for flowers and mud, in ticks. */
    public static final int SURVEY_INTERVAL = 200;
    public static final double FORAGER_RANGE = 32.0;

    /** Each tube in it: -1 if empty, else the ticks since it was sealed. */
    private final List<Integer> tubes = new ArrayList<>();
    /** The ticks each grown bee has left to live. */
    private final List<Integer> bees = new ArrayList<>();
    private int cocoons;
    private int hatchTimer;
    private int nestWork;
    private int flowerTimer;
    private int surveyTimer;
    private boolean forage = true;
    private boolean mud = true;
    private final IItemHandler itemHandler = new HouseItemHandler();

    public MasonBeeHouseBlockEntity(BlockPos pos, BlockState state) {
        super(WildBees.MASON_BEE_HOUSE_BLOCK_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, MasonBeeHouseBlockEntity house) {
        if (!(level instanceof ServerLevel serverLevel) || Math.floorMod(level.getGameTime() + Mth.getSeed(pos), TICK) != 0) {
            return;
        }
        house.tick(serverLevel, TICK, house.isFlyingWeather(serverLevel));
        if (Math.floorMod(level.getGameTime() + Mth.getSeed(pos), FORAGER_INTERVAL) < TICK) {
            house.sendForager(serverLevel);
        }
    }

    /** Whether it's weather for mason bees at the house: day, and dry (or it's under a roof). */
    public boolean isFlyingWeather(ServerLevel level) {
        return level.isDay() && !(level.isRaining() && level.canSeeSky(worldPosition.above()));
    }

    // --- What's in it

    public int tubes() {
        return tubes.size();
    }

    public int sealedTubes() {
        return (int) tubes.stream().filter(age -> age >= 0).count();
    }

    /** Sealed tubes whose cocoons are spun, ready to take out. */
    public int readyTubes() {
        int ready = Config.MASON_BEE_COCOON_TIME.get();
        return (int) tubes.stream().filter(age -> age >= ready).count();
    }

    public int bees() {
        return bees.size();
    }

    public int cocoons() {
        return cocoons;
    }

    public boolean hasForage() {
        return forage;
    }

    public boolean hasMud() {
        return mud;
    }

    /** Whether it pollinates: grown bees live in it. */
    public boolean isActive() {
        return !bees.isEmpty();
    }

    // --- Its year

    /**
     * Lets {@code ticks} go by: its bees age, its cocoons hatch, its sealed tubes ripen, and if {@code flying}, its bees fill
     * tubes and the flowers round it spread.
     */
    public void tick(ServerLevel level, int ticks, boolean flying) {
        boolean changed = false;
        if (!bees.isEmpty()) {
            bees.replaceAll(left -> left - ticks);
            bees.removeIf(left -> left <= 0);
            changed = true;
        }
        if (cocoons > 0) {
            hatchTimer += ticks;
            if (hatchTimer >= Config.MASON_BEE_HATCH_TIME.get()) {
                int hatched = Math.min(cocoons, MAX_BEES - bees.size());
                for (int i = 0; i < hatched; i++) {
                    bees.add(Config.MASON_BEE_LIFESPAN.get());
                }
                cocoons -= hatched;
                hatchTimer = 0;
            }
            changed = true;
        }
        // Sealed tubes ripen; left too long, the bees chew their own way out.
        int ripe = Config.MASON_BEE_COCOON_TIME.get();
        for (int i = tubes.size() - 1; i >= 0; i--) {
            int age = tubes.get(i);
            if (age < 0) {
                continue;
            }
            age += ticks;
            if (age >= ripe * 2) {
                tubes.remove(i);
                for (int b = 0; b < BEES_LEFT_TO_HATCH && bees.size() < MAX_BEES; b++) {
                    bees.add(Config.MASON_BEE_LIFESPAN.get());
                }
            } else {
                tubes.set(i, age);
            }
            changed = true;
        }
        if (flying && !bees.isEmpty()) {
            surveyTimer -= ticks;
            if (surveyTimer <= 0) {
                survey(level);
            }
            if (forage && mud && tubes.contains(-1)) {
                nestWork += ticks * bees.size();
                int nestTime = Config.MASON_BEE_NEST_TIME.get();
                while (nestWork >= nestTime && tubes.contains(-1)) {
                    nestWork -= nestTime;
                    tubes.set(tubes.indexOf(-1), 0);
                    level.playSound(null, worldPosition, SoundEvents.MUD_PLACE, SoundSource.BLOCKS, 0.4F, 1.4F);
                }
            }
            int flowerTime = Config.MASON_BEE_FLOWER_TIME.get();
            flowerTimer += ticks;
            if (flowerTime > 0 && flowerTimer >= flowerTime) {
                flowerTimer = 0;
                spreadFlower(level, level.getRandom());
            }
            changed = true;
        }
        if (changed) {
            updateBlock();
            setChanged();
        }
    }

    /** Looks round for something in flower and for mud. */
    public void survey(ServerLevel level) {
        surveyTimer = SURVEY_INTERVAL;
        forage = WildBeePollination.hasForage(level, worldPosition, Config.MASON_BEE_RADIUS.get());
        mud = false;
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-MUD_REACH, -2, -MUD_REACH), worldPosition.offset(MUD_REACH, 2, MUD_REACH))) {
            if (level.getBlockState(pos).is(WildBees.MASON_BEE_MUD)) {
                mud = true;
                break;
            }
        }
    }

    /**
     * One of the small flowers in reach seeds itself next to itself, onto bare ground, unless there are enough already. Returns
     * whether one did.
     */
    public boolean spreadFlower(ServerLevel level, RandomSource random) {
        int radius = Config.MASON_BEE_RADIUS.get();
        List<BlockPos> flowers = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(worldPosition.offset(-radius, -2, -radius), worldPosition.offset(radius, 2, radius))) {
            if (level.getBlockState(pos).is(WildBees.SPREADING_FLOWERS)) {
                flowers.add(pos.immutable());
            }
        }
        if (flowers.isEmpty() || flowers.size() >= Config.MASON_BEE_FLOWER_LIMIT.get()) {
            return false;
        }
        BlockPos parent = flowers.get(random.nextInt(flowers.size()));
        BlockState flower = level.getBlockState(parent);
        for (int i = 0; i < 12; i++) {
            BlockPos spot = parent.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            if (level.isEmptyBlock(spot) && level.getBlockState(spot.below()).is(BlockTags.DIRT) && flower.canSurvive(level, spot)) {
                level.setBlock(spot, flower, Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5, 4, 0.25, 0.2, 0.25, 0.0);
                return true;
            }
        }
        return false;
    }

    // --- Putting things in and taking them out

    /** Puts an empty Nesting Tube in, if there's room. */
    public boolean addTube() {
        if (tubes.size() >= MAX_TUBES) {
            return false;
        }
        tubes.add(-1);
        updateBlock();
        setChanged();
        return true;
    }

    /** Puts up to {@code count} cocoons in to hatch. Returns how many went in. */
    public int addCocoons(int count) {
        int added = Math.max(0, Math.min(count, MAX_COCOONS - cocoons));
        if (added > 0) {
            if (cocoons == 0) {
                hatchTimer = 0;
            }
            cocoons += added;
            setChanged();
        }
        return added;
    }

    /** Lets a caught mason bee in, if there's room. */
    public boolean addBee() {
        if (bees.size() >= MAX_BEES) {
            return false;
        }
        bees.add(Config.MASON_BEE_LIFESPAN.get());
        setChanged();
        return true;
    }

    /** One of its bees was caught while out. */
    public void adultLost() {
        if (!bees.isEmpty()) {
            bees.remove(bees.size() - 1);
            setChanged();
        }
    }

    /** One of its bees came home. */
    public void foragerHome() {
        if (level != null) {
            level.playSound(null, worldPosition, SoundEvents.BEEHIVE_ENTER, SoundSource.BLOCKS, 0.3F, 1.5F);
        }
    }

    /** Takes out one sealed tube whose cocoons are spun, as a Sealed Nesting Tube; empty if none is ready. */
    public ItemStack takeReadyTube() {
        int ripe = Config.MASON_BEE_COCOON_TIME.get();
        for (int i = 0; i < tubes.size(); i++) {
            if (tubes.get(i) >= ripe) {
                tubes.remove(i);
                updateBlock();
                setChanged();
                return new ItemStack(WildBees.SEALED_NESTING_TUBE.get());
            }
        }
        return ItemStack.EMPTY;
    }

    /**
     * What it leaves when broken: its empty tubes, its ready sealed tubes and its cocoons. (Tubes still full of eggs are spoiled,
     * and come out as empty tubes; its grown bees fly off.)
     */
    public List<ItemStack> contents() {
        List<ItemStack> drops = new ArrayList<>();
        int ready = readyTubes();
        int other = tubes.size() - ready;
        if (other > 0) {
            drops.add(new ItemStack(WildBees.NESTING_TUBE.get(), other));
        }
        if (ready > 0) {
            drops.add(new ItemStack(WildBees.SEALED_NESTING_TUBE.get(), ready));
        }
        if (cocoons > 0) {
            drops.add(new ItemStack(WildBees.MASON_BEE_COCOONS.get(), cocoons));
        }
        return drops;
    }

    public int foragersOut(ServerLevel level) {
        return level.getEntitiesOfClass(MasonBeeEntity.class, new AABB(worldPosition).inflate(FORAGER_RANGE),
                bee -> bee.isAlive() && worldPosition.equals(bee.getNest())).size();
    }

    /** Sends a bee out to the flowers, if it's flying weather and fewer are out than it can spare. Returns it, or null. */
    public MasonBeeEntity sendForager(ServerLevel level) {
        if (bees.isEmpty() || !isFlyingWeather(level) || foragersOut(level) >= Math.min(bees.size(), MAX_FORAGERS)) {
            return null;
        }
        return WildBee.sendOut(level, WildBees.MASON_BEE_ENTITY.get(), worldPosition);
    }

    /** Shows how many tubes it holds, and how many are walled up with mud. */
    private void updateBlock() {
        if (level == null) {
            return;
        }
        BlockState state = getBlockState();
        if (!state.hasProperty(MasonBeeHouseBlock.TUBES)) {
            return;
        }
        BlockState shown = state.setValue(MasonBeeHouseBlock.TUBES, tubes.size()).setValue(MasonBeeHouseBlock.SEALED, sealedTubes());
        if (shown != state) {
            level.setBlock(worldPosition, shown, Block.UPDATE_ALL);
        }
    }

    public IItemHandler getItemHandler() {
        return itemHandler;
    }

    // --- Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tubes", new IntArrayTag(tubes.stream().mapToInt(Integer::intValue).toArray()));
        tag.put("Bees", new IntArrayTag(bees.stream().mapToInt(Integer::intValue).toArray()));
        tag.putInt("Cocoons", cocoons);
        tag.putInt("HatchTimer", hatchTimer);
        tag.putInt("NestWork", nestWork);
        tag.putInt("FlowerTimer", flowerTimer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tubes.clear();
        for (int age : tag.getIntArray("Tubes")) {
            tubes.add(age);
        }
        bees.clear();
        for (int left : tag.getIntArray("Bees")) {
            bees.add(left);
        }
        cocoons = tag.getInt("Cocoons");
        hatchTimer = tag.getInt("HatchTimer");
        nestWork = tag.getInt("NestWork");
        flowerTimer = tag.getInt("FlowerTimer");
    }

    /** For tests: makes every sealed tube {@code age} ticks old. */
    public void ageSealedTubes(int age) {
        tubes.replaceAll(current -> current >= 0 ? age : current);
        setChanged();
    }

    /** Slot 0: ready Sealed Nesting Tubes, to take out. Slot 1: Nesting Tubes and Mason Bee Cocoons, to put in. */
    private final class HouseItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            int ready = readyTubes();
            return slot == 0 && ready > 0 ? new ItemStack(WildBees.SEALED_NESTING_TUBE.get(), ready) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != 1 || stack.isEmpty()) {
                return stack;
            }
            int taken;
            if (stack.is(WildBees.NESTING_TUBE.get())) {
                taken = Math.min(stack.getCount(), MAX_TUBES - tubes.size());
                if (!simulate) {
                    for (int i = 0; i < taken; i++) {
                        addTube();
                    }
                }
            } else if (stack.is(WildBees.MASON_BEE_COCOONS.get())) {
                taken = Math.min(stack.getCount(), MAX_COCOONS - cocoons);
                if (!simulate) {
                    addCocoons(taken);
                }
            } else {
                return stack;
            }
            return taken == 0 ? stack : stack.copyWithCount(stack.getCount() - taken);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || amount <= 0 || readyTubes() == 0) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return new ItemStack(WildBees.SEALED_NESTING_TUBE.get());
            }
            return takeReadyTube();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == 0 ? MAX_TUBES : 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == 1 && (stack.is(WildBees.NESTING_TUBE.get()) || stack.is(WildBees.MASON_BEE_COCOONS.get()));
        }
    }
}
