package io.github.reiko45.reikosfarming.mice;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Barn cats: Minecraft's own cats, put to work.
 *
 * <ul>
 *   <li>Every cat, a pet or a stray, keeps mice away: none moves in within {@code catGuardRadius} blocks of one, and mice
 *       already there run off (see {@link Mice}).</li>
 *   <li>Every cat that isn't sitting hunts the mice it sees: it creeps up, pounces and catches them (see
 *       {@link CatHuntMouseGoal}).</li>
 *   <li>A Cat Basket gives a cat a post: right-click it and your nearest tame cat moves in, and a stray cat moves into an
 *       empty one by itself. A barn cat stays within {@code catBasketRadius} blocks of its basket instead of following its
 *       owner about, naps curled up in it, and counts the mice it catches. Sneak and right-click the basket to call your
 *       cat back.</li>
 * </ul>
 */
public final class BarnCats {
    /** How far from a basket a cat strays before it gives up living there (on a lead, say). */
    public static final int STRAY_SLACK = 6;
    /** How far a player's tame cat can be from a basket to move in when they right-click it. */
    public static final int CALL_RADIUS = 16;
    /** How close a stray cat comes to an empty basket before it moves in by itself. */
    public static final int STRAY_ADOPT_RADIUS = 6;

    public static final DeferredBlock<CatBasketBlock> CAT_BASKET = ModRegistries.BLOCKS.register("cat_basket",
            () -> new CatBasketBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.8F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> CAT_BASKET_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CAT_BASKET);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CatBasketBlockEntity>> CAT_BASKET_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("cat_basket",
                    () -> BlockEntityType.Builder.of(CatBasketBlockEntity::new, CAT_BASKET.get()).build(null));

    /** The basket a cat lives at. Saved with the cat. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlockPos>> HOME =
            ModRegistries.ATTACHMENT_TYPES.register("cat_basket_home",
                    () -> AttachmentType.builder(() -> BlockPos.ZERO).serialize(BlockPos.CODEC).build());

    /** The basket and the mouse's spawn egg, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(CAT_BASKET_ITEM);

    /** Cats that have been given the barn cat's goals, so they're only given once. */
    private static final Map<Entity, Boolean> TAUGHT = new WeakHashMap<>();

    private BarnCats() {
    }

    public static int basketRadius() {
        return Config.SPEC.isLoaded() ? Config.CAT_BASKET_RADIUS.get() : Config.CAT_BASKET_RADIUS.getDefault();
    }

    // ---- where a cat lives

    /** Whether {@code cat} lives in a basket. Cheap: it only looks at what's saved on the cat. */
    public static boolean isHoused(Cat cat) {
        return cat.hasData(HOME);
    }

    /** The basket {@code cat} lives in, or null if it lives in none (or its basket is gone, or it strayed too far). */
    @Nullable
    public static BlockPos home(Cat cat) {
        if (!cat.hasData(HOME)) {
            return null;
        }
        BlockPos home = cat.getData(HOME);
        Level level = cat.level();
        if (!level.isLoaded(home)) {
            return home; // can't tell from here: it still lives there
        }
        int reach = basketRadius() + STRAY_SLACK;
        if (!(level.getBlockEntity(home) instanceof CatBasketBlockEntity basket) || !basket.isFor(cat)
                || home.distToCenterSqr(cat.position()) > (double) reach * reach) {
            if (!level.isClientSide()) {
                leaveHome(cat);
            }
            return null;
        }
        return home;
    }

    /** Makes {@code cat} live in the basket at {@code pos}: it stays near it and stops following its owner. */
    public static void moveIn(Cat cat, CatBasketBlockEntity basket) {
        BlockPos pos = basket.getBlockPos();
        cat.setData(HOME, pos.immutable());
        cat.setOrderedToSit(false);
        cat.setInSittingPose(false);
        cat.setPersistenceRequired();
        basket.setOccupant(cat);
        stayNear(cat, pos);
    }

    /** Makes {@code cat} leave its basket: a pet follows its owner again, a stray goes back to wandering. */
    public static void leaveHome(Cat cat) {
        BlockPos home = cat.hasData(HOME) ? cat.getData(HOME) : null;
        cat.removeData(HOME);
        cat.setLying(false);
        if (cat.hasRestriction() && !cat.isLeashed()) {
            cat.clearRestriction();
        }
        if (home != null && cat.level().isLoaded(home) && cat.level().getBlockEntity(home) instanceof CatBasketBlockEntity basket
                && basket.isFor(cat)) {
            basket.setOccupant(null);
        }
    }

    /** Keeps {@code cat} within reach of its basket, unless someone has it on a lead. */
    static void stayNear(Cat cat, BlockPos basket) {
        if (!cat.isLeashed()) {
            cat.restrictTo(basket, basketRadius());
        }
    }

    /** The tame cats of {@code player} near {@code pos} that don't live in a basket yet, nearest first. */
    public static List<Cat> homelessCatsOf(Player player, Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Cat.class, new AABB(pos).inflate(CALL_RADIUS),
                        cat -> cat.isAlive() && cat.isTame() && isOwner(cat, player) && !cat.isBaby() && !isHoused(cat))
                .stream()
                .sorted((a, b) -> Double.compare(a.distanceToSqr(pos.getCenter()), b.distanceToSqr(pos.getCenter())))
                .toList();
    }

    /** Whether {@code player} owns {@code cat}. By UUID, so it works for an owner the level doesn't know of. */
    public static boolean isOwner(Cat cat, Player player) {
        return cat.isTame() && player.getUUID().equals(cat.getOwnerUUID());
    }

    /** A stray cat near {@code pos} that could move into an empty basket there, or null. */
    @Nullable
    public static Cat strayNear(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(Cat.class, new AABB(pos).inflate(STRAY_ADOPT_RADIUS),
                        cat -> cat.isAlive() && !cat.isTame() && !cat.isBaby() && !isHoused(cat))
                .stream()
                .min((a, b) -> Double.compare(a.distanceToSqr(pos.getCenter()), b.distanceToSqr(pos.getCenter())))
                .orElse(null);
    }

    /** {@code cat} caught a mouse: its basket, if it has one, counts it. */
    public static void caughtMouse(Cat cat) {
        BlockPos home = home(cat);
        if (home != null && cat.level().isLoaded(home) && cat.level().getBlockEntity(home) instanceof CatBasketBlockEntity basket) {
            basket.addCatch();
        }
    }

    // ---- events

    /**
     * Every cat learns to hunt mice, to go back to its basket when it strays, and to nap in its basket; those that live in
     * one stay near it after a reload.
     */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Cat cat)) {
            return;
        }
        if (!TAUGHT.containsKey(cat)) {
            cat.goalSelector.addGoal(4, new CatHuntMouseGoal(cat));
            cat.goalSelector.addGoal(6, new MoveTowardsRestrictionGoal(cat, 0.9));
            cat.goalSelector.addGoal(7, new CatBasketNapGoal(cat));
            TAUGHT.put(cat, Boolean.TRUE);
        }
        if (cat.hasData(HOME)) {
            stayNear(cat, cat.getData(HOME));
        }
    }

    /** A barn cat that dies leaves its basket empty. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof Cat cat && !cat.level().isClientSide() && isHoused(cat)) {
            leaveHome(cat);
        }
    }

    /** Called from {@link Mice#register}. */
    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(BarnCats::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(BarnCats::onLivingDeath);
    }
}
