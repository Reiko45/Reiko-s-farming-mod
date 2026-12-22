package io.github.reiko45.reikosfarming.mice;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.bigreptile.BigReptiles;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.petcat.MaineCoonEntity;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.smallhunter.SmallHunters;
import io.github.reiko45.reikosfarming.steppe.Steppes;
import io.github.reiko45.reikosfarming.wildcat.WildCats;
import io.github.reiko45.reikosfarming.wilddog.WildDogs;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Mice, the pest barn cats are for.
 *
 * <p>Now and then (once a minute, with {@code miceChance}) a mouse moves in at a food store near a player: a Silo, a
 * Cellar Shelf, a Pantry Shelf or a Produce Crate with something in it a mouse would eat (see {@link Larders}). It never
 * does with a cat within {@code catGuardRadius} blocks, nor when {@code miceLimit} mice are already about. A mouse (see
 * {@link MouseEntity}) takes a bite of its store every {@code mouseNibbleTime} ticks and leaves after a day, or sooner
 * when the food runs out or a cat comes by. Cats hunt the mice they see (see {@link BarnCats}), and barn owls the mice they
 * hear at night; no mouse moves in near a lived-in Owl Box at night (see {@link BarnOwls}).
 *
 * <p>It's all kept mild: a mouse eats one crop, one Animal Feed or one piece of food a bite, never more than a few a day,
 * and {@code mice = false} turns them off.
 */
public final class Mice {
    /** How often a mouse may move in somewhere, in ticks. */
    public static final int CHECK_INTERVAL = 1200;
    /** How far round a store mice count against {@code miceLimit}, in blocks. */
    public static final int CROWD_RADIUS = 16;
    /** How far round each player (in chunks) stores are looked over for mice to move in at. */
    public static final int CHUNK_REACH = 3;
    /** How far from its store a mouse goes about, in blocks. */
    public static final int HOME_RANGE = 6;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUSE_AMBIENT = sound("entity.mouse.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUSE_HURT = sound("entity.mouse.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOUSE_DEATH = sound("entity.mouse.death");

    public static final DeferredHolder<EntityType<?>, EntityType<MouseEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("mouse", () -> EntityType.Builder.of(MouseEntity::new, MobCategory.CREATURE)
                    .sized(0.3F, 0.2F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(8)
                    .build("mouse"));

    /** A grey-brown mouse with pink ears. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("mouse_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8A7F74, 0xE8A7A0, new Item.Properties()));

    /** What mice nibble in a Pantry Shelf or a Produce Crate: crops, seeds, grain, fruit and vegetables, bread and cheese. */
    public static final TagKey<Item> MOUSE_FOOD = ItemTags.create(ReikosFarming.id("mouse_food"));

    private Mice() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // ---- config

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.MICE.get() : Config.MICE.getDefault();
    }

    public static double chance() {
        return Config.SPEC.isLoaded() ? Config.MICE_CHANCE.get() : Config.MICE_CHANCE.getDefault();
    }

    public static int limit() {
        return Config.SPEC.isLoaded() ? Config.MICE_LIMIT.get() : Config.MICE_LIMIT.getDefault();
    }

    public static int nibbleTime() {
        return Config.SPEC.isLoaded() ? Config.MOUSE_NIBBLE_TIME.get() : Config.MOUSE_NIBBLE_TIME.getDefault();
    }

    public static int guardRadius() {
        return Config.SPEC.isLoaded() ? Config.CAT_GUARD_RADIUS.get() : Config.CAT_GUARD_RADIUS.getDefault();
    }

    // ---- who's about

    /**
     * The cats that keep mice away from {@code pos}: any within {@code catGuardRadius}, and a Maine Coon within
     * {@code maineCoonGuardRadius}.
     */
    public static List<Cat> guards(Level level, BlockPos pos) {
        double far = Math.max(guardRadius(), PetCats.maineCoonGuardRadius());
        return level.getEntitiesOfClass(Cat.class, new AABB(pos).inflate(far, Math.min(far, 8.0), far), cat -> {
            double reach = cat instanceof MaineCoonEntity ? far : guardRadius();
            return cat.isAlive() && cat.distanceToSqr(Vec3.atCenterOf(pos)) <= reach * reach;
        });
    }

    /** Whether a cat keeps watch over {@code pos}, or a working ferret hunts the field round it. */
    public static boolean isGuarded(Level level, BlockPos pos) {
        return !guards(level, pos).isEmpty() || Ferrets.watchesOver(level, pos);
    }

    /** The mice within {@value #CROWD_RADIUS} blocks of {@code pos}. */
    public static List<MouseEntity> miceNear(Level level, BlockPos pos) {
        return level.getEntitiesOfClass(MouseEntity.class, new AABB(pos).inflate(CROWD_RADIUS), MouseEntity::isAlive);
    }

    // ---- moving in

    /**
     * Once a minute in each level: looks over the food stores round every player and, with {@code miceChance}, lets a
     * mouse move in at each.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0 || !enabled()) {
            return;
        }
        double chance = chance();
        if (chance <= 0.0) {
            return;
        }
        for (BlockPos store : storesNearPlayers(level)) {
            tryMoveIn(level, store, level.getRandom(), chance);
        }
    }

    /** The food stores in the chunks round each player that isn't a spectator. */
    public static List<BlockPos> storesNearPlayers(ServerLevel level) {
        LongSet seen = new LongOpenHashSet();
        List<BlockPos> stores = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            int centreX = player.blockPosition().getX() >> 4;
            int centreZ = player.blockPosition().getZ() >> 4;
            for (int x = centreX - CHUNK_REACH; x <= centreX + CHUNK_REACH; x++) {
                for (int z = centreZ - CHUNK_REACH; z <= centreZ + CHUNK_REACH; z++) {
                    LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                    if (chunk == null) {
                        continue;
                    }
                    for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
                        if (!Larders.isStore(blockEntity)) {
                            continue;
                        }
                        BlockPos pos = Larders.entrance(level, blockEntity.getBlockPos());
                        if (seen.add(pos.asLong())) {
                            stores.add(pos);
                        }
                    }
                }
            }
        }
        return stores;
    }

    /**
     * With {@code chance}, a mouse moves in at the store at {@code store}: if mice are on, it has food a mouse would eat, no
     * cat keeps watch over it (nor, at night, a barn owl: see {@link BarnOwls}; nor, by day and out in the open, a hawk or an
     * eagle: see {@link Raptors}; nor snowy owls nesting nearby: see {@link ArcticLife}; nor a garden snake in a Rock Pile nearby, or its shed skin: see {@link Reptiles}; nor a weasel in
     * a woodpile: see {@link SmallHunters}; nor a python that's used to people: see {@link BigReptiles}; nor, at night, a marbled polecat: see {@link Steppes}, or a small wild cat: see {@link WildCats}; nor a maned wolf that comes
     * for your fruit: see {@link WildDogs}) and fewer than {@code miceLimit} mice are about. Returns the mouse, or null.
     */
    @Nullable
    public static MouseEntity tryMoveIn(ServerLevel level, BlockPos store, RandomSource random, double chance) {
        if (!enabled() || random.nextDouble() >= chance || !Larders.hasFood(level, store)) {
            return null;
        }
        store = Larders.entrance(level, store);
        if (isGuarded(level, store) || BarnOwls.watchesOver(level, store) || Raptors.watchesOver(level, store)
                || ArcticLife.owlsWatchOver(level, store) || Reptiles.snakeWatches(level, store) || Reptiles.snakeskinNear(level, store) || SmallHunters.weaselWatches(level, store)
                || BigReptiles.pythonWatches(level, store) || Steppes.polecatWatches(level, store) || WildCats.catWatches(level, store)
                || WildDogs.manedWolfWatches(level, store) || miceNear(level, store).size() >= limit()) {
            return null;
        }
        BlockPos spot = findSpot(level, store, random);
        if (spot == null) {
            return null;
        }
        MouseEntity mouse = ENTITY.get().create(level);
        if (mouse == null) {
            return null;
        }
        mouse.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
        mouse.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
        mouse.setHome(store);
        level.addFreshEntity(mouse);
        return mouse;
    }

    /** A spot by {@code store} with room for a mouse and a floor under it, or null if there's none. */
    @Nullable
    static BlockPos findSpot(ServerLevel level, BlockPos store, RandomSource random) {
        List<BlockPos> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(store.offset(-2, -1, -2), store.offset(2, 1, 2))) {
            if (!level.isLoaded(pos) || !level.getFluidState(pos).isEmpty()) {
                continue;
            }
            BlockPos below = pos.below();
            if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) {
                continue;
            }
            if (level.noCollision(ENTITY.get().getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                spots.add(pos.immutable());
            }
        }
        return spots.isEmpty() ? null : spots.get(random.nextInt(spots.size()));
    }

    // ---- what stores and thermometers tell the player

    /**
     * A note on mice for a store's status: how many are nibbling there, or that a cat keeps them away, or a terrier's on the lookout for them, or a garden snake (or its
     * skin), or a python, or a weasel, or a barn owl at night, or a hawk, an eagle or snowy owls by day. Null when there's none of that to tell (or mice are off).
     */
    @Nullable
    public static Component statusNote(Level level, BlockPos pos) {
        if (!enabled()) {
            return null;
        }
        int mice = miceNear(level, pos).size();
        if (mice > 0) {
            return Component.translatable("mice.reikosfarming.nibbling", mice).withStyle(ChatFormatting.GOLD);
        }
        if (!guards(level, pos).isEmpty()) {
            return Component.translatable("mice.reikosfarming.guarded").withStyle(ChatFormatting.GREEN);
        }
        if (Ferrets.watchesOver(level, pos)) {
            return Component.translatable("mice.reikosfarming.ferret_guarded").withStyle(ChatFormatting.GREEN);
        }
        if (WorkingDogs.terrierWatches(level, pos)) {
            return Component.translatable("mice.reikosfarming.terrier_watch").withStyle(ChatFormatting.GREEN);
        }
        if (Reptiles.snakeWatches(level, pos)) {
            return Component.translatable("mice.reikosfarming.snake_watch").withStyle(ChatFormatting.GREEN);
        }
        if (BigReptiles.pythonWatches(level, pos)) {
            return Component.translatable("mice.reikosfarming.python_watch").withStyle(ChatFormatting.GREEN);
        }
        if (level instanceof ServerLevel server && SmallHunters.weaselWatches(server, pos)) {
            return Component.translatable("mice.reikosfarming.weasel_watch").withStyle(ChatFormatting.GREEN);
        }
        if (level instanceof ServerLevel server && Steppes.polecatWatches(server, pos)) {
            return Component.translatable("mice.reikosfarming.polecat_watch").withStyle(ChatFormatting.GREEN);
        }
        if (WildDogs.manedWolfWatches(level, pos)) {
            return Component.translatable("mice.reikosfarming.maned_wolf_watch").withStyle(ChatFormatting.GREEN);
        }
        if (level instanceof ServerLevel server && WildCats.catWatches(server, pos)) {
            return Component.translatable("mice.reikosfarming.wild_cat_watch").withStyle(ChatFormatting.GREEN);
        }
        if (Reptiles.snakeskinNear(level, pos)) {
            return Component.translatable("mice.reikosfarming.snakeskin").withStyle(ChatFormatting.GREEN);
        }
        boolean owl = BarnOwls.livedInBoxNear(level, pos);
        if (Raptors.livedInNestOver(level, pos)) {
            return Component.translatable(owl ? "mice.reikosfarming.owl_and_raptor_watch" : "mice.reikosfarming.raptor_watch")
                    .withStyle(ChatFormatting.GREEN);
        }
        if (owl) {
            return Component.translatable("mice.reikosfarming.owl_watch").withStyle(ChatFormatting.GREEN);
        }
        return ArcticLife.owlsNear(level, pos) ? Component.translatable("mice.reikosfarming.snowy_owl_watch").withStyle(ChatFormatting.GREEN) : null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), MouseEntity.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(Mice::onLevelTick);
        BarnCats.register(modEventBus);
    }
}
