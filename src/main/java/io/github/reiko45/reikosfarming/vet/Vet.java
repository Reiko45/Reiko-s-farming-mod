package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.CareItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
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
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The vet station: injuries, the Vet Bench where farm animals are checked over and treated, and the vet's supplies.
 *
 * <ul>
 *   <li><b>Injuries</b> ({@link Injuries}). A farm animal that's bitten, struck or shot hard enough gets a wound, and one that
 *       falls far enough goes lame. A wound sours its mood, can fester (it falls sick more easily) and stops it healing; a lame
 *       animal limps and is out of sorts. Both mend by themselves in time, much sooner when they're treated: a Bandage dresses
 *       a wound (and heals a little at once), and a Splint sets a lame leg, at a Vet Bench. Otherwise a fed, healthy animal now
 *       heals by itself, a heart every so often.</li>
 *   <li><b>Prevention.</b> An Animal Vaccine keeps an animal from falling sick for a few days, and a Dewormer keeps it free of
 *       the worms it would pick up grazing a paddock too long.</li>
 *   <li><b>The Vet Bench</b> ({@link VetBenchBlock}): an examining table with a medicine cabinet. Its screen is a herd health
 *       board: every farm animal within {@code vetBenchRadius} blocks, the ones that need seeing to first, with their health and
 *       what ails them at a glance. Animals brought to the bench are its patients, and one click treats a patient with what's in
 *       the cabinet: medicine for sickness, a bandage, a splint, a dewormer, a brush for ticks, a Herbal Remedy for a hurt one and
 *       a vaccine.</li>
 *   <li><b>The Stethoscope</b>: right-click a farm animal with it for a full examination, and hold it to see the health of the
 *       animal you're looking at.</li>
 * </ul>
 *
 * <p>All of it needs animal care ({@code animalCare}); injuries can be turned off on their own ({@code animalInjuries}).
 */
public final class Vet {
    /** How close to a Vet Bench an animal has to be to be its patient, in blocks from the bench's middle. */
    public static final double PATIENT_REACH = 3.0;
    /** How far up and down a Vet Bench looks for patients and for its herd. */
    public static final int HEIGHT = 4;

    // ---- registry entries

    public static final DeferredBlock<VetBenchBlock> VET_BENCH = ModRegistries.BLOCKS.register("vet_bench",
            () -> new VetBenchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> VET_BENCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(VET_BENCH);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VetBenchBlockEntity>> VET_BENCH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("vet_bench",
                    () -> BlockEntityType.Builder.of(VetBenchBlockEntity::new, VET_BENCH.get()).build(null));

    public static final DeferredHolder<MenuType<?>, MenuType<VetBenchMenu>> VET_BENCH_MENU =
            ModRegistries.MENU_TYPES.register("vet_bench", () -> IMenuTypeExtension.create(VetBenchMenu::new));

    public static final DeferredItem<Item> STETHOSCOPE = ModRegistries.ITEMS.register("stethoscope",
            () -> new CareItem(new Item.Properties().stacksTo(1), "stethoscope"));
    public static final DeferredItem<Item> BANDAGE = ModRegistries.ITEMS.register("bandage",
            () -> new CareItem(new Item.Properties().stacksTo(16), "bandage"));
    public static final DeferredItem<Item> SPLINT = ModRegistries.ITEMS.register("splint",
            () -> new CareItem(new Item.Properties().stacksTo(16), "splint"));
    public static final DeferredItem<Item> DEWORMER = ModRegistries.ITEMS.register("dewormer",
            () -> new CareItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE), "dewormer"));
    public static final DeferredItem<Item> ANIMAL_VACCINE = ModRegistries.ITEMS.register("animal_vaccine",
            () -> new CareItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE), "animal_vaccine"));

    /** The Stethoscope and the vet's supplies, in the order they go in the creative tab (after the Animal Tonic). */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(STETHOSCOPE, BANDAGE, SPLINT, DEWORMER, ANIMAL_VACCINE);
    /** The Vet Bench, for the creative tab's blocks for farm animals. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(VET_BENCH_ITEM);

    /** How an animal's injuries and treatments stand. Saved with it, and what the client needs is sent to it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<VetRecord>> RECORD =
            ModRegistries.ATTACHMENT_TYPES.register("vet_record",
                    () -> AttachmentType.builder(VetRecord::new).serialize(VetRecord.CODEC, record -> !record.isBlank())
                            .sync(VetRecord.SYNC).build());

    /** What dresses a wound. The Bandage is in it; other mods' can join. */
    public static final TagKey<Item> BANDAGES = ItemTags.create(ReikosFarming.id("bandages"));
    /** What sets a lame leg, at a Vet Bench. */
    public static final TagKey<Item> SPLINTS = ItemTags.create(ReikosFarming.id("splints"));
    /** What rids an animal of worms and keeps them off it a while. */
    public static final TagKey<Item> DEWORMERS = ItemTags.create(ReikosFarming.id("dewormers"));
    /** What keeps an animal from falling sick a while. */
    public static final TagKey<Item> VACCINES = ItemTags.create(ReikosFarming.id("animal_vaccines"));
    /** What a Vet Bench's cabinet holds: the supplies above, animal medicine and brushes. */
    public static final TagKey<Item> VET_SUPPLIES = ItemTags.create(ReikosFarming.id("vet_supplies"));
    /** What wounds a farm animal hit hard enough: bites, blows, arrows and blasts. */
    public static final TagKey<DamageType> WOUNDING = TagKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("wounds_animals"));

    private Vet() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                VET_BENCH_BLOCK_ENTITY.get(), (bench, side) -> bench.getItemHandler()));
        NeoForge.EVENT_BUS.addListener(Injuries::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Injuries::onLivingDamage);
        NeoForge.EVENT_BUS.addListener(VetTreatments::onEntityInteract);
    }

    // ---- settings

    /** How far round a Vet Bench its herd health board reaches, in blocks. */
    public static int benchRadius() {
        return Config.SPEC.isLoaded() ? Config.VET_BENCH_RADIUS.get() : Config.VET_BENCH_RADIUS.getDefault();
    }

    static int woundHealTime() {
        return Config.SPEC.isLoaded() ? Config.WOUND_HEAL_TIME.get() : Config.WOUND_HEAL_TIME.getDefault();
    }

    static int lameHealTime() {
        return Config.SPEC.isLoaded() ? Config.LAME_HEAL_TIME.get() : Config.LAME_HEAL_TIME.getDefault();
    }

    static int healTime() {
        return Config.SPEC.isLoaded() ? Config.ANIMAL_HEAL_TIME.get() : Config.ANIMAL_HEAL_TIME.getDefault();
    }

    static int vaccineTime() {
        return Config.SPEC.isLoaded() ? Config.VACCINE_TIME.get() : Config.VACCINE_TIME.getDefault();
    }

    static int dewormerTime() {
        return Config.SPEC.isLoaded() ? Config.DEWORMER_TIME.get() : Config.DEWORMER_TIME.getDefault();
    }
}
