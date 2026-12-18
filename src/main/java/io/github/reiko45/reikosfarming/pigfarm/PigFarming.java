package io.github.reiko45.reikosfarming.pigfarm;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Pig farming: the Swill Trough, the Pigsty, mud wallows and litters of piglets.
 *
 * <ul>
 *   <li><b>Swill Trough.</b> Pigs eat anything: a Swill Trough takes kitchen scraps and leftovers ({@code reikosfarming:swill}:
 *       vegetables, fruit, crops, stale bread, spent grain, okara, oil cake, beet pulp, buttermilk, rotten eggs and the like) and
 *       feeds the pigs around it the way a Feeding Trough feeds any animal: it breeds them two at a time, grows piglets up and
 *       fills up hungry ones. A pig fed on swill fattens up: for a day after, it gives {@code swillFedPork} more pork.</li>
 *   <li><b>Pigsty.</b> A little wooden shelter, bedded with straw (wheat, or a hay or straw bale for nine). Pigs within
 *       {@code pigstyRadius} blocks of a bedded sty live there: they're happier, and a litter farrowed there has a piglet more.
 *       Every {@code pigstyBeddingTime} ticks the pigs living there foul a straw of bedding into a Manure; muck it out with a
 *       shovel, or a hopper under it takes the Manure.</li>
 *   <li><b>Wallowing.</b> A pig loves a roll in the mud (mud blocks and paddy fields): one that's wallowed today is happier,
 *       and goes looking for mud nearby when it hasn't. It comes out muddy for a while.</li>
 *   <li><b>Litters.</b> Pigs have litters of {@code pigLitterMin} to {@code pigLitterMax} piglets instead of one
 *       ({@link Litters}).</li>
 * </ul>
 */
public final class PigFarming {
    // ---- tuning

    /** How often a pig checks whether it's standing in mud, in ticks. */
    public static final int WALLOW_CHECK = 10;
    /** How long after its last roll a pig is still muddy (and goes looking for mud again), in ticks: a quarter of a day. */
    public static final long MUDDY_TIME = 6000L;
    /** A wallowing pig's last roll is only moved on (and sent to the clients) this often, in ticks. */
    static final long WALLOW_STEP = 100L;
    /** How long after a Pigsty last saw it a pig still counts as living there, in ticks. */
    static final long HOUSED_FOR = 2 * PigstyBlockEntity.HOUSE_INTERVAL + 20L;

    // ---- registry entries

    public static final DeferredBlock<SwillTroughBlock> SWILL_TROUGH = ModRegistries.BLOCKS.register("swill_trough",
            () -> new SwillTroughBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> SWILL_TROUGH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SWILL_TROUGH);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SwillTroughBlockEntity>> SWILL_TROUGH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("swill_trough",
                    () -> BlockEntityType.Builder.of(SwillTroughBlockEntity::new, SWILL_TROUGH.get()).build(null));

    public static final DeferredBlock<PigstyBlock> PIGSTY = ModRegistries.BLOCKS.register("pigsty",
            () -> new PigstyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> PIGSTY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PIGSTY);
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PigstyBlockEntity>> PIGSTY_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("pigsty",
                    () -> BlockEntityType.Builder.of(PigstyBlockEntity::new, PIGSTY.get()).build(null));

    /** When a pig last rolled in the mud, as a game time. Saved, and sent to the clients that see it (it looks muddy). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> LAST_WALLOW =
            ModRegistries.ATTACHMENT_TYPES.register("pig_wallow",
                    () -> AttachmentType.builder(() -> Long.MIN_VALUE).serialize(Codec.LONG, time -> time != Long.MIN_VALUE)
                            .sync(ByteBufCodecs.VAR_LONG).build());
    /** When a pig last ate from a Swill Trough, as a game time: for a day after, it's fattened. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SWILL_FED =
            ModRegistries.ATTACHMENT_TYPES.register("swill_fed",
                    () -> AttachmentType.builder(() -> Long.MIN_VALUE).serialize(Codec.LONG, time -> time != Long.MIN_VALUE).build());
    /** When a bedded Pigsty last saw a pig living by it, as a game time. Not saved: the sty sees it again soon after loading. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> HOUSED =
            ModRegistries.ATTACHMENT_TYPES.register("pigsty_housed", () -> AttachmentType.builder(() -> Long.MIN_VALUE).build());

    /** Kitchen scraps and leftovers a Swill Trough takes, each one serving of swill. */
    public static final TagKey<Item> SWILL = ItemTags.create(ReikosFarming.id("swill"));
    /** Straw to bed a Pigsty with: wheat, and hay or straw bales (worth nine). */
    public static final TagKey<Item> BEDDING = ItemTags.create(ReikosFarming.id("pigsty_bedding"));
    /** The animals a Swill Trough feeds, and that live at a Pigsty and wallow: pigs. */
    public static final TagKey<EntityType<?>> PIGS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("sty_pigs"));

    /** The trough and the sty, in the order they go in the creative tab. */
    public static final List<DeferredItem<BlockItem>> ITEMS = List.of(SWILL_TROUGH_ITEM, PIGSTY_ITEM);

    private PigFarming() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PigFarming::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(PigFarming::onEntityTick);
        NeoForge.EVENT_BUS.addListener(PigFarming::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(PigFarming::onLivingDrops);
        Litters.register(modEventBus);
    }

    /** Lets hoppers and pipes fill Swill Troughs, bed Pigsties and take their Manure. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SWILL_TROUGH_BLOCK_ENTITY.get(), (trough, side) -> trough.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PIGSTY_BLOCK_ENTITY.get(), (sty, side) -> sty.getItemHandler());
    }

    // ---- which animals

    /** Whether {@code entity} is a pig, for the Swill Trough, the Pigsty and wallowing. */
    public static boolean isPig(Entity entity) {
        return entity instanceof Animal && entity.getType().is(PIGS);
    }

    // ---- the Pigsty

    /** Whether {@code animal} lives at a bedded Pigsty. */
    public static boolean isHoused(Animal animal) {
        long seen = animal.getData(HOUSED);
        return seen != Long.MIN_VALUE && animal.level().getGameTime() - seen <= HOUSED_FOR;
    }

    /** A bedded Pigsty sees {@code pig} living by it. */
    static void house(Animal pig) {
        pig.setData(HOUSED, pig.level().getGameTime());
    }

    // ---- wallowing

    /** Whether {@code pig} stands in mud: on a mud block or a paddy field, or in one. */
    public static boolean isWallowing(Animal pig) {
        return WaterBuffaloes.isWallow(pig.getBlockStateOn()) || WaterBuffaloes.isWallow(pig.getInBlockState());
    }

    /** Game ticks since {@code animal} last rolled in the mud, or {@link Long#MAX_VALUE} if it never has. */
    public static long ticksSinceWallow(Animal animal) {
        long last = animal.getData(LAST_WALLOW);
        return last == Long.MIN_VALUE ? Long.MAX_VALUE : Math.max(0L, animal.level().getGameTime() - last);
    }

    /** Whether {@code animal} is a pig that's rolled in the mud within the last day: it's happier for it. */
    public static boolean hadAWallowToday(Animal animal) {
        return isPig(animal) && ticksSinceWallow(animal) < AnimalCare.DAY;
    }

    /** Whether {@code pig} still has mud on it from a roll. Works on the client too, for its look. */
    public static boolean isMuddy(Animal pig) {
        return ticksSinceWallow(pig) < MUDDY_TIME;
    }

    /** Whether {@code pig} would like a roll in the mud: it's grown, and not muddy any more. */
    public static boolean wantsAWallow(Animal pig) {
        return !pig.isBaby() && !isMuddy(pig);
    }

    /** {@code pig} rolls in the mud now. */
    public static void wallow(Animal pig) {
        pig.setData(LAST_WALLOW, pig.level().getGameTime());
        pig.syncData(LAST_WALLOW);
    }

    /** A pig in mud has a roll in it. */
    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % WALLOW_CHECK != 0 || entity.level().isClientSide()
                || !(entity instanceof Animal pig) || !pig.isAlive() || !isPig(pig) || !isWallowing(pig)) {
            return;
        }
        if (ticksSinceWallow(pig) >= WALLOW_STEP) {
            wallow(pig);
        }
    }

    /** Pigs go looking for mud to roll in when they haven't for a while. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Pig pig && isPig(pig)) {
            pig.goalSelector.addGoal(6, new PigWallowGoal(pig));
        }
    }

    // ---- fattening on swill

    /** Whether {@code pig} ate from a Swill Trough within the last day, and so is fattened. */
    public static boolean isSwillFed(Animal pig) {
        long fed = pig.getData(SWILL_FED);
        return fed != Long.MIN_VALUE && pig.level().getGameTime() - fed < AnimalCare.DAY;
    }

    /** {@code pig} eats from a Swill Trough. */
    static void ateSwill(Animal pig) {
        pig.setData(SWILL_FED, pig.level().getGameTime());
    }

    /** A grown pig fed on swill gives more pork (cooked, if it was on fire). */
    private static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Animal pig) || !(pig.level() instanceof ServerLevel level) || pig.isBaby()
                || !isPig(pig) || !isSwillFed(pig) || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return;
        }
        int pork = Config.SPEC.isLoaded() ? Config.SWILL_FED_PORK.get() : Config.SWILL_FED_PORK.getDefault();
        if (pork <= 0) {
            return;
        }
        boolean onFire = pig.isOnFire() || event.getDrops().stream().anyMatch(drop -> drop.getItem().is(Items.COOKED_PORKCHOP));
        ItemEntity item = new ItemEntity(level, pig.getX(), pig.getY(), pig.getZ(),
                new ItemStack(onFire ? Items.COOKED_PORKCHOP : Items.PORKCHOP, pork));
        item.setDefaultPickUpDelay();
        event.getDrops().add(item);
    }
}
