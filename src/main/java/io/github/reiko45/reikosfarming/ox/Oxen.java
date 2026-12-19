package io.github.reiko45.reikosfarming.ox;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.plough.HorseImplementItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wagon.FarmWagonItem;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Oxen: cattle trained to work, the slow, strong draft animals of the farm before horses (or tractors) took over.
 *
 * <ul>
 *   <li>Oxen aren't found wild, and they don't breed: each one is a calf trained up. Put an {@link #OX_HALTER Ox Halter} on a
 *       cow calf (of the kinds in {@code reikosfarming:ox_trainable}, cows by default) and it becomes an ox calf in training,
 *       keeping its name, its age, its genes and the coat of its breed. A grown cow is too old to learn.</li>
 *   <li>Training ({@link OxEntity#train}): walk it about on a lead. Each second it walks with you counts, twice over for a calf;
 *       after {@code oxTrainingTime} seconds' walking it's trained to pull. A haltered ox calf grows up into an ox all the same,
 *       and goes on learning on the lead until it's trained.</li>
 *   <li>A trained, grown ox pulls a Farm Wagon or a Horse Plough, Harrow or Seeder, led on a lead (no one rides an ox), and walks
 *       a Mill Sweep round.</li>
 *   <li>Slower than a horse but stronger: an ox ambles along, but a horse-drawn tool hardly slows it ({@code oxDragShare}), the
 *       tool works {@code oxExtraRows} more rows behind it, hard work never makes it hungrier, and it turns a Mill Sweep at a
 *       mule's full pace.</li>
 * </ul>
 */
public final class Oxen {
    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<OxEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("ox", () -> EntityType.Builder.of(OxEntity::new, MobCategory.CREATURE)
                    .sized(1.4F, 1.75F)
                    .eyeHeight(1.45F)
                    .clientTrackingRange(10)
                    .build("ox"));

    /** A red ox, pale horns. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("ox_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8A4326, 0xE8DCC2, new Item.Properties()));

    /** A rope halter to train a cow calf as an ox. */
    public static final DeferredItem<OxHalterItem> OX_HALTER = ModRegistries.ITEMS.register("ox_halter",
            () -> new OxHalterItem(new Item.Properties().stacksTo(16)));

    /** The spawn egg, after the bison's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Ox Halter, after the Harness. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(OX_HALTER);

    // --- Tags

    /** What oxen eat and follow: wheat and hay. (They don't breed: oxen are trained from calves.) */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("ox_food"));
    /** The animals whose calves an Ox Halter trains into oxen: cows. */
    public static final TagKey<EntityType<?>> TRAINABLE = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("ox_trainable"));

    private Oxen() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), OxEntity.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, Oxen::onEntityInteract);
    }

    // --- Work

    /** Whether {@code entity} is an ox. */
    public static boolean isOx(@Nullable Entity entity) {
        return entity instanceof OxEntity;
    }

    /** Whether {@code entity} may work, as far as oxen go: anything but an ox does; an ox once it's grown and trained. */
    public static boolean mayWork(@Nullable Entity entity) {
        return !(entity instanceof OxEntity ox) || !ox.isBaby() && ox.isTrained();
    }

    /** Why {@code entity}, an ox, can't work yet (too young, or not trained), or null if it can or isn't an ox. */
    @Nullable
    public static Component whyNot(@Nullable Entity entity) {
        if (!(entity instanceof OxEntity ox) || mayWork(ox)) {
            return null;
        } else if (!ox.isTrained()) {
            return Component.translatable("entity.reikosfarming.ox.untrained", ox.getName(), ox.trainingPercent());
        }
        return Component.translatable("entity.reikosfarming.ox.too_young", ox.getName());
    }

    /** How many more rows a horse-drawn tool works behind {@code puller}: {@code oxExtraRows} behind an ox, none otherwise. */
    public static int extraRows(@Nullable Entity puller) {
        return puller instanceof OxEntity ? (Config.SPEC.isLoaded() ? Config.OX_EXTRA_ROWS.get() : Config.OX_EXTRA_ROWS.getDefault()) : 0;
    }

    /** How much of a tool's drag {@code puller} feels: {@code oxDragShare} for an ox, all of it otherwise. */
    public static double dragShare(@Nullable Entity puller) {
        return puller instanceof OxEntity ? (Config.SPEC.isLoaded() ? Config.OX_DRAG_SHARE.get() : Config.OX_DRAG_SHARE.getDefault()) : 1.0;
    }

    /** How many seconds of walking on a lead an ox needs to be trained. */
    public static int trainingTime() {
        return Config.SPEC.isLoaded() ? Config.OX_TRAINING_TIME.get() : Config.OX_TRAINING_TIME.getDefault();
    }

    // --- Haltering a calf

    /** Whether {@code entity} is a calf an Ox Halter can train: a young cow, say. */
    public static boolean isTrainableCalf(Entity entity) {
        return entity instanceof Animal animal && animal.isAlive() && animal.isBaby() && entity.getType().is(TRAINABLE);
    }

    /**
     * Puts a halter on {@code calf}: it becomes an ox calf in training, in its place, with its name, age, health, lead, data (its
     * care, genes and herd marks, but not its breed: the coat of its breed comes with it instead) and its very self (its UUID,
     * so a Herd Book still knows it). Returns the ox, or null if it couldn't be made.
     */
    @Nullable
    public static OxEntity halter(Animal calf) {
        if (!(calf.level() instanceof ServerLevel level) || calf.isRemoved()) {
            return null;
        }
        OxEntity ox = ENTITY.get().create(level);
        if (ox == null) {
            return null;
        }
        ox.moveTo(calf.getX(), calf.getY(), calf.getZ(), calf.getYRot(), calf.getXRot());
        ox.yBodyRot = calf.yBodyRot;
        ox.setYHeadRot(calf.getYHeadRot());
        ox.setAge(calf.getAge());
        ox.setCoat(OxEntity.Coat.ofBreed(Breeds.breed(calf)));
        ox.copyAttachmentsFrom(calf, false);
        if (ox.hasData(Breeds.BREED)) {
            ox.removeData(Breeds.BREED);
        }
        if (calf.hasCustomName()) {
            ox.setCustomName(calf.getCustomName());
            ox.setCustomNameVisible(calf.isCustomNameVisible());
        }
        ox.setPersistenceRequired();
        ox.setNoAi(calf.isNoAi());
        ox.setInvulnerable(calf.isInvulnerable());
        ox.setHealth(ox.getMaxHealth() * calf.getHealth() / calf.getMaxHealth());
        Entity leader = calf.getLeashHolder();
        UUID self = calf.getUUID();
        if (leader != null) {
            calf.dropLeash(false, false);
        }
        calf.discard();
        ox.setUUID(self);
        level.addFreshEntity(ox);
        if (leader != null) {
            ox.setLeashedTo(leader, true);
        }
        EventHooks.onLivingConvert(calf, ox);
        level.playSound(null, ox, SoundEvents.LEASH_KNOT_PLACE, SoundSource.NEUTRAL, 1.0F, 0.8F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, ox.getX(), ox.getY() + ox.getBbHeight() * 0.8, ox.getZ(), 6, 0.3, 0.2, 0.3, 0.0);
        return ox;
    }

    // --- Events

    /** A Farm Wagon or a horse-drawn tool on an ox that can't pull yet says why, instead of doing nothing. */
    static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        ItemStack stack = event.getItemStack();
        if (!(stack.getItem() instanceof FarmWagonItem) && !(stack.getItem() instanceof HorseImplementItem)) {
            return;
        }
        Component refusal = whyNot(event.getTarget());
        if (refusal == null) {
            return;
        }
        Player player = event.getEntity();
        if (!event.getLevel().isClientSide()) {
            player.displayClientMessage(refusal, true);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
    }
}
