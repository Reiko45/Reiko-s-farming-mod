package io.github.reiko45.reikosfarming.hotspring;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Hot springs: steaming pools in the snow ({@link HotSpringFeature}), where snow monkeys sit out the winter.
 *
 * <ul>
 *   <li>What makes the water hot is a {@link HotSpringVentBlock Hot Spring Vent} on the bottom. It can be dug up and put in a pool of your
 *       own: all the water within {@value #RADIUS} blocks of it is hot, and never freezes, and no snow settles beside it.</li>
 *   <li>A soak warms you through ({@link Knitting#WARMTH}), and mends you half a heart every {@code hotSpringHealTime} ticks.</li>
 *   <li>Eggs left in it for {@value #EGG_TIME} ticks come out as {@link #ONSEN_EGG Onsen Eggs}.</li>
 *   <li>A vent keeps a fish pond warm, too.</li>
 * </ul>
 */
public final class HotSprings {
    /** How far to each side of a vent the water's hot, and how far up. */
    public static final int RADIUS = 4;
    public static final int HEIGHT = 4;
    /** How long an egg takes, in ticks. */
    public static final int EGG_TIME = 600;
    /** How often a soak is looked to, and how long its warmth stays with you, in ticks. */
    private static final int SOAK_STEP = 20;
    public static final int GLOW_TIME = 2400;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Hot water welling up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BUBBLE = SOUND_EVENTS.register("block.hot_spring_vent.bubble",
            () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id("block.hot_spring_vent.bubble")));

    public static final DeferredBlock<HotSpringVentBlock> VENT = ModRegistries.BLOCKS.register("hot_spring_vent",
            () -> new HotSpringVentBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.5F, 4.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.CALCITE).noOcclusion()));
    public static final DeferredItem<BlockItem> VENT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(VENT);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HotSpringVentBlockEntity>> VENT_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("hot_spring_vent", () -> BlockEntityType.Builder.of(HotSpringVentBlockEntity::new, VENT.get()).build(null));
    /** So snow monkeys find their way to the hot water. */
    public static final DeferredHolder<PoiType, PoiType> VENT_POI = ModRegistries.POI_TYPES.register("hot_spring_vent",
            () -> new PoiType(ImmutableSet.copyOf(VENT.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The pale crust hot water leaves behind. */
    public static final DeferredBlock<Block> SINTER = ModRegistries.BLOCKS.registerSimpleBlock("spring_sinter", sinter());
    public static final DeferredItem<BlockItem> SINTER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SINTER);
    public static final DeferredBlock<StairBlock> SINTER_STAIRS = ModRegistries.BLOCKS.register("spring_sinter_stairs",
            () -> new StairBlock(SINTER.get().defaultBlockState(), sinter()));
    public static final DeferredItem<BlockItem> SINTER_STAIRS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SINTER_STAIRS);
    public static final DeferredBlock<SlabBlock> SINTER_SLAB = ModRegistries.BLOCKS.register("spring_sinter_slab", () -> new SlabBlock(sinter()));
    public static final DeferredItem<BlockItem> SINTER_SLAB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SINTER_SLAB);

    /** An egg cooked slowly in a hot spring: the white barely set, the yolk like custard. */
    public static final DeferredItem<Item> ONSEN_EGG = ModRegistries.ITEMS.registerSimpleItem("onsen_egg",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.8F).build()));

    public static final List<DeferredItem<? extends Item>> GOODS = List.of(VENT_ITEM, SINTER_ITEM, SINTER_STAIRS_ITEM, SINTER_SLAB_ITEM, ONSEN_EGG);

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);
    public static final DeferredHolder<Feature<?>, HotSpringFeature> SPRING_FEATURE = FEATURES.register("hot_spring",
            () -> new HotSpringFeature(NoneFeatureConfiguration.CODEC));

    /** What cooks in hot water. */
    public static final TagKey<Item> EGGS = ItemTags.create(ReikosFarming.id("cooks_in_hot_springs"));
    /** Where there are hot springs in the wild. */
    public static final TagKey<Biome> FOUND_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("has_hot_springs"));

    private HotSprings() {
    }

    private static BlockBehaviour.Properties sinter() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).strength(1.0F, 4.0F).requiresCorrectToolForDrops().sound(SoundType.CALCITE);
    }

    /** Half a heart back every this many ticks in hot water; 0 for never. */
    public static int healTime() {
        return Config.SPEC.isLoaded() ? Config.HOT_SPRING_HEAL_TIME.get() : Config.HOT_SPRING_HEAL_TIME.getDefault();
    }

    // --- Hot water

    /** Whether there's a vent within reach of {@code pos}, whatever's there. */
    public static boolean isByVent(BlockGetter level, BlockPos pos) {
        Block vent = VENT.get();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-RADIUS, -HEIGHT, -RADIUS), pos.offset(RADIUS, 1, RADIUS))) {
            if (level.getBlockState(at).is(vent)) {
                return true;
            }
        }
        return false;
    }

    /** Whether there's hot water at {@code pos}. */
    public static boolean isHot(BlockGetter level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && isByVent(level, pos);
    }

    /** The surface of the hot water nearest {@code pos}, within {@code reach} blocks: shallow if there is any. Null if there's none. */
    @Nullable
    public static BlockPos findBath(ServerLevel level, BlockPos pos, int reach) {
        for (BlockPos vent : level.getPoiManager().findAll(type -> type.is(VENT_POI.getKey()), at -> true, pos, reach, PoiManager.Occupancy.ANY)
                .sorted(Comparator.comparingDouble(at -> at.distSqr(pos))).limit(3).toList()) {
            BlockPos bath = level.getRandom().nextInt(4) == 0 ? null : bathAt(level, vent, true);
            if (bath == null) {
                bath = bathAt(level, vent, false);
            }
            if (bath != null) {
                return bath;
            }
        }
        return null;
    }

    @Nullable
    private static BlockPos bathAt(ServerLevel level, BlockPos vent, boolean shallow) {
        for (int tries = 0; tries < 24; tries++) {
            BlockPos column = vent.offset(level.getRandom().nextInt(RADIUS * 2 + 1) - RADIUS, 0, level.getRandom().nextInt(RADIUS * 2 + 1) - RADIUS);
            for (int up = HEIGHT; up >= 0; up--) {
                BlockPos at = column.above(up);
                if (level.getFluidState(at).isSource() && level.getFluidState(at).is(FluidTags.WATER) && level.getFluidState(at.above()).isEmpty()
                        && level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()
                        && (!shallow || level.getFluidState(at.below()).isEmpty())) {
                    return at;
                }
            }
        }
        return null;
    }

    // --- A soak

    /** Whether {@code player} is sitting or swimming in hot water. */
    public static boolean isSoaking(Player player) {
        return player.isInWater() && isHot(player.level(), player.blockPosition());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.tickCount % SOAK_STEP == 0 && player.level() instanceof ServerLevel level && !player.isSpectator() && isSoaking(player)) {
            soak(level, player);
        }
    }

    /** {@code player} has been in the hot water for another {@value #SOAK_STEP} ticks. */
    public static void soak(ServerLevel level, Player player) {
        player.addEffect(new MobEffectInstance(Knitting.WARMTH, GLOW_TIME, 0, false, false, true));
        player.setTicksFrozen(0);
        int heal = healTime();
        if (heal > 0 && player.getHealth() < player.getMaxHealth() && player.tickCount % Math.max(SOAK_STEP, heal / SOAK_STEP * SOAK_STEP) == 0) {
            player.heal(1.0F);
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + player.getBbHeight() + 0.2, player.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(HotSprings::onPlayerTick);
    }
}
