package io.github.reiko45.reikosfarming.parlor;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloEntity;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.dairysheep.DairySheep;
import io.github.reiko45.reikosfarming.dairysheep.SheepMilking;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The milking parlor: a Milking Machine that milks the cows, mooshrooms and goats penned around it by itself, into empty
 * buckets or glass bottles, and Milk Bottles to drink and pour.
 *
 * <p>A cow the machine milked rests for {@code cowMilkRestTime} ticks before it milks her again (milking by hand is as it
 * always was), and a goat waits for its milk to come back as it does after hand milking (see {@link GoatMilking}).
 * Grazing (Animal Feed from a Feeding Trough or by hand) ends either at once, so a parlor with a trough keeps milking.
 * A sick animal gives none, and a happy one silver or gold quality milk, as by hand (see {@link AnimalCare}).
 */
public final class MilkingParlor {
    // --- The machine

    public static final DeferredBlock<MilkingMachineBlock> MILKING_MACHINE = ModRegistries.BLOCKS.register("milking_machine",
            () -> new MilkingMachineBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.LANTERN)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> MILKING_MACHINE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MILKING_MACHINE);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MilkingMachineBlockEntity>> MILKING_MACHINE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("milking_machine",
                    () -> BlockEntityType.Builder.of(MilkingMachineBlockEntity::new, MILKING_MACHINE.get()).build(null));

    // --- Milk in bottles

    /** A quarter of a bucket of milk, in a glass bottle: drinks like milk (it clears effects), and four pour into a bucket. */
    public static final DeferredItem<MilkBottleItem> MILK_BOTTLE = ModRegistries.ITEMS.register("milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** The same, of goat milk. */
    public static final DeferredItem<MilkBottleItem> GOAT_MILK_BOTTLE = ModRegistries.ITEMS.register("goat_milk_bottle",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));

    /**
     * When a cow the Milking Machine milked can be milked by it again, as a game time. Saved on the cow; 0 (never milked
     * by a machine, or grazed since) means now.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> COW_MILK_BACK =
            ModRegistries.ATTACHMENT_TYPES.register("cow_milk_back",
                    () -> AttachmentType.builder(() -> 0L).serialize(Codec.LONG, time -> time != 0L).build());

    /**
     * The animals a Milking Machine milks: cows, mooshrooms, goats, water buffalo and yaks (and, without being in it, dairy sheep).
     * Packs can add other mods' cows.
     */
    public static final TagKey<EntityType<?>> MILKS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("milking_machine_milks"));

    /** Bottles of milk a bucket's worth fills, and pours from. */
    public static final int BOTTLES_PER_BUCKET = 4;

    /** The machine, in the creative tab right after the Shearing Station: both look after a pen of animals by themselves. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(MILKING_MACHINE_ITEM);
    /** The bottles, right after the Goat Milk Bucket. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MILK_BOTTLE, GOAT_MILK_BOTTLE);

    private MilkingParlor() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(MilkingParlor::registerCapabilities);
    }

    /** Hoppers put empty buckets and bottles in, and take the milk out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MILKING_MACHINE_BLOCK_ENTITY.get(),
                (machine, side) -> machine.getItemHandler());
    }

    // ---- which animals give milk, and what

    /** Whether a Milking Machine milks animals of {@code animal}'s kind. */
    public static boolean isMilkable(Animal animal) {
        return animal.getType().is(MILKS) || SheepMilking.isDairy(animal);
    }

    /** Whether a Milking Machine could milk {@code animal} now: a grown, healthy one of a kind it milks, with milk to give. */
    public static boolean canMilk(Animal animal) {
        return animal.isAlive() && !animal.isBaby() && isMilkable(animal) && !AnimalCare.refusesMilk(animal) && hasMilk(animal);
    }

    /** Whether {@code animal} has milk for a machine: a goat once its milk is back, a cow once she's rested. */
    public static boolean hasMilk(Animal animal) {
        if (animal instanceof Goat goat) {
            return GoatMilking.hasMilk(goat);
        }
        if (animal instanceof Camel camel) {
            return Camels.hasMilk(camel);
        }
        if (animal instanceof Sheep sheep) {
            return SheepMilking.hasMilk(sheep);
        }
        return ticksUntilMilk(animal) <= 0;
    }

    /** Ticks until a machine can milk {@code animal} again, or 0 if it can now. */
    public static long ticksUntilMilk(Animal animal) {
        if (animal instanceof Goat goat) {
            return GoatMilking.hasMilk(goat) ? 0L : GoatMilking.ticksUntilMilk(goat);
        }
        if (animal instanceof Camel camel) {
            return Camels.hasMilk(camel) ? 0L : Camels.ticksUntilMilk(camel);
        }
        if (animal instanceof Sheep sheep) {
            return SheepMilking.hasMilk(sheep) ? 0L : SheepMilking.ticksUntilMilk(sheep);
        }
        long back = animal.getData(COW_MILK_BACK);
        return back == 0L ? 0L : Math.max(0L, back - animal.level().getGameTime());
    }

    /** Whether {@code animal} is a cow resting after the machine milked her, which grazing ends. */
    public static boolean isResting(Animal animal) {
        return !(animal instanceof Goat) && !(animal instanceof Camel) && !(animal instanceof Sheep) && animal.hasData(COW_MILK_BACK)
                && ticksUntilMilk(animal) > 0;
    }

    /**
     * Marks {@code animal} as milked by a machine: a goat until its milk is back, a cow for {@code cowMilkRestTime} (a
     * Holstein half as long).
     */
    public static void rest(Animal animal) {
        if (animal instanceof Goat goat) {
            GoatMilking.milk(goat);
            return;
        }
        if (animal instanceof Camel camel) {
            Camels.milk(camel);
            return;
        }
        if (animal instanceof Sheep sheep) {
            SheepMilking.milk(sheep);
            return;
        }
        int rest = Breeds.milkRestTime(animal, Config.COW_MILK_REST_TIME.get());
        if (rest > 0) {
            animal.setData(COW_MILK_BACK, animal.level().getGameTime() + rest);
        }
    }

    /** Ends a cow's rest, as grazing does. (A goat's milk comes back through {@link GoatMilking#refill}.) */
    public static void refill(Animal animal) {
        animal.removeData(COW_MILK_BACK);
    }

    /**
     * The milk {@code animal} gives into a bucket ({@code bottles} 0) or into {@code bottles} glass bottles (at most
     * {@value #BOTTLES_PER_BUCKET}): goat milk from a goat, buffalo milk from a water buffalo, yak milk from a yak, milk from the
     * rest; camel milk from a camel, reindeer milk from a reindeer; silver or gold when it's happy.
     */
    public static ItemStack milkFrom(Animal animal, int bottles) {
        boolean goat = animal instanceof Goat;
        boolean buffalo = animal instanceof WaterBuffaloEntity;
        ItemStack milk;
        if (bottles <= 0) {
            milk = goat ? new ItemStack(Dairy.GOAT_MILK_BUCKET.get())
                    : animal instanceof Sheep ? new ItemStack(DairySheep.SHEEP_MILK_BUCKET.get())
                    : WaterBuffaloes.milkBucketFor(animal);
        } else {
            Item bottle = goat ? GOAT_MILK_BOTTLE.get() : buffalo ? WaterBuffaloes.BUFFALO_MILK_BOTTLE.get()
                    : animal instanceof Sheep ? DairySheep.SHEEP_MILK_BOTTLE.get()
                    : animal instanceof YakEntity ? Yaks.YAK_MILK_BOTTLE.get()
                    : animal instanceof Camel ? Camels.CAMEL_MILK_BOTTLE.get()
                    : animal instanceof io.github.reiko45.reikosfarming.reindeer.ReindeerEntity
                            ? io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_MILK_BOTTLE.get()
                    : MILK_BOTTLE.get();
            milk = new ItemStack(bottle, Math.min(bottles, BOTTLES_PER_BUCKET));
        }
        return AnimalCare.milkFrom(animal, milk);
    }

    /** The sound of milking {@code animal}. */
    public static SoundEvent milkingSound(Animal animal) {
        if (animal instanceof Goat goat) {
            return goat.isScreamingGoat() ? SoundEvents.GOAT_SCREAMING_MILK : SoundEvents.GOAT_MILK;
        }
        return SoundEvents.COW_MILK;
    }
}
