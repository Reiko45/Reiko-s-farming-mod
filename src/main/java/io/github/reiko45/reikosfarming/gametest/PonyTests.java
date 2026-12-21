package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.pony.Ponies;
import io.github.reiko45.reikosfarming.pony.PonyCartEntity;
import io.github.reiko45.reikosfarming.pony.PonyEntity;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import io.github.reiko45.reikosfarming.stable.Stables;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Markings;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for ponies and the Pony Cart: pony breeds and their builds and coats, a Shetland too small to ride but won over by hand,
 * hitching a led pony into a cart and driving it, a Shetland pulling faster, and the cart keeping its load.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PonyTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private PonyTests() {
    }

    // --- Breeds

    @GameTest(template = "empty")
    public static void poniesAreAlwaysOfAPonyBreedEachWithItsBuildAndCoats(GameTestHelper helper) {
        for (int i = 0; i < 40; i++) {
            AnimalBreed rolled = Breeds.roll(AnimalBreed.Kind.PONY, helper.getLevel().getRandom());
            helper.assertTrue(rolled.kind() == AnimalBreed.Kind.PONY, "a pony is always of a pony breed, got " + rolled);
        }
        PonyEntity fresh = helper.spawn(Ponies.PONY.get(), SPOT);
        helper.assertTrue(Breeds.breed(fresh).kind() == AnimalBreed.Kind.PONY, "even one added by the mod has a pony breed, got "
                + Breeds.breed(fresh));
        helper.assertFalse(Breeds.setBreed(fresh, AnimalBreed.CLYDESDALE), "a pony can't be a Clydesdale");

        PonyEntity shetland = pony(helper, AnimalBreed.SHETLAND);
        PonyEntity connemara = pony(helper, AnimalBreed.CONNEMARA);
        PonyEntity welsh = pony(helper, AnimalBreed.WELSH);
        helper.assertTrue(shetland.getScale() < welsh.getScale() && welsh.getScale() < connemara.getScale(),
                "a Shetland is the smallest pony and a Connemara the biggest: " + shetland.getScale() + ", " + welsh.getScale() + ", "
                        + connemara.getScale());
        helper.assertTrue(welsh.getAttributeValue(Attributes.JUMP_STRENGTH) > welsh.getAttributeBaseValue(Attributes.JUMP_STRENGTH),
                "a Welsh jumps higher");

        PonyEntity exmoor = pony(helper, AnimalBreed.EXMOOR);
        for (int i = 0; i < 30; i++) {
            exmoor.rollCoat(helper.getLevel().getRandom());
            helper.assertTrue(Set.of(Variant.BROWN, Variant.DARK_BROWN).contains(exmoor.getVariant())
                    && exmoor.getMarkings() == Markings.NONE, "an Exmoor is always bay, unmarked, got " + exmoor.getVariant());
        }
        // Its coat comes through a save.
        exmoor.setCoat(Variant.DARK_BROWN, Markings.NONE);
        CompoundTag saved = exmoor.saveWithoutId(new CompoundTag());
        PonyEntity loaded = Ponies.PONY.get().create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(loaded.getVariant() == Variant.DARK_BROWN && loaded.getMarkings() == Markings.NONE, "a pony keeps its coat");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void ponyFoalsTakeAfterTheirParentsAndPoniesOnlyBreedWithPonies(GameTestHelper helper) {
        PonyEntity mare = pony(helper, AnimalBreed.WELSH);
        PonyEntity stallion = pony(helper, AnimalBreed.WELSH);
        mare.setCoat(Variant.GRAY, Markings.WHITE);
        stallion.setCoat(Variant.CHESTNUT, Markings.NONE);
        int fromParents = 0;
        for (int i = 0; i < 30; i++) {
            PonyEntity foal = (PonyEntity) mare.getBreedOffspring(helper.getLevel(), stallion);
            helper.assertTrue(foal != null, "two ponies have a foal");
            if (foal.getVariant() == Variant.GRAY || foal.getVariant() == Variant.CHESTNUT) {
                fromParents++;
            }
        }
        helper.assertTrue(fromParents >= 20, "most foals take a parent's colour, got " + fromParents + " of 30");
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, SPOT);
        helper.assertFalse(mare.canMate(horse), "a pony doesn't breed with a horse");
        horse.discard();
        cleanUp(helper);
    }

    // --- Riding and taming

    @GameTest(template = "empty")
    public static void aShetlandIsTooSmallToRideButIsWonOverByHand(GameTestHelper helper) {
        PonyEntity shetland = pony(helper, AnimalBreed.SHETLAND);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertFalse(shetland.isTamed(), "a pony starts out wild");
        for (int i = 0; i < 100 && !shetland.isTamed(); i++) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
            shetland.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(shetland.isTamed(), "fed by hand often enough, a Shetland comes to trust you");
        helper.assertFalse(shetland.isSaddleable(), "a Shetland takes no saddle");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        shetland.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertFalse(player.isPassenger(), "nobody can ride a Shetland");

        PonyEntity welsh = pony(helper, AnimalBreed.WELSH);
        welsh.setTamed(true);
        helper.assertTrue(welsh.isSaddleable(), "a tame Welsh takes a saddle");
        helper.assertFalse(welsh.canUseSlot(net.minecraft.world.entity.EquipmentSlot.BODY), "horse armor is too big for a pony");
        cleanUp(helper);
    }

    // --- The cart

    @GameTest(template = "empty")
    public static void aPonyCartHitchesTheLedPonyAndGoes(GameTestHelper helper) {
        PonyCartEntity cart = cart(helper, new BlockPos(2, 1, 1));
        Player player = player(helper, new BlockPos(0, 1, 2));
        PonyEntity wild = pony(helper, AnimalBreed.WELSH);
        helper.assertTrue(cart.whyNot(wild) != null, "a wild pony won't go in the shafts");
        PonyEntity foal = pony(helper, AnimalBreed.WELSH);
        foal.setTamed(true);
        foal.setAge(-24000);
        helper.assertTrue(cart.whyNot(foal) != null, "nor will a foal");

        PonyEntity welsh = pony(helper, AnimalBreed.WELSH);
        welsh.setTamed(true);
        welsh.setLeashedTo(player, true);
        player.interactOn(cart, InteractionHand.MAIN_HAND);
        helper.assertTrue(welsh.isHitched() && cart.pony() == welsh && !welsh.isLeashed(), "the led pony goes in the shafts");
        helper.assertTrue(player.getInventory().countItem(Items.LEAD) == 1, "and the lead comes back");
        helper.assertTrue(Ponies.isPullingACart(welsh) && !Breeds.isDraft(welsh), "a Welsh in the shafts works hard");

        // Urged on, it runs at its top speed; steering turns it.
        double top = PonyCartEntity.topSpeed(welsh);
        helper.assertTrue(top > 0.0, "a pony pulls the cart");
        for (int tick = 0; tick < 60; tick++) {
            cart.drive(1.0F, 0.0F);
        }
        helper.assertTrue(Math.abs(cart.speed() - top) < 1.0E-6, "it runs at its pony's top speed, got " + cart.speed() + " for " + top);
        float yaw = cart.getYRot();
        cart.drive(1.0F, 1.0F);
        helper.assertTrue(cart.getYRot() != yaw, "steering turns it");

        // A sick pony won't pull.
        AnimalCare.setSick(welsh, true);
        helper.assertTrue(PonyCartEntity.topSpeed(welsh) == 0.0, "a sick pony doesn't pull");
        AnimalCare.cure(welsh);

        // A Shetland pulls a quarter faster than a pony as quick, and doesn't tire of it.
        PonyEntity shetland = pony(helper, AnimalBreed.SHETLAND);
        shetland.setTamed(true);
        double speed = welsh.getAttributeValue(Attributes.MOVEMENT_SPEED);
        shetland.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(speed - (shetland.getAttributeValue(Attributes.MOVEMENT_SPEED)
                - shetland.getAttributeBaseValue(Attributes.MOVEMENT_SPEED)));
        helper.assertTrue(Math.abs(PonyCartEntity.topSpeed(shetland) - top * (1.0 + Ponies.SHETLAND_CART_BOOST)) < 1.0E-6,
                "a Shetland pulls a quarter faster: " + PonyCartEntity.topSpeed(shetland) + " against " + top);
        helper.assertTrue(Breeds.isDraft(shetland), "and works without getting hungrier");

        // A lead takes it out of the shafts again.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        player.interactOn(cart, InteractionHand.MAIN_HAND);
        helper.assertTrue(!welsh.isHitched() && welsh.isLeashed() && welsh.getLeashHolder() == player, "a lead takes it out of the shafts");

        // A cart used on a tame pony is set down behind it with the pony in its shafts.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ponies.CART_ITEM.get()));
        shetland.setYBodyRot(0.0F);
        player.interactOn(shetland, InteractionHand.MAIN_HAND);
        helper.assertTrue(shetland.isHitched() && shetland.cart() != cart && player.getMainHandItem().isEmpty(),
                "a cart used on a pony is set down behind it, the pony in its shafts");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aPonyCartKeepsItsLoadThroughBeingPickedUpAndSaved(GameTestHelper helper) {
        PonyCartEntity cart = cart(helper, new BlockPos(2, 1, 1));
        Player player = player(helper, new BlockPos(0, 1, 0));
        cart.box().setItem(0, new ItemStack(Items.WHEAT, 32));
        cart.box().setItem(8, new ItemStack(Items.APPLE, 5));
        helper.assertFalse(PonyCartEntity.mayPlace(new ItemStack(Ponies.CART_ITEM.get())), "a cart won't go in a cart");
        CompoundTag saved = cart.saveWithoutId(new CompoundTag());
        PonyCartEntity loaded = Ponies.CART.get().create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(loaded.box().getItem(0).getCount() == 32 && loaded.box().getItem(8).is(Items.APPLE), "a saved cart keeps its load");

        player.getInventory().clearContent();
        cart.pickUp(player);
        helper.assertTrue(cart.isRemoved(), "it's picked up");
        ItemStack item = player.getInventory().items.stream().filter(stack -> stack.is(Ponies.CART_ITEM.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().count() == 2,
                "its item keeps its load, got " + item);
        PonyCartEntity again = cart(helper, new BlockPos(2, 1, 3));
        again.loadFromItem(item);
        helper.assertTrue(again.box().getItem(0).is(Items.WHEAT) && again.box().getItem(8).getCount() == 5, "set down again, it has its load");
        cleanUp(helper);
    }

    // --- Where they live, and how they're kept

    @GameTest(template = "empty")
    public static void poniesRunWildOnTheHillsAndAreKeptLikeHorses(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.MEADOW, Biomes.WINDSWEPT_HILLS)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), Ponies.PONY.get()), "ponies should run wild in " + key.location());
        }
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), Ponies.PONY.get()), "but not in the desert");
        EntityType<?> pony = Ponies.PONY.get();
        helper.assertTrue(pony.is(AnimalCare.CARED_FOR) && pony.is(Stables.STABLED) && pony.is(Smithy.SHOEABLE)
                && pony.is(Leatherwork.HARNESS_ANIMALS) && pony.is(Felting.SADDLE_PAD_ANIMALS), "a pony is cared for, stalled, shod, harnessed and padded");
        pony(helper, AnimalBreed.EXMOOR).kill();
        cleanUp(helper);
    }

    // --- Helpers

    private static PonyEntity pony(GameTestHelper helper, AnimalBreed breed) {
        PonyEntity pony = helper.spawn(Ponies.PONY.get(), SPOT);
        pony.setNoAi(true);
        Breeds.setBreed(pony, breed);
        return pony;
    }

    private static PonyCartEntity cart(GameTestHelper helper, BlockPos at) {
        PonyCartEntity cart = Ponies.CART.get().create(helper.getLevel());
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
        cart.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(cart);
        return cart;
    }

    private static Player player(GameTestHelper helper, BlockPos at) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(4.0);
        helper.getLevel().getEntitiesOfClass(PonyCartEntity.class, bounds).forEach(cart -> {
            cart.ejectPassengers();
            cart.discard();
        });
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
