package io.github.reiko45.reikosfarming.camel;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.dairy.SettlingFoodItem;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MilkBucketItem;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.IShearable;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Camels, vanilla's desert mounts, as farm animals: camel milk, soft camel hair for yarn, and saddlebags for the caravan.
 *
 * <ul>
 *   <li>A bucket milks a grown camel for Camel Milk, which drinks like milk and goes wherever milk does, but won't churn into
 *       butter (camel milk is famously hard to churn). Once milked, a camel needs a graze (a Feeding Trough's feed) or
 *       {@code camelMilkRefillTime} ticks before it has milk again. Bottled, it ferments in the Fermentation Crock into Shubat,
 *       slowly on its own, fast with a bottle of Shubat kept back from the last batch (which stays).</li>
 *   <li>Shears (or a Shearing Station) take a camel's soft winter hair: Camel Hair, which spins into Camel Yarn (warm and
 *       hard-wearing knitwear) and weaves into Woolen Cloth. A shorn camel looks sleek until its hair grows back by itself
 *       after {@code camelHairRegrowTime} ticks, or at once from a graze. A camel with its hair sheds a tuft now and then
 *       (about every {@code camelShedTime} ticks, never where it's cold enough to snow), which saddlebags pick up.</li>
 *   <li>Camels take Saddlebags like donkeys and mules, and walk in pack strings (see {@code PackAnimals}).</li>
 *   <li>Camels come in breeds ({@link Breeds}): a two-humped Bactrian gives more hair and doesn't mind the cold, and a
 *       Majaheem's milk comes back in half the time.</li>
 *   <li>Camels are cared for like the other livestock: happiest in the heat, miserable in the snow, and a happy one gives
 *       silver or gold quality milk and more hair. Cactus by hand fills one up.</li>
 *   <li>A few wild camels roam deserts ({@code reikosfarming:spawns_camels}), on sand ({@code reikosfarming:camel_spawnable_on}).</li>
 * </ul>
 *
 * <p>Camels take shears through NeoForge's {@link IShearable} (see {@code CamelMixin}), so other mods' shears and shearing
 * machines work on them too.
 */
public final class Camels {
    // --- Milk

    /** What a camel gives when milked: drinks like milk, and counts as milk in every recipe that takes {@code c:buckets/milk}. */
    public static final DeferredItem<MilkBucketItem> CAMEL_MILK_BUCKET = ModRegistries.ITEMS.register("camel_milk_bucket",
            () -> new MilkBucketItem(new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    /** A quarter of a bucket of camel milk, in a glass bottle. */
    public static final DeferredItem<MilkBottleItem> CAMEL_MILK_BOTTLE = ModRegistries.ITEMS.register("camel_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** Camel milk fermented in the crock: fizzy and sour, filling, and it settles Hunger and Poison. */
    public static final DeferredItem<SettlingFoodItem> SHUBAT = ModRegistries.ITEMS.register("shubat", () -> new SettlingFoodItem(
            new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()),
            true, List.of(MobEffects.HUNGER, MobEffects.POISON), "item.reikosfarming.shubat.hint"));

    // --- Hair

    /** The soft, light under-hair sheared (or shed) from a camel: tawny, and it spins into Camel Yarn. */
    public static final DeferredItem<Item> CAMEL_HAIR = ModRegistries.ITEMS.registerSimpleItem("camel_hair");

    /** When a milked camel has its milk back by itself, as a game time; 0 (and not saved) if it has milk now. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> MILK_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("camel_milk_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());
    /**
     * When a shorn camel's hair has grown back, as a game time. Saved on the camel and synced, so it looks sleek; 0 (never
     * shorn, or grazed since) means it has its hair.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> HAIR_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("camel_hair_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).sync(ByteBufCodecs.VAR_LONG).build());

    // --- Tags

    /** Camel milk, in buckets and bottles. */
    public static final TagKey<Item> CAMEL_MILK = ItemTags.create(ReikosFarming.id("camel_milk"));
    /** What starts a batch of Shubat in the crock, and isn't used up: a bottle of Shubat kept back. */
    public static final TagKey<Item> SHUBAT_CULTURES = ItemTags.create(ReikosFarming.id("shubat_cultures"));
    /** What wild camels spawn on: sand. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("camel_spawnable_on"));
    /** Biomes camels roam wild in: deserts. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_camels"));

    /** The least hair a camel gives to shears (before animal care adds to it), and how many more it may give. */
    public static final int MIN_HAIR = 1;
    public static final int EXTRA_HAIR = 2;
    /** How often each camel is looked at for shedding, in ticks. */
    public static final int SHED_INTERVAL = 100;

    /** The milk and the Shubat, after the yak's milk and butter. (The hair goes after the Yak Fiber.) */
    public static final List<DeferredItem<? extends Item>> DAIRY = List.of(CAMEL_MILK_BUCKET, CAMEL_MILK_BOTTLE, SHUBAT);

    private Camels() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Camels::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Camels::onEntityTick);
        // Vanilla's camels only come with desert villages; let a few roam the sand too.
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(EntityType.CAMEL, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Camels::checkCamelSpawnRules, RegisterSpawnPlacementsEvent.Operation.OR));
    }

    /** A wild camel spawns on sand (or whatever vanilla allows), in the open. */
    public static boolean checkCamelSpawnRules(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType spawnType,
            BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNS_ON) && level.getRawBrightness(pos, 0) > 8;
    }

    // --- Config

    private static int milkRefillTime() {
        return Config.SPEC.isLoaded() ? Config.CAMEL_MILK_REFILL_TIME.get() : Config.CAMEL_MILK_REFILL_TIME.getDefault();
    }

    private static int hairRegrowTime() {
        return Config.SPEC.isLoaded() ? Config.CAMEL_HAIR_REGROW_TIME.get() : Config.CAMEL_HAIR_REGROW_TIME.getDefault();
    }

    private static int shedTime() {
        return Config.SPEC.isLoaded() ? Config.CAMEL_SHED_TIME.get() : Config.CAMEL_SHED_TIME.getDefault();
    }

    // ---- milk

    /** Whether {@code camel} has milk to give. */
    public static boolean hasMilk(Camel camel) {
        return milkRefillTime() <= 0 || ticksUntilMilk(camel) <= 0;
    }

    /** Ticks until a milked camel has milk again by itself, or 0 if it has some now. */
    public static long ticksUntilMilk(Camel camel) {
        long back = camel.getData(MILK_BACK);
        return back == 0L ? 0L : Math.max(0L, back - camel.level().getGameTime());
    }

    /**
     * Marks {@code camel} as milked: it has no milk until it grazes, or for {@code camelMilkRefillTime} ticks (half that for a
     * Majaheem, a dairy camel).
     */
    public static void milk(Camel camel) {
        int refill = Breeds.milkRestTime(camel, milkRefillTime());
        if (refill > 0) {
            camel.setData(MILK_BACK, camel.level().getGameTime() + refill);
        }
    }

    /** Gives a milked camel its milk back, as grazing does. */
    public static void refill(Camel camel) {
        camel.removeData(MILK_BACK);
    }

    // ---- hair

    /** Whether {@code camel} has its hair (it may still be too poorly to shear: see {@link #canShear}). */
    public static boolean hasHair(Camel camel) {
        return ticksUntilHair(camel) <= 0;
    }

    /** Ticks until a shorn camel's hair has grown back by itself, or 0 if it has it now. */
    public static long ticksUntilHair(Camel camel) {
        long back = camel.getData(HAIR_BACK);
        return back == 0L ? 0L : Math.max(0L, back - camel.level().getGameTime());
    }

    /** Whether {@code camel} looks shorn: a grown camel whose hair hasn't grown back. Works on the client too. */
    public static boolean looksShorn(Camel camel) {
        return !camel.isBaby() && !hasHair(camel);
    }

    /** Whether {@code camel} can be shorn now: a grown, healthy camel with its hair. */
    public static boolean canShear(Camel camel) {
        return camel.isAlive() && !camel.isBaby() && hasHair(camel) && !AnimalCare.isSick(camel);
    }

    /**
     * Shears {@code camel}, by {@code player} (null for a machine), and returns its hair. On the client, or if it can't be
     * shorn, it changes nothing and returns nothing.
     */
    public static List<ItemStack> shear(Camel camel, @Nullable Player player) {
        if (camel.level().isClientSide() || !canShear(camel)) {
            return List.of();
        }
        int count = MIN_HAIR + camel.getRandom().nextInt(EXTRA_HAIR + 1) + AnimalCare.extraWool(camel) + Breeds.extraFiber(camel);
        ItemStack hair = new ItemStack(CAMEL_HAIR.get(), count);
        int regrow = hairRegrowTime();
        if (regrow > 0) {
            camel.setData(HAIR_BACK, camel.level().getGameTime() + regrow);
        }
        camel.level().playSound(null, camel, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS,
                1.0F, 0.8F);
        FarmLedger.recordGoods(camel, player, hair);
        return List.of(hair);
    }

    /** Gives a shorn camel its hair back, as grazing does. */
    public static void regrow(Camel camel) {
        camel.removeData(HAIR_BACK);
    }

    /** Whether a graze would give {@code camel} back its milk or its hair. */
    public static boolean needsGrazing(Camel camel) {
        return !hasMilk(camel) || !hasHair(camel);
    }

    /** A graze: the camel's milk and its hair come back. */
    public static void graze(Camel camel) {
        refill(camel);
        regrow(camel);
    }

    // ---- shedding

    /** How likely a camel with its hair is to shed a tuft at each look ({@value #SHED_INTERVAL} ticks apart). */
    public static double shedChance() {
        int time = shedTime();
        return time <= 0 ? 0.0 : (double) SHED_INTERVAL / time;
    }

    /** Whether {@code camel} might shed a tuft just now: grown, healthy, with its hair, somewhere not cold enough to snow. */
    public static boolean canShed(ServerLevel level, Camel camel) {
        return canShear(camel) && Yaks.climate(level, camel.blockPosition()) != Yaks.Climate.COLD;
    }

    /** Drops a tuft of Camel Hair under {@code camel}. A very happy camel sheds two. */
    public static ItemEntity shed(ServerLevel level, Camel camel) {
        int count = AnimalCare.produce(camel) == AnimalCare.Produce.BEST ? 2 : 1;
        ItemEntity tuft = new ItemEntity(level, camel.getX(), camel.getY() + 0.3, camel.getZ(), new ItemStack(CAMEL_HAIR.get(), count));
        tuft.setDefaultPickUpDelay();
        level.addFreshEntity(tuft);
        return tuft;
    }

    private static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % SHED_INTERVAL != 0 || !(entity instanceof Camel camel)
                || !(entity.level() instanceof ServerLevel level) || !camel.isAlive()) {
            return;
        }
        if (camel.getRandom().nextDouble() < shedChance() && canShed(level, camel)) {
            shed(level, camel);
        }
    }

    // ---- buckets, shears and food by hand

    /**
     * A bucket or shears in hand on a grown camel: runs before the camel's own interaction, where it would let you ride. A
     * milked camel says when its milk will be back, a shorn one when its hair will, and a sick one that it's too poorly.
     */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(event.getTarget() instanceof Camel camel) || camel.isBaby()) {
            return;
        }
        if (stack.is(Items.BUCKET)) {
            milkByHand(event, camel, stack);
        } else if (Shearing.isShears(stack) && !event.getEntity().isSecondaryUseActive()) {
            shearByHand(event, camel, stack);
        }
    }

    private static void milkByHand(PlayerInteractEvent.EntityInteract event, Camel camel, ItemStack stack) {
        event.setCanceled(true);
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            // The client doesn't know whether the camel has milk; it swings the arm and the server decides.
            event.setCancellationResult(InteractionResult.SUCCESS);
            return;
        }
        if (AnimalCare.refusesMilk(camel)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", camel.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasMilk(camel)) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.camel.no_milk", wait(camel, ticksUntilMilk(camel))), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        camel.level().playSound(null, camel, SoundEvents.COW_MILK, SoundSource.PLAYERS, 1.0F, 0.85F);
        ItemStack milk = AnimalCare.milkFrom(camel, new ItemStack(CAMEL_MILK_BUCKET.get()));
        FarmLedger.recordGoods(camel, player, milk);
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(stack, player, milk));
        camel.gameEvent(GameEvent.ENTITY_INTERACT, player);
        milk(camel);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static void shearByHand(PlayerInteractEvent.EntityInteract event, Camel camel, ItemStack stack) {
        event.setCanceled(true);
        Player player = event.getEntity();
        if (event.getLevel().isClientSide()) {
            event.setCancellationResult(canShear(camel) ? InteractionResult.SUCCESS : InteractionResult.CONSUME);
            return;
        }
        if (AnimalCare.isSick(camel)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", camel.getDisplayName()), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        if (!hasHair(camel)) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.camel.shorn", wait(camel, ticksUntilHair(camel))), true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }
        IShearable shearable = (IShearable) camel;
        for (ItemStack drop : shearable.onSheared(player, stack, camel.level(), camel.blockPosition())) {
            shearable.spawnShearedDrop(camel.level(), camel.blockPosition(), drop);
        }
        camel.gameEvent(GameEvent.SHEAR, player);
        stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(event.getHand()));
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static String wait(Camel camel, long ticks) {
        return StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticks), camel.level().tickRateManager().tickrate());
    }

    /**
     * A camel ate (or was offered) its food by hand: cactus. For animal care it's a snack, and a hungry grown camel eats it even
     * when vanilla would leave it (at full health, not ready to breed). Returns true if it ate here when vanilla wouldn't have
     * (so the cactus is used up).
     */
    public static boolean onHandFed(Camel camel, ItemStack stack, boolean ate) {
        if (camel.level().isClientSide() || !AnimalCare.enabled() || !AnimalCare.isCaredFor(camel)) {
            return false;
        }
        if (ate) {
            AnimalCare.feed(camel, AnimalCare.SNACK);
            return false;
        }
        if (camel.isBaby() || AnimalCare.state(camel).fullness() > CareState.MAX - AnimalCare.SNACK / 2.0F) {
            return false;
        }
        AnimalCare.feed(camel, AnimalCare.SNACK);
        camel.playSound(SoundEvents.CAMEL_EAT, 1.0F, 0.9F + camel.getRandom().nextFloat() * 0.2F);
        camel.gameEvent(GameEvent.EAT);
        return true;
    }
}
