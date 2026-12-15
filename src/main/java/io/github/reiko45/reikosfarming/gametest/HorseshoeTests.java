package io.github.reiko45.reikosfarming.gametest;

import com.reiko.cars.car.CarCondition;
import com.reiko.cars.car.CarEntity;
import com.reiko.cars.car.CarType;
import com.reiko.cars.registry.ModEntities;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.smithy.ForgedPart;
import io.github.reiko45.reikosfarming.smithy.ForgedParts;
import io.github.reiko45.reikosfarming.smithy.Horseshoes;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for what the Blacksmith's Forge makes to put on: horseshoes for horses, and forged parts for a Farm Tractor. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HorseshoeTests {
    private static final BlockPos HORSE = new BlockPos(2, 1, 2);
    private static final double NEAR = 1.0E-4;

    private HorseshoeTests() {
    }

    // ---- horseshoes

    @GameTest(template = "empty")
    public static void shodHorsesRunFaster(GameTestHelper helper) {
        Horse horse = horse(helper, true);
        double base = horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        Player player = holding(helper, new ItemStack(Smithy.IRON_HORSESHOES.get(), 2));

        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "shoeing the horse should use a set of horseshoes");
        helper.assertTrue(Horseshoes.shoesOn(horse) != null && Horseshoes.shoesOn(horse).kind() == Horseshoes.Kind.IRON, "it should wear iron shoes");
        helper.assertTrue(Math.abs(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) - base * 1.10) < NEAR, "iron shoes make it 10% faster");
        helper.assertFalse(horse.isVehicle(), "shoeing a horse doesn't get you on it");

        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "new shoes of the same kind shouldn't be swapped for another set");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Smithy.GOLDEN_HORSESHOES.get()));
        player.interactOn(horse, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "golden shoes can go on over iron ones");
        helper.assertTrue(Math.abs(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) - base * 1.20) < NEAR, "golden shoes make it 20% faster");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyTameHorsesAreShod(GameTestHelper helper) {
        Horse wild = horse(helper, false);
        Player player = holding(helper, new ItemStack(Smithy.STEEL_HORSESHOES.get()));
        player.interactOn(wild, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && Horseshoes.shoesOn(wild) == null, "a wild horse won't be shod");
        helper.assertTrue(Horseshoes.canBeShod(helper.spawnWithNoFreeWill(EntityType.DONKEY, HORSE)), "donkeys can be shod");
        helper.assertFalse(Horseshoes.canBeShod(helper.spawnWithNoFreeWill(EntityType.LLAMA, HORSE)), "llamas can't");
        helper.assertFalse(Horseshoes.canBeShod(helper.spawnWithNoFreeWill(EntityType.COW, HORSE)), "nor cows");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void horseshoesWearThroughAndComeOff(GameTestHelper helper) {
        Horse horse = horse(helper, true);
        double base = horse.getAttributeBaseValue(Attributes.MOVEMENT_SPEED);
        Player player = holding(helper, new ItemStack(Smithy.STEEL_HORSESHOES.get()));
        helper.assertTrue(Horseshoes.shoe(horse, player, Horseshoes.Kind.STEEL), "the horse should take steel shoes");

        helper.assertTrue(Horseshoes.wear(horse, Horseshoes.Kind.STEEL.life() / 2.0), "half worn, they stay on");
        helper.assertTrue(Horseshoes.shoesOn(horse).wearPercent() == 50, "and say they're half worn, not " + Horseshoes.shoesOn(horse).wearPercent());
        // They're kept with the horse when it's saved.
        CompoundTag saved = horse.saveWithoutId(new CompoundTag());
        Horse loaded = EntityType.HORSE.create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(Horseshoes.shoesOn(loaded) != null && Horseshoes.shoesOn(loaded).wearPercent() == 50, "a saved horse keeps its shoes");

        helper.assertFalse(Horseshoes.wear(horse, Horseshoes.Kind.STEEL.life() / 2.0 + 1.0), "worn through, they come off");
        helper.assertTrue(Horseshoes.shoesOn(horse) == null, "the horse should have no shoes left");
        helper.assertTrue(Math.abs(horse.getAttributeValue(Attributes.MOVEMENT_SPEED) - base) < NEAR, "and its own speed back");
        helper.succeed();
    }

    // ---- forged tractor parts

    @GameTest(template = "empty")
    public static void forgedTiresHalveTheTireWear(GameTestHelper helper) {
        CarEntity tractor = tractor(helper);
        Player player = holding(helper, new ItemStack(Smithy.STEEL_BELTED_TIRES.get(), 2));
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1 && ForgedParts.has(tractor, ForgedPart.TIRES), "the tires should be fitted");
        helper.assertTrue(tractor.getPassengers().isEmpty(), "fitting them doesn't get you in");
        player.interactOn(tractor, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a tractor takes one set");

        // A spell of hard driving wears the tires and brakes a fifth each; the steel-belted tires take only half of theirs.
        tractor.setCondition(new CarCondition(1.0F, 1.0F, 0.8F, 0.8F, 1.0F));
        helper.runAfterDelay(2, () -> {
            CarCondition now = tractor.condition();
            helper.assertTrue(Math.abs(now.tires() - 0.9F) < NEAR, "the tires should wear half as much, to 0.9, not " + now.tires());
            helper.assertTrue(Math.abs(now.brakes() - 0.8F) < NEAR, "the brakes have no forged part, so wear as usual");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void forgedPartsOnlyFitFarmTractorsAndDropWhenItsBroken(GameTestHelper helper) {
        Player player = holding(helper, new ItemStack(Smithy.STEEL_GRILLE_GUARD.get()));
        CarEntity pickup = ModEntities.car(CarType.PICKUP_TRUCK).create(helper.getLevel());
        place(helper, pickup);
        helper.assertFalse(ForgedParts.fit(pickup, player, ForgedPart.BODY), "forged parts are for Farm Tractors");

        CarEntity tractor = tractor(helper);
        helper.assertTrue(ForgedParts.fit(tractor, player, ForgedPart.BODY) && ForgedParts.fit(tractor, player, ForgedPart.ENGINE),
                "a tractor should take a grille guard and a crankshaft");
        helper.assertTrue(ForgedParts.fitted(tractor).size() == 2, "it should have both");
        tractor.kill();
        AABB around = new AABB(helper.absolutePos(HORSE)).inflate(4.0);
        int guards = drops(helper, around, Smithy.STEEL_GRILLE_GUARD.get().getDefaultInstance());
        int cranks = drops(helper, around, Smithy.FORGED_CRANKSHAFT.get().getDefaultInstance());
        helper.assertTrue(guards == 1 && cranks == 1, "a wrecked tractor should drop its forged parts, not " + guards + " and " + cranks);
        helper.succeed();
    }

    // ---- helpers

    private static Horse horse(GameTestHelper helper, boolean tamed) {
        Horse horse = helper.spawnWithNoFreeWill(EntityType.HORSE, HORSE);
        horse.setTamed(tamed);
        return horse;
    }

    private static Player holding(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static CarEntity tractor(GameTestHelper helper) {
        CarEntity tractor = ModEntities.car(CarType.FARM_TRACTOR).create(helper.getLevel());
        place(helper, tractor);
        return tractor;
    }

    private static void place(GameTestHelper helper, CarEntity car) {
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(HORSE));
        car.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(car);
    }

    private static int drops(GameTestHelper helper, AABB area, ItemStack kind) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area, item -> ItemStack.isSameItem(item.getItem(), kind)).stream()
                .mapToInt(item -> item.getItem().getCount()).sum();
    }
}
