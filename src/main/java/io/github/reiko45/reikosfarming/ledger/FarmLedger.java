package io.github.reiko45.reikosfarming.ledger;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The Farm Ledger: a book that keeps each player's farm accounts, day by day. It writes down
 * <ul>
 *   <li><b>crops harvested</b>: the produce of ripe crops (not their seeds), however they're picked: broken, right-clicked,
 *       with a sickle, by the tractor's Harvester, an Auto-Harvester or a Farm Golem. Melons, pumpkins and anything else in
 *       the {@code reikosfarming:ledger_crops} block tag count too, once grown. Silver and gold produce are counted apart.</li>
 *   <li><b>animal goods</b>: eggs hens and ducks lay, milk from cows and goats, wool from sheep (by hand or a Shearing
 *       Station), and honey and honeycomb taken from hives and Apiaries.</li>
 *   <li><b>animals raised</b>: every baby bred.</li>
 * </ul>
 * What a player does themselves goes in their own ledger. What happens by itself (a hen laying, a machine or a golem at
 * work) goes in the ledger of the nearest player within {@code farmLedgerRange} blocks: the farmer looking after it. The
 * ledger keeps totals for good, and the last {@code farmLedgerDays} days day by day; right-click the book to read it.
 *
 * <p>Other parts of the mod (and other mods) write in it with {@link #recordHarvest}, {@link #recordGoods} and
 * {@link #recordRaised}.
 */
public final class FarmLedger {
    /** Blocks whose drops count as a harvest once grown (those with an {@code age} at its highest), besides crops. */
    public static final TagKey<Block> LEDGER_CROPS = TagKey.create(Registries.BLOCK, ReikosFarming.id("ledger_crops"));

    /** Each player's ledger. Saved on the player and kept when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LedgerData>> LEDGER =
            ModRegistries.ATTACHMENT_TYPES.register("farm_ledger",
                    () -> AttachmentType.serializable(() -> new LedgerData()).copyOnDeath().build());

    public static final DeferredItem<FarmLedgerItem> ITEM = ModRegistries.ITEMS.register("farm_ledger",
            () -> new FarmLedgerItem(new Item.Properties().stacksTo(1)));

    private FarmLedger() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(LedgerPayload::register);
        NeoForge.EVENT_BUS.addListener(FarmLedger::onBlockDrops);
        // Lowest, and only if nothing stopped it, so these see what really happens.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FarmLedger::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FarmLedger::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FarmLedger::onBabySpawn);
    }

    // ---- who it counts for

    /** Whether the ledger is being kept at all. */
    public static boolean enabled() {
        return Config.FARM_LEDGER.get();
    }

    /** The day it is, for the ledger: the overworld's day, counted from 0. */
    public static long today(ServerLevel level) {
        return level.getServer().overworld().getDayTime() / Level.TICKS_PER_DAY;
    }

    /**
     * Whose ledger something that happened at {@code at} goes in: {@code actor}'s, if a player did it, or else the nearest
     * player in the level within {@code farmLedgerRange} blocks (not a spectator). Null if there's no one. A fake player
     * (another mod's machine) counts as no one, so its work goes to the nearest real player.
     */
    @Nullable
    public static Player creditFor(ServerLevel level, Vec3 at, @Nullable Entity actor) {
        if (actor instanceof Player player && !(player instanceof FakePlayer)) {
            return player;
        }
        double range = Config.FARM_LEDGER_RANGE.get();
        if (range <= 0) {
            return null;
        }
        return level.getNearestPlayer(at.x, at.y, at.z, range, entity -> !entity.isSpectator());
    }

    /** {@code player}'s ledger. */
    public static LedgerData of(Player player) {
        return player.getData(LEDGER);
    }

    // ---- writing it down

    /**
     * Writes a harvest down: {@code stack} came off a ripe crop at {@code pos}, picked by {@code actor} (a player, or null
     * for a machine or a helper). Seeds don't count. Call it before the stack is put away anywhere, while its count holds.
     */
    public static void recordHarvest(ServerLevel level, BlockPos pos, @Nullable Entity actor, ItemStack stack) {
        if (stack.isEmpty() || stack.is(Tags.Items.SEEDS) || !enabled()) {
            return;
        }
        Player player = creditFor(level, Vec3.atCenterOf(pos), actor);
        if (player != null) {
            of(player).add(LedgerData.Kind.CROPS, itemId(stack), stack.getCount(), today(level), CropQuality.get(stack),
                    Config.FARM_LEDGER_DAYS.get());
        }
    }

    /**
     * Writes animal goods down: {@code stack} came from an animal or a hive at {@code at}, taken by {@code actor} (a
     * player, or null when it happened by itself).
     */
    public static void recordGoods(ServerLevel level, Vec3 at, @Nullable Entity actor, ItemStack stack) {
        if (stack.isEmpty() || !enabled()) {
            return;
        }
        Player player = creditFor(level, at, actor);
        if (player != null) {
            of(player).add(LedgerData.Kind.GOODS, itemId(stack), stack.getCount(), today(level), null, Config.FARM_LEDGER_DAYS.get());
        }
    }

    /**
     * Writes preserves down: {@code stack}, jars a Canning Stove at {@code at} put up, for {@code actor} (a player, or null
     * when it happened by itself: then the nearest farmer).
     */
    public static void recordPreserves(ServerLevel level, Vec3 at, @Nullable Entity actor, ItemStack stack) {
        if (stack.isEmpty() || !enabled()) {
            return;
        }
        Player player = creditFor(level, at, actor);
        if (player != null) {
            of(player).add(LedgerData.Kind.PANTRY, itemId(stack), stack.getCount(), today(level), null, Config.FARM_LEDGER_DAYS.get());
        }
    }

    /**
     * Writes a sale down: villagers bought {@code stack} at a Market Stall belonging to {@code owner}, if they're on the server
     * (an offline owner's ledger can't be written in).
     */
    public static void recordSale(ServerLevel level, @Nullable UUID owner, ItemStack stack) {
        if (stack.isEmpty() || owner == null || !enabled()) {
            return;
        }
        Player player = level.getPlayerByUUID(owner);
        if (player == null) {
            player = level.getServer().getPlayerList().getPlayer(owner);
        }
        if (player != null) {
            of(player).add(LedgerData.Kind.MARKET, itemId(stack), stack.getCount(), today(level), null, Config.FARM_LEDGER_DAYS.get());
        }
    }

    /** Writes animal goods down that {@code animal} gave, by itself or to {@code actor}. Server only; does nothing on the client. */
    public static void recordGoods(Entity animal, @Nullable Entity actor, ItemStack stack) {
        // Written on the animal's page in its Herd Book too, if it's tagged (whether or not the ledger is kept).
        io.github.reiko45.reikosfarming.herd.HerdBooks.recordOutput(animal, stack);
        if (animal.level() instanceof ServerLevel level) {
            recordGoods(level, animal.position(), actor, stack);
        }
    }

    /** Writes down a baby {@code type} raised at {@code at}, bred by {@code breeder} (or null if no one's known to have). */
    public static void recordRaised(ServerLevel level, Vec3 at, @Nullable Player breeder, EntityType<?> type) {
        if (!enabled()) {
            return;
        }
        Player player = creditFor(level, at, breeder);
        if (player != null) {
            of(player).add(LedgerData.Kind.RAISED, BuiltInRegistries.ENTITY_TYPE.getKey(type), 1, today(level), null,
                    Config.FARM_LEDGER_DAYS.get());
        }
    }

    private static ResourceLocation itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    // ---- what counts as a harvest

    /**
     * Whether breaking {@code state} is a harvest: a ripe crop, or a block in {@code reikosfarming:ledger_crops} that's
     * grown (has its {@code age} at the highest, if it has one). Vines, bushes and spice plants aren't: their crop is
     * picked (and counted) without breaking them, and broken they give only themselves back.
     */
    public static boolean isHarvest(BlockState state) {
        if (CropQuality.isRipeCrop(state)) {
            return true;
        }
        if (!state.is(LEDGER_CROPS)) {
            return false;
        }
        for (Property<?> property : state.getProperties()) {
            if (property instanceof IntegerProperty age && property.getName().equals("age")) {
                return state.getValue(age) >= age.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0);
            }
        }
        return true;
    }

    // ---- events

    /** A ripe crop broken by a player: its drops are their harvest. (Right-click harvests are counted where they happen.) */
    public static void onBlockDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof Player player) || !isHarvest(event.getState())) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            recordHarvest(event.getLevel(), event.getPos(), player, drop.getItem());
        }
    }

    /**
     * A bucket on a cow or mooshroom that nothing else took over: vanilla milks it. (Quality milk, and goat milk, are
     * written down where they're given.)
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || !(event.getTarget() instanceof Cow cow) || cow.isBaby()
                || !event.getItemStack().is(Items.BUCKET)) {
            return;
        }
        recordGoods(cow, event.getEntity(), io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.milkBucketFor(cow));
    }

    /** Honey taken from a full hive or Apiary with a bottle, or its honeycomb with shears. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getUseBlock() == TriState.FALSE) {
            return;
        }
        BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof BeehiveBlock) || state.getValue(BeehiveBlock.HONEY_LEVEL) < BeehiveBlock.MAX_HONEY_LEVELS) {
            return;
        }
        Player player = event.getEntity();
        boolean handsFull = !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty();
        if (player.isSecondaryUseActive() && handsFull && event.getUseBlock() != TriState.TRUE) {
            return; // sneaking with something in hand uses the item, not the hive
        }
        ItemStack held = event.getItemStack();
        if (held.is(Items.GLASS_BOTTLE)) {
            recordGoods(level, Vec3.atCenterOf(event.getPos()), player, new ItemStack(Items.HONEY_BOTTLE));
        } else if (held.canPerformAction(ItemAbilities.SHEARS_HARVEST)) {
            recordGoods(level, Vec3.atCenterOf(event.getPos()), player, new ItemStack(Items.HONEYCOMB, 3));
        }
    }

    /** A baby bred: the player who fed its parents raised it, or else the nearest farmer. */
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (event.getChild() == null || !(event.getParentA() instanceof Animal parent) || !(parent.level() instanceof ServerLevel level)) {
            return;
        }
        recordRaised(level, parent.position(), event.getCausedByPlayer(), event.getChild().getType());
    }
}
