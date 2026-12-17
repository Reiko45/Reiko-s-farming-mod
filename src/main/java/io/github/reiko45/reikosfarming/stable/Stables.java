package io.github.reiko45.reikosfarming.stable;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The horse stable: Horse Stalls that keep horses fed and groomed, and breed faster horses for the Farm Wagon.
 *
 * <p>A Horse Stall is a manger with a brush hook, for the back wall of a stall. A tamed horse, donkey or mule (anything
 * in {@code reikosfarming:stabled}) brought within {@code stallRadius} blocks of a free stall moves in: one to a stall.
 * Let go of it there and it stays in its stall; let go of it anywhere within {@value #RECALL_RANGE} blocks and it walks
 * back. Ride it further off and it goes where you take it, and moves back in when you bring it home.
 *
 * <p>Horses are farm animals to {@link AnimalCare}: they get hungry, have moods and can fall sick, and graze on grass.
 * The stall's manger feeds its horse a meal whenever it isn't well fed, from the hay bales (nine meals each), Animal Feed
 * or wheat in it, and a Grooming Brush hung on the stall brushes it once a day. Living at a stall cheers a horse up, and a
 * happy horse runs faster: a happy one {@value #HAPPY_STRIDE_PERCENT}% faster, a very happy one
 * {@value #VERY_HAPPY_STRIDE_PERCENT}%, ridden or pulling a Farm Wagon. A sick one is slower.
 *
 * <p>Foals bred from a horse that lives at a stall take after the faster parent: the foal's speed is rolled twice the
 * vanilla way and the better roll kept, and each happy parent adds a little on top (more if it's very happy), up to the
 * fastest a horse can be.
 */
public final class Stables {
    /** How often a stall looks in on its horse, in ticks. */
    public static final int SCAN_INTERVAL = 100;
    /** How far away a horse that lives at a stall can be let go of and still walk back to it, in blocks. */
    public static final int RECALL_RANGE = 16;
    /** How much faster a happy horse runs, and a very happy one, in percent. */
    public static final int HAPPY_STRIDE_PERCENT = 5;
    public static final int VERY_HAPPY_STRIDE_PERCENT = 10;
    /** A horse's slowest and fastest speed, as vanilla rolls them for a foal. */
    public static final double MIN_SPEED = 0.1125;
    public static final double MAX_SPEED = 0.3375;
    /** What each happy parent adds to a stable-bred foal's speed, as a share of the whole range; and each very happy one. */
    public static final double HAPPY_PARENT_BONUS = 0.02;
    public static final double VERY_HAPPY_PARENT_BONUS = 0.04;
    /** Blocks per second a horse runs for each point of its movement speed. */
    public static final double BLOCKS_PER_SECOND = 42.16;

    public static final DeferredBlock<HorseStallBlock> HORSE_STALL = ModRegistries.BLOCKS.register("horse_stall",
            () -> new HorseStallBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> HORSE_STALL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HORSE_STALL);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HorseStallBlockEntity>> HORSE_STALL_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("horse_stall",
                    () -> BlockEntityType.Builder.of(HorseStallBlockEntity::new, HORSE_STALL.get()).build(null));

    /** The stall a horse lives at. Saved with the horse. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> HOME =
            ModRegistries.ATTACHMENT_TYPES.register("stall_home",
                    () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).build());

    /** The animals that live at a Horse Stall: horses, donkeys and mules. */
    public static final TagKey<EntityType<?>> STABLED = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("stabled"));
    /** What a stall's manger takes: hay bales (nine meals each), and Animal Feed and wheat (a meal each). */
    public static final TagKey<Item> MANGER_FOOD = ItemTags.create(ReikosFarming.id("manger_food"));

    /** The stall, for the creative tab's farm blocks. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(HORSE_STALL_ITEM);

    /** Horses that have been given the goal of walking back to their stall, so it's only given once. */
    private static final Map<Entity, Boolean> HOME_GOALS = new WeakHashMap<>();

    private Stables() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                HORSE_STALL_BLOCK_ENTITY.get(), (stall, side) -> stall.getItemHandler()));
        NeoForge.EVENT_BUS.addListener(Stables::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(Stables::onLivingDeath);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Stables::onBabySpawn);
    }

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.STALL_RADIUS.get() : Config.STALL_RADIUS.getDefault();
    }

    // ---- where a horse lives

    /** Whether {@code entity} is a horse, donkey or mule that can live at a stall. */
    public static boolean isStabled(Entity entity) {
        return entity instanceof AbstractHorse && entity.getType().is(STABLED);
    }

    /** The stall {@code horse} lives at, or null if it has none (or its stall is gone, or taken by another horse). */
    @Nullable
    public static BlockPos home(AbstractHorse horse) {
        if (!horse.hasData(HOME)) {
            return null;
        }
        BlockPos home = horse.getData(HOME);
        Level level = horse.level();
        if (!level.isLoaded(home)) {
            return home; // can't tell from here: it still lives there
        }
        if (!(level.getBlockEntity(home) instanceof HorseStallBlockEntity stall) || !stall.isHome(horse)) {
            if (!level.isClientSide()) {
                leaveHome(horse);
            }
            return null;
        }
        return home;
    }

    /** Whether {@code entity} is a horse that lives at a stall: it's happier for it. */
    public static boolean isStalled(Entity entity) {
        return entity instanceof AbstractHorse horse && isStabled(horse) && home(horse) != null;
    }

    /** Makes {@code horse} live at the stall at {@code stall}. The stall must take it too ({@link HorseStallBlockEntity#take}). */
    static void moveIn(AbstractHorse horse, BlockPos stall) {
        horse.setData(HOME, stall.immutable());
        keepNear(horse, stall);
    }

    /** Makes {@code horse} live nowhere again, free to wander. */
    public static void leaveHome(AbstractHorse horse) {
        BlockPos home = horse.hasData(HOME) ? horse.getData(HOME) : null;
        horse.removeData(HOME);
        if (home != null && horse.hasRestriction() && horse.getRestrictCenter().equals(home)) {
            horse.clearRestriction();
        }
    }

    /**
     * Keeps {@code horse} in its stall at {@code stall} while it's within {@value #RECALL_RANGE} blocks of it (it walks
     * back if it's further than {@code stallRadius}), unless someone has it on a lead; further off, it's left free.
     */
    static void keepNear(AbstractHorse horse, BlockPos stall) {
        boolean near = stall.distToCenterSqr(horse.position()) <= (double) RECALL_RANGE * RECALL_RANGE;
        if (near && !horse.isLeashed()) {
            horse.restrictTo(stall, radius());
        } else if (horse.hasRestriction() && horse.getRestrictCenter().equals(stall)) {
            horse.clearRestriction();
        }
    }

    /** Horses learn to walk back to their stall, and those that live at one are kept in it again after a reload. */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof AbstractHorse horse) || !isStabled(horse)) {
            return;
        }
        if (!HOME_GOALS.containsKey(horse)) {
            horse.goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(horse, 1.0));
            HOME_GOALS.put(horse, Boolean.TRUE);
        }
        if (horse.hasData(HOME)) {
            keepNear(horse, horse.getData(HOME));
        }
    }

    /** A horse that dies leaves its stall free for the next. */
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof AbstractHorse horse) || !(horse.level() instanceof ServerLevel level) || !horse.hasData(HOME)) {
            return;
        }
        BlockPos home = horse.getData(HOME);
        if (level.isLoaded(home) && level.getBlockEntity(home) instanceof HorseStallBlockEntity stall && stall.isHome(horse)) {
            stall.letGo(level);
        }
    }

    // ---- hand-feeding

    /**
     * A horse was fed {@code stack} by hand, and vanilla says whether it ate it ({@code ate}). If it did, it fills up: a
     * hay bale is a meal, the rest of its food a snack. If it didn't (a tame horse at full health only eats to breed),
     * but it's hungry and tame, it eats it anyway. Returns whether it should eat it after all.
     */
    public static boolean onHandFed(AbstractHorse horse, ItemStack stack, boolean ate) {
        if (horse.level().isClientSide() || !AnimalCare.enabled() || !AnimalCare.isCaredFor(horse)) {
            return false;
        }
        float amount = HayBaling.isHayBale(stack) ? AnimalCare.MEAL : AnimalCare.SNACK;
        if (ate) {
            AnimalCare.feed(horse, amount);
            return false;
        }
        if (!horse.isTamed() || horse.isBaby() || AnimalCare.state(horse).fullness() > CareState.MAX - AnimalCare.SNACK / 2.0F
                || stack.is(Items.GOLDEN_CARROT) || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE)) {
            return false; // full up; and golden food is for breeding, not for filling up
        }
        AnimalCare.feed(horse, amount);
        horse.playSound(horse.getType() == EntityType.DONKEY || horse.getType() == EntityType.MULE ? SoundEvents.DONKEY_EAT : SoundEvents.HORSE_EAT,
                1.0F, 0.9F + horse.getRandom().nextFloat() * 0.2F);
        horse.gameEvent(GameEvent.EAT);
        return true;
    }

    // ---- breeding

    /** A foal bred from a horse that lives at a stall takes after the faster parent (see the class notes). */
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (!(event.getChild() instanceof AbstractHorse foal) || !(event.getParentA() instanceof AbstractHorse mother)
                || !(event.getParentB() instanceof AbstractHorse father) || !(mother.level() instanceof ServerLevel level)
                || !isStalled(mother) && !isStalled(father)) {
            return;
        }
        var speed = foal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double bred = stableBredSpeed(speed.getBaseValue(), mother, father, level.getRandom());
        speed.setBaseValue(bred);
        Player breeder = event.getCausedByPlayer();
        if (breeder != null) {
            breeder.displayClientMessage(Component.translatable("block.reikosfarming.horse_stall.foal", foal.getType().getDescription(),
                    blocksPerSecond(bred)), true);
        }
    }

    /**
     * How fast a foal of {@code mother} and {@code father} born at a stable is, given the speed vanilla rolled for it
     * ({@code rolled}): the better of that and a second roll, plus a little for each happy parent, at most
     * {@value #MAX_SPEED}.
     */
    public static double stableBredSpeed(double rolled, AbstractHorse mother, AbstractHorse father, RandomSource random) {
        double a = mother.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        double b = father.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        double best = Math.max(rolled, offspringSpeed(a, b, random));
        double bonus = (parentBonus(mother) + parentBonus(father)) * (MAX_SPEED - MIN_SPEED);
        return Math.min(MAX_SPEED, best + bonus);
    }

    /** What a happy parent adds to its foal's speed, as a share of the range: nothing when it isn't happy. */
    public static double parentBonus(Animal parent) {
        return switch (AnimalCare.produce(parent)) {
            case GOOD -> HAPPY_PARENT_BONUS;
            case BEST -> VERY_HAPPY_PARENT_BONUS;
            default -> 0.0;
        };
    }

    /**
     * A foal's speed rolled the way vanilla rolls it from its parents' speeds {@code a} and {@code b}: about halfway
     * between them, give or take a little more than the gap between them.
     */
    public static double offspringSpeed(double a, double b, RandomSource random) {
        a = Mth.clamp(a, MIN_SPEED, MAX_SPEED);
        b = Mth.clamp(b, MIN_SPEED, MAX_SPEED);
        double spread = Math.abs(a - b) + 0.15 * (MAX_SPEED - MIN_SPEED) * 2.0;
        double roll = (random.nextDouble() + random.nextDouble() + random.nextDouble()) / 3.0 - 0.5;
        double speed = (a + b) / 2.0 + spread * roll;
        if (speed > MAX_SPEED) {
            return MAX_SPEED - (speed - MAX_SPEED);
        }
        if (speed < MIN_SPEED) {
            return MIN_SPEED + (MIN_SPEED - speed);
        }
        return speed;
    }

    // ---- how a horse is doing

    /** How fast a horse with {@code speed} runs, in blocks per second, to one decimal place. */
    public static String blocksPerSecond(double speed) {
        return String.format(Locale.ROOT, "%.1f", speed * BLOCKS_PER_SECOND);
    }

    /** How high a horse with {@code strength} can jump, in blocks, to one decimal place. */
    public static String jumpHeight(double strength) {
        double height = -0.1817584952 * strength * strength * strength + 3.689713992 * strength * strength
                + 2.128599134 * strength - 0.343930367;
        return String.format(Locale.ROOT, "%.1f", Math.max(0.0, height));
    }

    /** "Speed 11.2 blocks/s, jump 3.1 blocks, health 26": a horse's stats, without what being happy or sick adds. */
    public static Component stats(AbstractHorse horse) {
        return Component.translatable("block.reikosfarming.horse_stall.stats",
                blocksPerSecond(horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)),
                jumpHeight(horse.getAttributeBaseValue(Attributes.JUMP_STRENGTH)),
                Math.round(horse.getMaxHealth()));
    }

    /** What one of {@code stack} feeds a horse at its manger, in meals: nine for a hay bale (twelve for haylage), one for feed or wheat. */
    public static int mealsIn(ItemStack stack) {
        if (stack.isEmpty() || !stack.is(MANGER_FOOD)) {
            return 0;
        }
        return HayBaling.isHayBale(stack) ? HayBaling.feedPerBale(stack) : 1;
    }
}
