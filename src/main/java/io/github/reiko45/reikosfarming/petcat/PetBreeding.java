package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.WolfVariant;
import net.minecraft.world.entity.animal.WolfVariants;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;

/**
 * Where pet breeds come from, since none of them lives in the wild:
 *
 * <ul>
 *   <li>A puppy of two tame wolves is a pet breed {@code petBreedChance} of the time, and so is a kitten of two tame cats. Which
 *       breed goes by the coat of one of its parents ({@link #DOGS_OF}, {@link #CATS_OF}): snowy wolves have huskies, spotted ones
 *       Dalmatians, and so on. One in {@value #THROWBACK} of them is a surprise, and could be any breed.</li>
 *   <li>A wandering trader sometimes sells a puppy or a kitten in a Wicker Carrier ({@code tradersSellPets}). Let out, it's yours.</li>
 *   <li>Two of a breed have more of the same; of two breeds, each puppy or kitten takes after one parent.</li>
 * </ul>
 */
public final class PetBreeding {
    /** One in this many of the pet breeds born has nothing to do with its parents' coats. */
    public static final int THROWBACK = 4;
    /** What a puppy or a kitten costs at the wandering trader's, in emeralds. */
    public static final int PRICE = 12;

    /** The breeds each colour of wolf has among its puppies. */
    public static final Map<ResourceKey<WolfVariant>, List<Supplier<? extends EntityType<? extends PetDogEntity>>>> DOGS_OF = Map.of(
            WolfVariants.SNOWY, List.of(PetDogs.HUSKY),
            WolfVariants.ASHEN, List.of(PetDogs.HUSKY, PetDogs.SAINT_BERNARD),
            WolfVariants.SPOTTED, List.of(PetDogs.DALMATIAN),
            WolfVariants.CHESTNUT, List.of(PetDogs.GOLDEN_RETRIEVER),
            WolfVariants.WOODS, List.of(PetDogs.GERMAN_SHEPHERD),
            WolfVariants.RUSTY, List.of(PetDogs.DACHSHUND),
            WolfVariants.BLACK, List.of(PetDogs.POODLE),
            WolfVariants.STRIPED, List.of(PetDogs.PUG),
            WolfVariants.PALE, List.of(PetDogs.SAINT_BERNARD, PetDogs.GOLDEN_RETRIEVER));
    /** The breeds each colour of cat has among its kittens. */
    public static final Map<ResourceKey<CatVariant>, List<Supplier<? extends EntityType<? extends PetCatEntity>>>> CATS_OF = Map.ofEntries(
            Map.entry(CatVariant.TABBY, List.of(PetCats.MAINE_COON)),
            Map.entry(CatVariant.CALICO, List.of(PetCats.MAINE_COON, PetCats.SCOTTISH_FOLD)),
            Map.entry(CatVariant.SIAMESE, List.of(PetCats.SIAMESE)),
            Map.entry(CatVariant.RAGDOLL, List.of(PetCats.SIAMESE, PetCats.PERSIAN)),
            Map.entry(CatVariant.PERSIAN, List.of(PetCats.PERSIAN)),
            Map.entry(CatVariant.BRITISH_SHORTHAIR, List.of(PetCats.SCOTTISH_FOLD)),
            Map.entry(CatVariant.JELLIE, List.of(PetCats.SCOTTISH_FOLD)),
            Map.entry(CatVariant.RED, List.of(PetCats.BENGAL)),
            Map.entry(CatVariant.WHITE, List.of(PetCats.SPHYNX)),
            Map.entry(CatVariant.BLACK, List.of(PetCats.BENGAL, PetCats.SPHYNX)),
            Map.entry(CatVariant.ALL_BLACK, List.of(PetCats.SPHYNX)));

    private PetBreeding() {
    }

    // --- Settings

    public static double petBreedChance() {
        return Config.SPEC.isLoaded() ? Config.PET_BREED_CHANCE.get() : Config.PET_BREED_CHANCE.getDefault();
    }

    public static boolean tradersSellPets() {
        return Config.SPEC.isLoaded() ? Config.TRADERS_SELL_PETS.get() : Config.TRADERS_SELL_PETS.getDefault();
    }

    // --- Born

    /** The breed a pet puppy of a wolf with {@code coat} is. */
    public static EntityType<? extends PetDogEntity> dogOf(Holder<WolfVariant> coat, RandomSource random) {
        List<? extends Supplier<? extends EntityType<? extends PetDogEntity>>> breeds = coat.unwrapKey().map(DOGS_OF::get).orElse(null);
        return pick(breeds == null || random.nextInt(THROWBACK) == 0 ? PetDogs.BREEDS : breeds, random);
    }

    /** The breed a pet kitten of a cat with {@code coat} is. */
    public static EntityType<? extends PetCatEntity> catOf(Holder<CatVariant> coat, RandomSource random) {
        List<? extends Supplier<? extends EntityType<? extends PetCatEntity>>> breeds = coat.unwrapKey().map(CATS_OF::get).orElse(null);
        return pick(breeds == null || random.nextInt(THROWBACK) == 0 ? PetCats.BREEDS : breeds, random);
    }

    private static <T extends Mob> EntityType<? extends T> pick(List<? extends Supplier<? extends EntityType<? extends T>>> breeds, RandomSource random) {
        return breeds.get(random.nextInt(breeds.size())).get();
    }

    /** A puppy of a pet breed for {@code mother} and {@code father}: tame, and theirs who the mother belongs to. */
    @Nullable
    public static PetDogEntity puppyOf(ServerLevel level, Wolf mother, Wolf father) {
        RandomSource random = level.getRandom();
        PetDogEntity puppy = dogOf((random.nextBoolean() ? mother : father).getVariant(), random).create(level);
        if (puppy != null) {
            puppy.setCoat(puppy.coats().get(random.nextInt(puppy.coats().size())));
            if (mother.isTame()) {
                puppy.setOwnerUUID(mother.getOwnerUUID());
                puppy.setTame(true, true);
                puppy.setCollarColor((random.nextBoolean() ? mother : father).getCollarColor());
                puppy.setMode(FarmDogEntity.Mode.FOLLOW);
            }
        }
        return puppy;
    }

    /** A kitten of a pet breed for {@code mother} and {@code father}: tame, and theirs who the mother belongs to. */
    @Nullable
    public static PetCatEntity kittenOf(ServerLevel level, Cat mother, Cat father) {
        RandomSource random = level.getRandom();
        PetCatEntity kitten = catOf((random.nextBoolean() ? mother : father).getVariant(), random).create(level);
        if (kitten != null) {
            kitten.setCoat(kitten.coats().get(random.nextInt(kitten.coats().size())));
            if (mother.isTame()) {
                PetCatEntity.giveHome(kitten, mother, (random.nextBoolean() ? mother : father).getCollarColor());
            }
        }
        return kitten;
    }

    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        AgeableMob child = event.getChild();
        if (event.isCanceled() || child == null || !(event.getParentA().level() instanceof ServerLevel level)) {
            return;
        }
        AgeableMob pet = null;
        // Plain wolves and cats only: two of a pet breed have more of the same.
        if (child.getType() == EntityType.WOLF && event.getParentA() instanceof Wolf mother && event.getParentB() instanceof Wolf father) {
            pet = level.getRandom().nextDouble() < petBreedChance() ? puppyOf(level, mother, father) : null;
        } else if (child.getType() == EntityType.CAT && event.getParentA() instanceof Cat mother && event.getParentB() instanceof Cat father
                && !(mother instanceof PetCatEntity) && !(father instanceof PetCatEntity)) {
            pet = level.getRandom().nextDouble() < petBreedChance() ? kittenOf(level, mother, father) : null;
        }
        if (pet != null) {
            event.setChild(pet);
        }
    }

    // --- Bought

    /** A puppy or kitten {@code player} bought from the wandering trader has been let out of its carrier: it's theirs. */
    public static void welcome(Entity bought, @Nullable Player player) {
        if (player != null && (bought instanceof PetDogEntity || bought instanceof PetCatEntity)) {
            TamableAnimal pet = (TamableAnimal) bought;
            pet.tame(player);
            if (pet instanceof PetDogEntity dog) {
                dog.setMode(FarmDogEntity.Mode.FOLLOW);
            }
            pet.level().broadcastEntityEvent(pet, (byte) 7); // hearts
        }
    }

    /** One of {@code breeds}, whichever it happens to have with it. */
    private static VillagerTrades.ItemListing sale(List<? extends Supplier<? extends EntityType<? extends Mob>>> breeds) {
        return (trader, random) -> tradersSellPets()
                ? new MerchantOffer(new ItemCost(Items.EMERALD, PRICE), WickerCarrierItem.holding(pick(breeds, random)), 1, 1, 0.0F) : null;
    }

    private static void onWandererTrades(WandererTradesEvent event) {
        event.getRareTrades().add(sale(PetDogs.BREEDS));
        event.getRareTrades().add(sale(PetCats.BREEDS));
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(PetBreeding::onBabySpawn);
        NeoForge.EVENT_BUS.addListener(PetBreeding::onWandererTrades);
    }
}
