package io.github.reiko45.reikosfarming.caskwood;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.distillery.SpiritCaskBlock;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Barrel woods: Spirit Casks coopered from spruce, birch, cherry, acacia and dark oak as well as the charred oak one, each giving
 * what ages in it a finish of its own ({@link CaskWood}).
 *
 * <ul>
 *   <li>A spirit or fortified wine that ages in a cask (anything in data map {@code reikosfarming:ages_into}) takes on the
 *       cask's wood. The bottles drawn off carry it as {@link #CASK_FINISH}, shown in their tooltip.</li>
 *   <li>Drunk, a finished bottle adds its wood's effect (oak makes the spirit's own effects last longer). Silver and gold bottles
 *       make the finish longer and stronger too, as they do the spirit's own effects.</li>
 *   <li>Cherry casks age half as fast again and dark oak ones a quarter slower; the rest age like oak.</li>
 * </ul>
 *
 * <p>Madeira is the one drink that wants warmth to age: in a desert, savanna or badlands, in the Nether, or with a fire beside
 * the cask ({@link #AGES_WARM}, {@link #isWarm}).
 */
public final class CaskWoods {
    private static final Map<CaskWood, DeferredBlock<SpiritCaskBlock>> CASKS = new EnumMap<>(CaskWood.class);
    private static final Map<CaskWood, DeferredItem<BlockItem>> CASK_ITEMS = new EnumMap<>(CaskWood.class);

    // --- The casks: oak is the Spirit Cask the distillery always had

    public static final DeferredBlock<SpiritCaskBlock> SPRUCE_SPIRIT_CASK = registerCask(CaskWood.SPRUCE);
    public static final DeferredBlock<SpiritCaskBlock> BIRCH_SPIRIT_CASK = registerCask(CaskWood.BIRCH);
    public static final DeferredBlock<SpiritCaskBlock> CHERRY_SPIRIT_CASK = registerCask(CaskWood.CHERRY);
    public static final DeferredBlock<SpiritCaskBlock> ACACIA_SPIRIT_CASK = registerCask(CaskWood.ACACIA);
    public static final DeferredBlock<SpiritCaskBlock> DARK_OAK_SPIRIT_CASK = registerCask(CaskWood.DARK_OAK);

    /** The wood a spirit (or fortified wine) aged in, and so the taste and effect it took on. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CaskWood>> CASK_FINISH =
            ModRegistries.DATA_COMPONENTS.registerComponentType("cask_finish",
                    builder -> builder.persistent(CaskWood.CODEC).networkSynchronized(CaskWood.STREAM_CODEC));

    /** The casks of the other woods, in the creative tab right after the oak Spirit Cask. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.copyOf(CASK_ITEMS.values());

    // --- Tags

    /**
     * What ages only somewhere warm, in a cask in a hot biome (a desert, savanna or badlands), in the Nether, or with something in
     * {@link #CASK_WARMERS} right beside it: Madeira, which is baked as it ages.
     */
    public static final TagKey<Item> AGES_WARM = ItemTags.create(ReikosFarming.id("ages_warm"));
    /** What keeps a cask beside it warm: whatever heats a Copper Still (a lit campfire, fire, magma or lava), and a lit furnace. */
    public static final TagKey<Block> CASK_WARMERS = BlockTags.create(ReikosFarming.id("cask_warmers"));

    /** A biome at least this warm counts as warm for Madeira: deserts, savannas and badlands. */
    public static final float WARM_BIOME_TEMPERATURE = 1.0F;

    private CaskWoods() {
    }

    private static DeferredBlock<SpiritCaskBlock> registerCask(CaskWood wood) {
        DeferredBlock<SpiritCaskBlock> block = ModRegistries.BLOCKS.register(wood.getSerializedName() + "_spirit_cask",
                () -> new SpiritCaskBlock(wood, BlockBehaviour.Properties.of()
                        .mapColor(wood.mapColor())
                        .instrument(NoteBlockInstrument.BASS)
                        .strength(2.0F)
                        .sound(wood == CaskWood.CHERRY ? SoundType.CHERRY_WOOD : SoundType.WOOD)
                        .noOcclusion()
                        .ignitedByLava()));
        CASKS.put(wood, block);
        CASK_ITEMS.put(wood, ModRegistries.ITEMS.registerSimpleBlockItem(block));
        return block;
    }

    /** The Spirit Cask of {@code wood}: the oak one is the distillery's own. */
    public static DeferredBlock<SpiritCaskBlock> cask(CaskWood wood) {
        return wood == CaskWood.OAK ? Distilling.SPIRIT_CASK : CASKS.get(wood);
    }

    /** Every Spirit Cask, oak first. */
    public static List<DeferredBlock<SpiritCaskBlock>> allCasks() {
        List<DeferredBlock<SpiritCaskBlock>> all = new ArrayList<>();
        for (CaskWood wood : CaskWood.values()) {
            all.add(cask(wood));
        }
        return all;
    }

    /** Every Spirit Cask block, for the block entity type. */
    public static Block[] allCaskBlocks() {
        return allCasks().stream().map(DeferredBlock::get).toArray(Block[]::new);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // After the quality boost, so an oak finish lengthens the boosted effects rather than being undone by them.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, CaskWoods::onFinishUsing);
    }

    // --- The finish

    /** The wood {@code stack} was aged in, or null if it wasn't. */
    @Nullable
    public static CaskWood finishOf(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(CASK_FINISH.get());
    }

    /** {@code stack} aged in {@code wood}; as it is for null. */
    public static ItemStack withFinish(ItemStack stack, @Nullable CaskWood wood) {
        if (wood != null && !stack.isEmpty()) {
            stack.set(CASK_FINISH.get(), wood);
        }
        return stack;
    }

    private static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity drinker = event.getEntity();
        if (!drinker.level().isClientSide()) {
            applyFinish(drinker, event.getItem());
        }
    }

    /**
     * Gives {@code drinker} what {@code drink}'s finish adds: its wood's effect, or for oak, the drink's own effects for a quarter
     * longer. A silver or gold drink's finish is longer (and for gold, stronger) like its own effects. Returns whether it did
     * anything.
     */
    public static boolean applyFinish(LivingEntity drinker, ItemStack drink) {
        CaskWood wood = finishOf(drink);
        FoodProperties food = drink.get(DataComponents.FOOD);
        if (wood == null || food == null) {
            return false;
        }
        Quality quality = Config.QUALITY_DRINK_BOOST.get() ? CropQuality.get(drink) : null;
        if (wood.effect() != null) {
            MobEffectInstance extra = new MobEffectInstance(wood.effect(), wood.ticks(), 0);
            drinker.addEffect(quality == null ? extra : DrinkQuality.boosted(extra, quality));
            return true;
        }
        boolean lengthened = false;
        for (FoodProperties.PossibleEffect possible : food.effects()) {
            MobEffectInstance base = possible.effect();
            if (possible.probability() < 1.0F && !drinker.hasEffect(base.getEffect())) {
                continue; // it didn't take this time
            }
            MobEffectInstance boosted = quality == null ? base : DrinkQuality.boosted(base, quality);
            int duration = boosted.isInfiniteDuration() || boosted.getDuration() <= 1 ? boosted.getDuration()
                    : Math.round(boosted.getDuration() * CaskWood.OAK_LONGER);
            drinker.addEffect(new MobEffectInstance(boosted.getEffect(), duration, boosted.getAmplifier(), boosted.isAmbient(),
                    boosted.isVisible(), boosted.showIcon()));
            lengthened = true;
        }
        return lengthened;
    }

    // --- Warmth, for Madeira

    /** Whether {@code stack} ages only somewhere warm (and the config wants it to). */
    public static boolean agesWarm(ItemStack stack) {
        return Config.MADEIRA_NEEDS_WARMTH.get() && stack.is(AGES_WARM);
    }

    /**
     * Whether a cask at {@code pos} is warm: in the Nether (or any dimension that's as hot), in a biome at least as warm as a
     * desert, savanna or badlands, or with something lit in {@link #CASK_WARMERS} right beside it, above or below.
     */
    public static boolean isWarm(Level level, BlockPos pos) {
        if (level.dimensionType().ultraWarm() || level.getBiome(pos).value().getBaseTemperature() >= WARM_BIOME_TEMPERATURE) {
            return true;
        }
        for (Direction side : Direction.values()) {
            BlockState next = level.getBlockState(pos.relative(side));
            if (next.is(CASK_WARMERS) && (!next.hasProperty(BlockStateProperties.LIT) || next.getValue(BlockStateProperties.LIT))) {
                return true;
            }
        }
        return false;
    }
}
