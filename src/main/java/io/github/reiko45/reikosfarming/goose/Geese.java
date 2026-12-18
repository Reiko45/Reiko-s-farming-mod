package io.github.reiko45.reikosfarming.goose;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Geese: loud, brave farm birds that guard the pens they live in, and give soft Goose Down.
 *
 * <p>Geese (see {@link GooseEntity}) live wild by rivers and on plains and meadows, and breed on wheat, seeds and corn. A
 * grown goose keeps watch: when a monster, a fox or a wild wolf comes within {@code gooseGuardRadius} blocks, it raises the
 * alarm, honking loud enough to hear across the farm, and the intruder glows for a few seconds so you can see where it is.
 * Then it charges it, wings out, and pecks it back the way it came (see {@link GooseGuardGoal}), though it only honks at a
 * creeper and keeps its distance. Foxes and wild wolves give geese a wide berth, so a goose or two in a pen keeps the
 * chickens, ducks and rabbits in it safe.
 *
 * <p>Geese lay a big Goose Egg now and then (into a Nesting Box nearby, like hens) and shed Goose Down as they go about,
 * which fills Down Pillows and Down Quilts at the Sewing Table. Goose Eggs cook and bake like eggs and hatch into goslings in
 * an Incubator; Raw Goose roasts into Roast Goose. HarvestCraft 2 has no goose, so ours joins the tags its recipes ask for,
 * as the turkey's do.
 */
public final class Geese {
    /** The honk, the alarm, the hiss, the hurt squawk and the dying one, drawn up for this mod. */
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_AMBIENT = sound("entity.goose.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_ALARM = sound("entity.goose.alarm");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_HISS = sound("entity.goose.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_HURT = sound("entity.goose.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOOSE_DEATH = sound("entity.goose.death");

    public static final DeferredHolder<EntityType<?>, EntityType<GooseEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("goose", () -> EntityType.Builder.of(GooseEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.05F)
                    .eyeHeight(0.95F)
                    .clientTrackingRange(10)
                    .build("goose"));

    /** A white goose and its orange bill. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("goose_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0xEDE9E0, 0xE88A2A, new Item.Properties()));

    public static final DeferredItem<Item> GOOSE_EGG = ModRegistries.ITEMS.register("goose_egg",
            () -> new GooseEggItem(new Item.Properties().stacksTo(16)));
    /** Soft down a goose sheds, for pillows and quilts. */
    public static final DeferredItem<Item> GOOSE_DOWN = ModRegistries.ITEMS.register("goose_down",
            () -> new GooseDownItem(new Item.Properties()));
    public static final DeferredItem<Item> RAW_GOOSE = ModRegistries.ITEMS.registerSimpleItem("raw_goose",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    /** A rich, dark roast: the old feast-day bird. */
    public static final DeferredItem<Item> ROAST_GOOSE = ModRegistries.ITEMS.registerSimpleItem("roast_goose",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.9F).build()));

    /** What geese eat, breed on and follow: wheat, seeds and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("goose_food"));
    /** What fills Down Pillows and Down Quilts at the Sewing Table: Goose Down. */
    public static final TagKey<Item> DOWN = ItemTags.create(ReikosFarming.id("down"));
    /** Biomes geese live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_geese"));
    /** Animals a goose sees off as well as monsters: foxes and wolves (a tame wolf is a friend, though). */
    public static final TagKey<EntityType<?>> INTRUDERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("goose_intruders"));
    /** Monsters a goose only honks at, keeping its distance: creepers, and the ones far too big to peck at. */
    public static final TagKey<EntityType<?>> KEEPS_CLEAR_OF = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("geese_keep_clear_of"));
    /** Monsters a goose pays no mind to at all. Empty to begin with. */
    public static final TagKey<EntityType<?>> IGNORES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("geese_ignore"));
    /** Animals that keep away from geese: foxes and wild wolves. */
    public static final TagKey<EntityType<?>> AFRAID_OF_GEESE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("afraid_of_geese"));

    /** The spawn egg goes with the other animals'; the egg, the down and the meat go with the other goods. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(GOOSE_EGG, GOOSE_DOWN, RAW_GOOSE, ROAST_GOOSE);

    /** The animals that have learned to keep away from geese. */
    private static final Map<Entity, Boolean> WARY = new WeakHashMap<>();

    private Geese() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /**
     * Whether {@code goose} would see {@code entity} off its patch: a monster (bar the ones in {@link #IGNORES}), or an animal in
     * {@link #INTRUDERS} that isn't someone's pet. Players never are, nor anything dead, out of sight, or a goose's friend.
     */
    public static boolean isIntruder(GooseEntity goose, Entity entity) {
        return isIntruderKind(entity) && entity.isAlive() && !entity.isSpectator() && goose.hasLineOfSight(entity);
    }

    /** Whether {@code entity} is the kind of thing a goose sees off, wherever it is: see {@link #isIntruder}. */
    public static boolean isIntruderKind(Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof Player || living instanceof GooseEntity) {
            return false;
        }
        EntityType<?> type = living.getType();
        if (type.is(IGNORES)) {
            return false;
        }
        boolean intruder = living instanceof Enemy || type.is(INTRUDERS);
        return intruder && !(living instanceof TamableAnimal pet && pet.isTame());
    }

    /** Whether a goose only honks at {@code entity} and keeps away from it, rather than charging it. */
    public static boolean keepsClearOf(Entity entity) {
        return entity.getType().is(KEEPS_CLEAR_OF);
    }

    /** How far round itself {@code goose} guards, in blocks: {@code gooseGuardRadius}, or half again for a Chinese goose. */
    public static double guardRadius(GooseEntity goose) {
        return Config.GOOSE_GUARD_RADIUS.get() * Breeds.guardReach(goose);
    }

    /** The nearest intruder within {@link #guardRadius} of {@code goose} (and 4 blocks up or down), or null. */
    @Nullable
    public static LivingEntity findIntruder(GooseEntity goose) {
        double radius = guardRadius(goose);
        if (radius <= 0) {
            return null;
        }
        AABB area = goose.getBoundingBox().inflate(radius, 4.0, radius);
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity living : goose.level().getEntitiesOfClass(LivingEntity.class, area, entity -> isIntruder(goose, entity))) {
            double distance = living.distanceToSqr(goose);
            if (distance < best) {
                best = distance;
                nearest = living;
            }
        }
        return nearest;
    }

    /** Foxes and wild wolves learn to keep well away from grown geese. */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof PathfinderMob mob) || !mob.getType().is(AFRAID_OF_GEESE)
                || WARY.containsKey(mob)) {
            return;
        }
        mob.goalSelector.addGoal(2, new AvoidEntityGoal<>(mob, GooseEntity.class, 7.0F, 1.2, 1.5,
                goose -> !goose.isBaby() && !(mob instanceof TamableAnimal pet && pet.isTame())));
        WARY.put(mob, Boolean.TRUE);
    }

    /** Whether {@code mob} has learned to keep away from geese. */
    public static boolean isWaryOfGeese(Entity mob) {
        return WARY.containsKey(mob);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) ->
                event.put(ENTITY.get(), GooseEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Geese::onEntityJoinLevel);
    }
}
