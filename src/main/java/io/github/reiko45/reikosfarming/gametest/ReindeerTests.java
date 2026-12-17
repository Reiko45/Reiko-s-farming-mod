package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.reindeer.ReindeerEntity;
import io.github.reiko45.reikosfarming.reindeer.ReindeerSledEntity;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for reindeer: their rich milk, its butter, curds and Bread Cheese, antlers growing and shedding through the year, the
 * herd bolting together, the cold, and the Reindeer Sled: hitching the reindeer you lead (and taking them out), gliding over snow
 * and dragging over grass, and keeping its load and bells when it's picked up or saved.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ReindeerTests {
    private static final BlockPos ANIMAL = new BlockPos(2, 1, 2);

    private ReindeerTests() {
    }

    private static ReindeerEntity reindeer(GameTestHelper helper, BlockPos at, ReindeerEntity.Variant variant) {
        ReindeerEntity reindeer = helper.spawnWithNoFreeWill(Reindeer.ENTITY.get(), at);
        reindeer.setVariant(variant);
        return reindeer;
    }

    /** A sled in the middle of block {@code at} (relative), facing south (+z), the way its team stands. */
    private static ReindeerSledEntity sled(GameTestHelper helper, BlockPos at) {
        ReindeerSledEntity sled = Reindeer.SLED.get().create(helper.getLevel());
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
        sled.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        helper.getLevel().addFreshEntity(sled);
        return sled;
    }

    /** A mock player standing at {@code at} (relative), so the reindeer it leads are near it. */
    private static Player player(GameTestHelper helper, BlockPos at) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(Vec3.atBottomCenterOf(at));
        player.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        return player;
    }

    // ---- milk, butter and cheese

    @GameTest(template = "empty")
    public static void aReindeerGivesRichMilkForButterCurdsAndBreadCheese(GameTestHelper helper) {
        ReindeerEntity reindeer = reindeer(helper, ANIMAL, ReindeerEntity.Variant.BROWN);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BUCKET));
        player.interactOn(reindeer, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().is(Reindeer.REINDEER_MILK_BUCKET.get()),
                "a bucket on a reindeer fills with reindeer milk, got " + player.getMainHandItem());
        helper.assertTrue(MilkingParlor.milkFrom(reindeer, 0).is(Reindeer.REINDEER_MILK_BUCKET.get())
                && MilkingParlor.milkFrom(reindeer, 2).is(Reindeer.REINDEER_MILK_BOTTLE.get()), "the Milking Machine milks reindeer milk too");

        ItemStack bucket = new ItemStack(Reindeer.REINDEER_MILK_BUCKET.get());
        helper.assertTrue(bucket.is(Tags.Items.BUCKETS_MILK) && bucket.is(ModTags.Items.MILK) && bucket.is(Dairy.DAIRY_MILK),
                "reindeer milk works wherever milk does");
        // The richest milk: three butter to a bucket; cow's milk still churns into two.
        ServerLevel level = helper.getLevel();
        var butter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(bucket), level);
        var cowButter = level.getRecipeManager().getRecipeFor(Dairy.CHURNING_TYPE.get(), new SingleRecipeInput(new ItemStack(Items.MILK_BUCKET)), level);
        helper.assertTrue(butter.isPresent() && butter.get().value().result().getCount() == Reindeer.BUTTER_PER_BUCKET
                && butter.get().value().result().is(ModTags.Items.BUTTER),
                "a bucket of reindeer milk churns into 3 butter, got " + butter.map(r -> r.value().result()));
        helper.assertTrue(cowButter.isPresent() && cowButter.get().value().result().getCount() == 2, "a bucket of milk still churns into 2 butter");

        // Set with salt it makes curds (the bucket comes back), and the curds bake into Bread Cheese.
        CraftingInput input = CraftingInput.of(2, 1, List.of(bucket.copy(), new ItemStack(HerbPreserves.SALT.get())));
        var curds = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(curds.isPresent(), "a bucket of reindeer milk and salt make curds");
        ItemStack made = curds.get().value().assemble(input, level.registryAccess());
        helper.assertTrue(made.is(Reindeer.REINDEER_CURDS.get()) && made.getCount() == Reindeer.CURDS_PER_BUCKET,
                "two Reindeer Curds, got " + made);
        helper.assertTrue(curds.get().value().getRemainingItems(input).get(0).is(Items.BUCKET), "the bucket comes back");
        var baked = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(Reindeer.REINDEER_CURDS.get())), level);
        helper.assertTrue(baked.isPresent() && baked.get().value().getResultItem(level.registryAccess()).is(Reindeer.BREAD_CHEESE.get()),
                "curds bake into Bread Cheese");
        helper.assertTrue(new ItemStack(Reindeer.BREAD_CHEESE.get()).is(ModTags.Items.CHEESE), "Bread Cheese is cheese to recipes");
        cleanUp(helper);
    }

    // ---- antlers

    @GameTest(template = "empty")
    public static void reindeerGrowAntlersAndShedThemEachYear(GameTestHelper helper) {
        ReindeerEntity reindeer = reindeer(helper, ANIMAL, ReindeerEntity.Variant.GREY);
        reindeer.setAntlers(ReindeerEntity.Antlers.NONE);
        reindeer.nextAntlers();
        helper.assertTrue(reindeer.getAntlers() == ReindeerEntity.Antlers.VELVET, "bare antlers grow back in velvet");
        reindeer.nextAntlers();
        helper.assertTrue(reindeer.getAntlers() == ReindeerEntity.Antlers.HARD, "velvet hardens into bone");
        int shed = reindeer.nextAntlers();
        helper.assertTrue(reindeer.getAntlers() == ReindeerEntity.Antlers.NONE && shed == ReindeerEntity.ANTLERS_SHED,
                "and at the end of the year it sheds two");
        AABB around = new AABB(helper.absolutePos(ANIMAL)).inflate(3.0);
        int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, around, drop -> drop.getItem().is(Reindeer.REINDEER_ANTLER.get()))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
        helper.assertTrue(dropped == ReindeerEntity.ANTLERS_SHED, "two Reindeer Antlers fall, found " + dropped);

        // They go wherever Shed Antlers do: an antler cuts into Antler Handles.
        ItemStack antler = new ItemStack(Reindeer.REINDEER_ANTLER.get());
        helper.assertTrue(antler.is(Reindeer.ANTLERS) && new ItemStack(Deer.SHED_ANTLER.get()).is(Reindeer.ANTLERS), "both antlers are antlers");
        ServerLevel level = helper.getLevel();
        CraftingInput input = CraftingInput.of(1, 1, List.of(antler));
        var handles = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        helper.assertTrue(handles.isPresent() && handles.get().value().assemble(input, level.registryAccess()).is(Deer.ANTLER_HANDLE.get()),
                "a Reindeer Antler cuts into Antler Handles");

        // The year goes by on its own: hard antlers due now are shed within a tick or two.
        reindeer.setAntlers(ReindeerEntity.Antlers.HARD);
        reindeer.antlerTime = 1;
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(reindeer.getAntlers() == ReindeerEntity.Antlers.NONE && reindeer.antlerTime > 0,
                    "its antlers come off when their time's up, now " + reindeer.getAntlers());
            cleanUp(helper);
        });
    }

    // ---- the herd and the cold

    @GameTest(template = "empty")
    public static void hurtOneReindeerAndTheHerdBolts(GameTestHelper helper) {
        ReindeerEntity hurt = reindeer(helper, new BlockPos(1, 1, 1), ReindeerEntity.Variant.BROWN);
        ReindeerEntity second = reindeer(helper, new BlockPos(3, 1, 1), ReindeerEntity.Variant.BROWN);
        ReindeerEntity third = reindeer(helper, new BlockPos(3, 1, 3), ReindeerEntity.Variant.WHITE);
        // One in a sled's traces can't run off.
        ReindeerSledEntity sled = sled(helper, new BlockPos(1, 1, 0));
        ReindeerEntity hitched = reindeer(helper, new BlockPos(1, 1, 3), ReindeerEntity.Variant.GREY);
        helper.assertTrue(sled.hitch(hitched, null), "it hitches");
        Player player = player(helper, new BlockPos(0, 1, 4));
        int bolted = hurt.alarmHerd(player);
        helper.assertTrue(bolted >= 2, "the others near it bolt, got " + bolted);
        helper.assertTrue(second.getLastHurtByMob() == player && third.getLastHurtByMob() == player,
                "they run from whoever hurt it");
        helper.assertTrue(hitched.getLastHurtByMob() == null, "one hitched to a sled stays put");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void reindeerLoveTheColdAndWalkOnPowderSnow(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ReindeerEntity reindeer = reindeer(helper, ANIMAL, ReindeerEntity.Variant.BROWN);
        AnimalCare.setFullness(reindeer, 100.0F);
        helper.assertFalse(reindeer.canFreeze(), "a reindeer never freezes in powder snow");
        helper.assertTrue(reindeer.getType().is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS)
                && Reindeer.SLED.get().is(EntityTypeTags.POWDER_SNOW_WALKABLE_MOBS), "reindeer and sleds go over powder snow");
        float[] mood = new float[3];
        ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> mood[0] = AnimalCare.moodTarget(level, reindeer));
        ColdFrameTests.withBiome(helper, Biomes.SNOWY_TAIGA, () -> {
            helper.assertTrue(Yaks.climate(level, reindeer.blockPosition()) == Yaks.Climate.COLD, "snowy taiga is cold");
            mood[1] = AnimalCare.moodTarget(level, reindeer);
        });
        ColdFrameTests.withBiome(helper, Biomes.DESERT, () -> mood[2] = AnimalCare.moodTarget(level, reindeer));
        helper.assertTrue(mood[1] > mood[0] && mood[2] < mood[0], "happier in the snow and glummer in the desert than on the plains: "
                + Arrays.toString(mood));
        // A carrot from the hand is a treat, once a day.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CARROT, 2));
        player.interactOn(reindeer, InteractionHand.MAIN_HAND);
        helper.assertTrue(AnimalCare.hadATreatToday(reindeer) && player.getMainHandItem().getCount() == 1, "it takes a carrot as a treat");
        player.interactOn(reindeer, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "but only one a day");
        cleanUp(helper);
    }

    // ---- the sled

    @GameTest(template = "empty")
    public static void aSledHitchesTheReindeerYouLead(GameTestHelper helper) {
        ReindeerSledEntity sled = sled(helper, new BlockPos(2, 1, 0));
        Player player = player(helper, new BlockPos(0, 1, 2));
        ReindeerEntity left = reindeer(helper, new BlockPos(1, 1, 3), ReindeerEntity.Variant.BROWN);
        ReindeerEntity right = reindeer(helper, new BlockPos(3, 1, 3), ReindeerEntity.Variant.GREY);
        left.setLeashedTo(player, true);
        right.setLeashedTo(player, true);
        player.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.team().size() == 2 && left.isHitched() && right.isHitched(), "both led reindeer are hitched, got " + sled.team());
        helper.assertFalse(left.isLeashed() || right.isLeashed(), "they're off their leads");
        helper.assertTrue(player.getInventory().countItem(Items.LEAD) == 2, "and the leads come back");
        helper.assertTrue(sled.pullers() == 2 && sled.riders().isEmpty() && sled.getControllingPassenger() == null, "a pair, and no driver yet");

        // The traces are full; a calf can't pull at all.
        ReindeerEntity third = reindeer(helper, new BlockPos(2, 1, 4), ReindeerEntity.Variant.WHITE);
        helper.assertFalse(sled.hitch(third, player), "a sled takes a pair at most");
        ReindeerEntity calf = reindeer(helper, new BlockPos(0, 1, 4), ReindeerEntity.Variant.BROWN);
        calf.setAge(-24000);
        helper.assertFalse(ReindeerEntity.canPull(calf), "a calf is too young to pull");

        // A lead takes the last one hitched out again, onto the lead.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD));
        player.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.team().size() == 1 && !right.isHitched() && right.isLeashed() && right.getLeashHolder() == player,
                "a lead takes one out of the traces");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "on the lead in hand");

        // A sick reindeer stays in the traces but won't pull.
        AnimalCare.setSick(left, true);
        helper.assertTrue(sled.pullers() == 0, "a sick reindeer doesn't pull");
        AnimalCare.cure(left);

        // Right-clicking a free reindeer with a sled sets one down behind it and hitches it in.
        ItemStack another = new ItemStack(Reindeer.SLED_ITEM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, another);
        third.setYBodyRot(0.0F);
        player.interactOn(third, InteractionHand.MAIN_HAND);
        helper.assertTrue(third.isHitched() && third.sled() != sled && player.getMainHandItem().isEmpty(),
                "a sled used on a reindeer is set down behind it with the reindeer hitched");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aSledGlidesOverSnowAndDragsOverGrass(GameTestHelper helper) {
        double one = ReindeerSledEntity.topSpeed(1, true);
        helper.assertTrue(ReindeerSledEntity.topSpeed(2, true) > one && ReindeerSledEntity.topSpeed(1, false) < one
                && ReindeerSledEntity.topSpeed(0, true) == 0.0, "a pair pulls faster, it drags off snow, and nothing pulls nothing");
        helper.assertTrue(Math.abs(one * 20.0 - 7.0) < 1.0E-6, "seven blocks a second with one reindeer on snow, got " + one * 20.0);

        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), x < 2 ? Blocks.SNOW_BLOCK : Blocks.GRASS_BLOCK);
            }
        }
        ReindeerSledEntity onSnow = sled(helper, new BlockPos(0, 1, 0));
        ReindeerSledEntity onGrass = sled(helper, new BlockPos(3, 1, 0));
        helper.assertTrue(onSnow.onSnow() && !onGrass.onSnow(), "one's on snow, the other on grass");
        helper.assertTrue(onSnow.hitch(reindeer(helper, new BlockPos(0, 1, 2), ReindeerEntity.Variant.BROWN), null)
                && onGrass.hitch(reindeer(helper, new BlockPos(3, 1, 2), ReindeerEntity.Variant.BROWN), null), "they hitch");
        // Urged on for a few seconds, each runs at its top speed.
        for (int tick = 0; tick < 60; tick++) {
            onSnow.drive(1.0F, 0.0F);
            onGrass.drive(1.0F, 0.0F);
        }
        helper.assertTrue(Math.abs(onSnow.speed() - one) < 1.0E-6, "on snow it flies, got " + onSnow.speed());
        helper.assertTrue(Math.abs(onGrass.speed() - ReindeerSledEntity.topSpeed(1, false)) < 1.0E-6,
                "on grass it drags, got " + onGrass.speed());
        // Let go, it glides on over snow but soon stops on grass.
        for (int tick = 0; tick < 20; tick++) {
            onSnow.drive(0.0F, 0.0F);
            onGrass.drive(0.0F, 0.0F);
        }
        helper.assertTrue(onSnow.speed() > one * 0.7 && onGrass.speed() == 0.0, "it coasts over snow, not over grass: "
                + onSnow.speed() + " and " + onGrass.speed());
        // Steering turns it.
        float yaw = onSnow.getYRot();
        onSnow.drive(1.0F, 1.0F);
        helper.assertTrue(onSnow.getYRot() == yaw - ReindeerSledEntity.TURN, "steering left turns it left");
        // Nothing pulls a sled with no team.
        ReindeerSledEntity empty = sled(helper, new BlockPos(1, 1, 4));
        empty.drive(1.0F, 0.0F);
        helper.assertTrue(empty.speed() == 0.0, "a sled with no team stays put");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aSledKeepsItsLoadAndBellsThroughBeingPickedUpAndSaved(GameTestHelper helper) {
        ReindeerSledEntity sled = sled(helper, new BlockPos(2, 1, 1));
        Player player = player(helper, new BlockPos(0, 1, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Reindeer.SLEIGH_BELLS.get(), 2));
        player.interactOn(sled, InteractionHand.MAIN_HAND);
        helper.assertTrue(sled.hasBells() && player.getMainHandItem().getCount() == 1, "Sleigh Bells hang on it");
        sled.box().setItem(0, new ItemStack(Items.SPRUCE_LOG, 32));
        sled.box().setItem(17, new ItemStack(Reindeer.BREAD_CHEESE.get(), 5));
        helper.assertFalse(ReindeerSledEntity.mayPlace(new ItemStack(Reindeer.SLED_ITEM.get())), "a sled won't go in a sled");

        // Saved and loaded, it keeps its load and bells.
        CompoundTag saved = sled.saveWithoutId(new CompoundTag());
        ReindeerSledEntity loaded = Reindeer.SLED.get().create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(loaded.hasBells() && loaded.box().getItem(0).getCount() == 32
                && loaded.box().getItem(17).is(Reindeer.BREAD_CHEESE.get()), "a saved sled keeps its load and bells");

        // Picked up, its load stays in the item, and the bells come back.
        player.getInventory().clearContent();
        sled.pickUp(player);
        helper.assertTrue(sled.isRemoved(), "it's picked up");
        ItemStack item = player.getInventory().items.stream().filter(stack -> stack.is(Reindeer.SLED_ITEM.get())).findFirst().orElse(ItemStack.EMPTY);
        ItemContainerContents load = item.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(load.nonEmptyStream().count() == 2, "its item keeps its load, got " + item);
        helper.assertTrue(player.getInventory().countItem(Reindeer.SLEIGH_BELLS.get()) == 1, "and the bells come back");
        ReindeerSledEntity again = sled(helper, new BlockPos(2, 1, 3));
        again.loadFromItem(item);
        helper.assertTrue(again.box().getItem(0).is(Items.SPRUCE_LOG) && again.box().getItem(17).getCount() == 5,
                "set down again, it has its load");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aReindeerKeepsItsCoatAndAntlersThroughASave(GameTestHelper helper) {
        ReindeerEntity reindeer = reindeer(helper, ANIMAL, ReindeerEntity.Variant.WHITE);
        reindeer.setAntlers(ReindeerEntity.Antlers.VELVET);
        reindeer.antlerTime = 1234L;
        CompoundTag saved = reindeer.saveWithoutId(new CompoundTag());
        ReindeerEntity loaded = Reindeer.ENTITY.get().create(helper.getLevel());
        loaded.load(saved);
        helper.assertTrue(loaded.getVariant() == ReindeerEntity.Variant.WHITE && loaded.getAntlers() == ReindeerEntity.Antlers.VELVET
                && loaded.antlerTime == 1234L, "it keeps its coat and antlers");
        helper.assertTrue(reindeer.isFood(new ItemStack(Items.WHEAT)) && reindeer.isFood(new ItemStack(Items.GLOW_LICHEN))
                && !reindeer.isFood(new ItemStack(Items.CARROT)) && Reindeer.isTreat(new ItemStack(Items.CARROT)),
                "it eats wheat and lichen, and takes carrots as a treat");
        cleanUp(helper);
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(3.0);
        helper.getLevel().getEntitiesOfClass(ReindeerSledEntity.class, bounds).forEach(sled -> {
            sled.ejectPassengers();
            sled.discard();
        });
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
