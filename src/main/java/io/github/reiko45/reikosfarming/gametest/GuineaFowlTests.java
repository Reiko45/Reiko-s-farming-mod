package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.coop.NestingBoxBlockEntity;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.guinea.GuineaForageGoal;
import io.github.reiko45.reikosfarming.guinea.GuineaFowl;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
import io.github.reiko45.reikosfarming.guinea.GuineaRoostGoal;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for guinea fowl: raising the alarm at monsters and foxes (the flock joining in, the intruder glowing), telling players
 * at night what's coming and from which way, ticks on livestock in long grass (and what they do to an animal's mood and health),
 * guinea fowl pecking ticks off animals and bugs off crops, a brush combing ticks out, eggs, roasts and roosting.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GuineaFowlTests {
    private static final BlockPos GUINEA = new BlockPos(1, 1, 1);

    private GuineaFowlTests() {
    }

    private static GuineaFowlEntity guinea(GameTestHelper helper, BlockPos pos) {
        return helper.spawnWithNoFreeWill(GuineaFowl.ENTITY.get(), pos);
    }

    // ---- keeping watch

    @GameTest(template = "empty")
    public static void guineaFowlRaiseTheAlarmAtAZombieAndTheFlockJoinsIn(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 1, 3));
        GuineaFowlEntity caller = guinea(helper, GUINEA);
        GuineaFowlEntity other = guinea(helper, new BlockPos(3, 1, 1));
        GuineaFowlEntity keet = guinea(helper, new BlockPos(1, 1, 3));
        keet.setAge(-24000);
        long now = level.getGameTime();

        helper.assertTrue(caller.keepWatch() == zombie, "a guinea fowl that sees a zombie calls the alarm");
        helper.assertTrue(caller.lastAlarm() == now && zombie.hasEffect(MobEffects.GLOWING),
                "it calls now, and the zombie glows so it can be seen");
        helper.assertTrue(other.lastAlarm() == now && other.alarmedBy() == zombie, "the rest of the flock takes up the call");
        helper.assertTrue(keet.keepWatch() == null && keet.lastAlarm() != now, "a keet doesn't keep watch");
        helper.assertTrue(caller.keepWatch() == null && caller.alarmedBy() == zombie,
                "it doesn't call again straight away, but it keeps an eye on the zombie");
        boolean was = Config.GUINEA_ALARM.get();
        try {
            Config.GUINEA_ALARM.set(false);
            helper.assertTrue(other.keepWatch() == null, "with guineaAlarm off they never call");
        } finally {
            Config.GUINEA_ALARM.set(was);
        }
        helper.assertTrue(caller.watchRadius() == GuineaFowl.alarmRadius(), "on the ground it watches guineaAlarmRadius blocks round");
        caller.setRoosting(true);
        helper.assertTrue(caller.watchRadius() > GuineaFowl.alarmRadius(), "and further from up on its roost");
        zombie.discard();
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theyCallAtMonstersAndFoxesButNotAtPetsOrPeople(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(GuineaFowl.isIntruderKind(EntityType.ZOMBIE.create(level)), "a zombie is trouble");
        helper.assertTrue(GuineaFowl.isIntruderKind(EntityType.CREEPER.create(level)), "so is a creeper");
        helper.assertTrue(GuineaFowl.isIntruderKind(EntityType.FOX.create(level)), "and a fox after the hens");
        Wolf wolf = EntityType.WOLF.create(level);
        helper.assertTrue(wolf != null && GuineaFowl.isIntruderKind(wolf), "and a wild wolf");
        wolf.setTame(true, false);
        helper.assertFalse(GuineaFowl.isIntruderKind(wolf), "but not somebody's dog");
        helper.assertFalse(GuineaFowl.isIntruderKind(EntityType.COW.create(level)), "nor a cow");
        helper.assertFalse(GuineaFowl.isIntruderKind(GuineaFowl.ENTITY.get().create(level)), "nor another guinea fowl");
        helper.assertFalse(GuineaFowl.isIntruderKind(helper.makeMockPlayer(GameType.SURVIVAL)), "nor a player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void atNightTheAlarmTellsPlayersWhatsComingAndFromWhere(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long time = level.getDayTime();
        try {
            level.setDayTime(18000L);
            helper.assertTrue(GuineaFowl.isNight(level), "midnight is night");
            level.setDayTime(6000L);
            helper.assertFalse(GuineaFowl.isNight(level), "noon isn't");
        } finally {
            level.setDayTime(time);
        }
        helper.assertTrue(GuineaFowl.compass(0, -1).equals("north") && GuineaFowl.compass(1, 0).equals("east")
                && GuineaFowl.compass(0, 1).equals("south") && GuineaFowl.compass(-1, 0).equals("west")
                && GuineaFowl.compass(1, -1).equals("north_east") && GuineaFowl.compass(1, 1).equals("south_east")
                && GuineaFowl.compass(-1, 1).equals("south_west") && GuineaFowl.compass(-1, -1).equals("north_west"),
                "the eight compass points, north being -z");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(100.0, 64.0, 100.0);
        Zombie zombie = EntityType.ZOMBIE.create(level);
        helper.assertTrue(zombie != null, "a zombie can be made");
        zombie.moveTo(110.0, 64.0, 90.0);
        Component warning = GuineaFowl.warning(player, zombie);
        helper.assertTrue(warning.getContents() instanceof TranslatableContents alarm
                && alarm.getKey().equals("entity.reikosfarming.guinea_fowl.alarm")
                && alarm.getArgs().length == 3 && Integer.valueOf(14).equals(alarm.getArgs()[1])
                && alarm.getArgs()[2] instanceof Component direction
                && direction.getContents() instanceof TranslatableContents point
                && point.getKey().equals("direction.reikosfarming.north_east"),
                "a zombie 10 east and 10 north is 14 blocks north-east, got " + warning);
        zombie.moveTo(100.5, 64.0, 100.5);
        helper.assertTrue(GuineaFowl.warning(player, zombie).getContents() instanceof TranslatableContents here
                && here.getKey().equals("entity.reikosfarming.guinea_fowl.alarm_here"), "one right by you is 'right here'");
        helper.succeed();
    }

    // ---- ticks

    @GameTest(template = "empty")
    public static void livestockPickUpTicksInLongGrassUnlessGuineaFowlAreAbout(GameTestHelper helper) {
        if (!Ticks.enabled()) {
            helper.succeed(); // animal care or ticks are off in this world
            return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos grass = new BlockPos(1, 1, 3);
        helper.setBlock(grass.below(), Blocks.GRASS_BLOCK);
        helper.setBlock(grass, Blocks.SHORT_GRASS);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, grass);
        AnimalCare.setFullness(cow, 100.0F);
        helper.assertTrue(Ticks.inTickGrass(cow), "the cow is standing in long grass");
        helper.assertFalse(Ticks.getsTicks(GuineaFowl.ENTITY.get().create(level)), "guinea fowl don't get ticks");
        double chance = Config.TICK_CHANCE.get();
        int radius = Config.GUINEA_FORAGE_RADIUS.get();
        try {
            Config.TICK_CHANCE.set(1.0);
            Config.GUINEA_FORAGE_RADIUS.set(2); // so guinea fowl in other tests nearby don't count
            ColdFrameTests.withBiome(helper, Biomes.SNOWY_PLAINS, () -> {
                Ticks.checkOn(level, cow);
                helper.assertFalse(Ticks.hasTicks(cow), "no ticks where it's cold enough to snow");
            });
            ColdFrameTests.withBiome(helper, Biomes.PLAINS, () -> {
                float calm = AnimalCare.moodTarget(level, cow);
                Ticks.checkOn(level, cow);
                helper.assertTrue(Ticks.hasTicks(cow), "a cow in long grass on the plains picks up ticks");
                helper.assertTrue(AnimalCare.moodTarget(level, cow) < calm, "ticks make it unhappy");
                helper.assertTrue(Ticks.sicknessFactor(cow) == Ticks.SICKNESS, "and twice as likely to fall sick");
                helper.assertTrue(AnimalCare.reasons(cow).stream().anyMatch(reason -> key(reason).equals("care.reikosfarming.reason.ticks")),
                        "its status says it has ticks");

                // Ticks drop off by themselves after tickStayTime.
                cow.setData(Ticks.TICKS, level.getGameTime() - Config.TICK_STAY_TIME.get());
                Ticks.checkOn(level, cow);
                helper.assertFalse(Ticks.hasTicks(cow), "the ticks drop off after a while");

                // With a guinea fowl about, none get on.
                guinea(helper, new BlockPos(3, 1, 3));
                helper.assertTrue(Ticks.guarded(level, cow.blockPosition()), "a guinea fowl close by keeps the ticks down");
                Ticks.checkOn(level, cow);
                helper.assertFalse(Ticks.hasTicks(cow), "so the cow picks none up");
            });
        } finally {
            Config.TICK_CHANCE.set(chance);
            Config.GUINEA_FORAGE_RADIUS.set(radius);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void guineaFowlPeckTicksOffAnimalsAndBugsOffCrops(GameTestHelper helper) {
        if (!Ticks.enabled()) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        GuineaFowlEntity guinea = guinea(helper, new BlockPos(2, 1, 2));
        AnimalCare.setFullness(guinea, 50.0F);
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(3, 1, 3));
        helper.assertTrue(Ticks.infest(cow) && Ticks.hasTicks(cow), "the cow has ticks");
        GuineaForageGoal forage = new GuineaForageGoal(guinea);
        helper.assertTrue(forage.findSomething(level) && forage.target() == cow, "the guinea fowl goes for the ticky cow");
        forage.pickTicks(level, cow);
        helper.assertFalse(Ticks.hasTicks(cow), "and pecks its ticks off");
        helper.assertTrue(AnimalCare.state(guinea).fullness() > 50.0F, "which is a snack for the guinea fowl");

        if (CropDiseases.enabled()) {
            BlockPos crop = new BlockPos(1, 1, 3);
            helper.setBlock(crop.below(), Blocks.FARMLAND);
            helper.setBlock(crop, ((CropBlock) Blocks.WHEAT).getStateForAge(5));
            BlockPos at = helper.absolutePos(crop);
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "the wheat gets bugs");
            helper.assertTrue(forage.findSomething(level) && at.equals(forage.target()), "the guinea fowl goes for the buggy wheat");
            forage.eatBugs(level, at);
            helper.assertTrue(CropDiseases.getAffliction(level, at) != Affliction.PESTS, "and eats the bugs");
        }
        helper.assertFalse(forage.findSomething(level) && forage.target() == cow, "a clean cow is left be");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aGroomingBrushCombsTicksOutEvenOnABrushedAnimal(GameTestHelper helper) {
        if (!Ticks.enabled()) {
            helper.succeed();
            return;
        }
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
        Ticks.infest(cow);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(!Ticks.hasTicks(cow) && AnimalCare.brushedToday(cow), "brushing a ticky cow combs the ticks out");
        int worn = player.getMainHandItem().getDamageValue();
        Ticks.infest(cow);
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(!Ticks.hasTicks(cow) && player.getMainHandItem().getDamageValue() == worn + 1,
                "a cow brushed a moment ago still has its ticks combed out, got damage " + player.getMainHandItem().getDamageValue());
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getDamageValue() == worn + 1, "but with no ticks it doesn't need the brush again");
        cleanUp(helper);
    }

    // ---- eggs, meat and roosting

    @GameTest(template = "empty", skyAccess = true)
    public static void guineaEggsHatchAndTheMeatRoasts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack egg = new ItemStack(GuineaFowl.GUINEA_EGG.get());
        helper.assertTrue(ChickenCoop.hatchesInto(egg) == GuineaFowl.ENTITY.get(), "a guinea egg hatches into a guinea fowl");
        helper.assertTrue(egg.is(Tags.Items.EGGS), "and is an egg to recipes");
        ItemStack raw = new ItemStack(GuineaFowl.RAW_GUINEA_FOWL.get());
        var roast = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(raw), level);
        helper.assertTrue(roast.isPresent() && roast.get().value().getResultItem(level.registryAccess()).is(GuineaFowl.ROAST_GUINEA_FOWL.get()),
                "raw guinea fowl roasts in a furnace");
        GuineaFowlEntity guinea = guinea(helper, GUINEA);
        helper.assertTrue(guinea.isFood(new ItemStack(Items.WHEAT_SEEDS)) && !guinea.isFood(new ItemStack(Items.WHEAT)),
                "guinea fowl eat seeds");

        // The plumage is kept through a save, and keets take after a parent.
        guinea.setVariant(GuineaFowlEntity.Variant.ROYAL_PURPLE);
        CompoundTag saved = guinea.saveWithoutId(new CompoundTag());
        GuineaFowlEntity loaded = GuineaFowl.ENTITY.get().create(level);
        helper.assertTrue(loaded != null, "a guinea fowl can be made");
        loaded.load(saved);
        helper.assertTrue(loaded.getVariant() == GuineaFowlEntity.Variant.ROYAL_PURPLE, "the plumage is kept");
        GuineaFowlEntity mate = guinea(helper, new BlockPos(3, 1, 1));
        mate.setVariant(GuineaFowlEntity.Variant.ROYAL_PURPLE);
        for (int i = 0; i < 8; i++) {
            GuineaFowlEntity keet = (GuineaFowlEntity) guinea.getBreedOffspring(level, mate);
            helper.assertTrue(keet != null && keet.getVariant() == GuineaFowlEntity.Variant.ROYAL_PURPLE,
                    "two royal purple guinea fowl have royal purple keets");
        }

        // At dusk they fly up onto a fence to roost, if there's room on top.
        BlockPos fence = new BlockPos(3, 1, 3);
        helper.setBlock(fence, Blocks.OAK_FENCE);
        GuineaRoostGoal roost = new GuineaRoostGoal(guinea);
        GuineaRoostGoal.Perch perch = roost.findPerch(level, guinea.blockPosition());
        helper.assertTrue(perch != null && perch.perch().equals(helper.absolutePos(fence))
                && perch.lift() >= GuineaRoostGoal.MIN_LIFT && perch.lift() <= GuineaRoostGoal.MAX_LIFT,
                "a guinea fowl finds the fence to roost on, got " + perch);
        helper.setBlock(fence.above(), Blocks.STONE);
        GuineaRoostGoal.Perch blocked = roost.findPerch(level, guinea.blockPosition());
        helper.assertTrue(blocked == null || !blocked.perch().equals(helper.absolutePos(fence)), "not with a block on top of it");
        helper.setBlock(fence.above(), Blocks.AIR);
        helper.setBlock(fence, Blocks.AIR);
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aGuineaHenLaysInTheNestingBox(GameTestHelper helper) {
        BlockPos boxPos = new BlockPos(3, 1, 3);
        helper.setBlock(boxPos, ChickenCoop.NESTING_BOX.get());
        NestingBoxBlockEntity box = helper.getBlockEntity(boxPos);
        GuineaFowlEntity guinea = helper.spawn(GuineaFowl.ENTITY.get(), GUINEA);
        guinea.eggTime = 1;
        helper.succeedWhen(() -> {
            helper.assertTrue(box.eggCount() >= 1, "the guinea hen's egg should be in the Nesting Box");
            helper.assertTrue(box.contents().stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> stack.is(GuineaFowl.GUINEA_EGG.get())),
                    "it should be a guinea egg");
            AABB bounds = helper.getBounds();
            helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
            helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        });
    }

    // --- Helpers

    private static String key(Component component) {
        return component.getContents() instanceof TranslatableContents translatable ? translatable.getKey() : "";
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        List<Mob> mobs = helper.getLevel().getEntitiesOfClass(Mob.class, bounds);
        mobs.forEach(Mob::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds.inflate(2)).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
