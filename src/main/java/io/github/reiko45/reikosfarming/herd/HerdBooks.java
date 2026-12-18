package io.github.reiko45.reikosfarming.herd;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.genetics.Lineage;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Ear tags, Name Collars and the Herd Book: keeping track of each animal in a herd, who its parents are, and what it gives.
 *
 * <ul>
 *   <li><b>Ear Tag.</b> Use one on a farm animal to tag it: it gets the next number in your Herd Book ("#12"), shown when you
 *       look at it, and a tag in its ears of the Ear Tag's colour (they dye like leather). Its young are tagged into the same
 *       book when they're born, in the same colour ({@code herdBookTagsYoung}).</li>
 *   <li><b>Name Collar.</b> Put one on a farm animal to name it: the name you gave the collar at an anvil, or else a farm
 *       name of its own (Daisy, Clover, Bramble...). It wears the collar, with a little bell, in the collar's colour.</li>
 *   <li><b>Shears</b>, sneaking, take a collar off (then an ear tag), and give it back.</li>
 *   <li><b>Herd Book.</b> Read it for your herd: a page for every animal you've tagged, with its name and number, breed,
 *       generation, its parents (turn to their pages from it), how many young it has had, its genes as stars, and every egg,
 *       pail of milk and fleece it has given. Right-click an animal with it to turn to its page, or to look over one that
 *       isn't in your book (to judge it for breeding). Pages stay when an animal dies or its tag comes out.</li>
 * </ul>
 */
public final class HerdBooks {
    /** The colour of an undyed Ear Tag: farm-tag yellow. */
    public static final int DEFAULT_TAG_COLOR = 0xF2C531;
    /** The colour of an undyed Name Collar: red leather. */
    public static final int DEFAULT_COLLAR_COLOR = 0xB3312C;
    /** How often a tagged animal's page is brought up to date (its name, whether it's grown...), in ticks. */
    public static final int REFRESH_INTERVAL = 100;

    /**
     * Farm names a Name Collar picks from when it wasn't named at an anvil. The same in every language: they're names.
     */
    public static final List<String> FARM_NAMES = List.of(
            "Daisy", "Buttercup", "Clover", "Bluebell", "Rosie", "Bella", "Mabel", "Hazel", "Poppy", "Maisie", "Pepper", "Willow",
            "Honey", "Biscuit", "Nutmeg", "Toffee", "Pumpkin", "Maple", "Juniper", "Bramble", "Thistle", "Barley", "Marigold",
            "Primrose", "Violet", "Fern", "Pebble", "Button", "Dumpling", "Muffin", "Pudding", "Waffles", "Noodle", "Sprout",
            "Turnip", "Parsnip", "Ginger", "Cocoa", "Caramel", "Duchess", "Bertha", "Gertie", "Dolly", "Agnes", "Mildred",
            "Hector", "Bruno", "Rufus", "Monty", "Basil", "Fergus", "Domino", "Patches", "Freckles", "Socks", "Snowball",
            "Smudge", "Pippin", "Clementine", "Peaches", "Truffle", "Acorn", "Hamish", "Winnie", "Otis", "Tilly");

    // ---- registry entries

    /** An animal's ear tag: saved with it, and sent to the clients that see it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HerdTag>> HERD_TAG =
            ModRegistries.ATTACHMENT_TYPES.register("herd_tag",
                    () -> AttachmentType.builder(() -> HerdTag.NONE).serialize(HerdTag.CODEC).sync(HerdTag.STREAM_CODEC).build());
    /** The Name Collar an animal wears: saved with it, and sent to the clients that see it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<NameCollar>> COLLAR =
            ModRegistries.ATTACHMENT_TYPES.register("name_collar",
                    () -> AttachmentType.builder(() -> NameCollar.NONE).serialize(NameCollar.CODEC).sync(NameCollar.STREAM_CODEC).build());

    public static final DeferredItem<Item> EAR_TAG = ModRegistries.ITEMS.register("ear_tag",
            () -> new HerdItem(new Item.Properties()));
    public static final DeferredItem<Item> NAME_COLLAR = ModRegistries.ITEMS.register("name_collar",
            () -> new HerdItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> HERD_BOOK = ModRegistries.ITEMS.register("herd_book",
            () -> new HerdBookItem(new Item.Properties().stacksTo(1)));
    /** The Herd Book, Ear Tags and Name Collars, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(HERD_BOOK, EAR_TAG, NAME_COLLAR);

    private HerdBooks() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(HerdBookPayload::register);
        NeoForge.EVENT_BUS.addListener(HerdBooks::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(HerdBooks::onDeath);
        NeoForge.EVENT_BUS.addListener(HerdBooks::onEntityTick);
    }

    // ---- reading an animal's tag and collar

    /** {@code entity}'s ear tag, or {@link HerdTag#NONE}. */
    public static HerdTag tagOf(@Nullable Entity entity) {
        HerdTag tag = entity == null ? null : entity.getExistingDataOrNull(HERD_TAG);
        return tag == null ? HerdTag.NONE : tag;
    }

    /** The Name Collar {@code entity} wears, or {@link NameCollar#NONE}. */
    public static NameCollar collarOf(@Nullable Entity entity) {
        NameCollar collar = entity == null ? null : entity.getExistingDataOrNull(COLLAR);
        return collar == null ? NameCollar.NONE : collar;
    }

    /** The name an ear tag gives an animal that has none: "#12". */
    public static String tagName(int number) {
        return "#" + number;
    }

    /** The name {@code animal} has been given (by a collar or a name tag), or empty: its "#12" from its ear tag doesn't count. */
    public static String givenName(Animal animal) {
        Component custom = animal.getCustomName();
        if (custom == null) {
            return "";
        }
        String name = custom.getString();
        HerdTag tag = tagOf(animal);
        return tag.isTagged() && name.equals(tagName(tag.number())) ? "" : name;
    }

    /** A farm name, for a Name Collar that wasn't named. */
    public static String farmName(RandomSource random) {
        return FARM_NAMES.get(random.nextInt(FARM_NAMES.size()));
    }

    /** "Holstein Cow", or "Cow" for an animal of no particular breed. */
    public static Component kindName(Animal animal) {
        AnimalBreed breed = Breeds.breed(animal);
        return breed == AnimalBreed.COMMON ? animal.getType().getDescription() : Component.translatable(breed.translationKey());
    }

    // ---- the books

    public static HerdBookData data(ServerLevel level) {
        return HerdBookData.get(level.getServer());
    }

    /** {@code owner}'s herd, started if they have none yet. */
    public static Herd herd(ServerLevel level, UUID owner) {
        return data(level).herd(owner);
    }

    /** {@code animal}'s page in the Herd Book it's tagged into, or null if it isn't (or its tag came out). */
    @Nullable
    public static HerdEntry entryOf(ServerLevel level, Animal animal) {
        HerdTag tag = tagOf(animal);
        if (!tag.isTagged() || tag.owner().isEmpty()) {
            return null;
        }
        Herd herd = data(level).existing(tag.owner().get());
        HerdEntry entry = herd == null ? null : herd.get(animal.getUUID());
        return entry != null && entry.inHerd() ? entry : null;
    }

    /** Writes on {@code entry} what {@code animal} is now: its name, kind, breed, genes, parents and whether it's grown. */
    public static void snapshot(Animal animal, HerdEntry entry) {
        entry.name = givenName(animal);
        entry.type = BuiltInRegistries.ENTITY_TYPE.getKey(animal.getType());
        AnimalBreed breed = Breeds.breed(animal);
        entry.breed = breed == AnimalBreed.COMMON ? "" : breed.translationKey();
        entry.genes = Genetics.storedGenes(animal);
        Lineage lineage = Genetics.lineage(animal);
        entry.parentA = lineage.parentA().orElse(null);
        entry.parentB = lineage.parentB().orElse(null);
        entry.generation = lineage.generation();
        entry.bornDay = lineage.bornDay();
        entry.young = animal.isBaby();
        HerdTag tag = tagOf(animal);
        if (tag.isTagged()) {
            entry.color = tag.color();
        }
    }

    /** Brings {@code animal}'s page up to date, if it's in a Herd Book. */
    public static void refresh(ServerLevel level, Animal animal) {
        HerdEntry entry = entryOf(level, animal);
        if (entry == null) {
            return;
        }
        CompoundTag before = entry.toTag();
        snapshot(animal, entry);
        if (!before.equals(entry.toTag())) {
            data(level).setDirty();
        }
    }

    // ---- tagging, collaring

    /**
     * Tags {@code animal} into {@code owner}'s Herd Book with an ear tag of {@code color}, and returns its number. An animal
     * that was in the book before (its tag came out) gets its old number and page back.
     */
    public static int tag(ServerLevel level, Animal animal, UUID owner, int color) {
        HerdBookData data = data(level);
        Herd herd = data.herd(owner);
        HerdEntry entry = herd.get(animal.getUUID());
        if (entry == null) {
            entry = new HerdEntry(animal.getUUID());
            entry.number = herd.nextNumber();
            herd.put(entry);
        }
        entry.status = HerdEntry.Status.IN_HERD;
        entry.statusDay = -1L;
        entry.taggedDay = FarmLedger.today(level);
        animal.setData(HERD_TAG, new HerdTag(entry.number, color, Optional.of(owner)));
        sync(animal, HERD_TAG);
        if (!animal.hasCustomName()) {
            animal.setCustomName(Component.literal(tagName(entry.number)));
        }
        animal.setPersistenceRequired();
        snapshot(animal, entry);
        data.setDirty();
        return entry.number;
    }

    /** Takes {@code animal}'s ear tag out; its page stays in the book. Returns the tag's colour, or -1 if it had none. */
    public static int untag(ServerLevel level, Animal animal) {
        HerdTag tag = tagOf(animal);
        if (!tag.isTagged()) {
            return -1;
        }
        HerdEntry entry = entryOf(level, animal);
        if (entry != null) {
            snapshot(animal, entry);
            entry.status = HerdEntry.Status.UNTAGGED;
            entry.statusDay = FarmLedger.today(level);
            data(level).setDirty();
        }
        if (givenName(animal).isEmpty()) {
            animal.setCustomName(null);
        }
        animal.setData(HERD_TAG, HerdTag.NONE);
        sync(animal, HERD_TAG);
        return tag.color();
    }

    /**
     * Puts a Name Collar of {@code color} on {@code animal}, naming it {@code name}, or (if null) keeping the name it was
     * given already, or else giving it a farm name. Returns its name.
     */
    public static Component putCollar(ServerLevel level, Animal animal, int color, @Nullable Component name) {
        Component given = name;
        if (given == null) {
            given = givenName(animal).isEmpty() ? Component.literal(farmName(animal.getRandom())) : animal.getCustomName();
        }
        animal.setCustomName(given);
        animal.setPersistenceRequired();
        animal.setData(COLLAR, new NameCollar(true, color));
        sync(animal, COLLAR);
        refresh(level, animal);
        return given;
    }

    /** Takes {@code animal}'s Name Collar off (it keeps its name). Returns the collar's colour, or -1 if it wore none. */
    public static int takeCollar(Animal animal) {
        NameCollar collar = collarOf(animal);
        if (!collar.worn()) {
            return -1;
        }
        animal.setData(COLLAR, NameCollar.NONE);
        sync(animal, COLLAR);
        return collar.color();
    }

    private static void sync(Animal animal, DeferredHolder<AttachmentType<?>, ? extends AttachmentType<?>> type) {
        if (!animal.level().isClientSide() && animal.isAddedToLevel()) {
            animal.syncData(type.get());
        }
    }

    /** Whether young ones of tagged animals are tagged into the same book when they're born. */
    public static boolean tagsYoung() {
        return Config.SPEC.isLoaded() ? Config.HERD_BOOK_TAGS_YOUNG.get() : Config.HERD_BOOK_TAGS_YOUNG.getDefault();
    }

    /**
     * A young one born to {@code parentA} and {@code parentB} (see {@link Genetics#onBabySpawn}): if either is tagged, it's
     * tagged into the same book, in the same colour, so its parents are on its page.
     */
    public static void onBorn(ServerLevel level, Animal baby, @Nullable Animal parentA, @Nullable Animal parentB) {
        if (!tagsYoung() || tagOf(baby).isTagged()) {
            return;
        }
        HerdTag tag = tagOf(parentA).owner().isPresent() ? tagOf(parentA) : tagOf(parentB);
        if (tag.isTagged() && tag.owner().isPresent()) {
            tag(level, baby, tag.owner().get(), tag.color());
            // Vanilla makes the newborn a baby only after this event, so its page is told now
            HerdEntry entry = entryOf(level, baby);
            if (entry != null) {
                entry.young = true;
            }
        }
    }

    /** Writes on {@code animal}'s page what it gave, if it's in a Herd Book. Called with each thing the Farm Ledger records. */
    public static void recordOutput(Entity entity, ItemStack stack) {
        if (stack.isEmpty() || !(entity instanceof Animal animal) || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        HerdEntry entry = entryOf(level, animal);
        if (entry != null) {
            entry.add(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount());
            data(level).setDirty();
        }
    }

    // ---- events

    /** Ear Tags, Name Collars and the Herd Book on a farm animal, and shears (sneaking) taking a collar or tag off it. */
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof Animal animal) || !Genetics.carriesGenes(animal)) {
            return;
        }
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        boolean shears = player.isSecondaryUseActive() && stack.is(Tags.Items.TOOLS_SHEAR)
                && (tagOf(animal).isTagged() || collarOf(animal).worn());
        if (!shears && !stack.is(EAR_TAG.get()) && !stack.is(NAME_COLLAR.get()) && !stack.is(HERD_BOOK.get())) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (shears) {
            unmark(level, animal, player, stack, event.getHand());
        } else if (stack.is(EAR_TAG.get())) {
            useEarTag(level, animal, player, stack);
        } else if (stack.is(NAME_COLLAR.get())) {
            useCollar(level, animal, player, stack);
        } else if (player instanceof ServerPlayer serverPlayer) {
            openBook(serverPlayer, animal);
        }
    }

    private static void useEarTag(ServerLevel level, Animal animal, Player player, ItemStack stack) {
        HerdTag existing = tagOf(animal);
        if (existing.isTagged()) {
            player.displayClientMessage(Component.translatable("herd.reikosfarming.already_tagged", animal.getDisplayName(),
                    existing.number()), true);
            return;
        }
        Component kind = kindName(animal);
        int number = tag(level, animal, player.getUUID(), DyedItemColor.getOrDefault(stack, DEFAULT_TAG_COLOR) & 0xFFFFFF);
        stack.consume(1, player);
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.7F, 1.8F);
        player.displayClientMessage(Component.translatable("herd.reikosfarming.tagged", kind, number), true);
    }

    private static void useCollar(ServerLevel level, Animal animal, Player player, ItemStack stack) {
        if (collarOf(animal).worn()) {
            player.displayClientMessage(Component.translatable("herd.reikosfarming.already_collared", animal.getDisplayName()), true);
            return;
        }
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        Component given = putCollar(level, animal, DyedItemColor.getOrDefault(stack, DEFAULT_COLLAR_COLOR) & 0xFFFFFF, name);
        stack.consume(1, player);
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.4F, 1.9F);
        level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 3,
                animal.getBbWidth() * 0.3, 0.1, animal.getBbWidth() * 0.3, 0.0);
        player.displayClientMessage(Component.translatable("herd.reikosfarming.collared", given), true);
    }

    /** Shears take the collar off first, then the ear tag, and give it back. */
    private static void unmark(ServerLevel level, Animal animal, Player player, ItemStack shears, net.minecraft.world.InteractionHand hand) {
        Component name = animal.getDisplayName();
        int collar = takeCollar(animal);
        ItemStack back;
        String message;
        if (collar >= 0) {
            back = new ItemStack(NAME_COLLAR.get());
            if (collar != DEFAULT_COLLAR_COLOR) {
                back.set(DataComponents.DYED_COLOR, new DyedItemColor(collar, true));
            }
            message = "herd.reikosfarming.collar_off";
        } else {
            int tag = untag(level, animal);
            if (tag < 0) {
                return;
            }
            back = new ItemStack(EAR_TAG.get());
            if (tag != DEFAULT_TAG_COLOR) {
                back.set(DataComponents.DYED_COLOR, new DyedItemColor(tag, true));
            }
            message = "herd.reikosfarming.tag_off";
        }
        animal.spawnAtLocation(back, animal.getBbHeight() * 0.5F);
        shears.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        level.playSound(null, animal.getX(), animal.getY(), animal.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.8F, 1.3F);
        player.displayClientMessage(Component.translatable(message, name), true);
    }

    /** A tagged animal that dies stays in the book, marked as gone. */
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Animal animal) || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        HerdEntry entry = entryOf(level, animal);
        if (entry != null) {
            snapshot(animal, entry);
            entry.status = HerdEntry.Status.DIED;
            entry.statusDay = FarmLedger.today(level);
            data(level).setDirty();
        }
    }

    /** Now and then a tagged animal's page is brought up to date: a new name, grown up, its breed. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId()) % REFRESH_INTERVAL != 0 || !(entity instanceof Animal animal)
                || !(entity.level() instanceof ServerLevel level) || !tagOf(animal).isTagged()) {
            return;
        }
        refresh(level, animal);
    }

    // ---- reading the book

    /**
     * Opens {@code player}'s Herd Book on their client: at {@code focus}'s page if it's in it, or with a page looking it over if
     * it isn't, or at the start if {@code focus} is null.
     */
    public static void openBook(ServerPlayer player, @Nullable Animal focus) {
        HerdBookPayload payload = HerdBookPayload.of(player.serverLevel(), player, focus);
        if (!(player instanceof FakePlayer)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
