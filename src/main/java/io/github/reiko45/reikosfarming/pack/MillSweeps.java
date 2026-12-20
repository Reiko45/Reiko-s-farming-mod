package io.github.reiko45.reikosfarming.pack;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Mill Sweep: a post with a long arm, set on top of a mill, a press or a Turning Bin (or on Mill Shafts over or under
 * one), that a donkey, mule or horse ({@code reikosfarming:mill_walkers}) walks round to turn it, wherever there's no wind
 * or stream (see {@link MillSweepBlockEntity}).
 */
public final class MillSweeps {
    /** The animals that can walk a Mill Sweep round: donkeys, mules and horses. */
    public static final TagKey<EntityType<?>> MILL_WALKERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("mill_walkers"));

    public static final DeferredBlock<MillSweepBlock> MILL_SWEEP = ModRegistries.BLOCKS.register("mill_sweep",
            () -> new MillSweepBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> MILL_SWEEP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MILL_SWEEP);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MillSweepBlockEntity>> MILL_SWEEP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mill_sweep",
                    () -> BlockEntityType.Builder.of(MillSweepBlockEntity::new, MILL_SWEEP.get()).build(null));

    /** The Mill Sweep an animal is hitched to. Saved with it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> HITCHED =
            ModRegistries.ATTACHMENT_TYPES.register("sweep_hitch",
                    () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).build());

    /** Animals already given the goal of walking a sweep round, so it's only given once. */
    private static final Map<Entity, Boolean> WALK_GOALS = new WeakHashMap<>();

    private MillSweeps() {
    }

    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(MillSweeps::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(MillSweeps::onLivingDeath);
    }

    /** Whether {@code entity} can walk a Mill Sweep round. */
    public static boolean isWalker(Entity entity) {
        return entity instanceof PathfinderMob && entity.getType().is(MILL_WALKERS) && io.github.reiko45.reikosfarming.ox.Oxen.mayWork(entity);
    }

    /** The sweep {@code entity} is hitched to, or null. */
    @Nullable
    public static BlockPos hitchedTo(Entity entity) {
        return entity.hasData(HITCHED) ? entity.getData(HITCHED) : null;
    }

    /** Whether {@code entity} is hitched to a Mill Sweep, working: it gets hungry faster. */
    public static boolean isHitched(Entity entity) {
        return entity.hasData(HITCHED);
    }

    /** The sweep {@code entity} is hitched to, if it's there and still has it. */
    @Nullable
    public static MillSweepBlockEntity sweepOf(Entity entity) {
        BlockPos pos = hitchedTo(entity);
        if (pos == null || !entity.level().isLoaded(pos)) {
            return null;
        }
        return entity.level().getBlockEntity(pos) instanceof MillSweepBlockEntity sweep && sweep.isWalker(entity) ? sweep : null;
    }

    /** Animals that can walk a sweep learn how. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob mob) || !isWalker(mob)
                || WALK_GOALS.containsKey(mob)) {
            return;
        }
        mob.goalSelector.addGoal(0, new WalkTheSweepGoal(mob));
        WALK_GOALS.put(mob, Boolean.TRUE);
    }

    /** An animal that dies at the sweep leaves its lead there. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level() instanceof ServerLevel && isHitched(event.getEntity())) {
            MillSweepBlockEntity sweep = sweepOf(event.getEntity());
            if (sweep != null) {
                sweep.unhitch(null);
            } else {
                event.getEntity().removeData(HITCHED);
            }
        }
    }
}
