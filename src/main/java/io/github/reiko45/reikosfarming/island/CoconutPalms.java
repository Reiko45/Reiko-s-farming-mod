package io.github.reiko45.reikosfarming.island;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Coconut palms, which grow on the {@link Islands tropical islands} and anywhere else there's sand or earth to plant one in.
 *
 * <ul>
 *   <li>A palm is a slim {@link #TRUNK trunk} with eight {@link #FROND fronds} at the top and bunches of {@link #COCONUTS coconuts} under them.
 *       Pick the brown ones, or wait for them to drop.</li>
 *   <li>A {@link #COCONUT Coconut} planted in sand comes up as a palm. Split, it's two {@link #COCONUT_HALF halves} to eat, which leave
 *       their {@link #COCONUT_SHELL shells}, and a handful of {@link #COIR Coir}, the fibre of its husk, for rope.</li>
 *   <li>Where there are palms by the sea, {@link CoconutCrabEntity coconut crabs} may come for the coconuts.</li>
 * </ul>
 */
public final class CoconutPalms {
    /** How tall a palm's trunk is, in blocks. */
    public static final int SHORTEST = 5;
    public static final int TALLEST = 8;
    /** What the wandering trader asks for a coconut, in emeralds. */
    private static final int COCONUT_PRICE = 3;

    public static final DeferredBlock<PalmTrunkBlock> TRUNK = ModRegistries.BLOCKS.register("coconut_palm_trunk",
            () -> new PalmTrunkBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LOG).mapColor(MapColor.WOOD).noOcclusion()));
    public static final DeferredBlock<PalmFrondBlock> FROND = ModRegistries.BLOCKS.register("palm_frond",
            () -> new PalmFrondBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F).randomTicks().sound(SoundType.AZALEA_LEAVES)
                    .noOcclusion().isValidSpawn(Blocks::never).isSuffocating((state, level, pos) -> false).isViewBlocking((state, level, pos) -> false)
                    .ignitedByLava().pushReaction(PushReaction.DESTROY).isRedstoneConductor((state, level, pos) -> false)));
    public static final DeferredBlock<CoconutsBlock> COCONUTS = ModRegistries.BLOCKS.register("coconuts",
            () -> new CoconutsBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).strength(0.2F, 3.0F).randomTicks().sound(SoundType.WOOD)
                    .noOcclusion().noCollission().pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<SproutingCoconutBlock> SPROUTING_COCONUT = ModRegistries.BLOCKS.register("sprouting_coconut",
            () -> new SproutingCoconutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().randomTicks().instabreak()
                    .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));

    /** Coir: the brown fibre of the husk. */
    public static final DeferredItem<Item> COIR = ModRegistries.ITEMS.registerSimpleItem("coir", new Item.Properties());
    /** Half the shell, once it's been eaten out. */
    public static final DeferredItem<Item> COCONUT_SHELL = ModRegistries.ITEMS.registerSimpleItem("coconut_shell", new Item.Properties());
    /** Splitting one leaves its husk. */
    public static final DeferredItem<ItemNameBlockItem> COCONUT = ModRegistries.ITEMS.register("coconut",
            () -> new ItemNameBlockItem(SPROUTING_COCONUT.get(), new Item.Properties().craftRemainder(COIR.get())));
    public static final DeferredItem<Item> COCONUT_HALF = ModRegistries.ITEMS.register("coconut_half", () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).usingConvertsTo(COCONUT_SHELL.get()).build())));
    public static final DeferredItem<BlockItem> TRUNK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TRUNK);
    public static final DeferredItem<BlockItem> FROND_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FROND);

    public static final List<DeferredItem<? extends Item>> GOODS = List.of(COCONUT, COCONUT_HALF, COCONUT_SHELL, COIR, TRUNK_ITEM, FROND_ITEM);

    /** Whole coconuts, this mod's and other mods'. */
    public static final TagKey<Item> WHOLE = ItemTags.create(ReikosFarming.id("coconuts"));

    private CoconutPalms() {
    }

    public static double growthChance() {
        return Config.SPEC.isLoaded() ? Config.COCONUT_GROWTH_CHANCE.get() : Config.COCONUT_GROWTH_CHANCE.getDefault();
    }

    public static boolean coconutsFall() {
        return Config.SPEC.isLoaded() ? Config.COCONUTS_FALL.get() : Config.COCONUTS_FALL.getDefault();
    }

    /** Every block of a palm {@code height} blocks tall whose trunk starts at {@code base}, the trunk first. */
    public static Map<BlockPos, BlockState> plan(BlockPos base, int height, RandomSource random) {
        Map<BlockPos, BlockState> palm = new LinkedHashMap<>();
        for (int up = 0; up < height; up++) {
            palm.put(base.above(up), TRUNK.get().defaultBlockState());
        }
        BlockPos top = base.above(height - 1);
        BlockPos heart = top.above();
        BlockState frond = FROND.get().defaultBlockState();
        palm.put(heart, frond.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.HEART).setValue(PalmFrondBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(random)));
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockState straight = frond.setValue(PalmFrondBlock.FACING, way);
            palm.put(heart.relative(way), straight.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.INNER));
            palm.put(heart.relative(way, 2), straight.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.MIDDLE));
            palm.put(heart.relative(way, 3).below(), straight.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.TIP));
            BlockState slanting = straight.setValue(PalmFrondBlock.DIAGONAL, true);
            Vec3i step = PalmFrondBlock.outward(slanting);
            palm.put(heart.offset(step), slanting.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.INNER));
            palm.put(heart.offset(step.multiply(2)).below(), slanting.setValue(PalmFrondBlock.PART, PalmFrondBlock.Part.TIP));
        }
        int bunches = 0;
        for (Direction way : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
            if (bunches < 2 || random.nextInt(3) == 0) {
                palm.put(top.relative(way), COCONUTS.get().defaultBlockState().setValue(CoconutsBlock.FACING, way.getOpposite())
                        .setValue(CoconutsBlock.AGE, random.nextInt(CoconutsBlock.RIPE + 1)));
                bunches++;
            }
        }
        return palm;
    }

    /** Grows a palm at {@code base}, if there's room for its trunk and its heart; the fronds make do with what there is. Returns whether it did. */
    public static boolean grow(ServerLevel level, BlockPos base, RandomSource random) {
        int height = SHORTEST + random.nextInt(TALLEST - SHORTEST + 1);
        while (height >= SHORTEST && !isRoomFor(level, base, height)) {
            height--;
        }
        if (height < SHORTEST) {
            return false;
        }
        for (Map.Entry<BlockPos, BlockState> part : plan(base, height, random).entrySet()) {
            BlockState there = level.getBlockState(part.getKey());
            BlockState grown = part.getValue().is(COCONUTS) ? part.getValue().setValue(CoconutsBlock.AGE, 0) : part.getValue();
            if (part.getKey().equals(base) || isFree(there)) {
                level.setBlock(part.getKey(), grown, Block.UPDATE_ALL);
            }
        }
        return true;
    }

    private static boolean isRoomFor(Level level, BlockPos base, int height) {
        if (base.getY() + height + 1 >= level.getMaxBuildHeight()) {
            return false;
        }
        for (int up = 1; up <= height; up++) {
            if (!isFree(level.getBlockState(base.above(up)))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isFree(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES) && state.getFluidState().isEmpty();
    }

    /** Called from {@link Islands#register}, so the entries above are added in time. */
    static void register(IEventBus modEventBus) {
        modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            FireBlock fire = (FireBlock) Blocks.FIRE;
            fire.setFlammable(TRUNK.get(), 5, 5);
            fire.setFlammable(FROND.get(), 40, 80);
            fire.setFlammable(COCONUTS.get(), 20, 40);
        }));
        NeoForge.EVENT_BUS.addListener((WandererTradesEvent event) ->
                event.getGenericTrades().add(new BasicItemListing(COCONUT_PRICE, new ItemStack(COCONUT.get()), 8, 1)));
    }
}
