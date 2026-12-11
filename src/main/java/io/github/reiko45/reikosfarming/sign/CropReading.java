package io.github.reiko45.reikosfarming.sign;

import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a {@link FarmSignBlock Farm Sign} reads off the crops in front of it: the crop most of them are (shown by its
 * produce), how many there are, how many are ripe, how grown they are on average, and how many are sick.
 *
 * @param produce what the main crop gives when it's harvested, for the sign's picture; empty if nothing's planted
 * @param crops   how many crops the sign covers
 * @param ripe    how many of them are ripe
 * @param growth  how grown they are on average, in percent: 100 once every one is ripe
 * @param sick    how many have blight or pests
 */
public record CropReading(ItemStack produce, int crops, int ripe, int growth, int sick) {
    public static final CropReading NONE = new CropReading(ItemStack.EMPTY, 0, 0, 0, 0);
    /** How far below the sign's own level it looks for crops: enough for a sign hung over a row from a high beam. */
    public static final int DEPTH = 4;

    /** How many times {@link #produceOf} rolls a crop's loot table. */
    private static final int LOOT_ROLLS = 8;
    /** The produce of each kind of crop, worked out once from its loot table. */
    private static final Map<Block, Item> PRODUCE = new ConcurrentHashMap<>();

    public boolean isEmpty() {
        return crops == 0;
    }

    public boolean allRipe() {
        return crops > 0 && ripe == crops;
    }

    /** The comparator signal: 0 with nothing ripe, 15 with everything ripe, and in proportion between. */
    public int signal() {
        return ripe == 0 ? 0 : Math.max(1, Math.round(15.0F * ripe / crops));
    }

    /** Whether {@code other} says the same, so the sign needn't tell anyone. */
    public boolean sameAs(CropReading other) {
        return crops == other.crops && ripe == other.ripe && growth == other.growth && sick == other.sick
                && ItemStack.isSameItemSameComponents(produce, other.produce);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (!produce.isEmpty()) {
            tag.put("Produce", produce.save(registries));
        }
        tag.putInt("Crops", crops);
        tag.putInt("Ripe", ripe);
        tag.putInt("Growth", growth);
        tag.putInt("Sick", sick);
        return tag;
    }

    public static CropReading load(CompoundTag tag, HolderLookup.Provider registries) {
        ItemStack produce = tag.contains("Produce") ? ItemStack.parseOptional(registries, tag.getCompound("Produce")) : ItemStack.EMPTY;
        return new CropReading(produce, tag.getInt("Crops"), tag.getInt("Ripe"), tag.getInt("Growth"), tag.getInt("Sick"));
    }

    /**
     * Reads the crops a sign at {@code sign} covers: the strip {@code width} rows wide that runs {@code length} blocks
     * away from its front (the way the player who put it up was looking), from the block in front of it, or from the
     * one under it if it hangs. In each spot it takes the first crop it finds going down from the sign's level, up to
     * {@link #DEPTH} blocks, stopping at the ground.
     */
    public static CropReading read(ServerLevel level, BlockPos sign, Direction facing, boolean hanging, int width, int length) {
        Direction along = facing.getOpposite();
        Direction across = along.getClockWise();
        int half = width / 2;
        Map<Block, Integer> kinds = new LinkedHashMap<>();
        Map<Block, BlockPos> where = new LinkedHashMap<>();
        int crops = 0;
        int ripe = 0;
        int sick = 0;
        double grown = 0.0;
        for (int ahead = hanging ? 0 : 1; ahead <= length; ahead++) {
            for (int side = -half; side <= half; side++) {
                BlockPos column = sign.relative(along, ahead).relative(across, side);
                for (int down = 0; down <= DEPTH; down++) {
                    BlockPos at = column.below(down);
                    if (at.equals(sign)) {
                        continue;
                    }
                    if (!level.isLoaded(at)) {
                        break;
                    }
                    BlockState state = level.getBlockState(at);
                    Growth growth = Growth.of(state);
                    if (growth != null) {
                        crops++;
                        grown += growth.fraction();
                        if (growth.ripe()) {
                            ripe++;
                        }
                        if (CropDiseases.isSick(level, at)) {
                            sick++;
                        }
                        kinds.merge(state.getBlock(), 1, Integer::sum);
                        where.putIfAbsent(state.getBlock(), at);
                        break;
                    }
                    if (state.isCollisionShapeFullBlock(level, at)) {
                        break; // the ground, or a wall in the way
                    }
                }
            }
        }
        if (crops == 0) {
            return NONE;
        }
        Block main = Collections.max(kinds.entrySet(), Map.Entry.comparingByValue()).getKey();
        BlockPos sample = where.get(main);
        ItemStack produce = new ItemStack(produceOf(level, sample, level.getBlockState(sample)));
        int growth = ripe == crops ? 100 : Math.min(99, (int) Math.round(100.0 * grown / crops));
        return new CropReading(produce, crops, ripe, growth, sick);
    }

    /**
     * What the crop {@code state} at {@code pos} gives when it's harvested ripe: wheat for wheat, not wheat seeds, but a
     * carrot for carrots and a potato for potatoes, not the poisonous potato they sometimes drop. Its loot table is rolled
     * a few times: the produce is the first thing it drops, besides the seed it's planted from, in at least half the
     * rolls, or else the seed. The table is rolled without other mods' loot modifiers, so nothing (fertilizer in the soil,
     * say) gets used up by looking.
     */
    @SuppressWarnings("deprecation") // getRandomItemsRaw: leaving the loot modifiers out is the point
    public static Item produceOf(ServerLevel level, BlockPos pos, BlockState state) {
        return PRODUCE.computeIfAbsent(state.getBlock(), block -> {
            Item seed = block.getCloneItemStack(level, pos, state).getItem();
            LootTable table = level.getServer().reloadableRegistries().getLootTable(block.getLootTable());
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                    .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                    .withParameter(LootContextParams.BLOCK_STATE, Growth.ripened(state))
                    .create(LootContextParamSets.BLOCK);
            Map<Item, Integer> rollsWith = new LinkedHashMap<>();
            for (int roll = 0; roll < LOOT_ROLLS; roll++) {
                List<ItemStack> drops = new ArrayList<>();
                table.getRandomItemsRaw(params, drops::add);
                drops.stream().filter(drop -> !drop.isEmpty()).map(ItemStack::getItem).distinct()
                        .forEach(item -> rollsWith.merge(item, 1, Integer::sum));
            }
            for (Map.Entry<Item, Integer> drop : rollsWith.entrySet()) {
                if (drop.getKey() != seed && drop.getValue() * 2 >= LOOT_ROLLS) {
                    return drop.getKey();
                }
            }
            if (seed != Items.AIR) {
                return seed;
            }
            return rollsWith.isEmpty() ? block.asItem() : rollsWith.keySet().iterator().next();
        });
    }

    /** How grown a crop is: its age, out of the age it's ripe at. */
    public record Growth(int age, int max) {
        public boolean ripe() {
            return age >= max;
        }

        public double fraction() {
            return max <= 0 ? 1.0 : Math.min(1.0, (double) age / max);
        }

        /**
         * How grown {@code state} is, if it's a crop a sign reads: any crop block (vanilla, HarvestCraft, this mod's
         * hybrids and mushrooms), anything else in {@code #minecraft:crops}, nether wart, sweet berries and cocoa. A
         * two-block crop counts once, by its lower half.
         */
        @Nullable
        public static Growth of(BlockState state) {
            Block block = state.getBlock();
            if (block instanceof CropBlock crop) {
                return new Growth(crop.getAge(state), crop.getMaxAge());
            }
            if (!state.is(BlockTags.CROPS) && !(block instanceof NetherWartBlock) && !(block instanceof SweetBerryBushBlock)
                    && !(block instanceof CocoaBlock)) {
                return null;
            }
            if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                    && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) {
                return null;
            }
            IntegerProperty age = ageProperty(state);
            return age == null ? null : new Growth(state.getValue(age), Collections.max(age.getPossibleValues()));
        }

        /** {@code state} grown all the way. */
        static BlockState ripened(BlockState state) {
            if (state.getBlock() instanceof CropBlock crop) {
                return crop.getStateForAge(crop.getMaxAge());
            }
            IntegerProperty age = ageProperty(state);
            return age == null ? state : state.setValue(age, Collections.max(age.getPossibleValues()));
        }

        @Nullable
        private static IntegerProperty ageProperty(BlockState state) {
            for (Property<?> property : state.getProperties()) {
                if (property instanceof IntegerProperty integer && property.getName().equals("age")) {
                    return integer;
                }
            }
            return null;
        }
    }
}
