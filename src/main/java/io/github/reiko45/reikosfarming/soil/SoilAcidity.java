package io.github.reiko45.reikosfarming.soil;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crossbreeding.Crossbreeding;
import io.github.reiko45.reikosfarming.crossbreeding.Mutations;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import org.joml.Vector3f;

/**
 * How acid or alkaline the soil is: its pH, and what crops make of it.
 *
 * <ul>
 *   <li>Every block of dirt and farmland has a natural pH from its biome: a little acid in most places ({@link #PLAIN_PH}), more
 *       so under conifers, in swamps and in jungles ({@link #ACIDIC_PH}, biome tag {@code reikosfarming:acidic_soil_biomes}), and
 *       alkaline in deserts, badlands, savannas and on beaches ({@link #ALKALINE_PH}, {@code reikosfarming:alkaline_soil_biomes}).</li>
 *   <li>A {@link SoilTestKitItem Soil Test Kit} reads it, and says what the crop growing there would like.</li>
 *   <li>{@link SoilAmendmentItem Garden Lime} raises it and Garden Sulfur lowers it, over a 3x3 patch; Wood Ash raises it a
 *       little. What they do wears off a little with each harvest ({@code soilPhDrift}).</li>
 *   <li>Most crops like it near neutral ({@link Liking#NEUTRAL}); potatoes, berries, tea and coffee like it acid
 *       ({@code reikosfarming:acid_loving_crops}); beets, cabbages, onions, garlic and the like like it limed
 *       ({@code reikosfarming:lime_loving_crops}). A ripe crop harvested from soil at the pH it likes gives
 *       {@code soilPhYieldBonus} more.</li>
 * </ul>
 *
 * <p>pH is kept in hundredths: 650 is pH 6.5. The change from the natural pH is kept per block in a {@link SoilPh} on the chunk,
 * so liming survives tilling, trampling and the soil drying back to dirt, and is forgotten when the block stops being soil.
 */
public final class SoilAcidity {
    /** pH can't go lower than 4 or higher than 9. */
    public static final int MIN_PH = 400;
    public static final int MAX_PH = 900;
    /** The natural pH of soil in most biomes: a little acid, as rain leaves it. */
    public static final int PLAIN_PH = 600;
    /** The natural pH of soil under conifers, in swamps and in jungles. */
    public static final int ACIDIC_PH = 540;
    /** The natural pH of soil in deserts, badlands, savannas and on beaches. */
    public static final int ALKALINE_PH = 760;
    /** Lime and sulfur work into the 3x3 of soil round the block they're spread on. */
    public static final int RADIUS = 1;

    /** What pH a crop likes best, from {@link #low} to {@link #high}, in hundredths. */
    public enum Liking {
        ACID(500, 580),
        NEUTRAL(620, 700),
        LIME(720, 800);

        private final int low;
        private final int high;

        Liking(int low, int high) {
            this.low = low;
            this.high = high;
        }

        public int low() {
            return low;
        }

        public int high() {
            return high;
        }

        public boolean suits(int ph) {
            return ph >= low && ph <= high;
        }
    }

    // --- Items

    public static final DeferredItem<SoilTestKitItem> SOIL_TEST_KIT = ModRegistries.ITEMS.register("soil_test_kit",
            () -> new SoilTestKitItem(new Item.Properties().durability(64)));
    public static final DeferredItem<SoilAmendmentItem> GARDEN_LIME = ModRegistries.ITEMS.register("garden_lime",
            () -> new SoilAmendmentItem(1, new Item.Properties()));
    public static final DeferredItem<SoilAmendmentItem> GARDEN_SULFUR = ModRegistries.ITEMS.register("garden_sulfur",
            () -> new SoilAmendmentItem(-1, new Item.Properties()));

    /** The kit, then the lime and the sulfur, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(SOIL_TEST_KIT, GARDEN_LIME, GARDEN_SULFUR);

    // --- What the soil remembers

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SoilPh>> SOIL_PH = ModRegistries.ATTACHMENT_TYPES.register("soil_ph",
            () -> AttachmentType.builder(SoilPh::new).serialize(SoilPh.CODEC, ph -> !ph.isEmpty()).build());

    // --- Tags

    /** Blocks that have a pH: dirt, grass, mud and the like, and farmland (any mod's farmland counts too). */
    public static final TagKey<Block> SOILS = BlockTags.create(ReikosFarming.id("acidity_soils"));
    /** Crops that like acid soil, pH 5.0 to 5.8: potatoes, berries, tea and coffee. */
    public static final TagKey<Block> ACID_LOVING_CROPS = BlockTags.create(ReikosFarming.id("acid_loving_crops"));
    /** Crops that like limed soil, pH 7.2 to 8.0: beets, cabbages and their kin, onions, garlic, chickpeas. */
    public static final TagKey<Block> LIME_LOVING_CROPS = BlockTags.create(ReikosFarming.id("lime_loving_crops"));
    /** Biomes whose soil is naturally acid. */
    public static final TagKey<Biome> ACIDIC_SOIL_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("acidic_soil_biomes"));
    /** Biomes whose soil is naturally alkaline. */
    public static final TagKey<Biome> ALKALINE_SOIL_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("alkaline_soil_biomes"));

    private SoilAcidity() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }

    // --- Settings

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.SOIL_ACIDITY.get() : Config.SOIL_ACIDITY.getDefault();
    }

    /** How far, in hundredths, one Garden Lime raises the pH (and one Garden Sulfur lowers it). */
    public static int amendmentStep() {
        double change = Config.SPEC.isLoaded() ? Config.SOIL_AMENDMENT_PH_CHANGE.get() : Config.SOIL_AMENDMENT_PH_CHANGE.getDefault();
        return Math.max(1, (int) Math.round(change * 100));
    }

    /** How far, in hundredths, limed or sulfured soil drifts back toward its natural pH with each harvest. */
    public static int drift() {
        double drift = Config.SPEC.isLoaded() ? Config.SOIL_PH_DRIFT.get() : Config.SOIL_PH_DRIFT.getDefault();
        return (int) Math.round(drift * 100);
    }

    /** How far, in hundredths, Wood Ash raises the pH of the soil under the crops it's dusted on. */
    public static int woodAshChange() {
        double change = Config.SPEC.isLoaded() ? Config.WOOD_ASH_PH_CHANGE.get() : Config.WOOD_ASH_PH_CHANGE.getDefault();
        return (int) Math.round(change * 100);
    }

    // --- Reading the pH

    /** Whether {@code state} is soil that has a pH: dirt and the like, or farmland. */
    public static boolean isSoil(BlockState state) {
        return state.is(SOILS) || state.getBlock() instanceof FarmBlock;
    }

    /**
     * The soil that lime, sulfur or a test kit used on {@code clicked} goes into: the block itself if it is soil, or the soil under
     * it if it is a plant. Null if neither.
     */
    @Nullable
    public static BlockPos soilFor(BlockGetter level, BlockPos clicked) {
        if (isSoil(level.getBlockState(clicked))) {
            return clicked;
        }
        return isSoil(level.getBlockState(clicked.below())) ? clicked.below() : null;
    }

    /** The natural pH of the soil at {@code pos}, from its biome, in hundredths. */
    public static int naturalPh(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        if (biome.is(ACIDIC_SOIL_BIOMES)) {
            return ACIDIC_PH;
        }
        return biome.is(ALKALINE_SOIL_BIOMES) ? ALKALINE_PH : PLAIN_PH;
    }

    /** How far the soil at {@code soil} has been moved from its natural pH, in hundredths. */
    public static int offset(Level level, BlockPos soil) {
        if (!level.isLoaded(soil)) {
            return 0;
        }
        SoilPh ph = level.getChunkAt(soil).getExistingDataOrNull(SOIL_PH);
        return ph == null ? 0 : ph.get(soil);
    }

    /** The pH of the soil at {@code soil}, in hundredths: its natural pH, moved by whatever was spread on it. */
    public static int ph(Level level, BlockPos soil) {
        return Mth.clamp(naturalPh(level, soil) + offset(level, soil), MIN_PH, MAX_PH);
    }

    /** Sets the pH of the soil at {@code soil}, in hundredths (kept between 4 and 9). */
    public static void setPh(Level level, BlockPos soil, int ph) {
        setOffset(level, soil, Mth.clamp(ph, MIN_PH, MAX_PH) - naturalPh(level, soil));
    }

    private static void setOffset(Level level, BlockPos soil, int offset) {
        LevelChunk chunk = level.getChunkAt(soil);
        SoilPh ph = offset == 0 ? chunk.getExistingDataOrNull(SOIL_PH) : chunk.getData(SOIL_PH);
        if (ph != null && ph.get(soil) != offset) {
            ph.set(soil, offset);
            chunk.setUnsaved(true);
        }
    }

    /** Forgets what was spread on the soil at {@code pos}: it's back to its natural pH. */
    public static void forget(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        SoilPh ph = chunk.getExistingDataOrNull(SOIL_PH);
        if (ph != null && ph.remove(pos)) {
            chunk.setUnsaved(true);
        }
    }

    /** Soil that is dug up or built over forgets its lime and sulfur. */
    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !isSoil(event.getState())) {
            forget(level, event.getPos());
        }
    }

    // --- What crops like

    /** Whether {@code state} is a plant whose liking the test kit tells: a crop, a bush, or anything in the liking tags. */
    public static boolean isPlant(BlockState state) {
        return state.getBlock() instanceof CropBlock || state.getBlock() instanceof BushBlock || state.is(ACID_LOVING_CROPS)
                || state.is(LIME_LOVING_CROPS);
    }

    /** What pH {@code crop} likes. A shiny hybrid likes what its plain form does. */
    public static Liking liking(BlockState crop) {
        BlockState plain = Mutations.plainForm(crop);
        if (plain.is(ACID_LOVING_CROPS)) {
            return Liking.ACID;
        }
        return plain.is(LIME_LOVING_CROPS) ? Liking.LIME : Liking.NEUTRAL;
    }

    /**
     * How many Garden Lime (above 0) or Garden Sulfur (below 0) would bring soil at {@code ph} to what {@code liking} likes:
     * 0 if it's there already.
     */
    public static int amendmentsToSuit(int ph, Liking liking) {
        int step = amendmentStep();
        if (ph < liking.low()) {
            return Mth.positiveCeilDiv(liking.low() - ph, step);
        }
        if (ph > liking.high()) {
            return -Mth.positiveCeilDiv(ph - liking.high(), step);
        }
        return 0;
    }

    // --- Harvests

    /**
     * Adds the bonus to a ripe harvest of {@code crop} when the soil under it, at {@code soil}, is at the pH it likes. Seeds and
     * other drops stay as they are.
     */
    public static ObjectArrayList<ItemStack> addBonus(ObjectArrayList<ItemStack> loot, ServerLevel level, BlockPos soil, BlockState crop) {
        if (!enabled() || !isSoil(level.getBlockState(soil)) || !liking(crop).suits(ph(level, soil))) {
            return loot;
        }
        double share = Config.SOIL_PH_YIELD_BONUS.get();
        if (share <= 0) {
            return loot;
        }
        level.sendParticles(ParticleTypes.COMPOSTER, soil.getX() + 0.5, soil.getY() + 1.1, soil.getZ() + 0.5, 3, 0.25, 0.05, 0.25, 0.0);
        return SoilFertilizers.addProduce(loot, share, 1);
    }

    /** Each harvest wears off a little of the lime or sulfur in the soil: its pH drifts back toward the natural pH. */
    public static void useHarvest(ServerLevel level, BlockPos soil) {
        int drift = drift();
        if (!enabled() || drift <= 0 || !isSoil(level.getBlockState(soil))) {
            return;
        }
        int offset = offset(level, soil);
        if (offset != 0) {
            setOffset(level, soil, offset > 0 ? Math.max(0, offset - drift) : Math.min(0, offset + drift));
        }
    }

    // --- Lime, sulfur and ash

    /**
     * Moves the pH of the soil at {@code soil} by {@code change} hundredths, kept between 4 and 9. Returns whether it moved.
     */
    public static boolean change(Level level, BlockPos soil, int change) {
        if (change == 0 || !isSoil(level.getBlockState(soil))) {
            return false;
        }
        int before = ph(level, soil);
        int after = Mth.clamp(before + change, MIN_PH, MAX_PH);
        if (after == before) {
            return false;
        }
        setPh(level, soil, after);
        return true;
    }

    /**
     * Works lime ({@code change} above 0) or sulfur (below 0) into the 3x3 of soil round {@code center}. Returns whether any of
     * it changed (and so whether the lime or sulfur should be used up).
     */
    public static boolean amend(ServerLevel level, BlockPos center, int change, @Nullable Player player) {
        boolean any = false;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, 0, -RADIUS), center.offset(RADIUS, 0, RADIUS))) {
            BlockPos soil = pos.immutable();
            if (player != null && !level.mayInteract(player, soil) || !change(level, soil, change)) {
                continue;
            }
            level.sendParticles(change > 0 ? ParticleTypes.WHITE_ASH : new DustParticleOptions(new Vector3f(0.95F, 0.85F, 0.2F), 1.0F),
                    soil.getX() + 0.5, soil.getY() + 1.05, soil.getZ() + 0.5, 6, 0.3, 0.05, 0.3, 0.0);
            any = true;
        }
        if (any) {
            level.playSound(null, center, SoundEvents.SAND_PLACE, SoundSource.BLOCKS, 0.8F, change > 0 ? 1.3F : 0.9F);
        }
        return any;
    }

    // --- Words

    /** "6.5" */
    public static String format(int ph) {
        return String.format(Locale.ROOT, "%.1f", ph / 100.0);
    }

    /** "slightly acid", "neutral", ... */
    public static Component describe(int ph) {
        String key;
        if (ph < 500) {
            key = "very_acidic";
        } else if (ph < 600) {
            key = "acidic";
        } else if (ph < 660) {
            key = "slightly_acidic";
        } else if (ph <= 730) {
            key = "neutral";
        } else if (ph <= 800) {
            key = "alkaline";
        } else {
            key = "very_alkaline";
        }
        return Component.translatable("soil.reikosfarming.ph." + key);
    }

    /**
     * What a Soil Test Kit says about the soil at {@code soil}: "pH 6.0, slightly acid · Wheat likes 6.2-7.0: add 1 Garden
     * Lime".
     */
    public static Component report(Level level, BlockPos soil) {
        int ph = ph(level, soil);
        BlockState plant = level.getBlockState(soil.above());
        boolean planted = isPlant(plant);
        Liking liking = planted ? liking(plant) : Liking.NEUTRAL;
        int amendments = amendmentsToSuit(ph, liking);
        Component advice;
        if (amendments > 0) {
            advice = Component.translatable("soil.reikosfarming.ph.add_lime", amendments, GARDEN_LIME.get().getDescription());
        } else if (amendments < 0) {
            advice = Component.translatable("soil.reikosfarming.ph.add_sulfur", -amendments, GARDEN_SULFUR.get().getDescription());
        } else {
            advice = Component.translatable("soil.reikosfarming.ph.just_right");
        }
        if (!planted) {
            return Component.translatable("soil.reikosfarming.ph.report_bare", format(ph), describe(ph), format(liking.low()),
                    format(liking.high()), advice);
        }
        Component crop = Crossbreeding.cropName(Mutations.plainForm(plant).getBlock());
        return Component.translatable("soil.reikosfarming.ph.report", format(ph), describe(ph), crop, format(liking.low()),
                format(liking.high()), advice);
    }

    /** The colour litmus turns at {@code ph}: red when acid, through yellow and green, to blue when alkaline. */
    public static Vector3f litmus(int ph) {
        float t = Mth.clamp((ph - 450) / 400.0F, 0.0F, 1.0F);
        if (t < 0.5F) {
            float u = t * 2;
            return new Vector3f(0.9F, 0.2F + 0.7F * u, 0.15F);
        }
        float u = (t - 0.5F) * 2;
        return new Vector3f(0.9F - 0.75F * u, 0.9F - 0.4F * u, 0.15F + 0.75F * u);
    }
}
