package io.github.reiko45.reikosfarming.hutch;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Rabbit hutches: raising rabbits for their fur, hide and meat.
 *
 * <p>A Rabbit Hutch is home to the rabbits within {@code hutchRadius} blocks of it. Rabbits that live at a hutch stay
 * near it, and the Farm Dog leaves them alone (it only chases wild rabbits out of the fields). Every
 * {@code hutchFurTime} ticks, up to {@code hutchRabbits} grown rabbits that live there leave their shed Rabbit Fur in
 * the hutch: one each, two now and then when they're happy, two when very happy, none when sick (see
 * {@link AnimalCare}). Fur felts into white wool, weaves into Woolen Cloth on the Weaving Loom, and comes off a rabbit
 * brushed with a Grooming Brush too.
 *
 * <p>Rabbits are farm animals to {@link AnimalCare}: they graze on grass, a Feeding Trough feeds and breeds them on
 * Animal Feed, and having a hutch cheers them up. A happy rabbit gives more meat (and a very happy one more hide) for
 * rabbit stew and HarvestCraft's rabbit dishes, and two happy hutch rabbits sometimes have twins.
 */
public final class RabbitHutches {
    /** How often a hutch looks in on its rabbits, in ticks. */
    public static final int SCAN_INTERVAL = 100;
    /** How far, besides its hutch's reach, a rabbit can stray (on a lead, say) and still live there. */
    public static final int STRAY_SLACK = 4;

    public static final DeferredItem<Item> RABBIT_FUR = ModRegistries.ITEMS.register("rabbit_fur",
            () -> new FurItem(new Item.Properties()));

    public static final DeferredBlock<RabbitHutchBlock> RABBIT_HUTCH = ModRegistries.BLOCKS.register("rabbit_hutch",
            () -> new RabbitHutchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> RABBIT_HUTCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(RABBIT_HUTCH);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RabbitHutchBlockEntity>> RABBIT_HUTCH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("rabbit_hutch",
                    () -> BlockEntityType.Builder.of(RabbitHutchBlockEntity::new, RABBIT_HUTCH.get()).build(null));

    /** The hutch a rabbit lives at. Saved with the rabbit. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> HOME =
            ModRegistries.ATTACHMENT_TYPES.register("hutch_home",
                    () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).build());

    /** The hutch for the creative tab's farm blocks, and the fur for the end with the other goods. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(RABBIT_HUTCH_ITEM);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(RABBIT_FUR);

    /** Rabbits that have been given the goal of hopping back home, so it's only given once. */
    private static final Map<Entity, Boolean> HOME_GOALS = new WeakHashMap<>();

    private RabbitHutches() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                RABBIT_HUTCH_BLOCK_ENTITY.get(), (hutch, side) -> hutch.getItemHandler()));
        NeoForge.EVENT_BUS.addListener(RabbitHutches::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(RabbitHutches::onLivingDrops);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RabbitHutches::onBabySpawn);
    }

    // ---- config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.HUTCH_RADIUS.get() : Config.HUTCH_RADIUS.getDefault();
    }

    public static int furTime() {
        return Config.SPEC.isLoaded() ? Config.HUTCH_FUR_TIME.get() : Config.HUTCH_FUR_TIME.getDefault();
    }

    public static int rabbitsPerHutch() {
        return Config.SPEC.isLoaded() ? Config.HUTCH_RABBITS.get() : Config.HUTCH_RABBITS.getDefault();
    }

    // ---- where a rabbit lives

    /** The hutch {@code rabbit} lives at, or null if it's wild (or its hutch is gone, or it strayed too far). */
    @Nullable
    public static BlockPos home(Rabbit rabbit) {
        if (!rabbit.hasData(HOME)) {
            return null;
        }
        BlockPos home = rabbit.getData(HOME);
        Level level = rabbit.level();
        if (!level.isLoaded(home)) {
            return home; // can't tell from here: it still lives there
        }
        int reach = radius() + STRAY_SLACK;
        if (!(level.getBlockEntity(home) instanceof RabbitHutchBlockEntity)
                || home.distToCenterSqr(rabbit.position()) > (double) reach * reach) {
            if (!level.isClientSide()) {
                leaveHome(rabbit);
            }
            return null;
        }
        return home;
    }

    /** Whether {@code entity} is a rabbit that lives at a hutch: the Farm Dog leaves those alone. */
    public static boolean isKept(Entity entity) {
        return entity instanceof Rabbit rabbit && home(rabbit) != null;
    }

    /** Makes {@code rabbit} live at the hutch at {@code hutch}: it stays within {@code hutchRadius} blocks of it. */
    public static void moveIn(Rabbit rabbit, BlockPos hutch) {
        rabbit.setData(HOME, hutch.immutable());
        stayNear(rabbit, hutch);
    }

    /** Makes {@code rabbit} wild again. */
    public static void leaveHome(Rabbit rabbit) {
        rabbit.removeData(HOME);
        if (rabbit.hasRestriction() && !rabbit.isLeashed()) {
            rabbit.clearRestriction();
        }
    }

    /** Keeps {@code rabbit} within reach of its hutch, unless someone has it on a lead. */
    static void stayNear(Rabbit rabbit, BlockPos hutch) {
        if (!rabbit.isLeashed()) {
            rabbit.restrictTo(hutch, radius());
        }
    }

    /** Rabbits learn to hop back to their hutch when they stray, and those that live at one stay near it after a reload. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Rabbit rabbit)) {
            return;
        }
        if (!HOME_GOALS.containsKey(rabbit)) {
            rabbit.goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(rabbit, 1.0));
            HOME_GOALS.put(rabbit, Boolean.TRUE);
        }
        if (rabbit.hasData(HOME)) {
            stayNear(rabbit, rabbit.getData(HOME));
        }
    }

    // ---- fur

    /** How much fur {@code rabbit} sheds this time: none when sick, one, sometimes two when happy, two when very happy. */
    public static int furFrom(Rabbit rabbit, RandomSource random) {
        if (rabbit.isBaby()) {
            return 0;
        }
        return switch (AnimalCare.produce(rabbit)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
    }

    /** A rabbit brushed with a Grooming Brush gives up its loose fur. Returns the fur dropped (empty if none). */
    public static ItemStack brushFur(ServerLevel level, Animal animal, @Nullable Entity brusher) {
        if (!(animal instanceof Rabbit rabbit) || rabbit.isBaby()) {
            return ItemStack.EMPTY;
        }
        int count = furFrom(rabbit, level.getRandom());
        if (count <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack fur = new ItemStack(RABBIT_FUR.get(), count);
        rabbit.spawnAtLocation(fur.copy(), 0.3F);
        FarmLedger.recordGoods(rabbit, brusher, fur);
        level.sendParticles(ParticleTypes.WHITE_ASH, rabbit.getX(), rabbit.getY() + 0.3, rabbit.getZ(), 8, 0.2, 0.15, 0.2, 0.0);
        return fur;
    }

    // ---- meat, hide and litters

    /**
     * A happy rabbit gives one more raw rabbit (cooked, if it was on fire); a very happy one one more rabbit hide as
     * well. A sick or merely content one gives what it would anyway.
     */
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Rabbit rabbit) || !(rabbit.level() instanceof ServerLevel)) {
            return;
        }
        AnimalCare.Produce produce = AnimalCare.produce(rabbit);
        if (produce != AnimalCare.Produce.GOOD && produce != AnimalCare.Produce.BEST || rabbit.isBaby()) {
            return;
        }
        boolean cooked = rabbit.isOnFire()
                || event.getDrops().stream().anyMatch(drop -> drop.getItem().is(Items.COOKED_RABBIT));
        drop(event, rabbit, new ItemStack(cooked ? Items.COOKED_RABBIT : Items.RABBIT));
        if (produce == AnimalCare.Produce.BEST) {
            drop(event, rabbit, new ItemStack(Items.RABBIT_HIDE));
        }
    }

    private static void drop(LivingDropsEvent event, Rabbit rabbit, ItemStack stack) {
        ItemEntity item = new ItemEntity(rabbit.level(), rabbit.getX(), rabbit.getY(), rabbit.getZ(), stack);
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }

    /**
     * Kits born to a rabbit that lives at a hutch live there too, and happy hutch rabbits have twins: sometimes when the
     * happier parent is happy, always when it's very happy.
     */
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (!(event.getParentA() instanceof Rabbit mother) || !(event.getParentB() instanceof Rabbit father)
                || !(mother.level() instanceof ServerLevel level)) {
            return;
        }
        BlockPos home = home(mother);
        if (home == null) {
            home = home(father);
        }
        if (home == null) {
            return;
        }
        if (event.getChild() instanceof Rabbit kit) {
            kit.setData(HOME, home);
        }
        if (twins(mother, father, level.getRandom()) && mother.getBreedOffspring(level, father) instanceof Rabbit twin) {
            twin.setBaby(true);
            twin.moveTo(mother.getX(), mother.getY(), mother.getZ(), 0.0F, 0.0F);
            twin.setData(HOME, home);
            level.addFreshEntityWithPassengers(twin);
            FarmLedger.recordRaised(level, mother.position(), event.getCausedByPlayer(), twin.getType());
        }
    }

    /** Whether two hutch rabbits have twins this time, from how happy the happier of them is. */
    public static boolean twins(Rabbit mother, Rabbit father, RandomSource random) {
        AnimalCare.Produce best = better(AnimalCare.produce(mother), AnimalCare.produce(father));
        return best == AnimalCare.Produce.BEST || best == AnimalCare.Produce.GOOD && random.nextBoolean();
    }

    private static AnimalCare.Produce better(AnimalCare.Produce a, AnimalCare.Produce b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
