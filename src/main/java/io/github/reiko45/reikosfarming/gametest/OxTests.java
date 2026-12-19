package io.github.reiko45.reikosfarming.gametest;

import static io.github.reiko45.reikosfarming.gametest.PlowTests.FIELD;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.herd.HerdBooks;
import io.github.reiko45.reikosfarming.herd.HerdTag;
import io.github.reiko45.reikosfarming.ox.OxEntity;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.pack.MillSweepBlockEntity;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.plough.HorseImplements;
import io.github.reiko45.reikosfarming.plough.HorsePloughEntity;
import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for oxen, on the plow's field (9 wide, 22 long), laid with grass. The ox has no mind of its own here: it's walked down
 * the field (+z) by moving it a quarter block a tick, as if it followed its lead. Facing down the field, a tool's right is -x.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OxTests {
    private static final double LINE_X = 4.5;
    private static final double STEP = 0.25;

    private OxTests() {
    }

    // ---- haltering and training

    @GameTest(template = FIELD)
    public static void anOxHalterTurnsACowCalfIntoAnOxCalfButNotAGrownCow(GameTestHelper helper) {
        lawn(helper);
        Player player = player(helper, 6.5);
        Cow calf = helper.spawn(EntityType.COW, new Vec3(LINE_X, 1.0, 4.5));
        calf.setAge(-12000);
        calf.setCustomName(Component.literal("Duke"));
        Breeds.setBreed(calf, AnimalBreed.HOLSTEIN);
        calf.setData(HerdBooks.HERD_TAG.get(), new HerdTag(7, 0xCC2222, Optional.empty()));
        UUID self = calf.getUUID();

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Oxen.OX_HALTER.get(), 2));
        player.interactOn(calf, InteractionHand.MAIN_HAND);
        helper.assertTrue(calf.isRemoved(), "the calf should be gone, an ox calf in its place");
        OxEntity ox = (OxEntity) helper.getLevel().getEntity(self);
        helper.assertTrue(ox != null, "the ox calf should keep the calf's very self (its UUID)");
        helper.assertTrue(ox.isBaby() && ox.getAge() <= -11990, "it should be just as young, got age " + ox.getAge());
        helper.assertTrue(ox.hasCustomName() && "Duke".equals(ox.getCustomName().getString()), "it should keep its name");
        helper.assertTrue(ox.getCoat() == OxEntity.Coat.PIED, "a Holstein calf makes a pied ox, got " + ox.getCoat());
        helper.assertTrue(ox.getData(HerdBooks.HERD_TAG.get()).number() == 7, "it should keep its ear tag");
        helper.assertTrue(ox.training() == 0 && !ox.isTrained(), "it starts out untrained");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the halter should be used up");

        Cow cow = helper.spawn(EntityType.COW, new Vec3(LINE_X, 1.0, 9.5));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertFalse(cow.isRemoved(), "a grown cow is too old to train");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "and keeps the halter in hand");
        cleanUp(helper);
    }

    @GameTest(template = FIELD)
    public static void walkingOnALeadTrainsAnOxACalfTwiceAsFast(GameTestHelper helper) {
        lawn(helper);
        Player leader = player(helper, 10.5);
        OxEntity calf = ox(helper, 3.5, false);
        calf.setAge(-12000);
        OxEntity grown = ox(helper, 6.5, false);
        OxEntity loose = ox(helper, 9.5, false);
        calf.setLeashedTo(leader, true);
        grown.setLeashedTo(leader, true);

        for (OxEntity ox : new OxEntity[] {calf, grown, loose}) {
            ox.train(); // where it started
            helper.assertFalse(ox.train(), "standing still teaches it nothing");
            step(ox, 0.0F);
            step(ox, 0.0F);
            step(ox, 0.0F);
        }
        helper.assertTrue(calf.train() && calf.training() == 2, "a calf on the lead learns two seconds' worth, got " + calf.training());
        helper.assertTrue(grown.train() && grown.training() == 1, "a grown ox one, got " + grown.training());
        helper.assertFalse(loose.train(), "one off the lead learns nothing");

        grown.setTraining(Oxen.trainingTime() - 1);
        step(grown, 0.0F);
        step(grown, 0.0F);
        step(grown, 0.0F);
        helper.assertTrue(grown.train() && grown.isTrained() && grown.trainingPercent() == 100, "and in the end it's trained");
        helper.assertFalse(Oxen.isOx(helper.spawn(EntityType.COW, new Vec3(LINE_X, 1.0, 14.5))), "a cow isn't an ox");
        cleanUp(helper);
    }

    @GameTest(template = FIELD)
    public static void onlyATrainedGrownOxPullsAndWalksASweep(GameTestHelper helper) {
        lawn(helper);
        Player player = player(helper, 10.5);
        OxEntity untrained = ox(helper, 2.5, false);
        OxEntity calf = ox(helper, 6.5, true);
        calf.setAge(-12000);
        OxEntity trained = ox(helper, 10.5, true);

        for (OxEntity ox : new OxEntity[] {untrained, calf}) {
            helper.assertFalse(HorseImplementEntity.canPull(ox) || FarmWagonEntity.canPull(ox) || MillSweeps.isWalker(ox),
                    "an untrained ox or an ox calf can't work");
            helper.assertFalse(HorsePloughs.hitch(ox, player, new ItemStack(HorsePloughs.ITEM.get())), "no plough on it");
            helper.assertFalse(FarmWagons.hitch(ox, player, new ItemStack(FarmWagons.ITEM.get())), "no wagon either");
            helper.assertTrue(Oxen.whyNot(ox) != null, "and it should say why");
        }
        helper.assertTrue(Oxen.whyNot(untrained).getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("entity.reikosfarming.ox.untrained"), "an untrained one isn't trained yet");
        helper.assertTrue(Oxen.whyNot(trained) == null, "a trained, grown ox can work");
        helper.assertTrue(HorseImplementEntity.canPull(trained) && FarmWagonEntity.canPull(trained) && MillSweeps.isWalker(trained),
                "it pulls a plough or a wagon and walks a sweep");
        helper.assertTrue(FarmWagons.hitch(trained, player, new ItemStack(FarmWagons.ITEM.get())), "the wagon should hitch to it");
        helper.assertTrue(MillSweepBlockEntity.speedOf(trained) == MillSweepBlockEntity.MULE_SPEED, "an ox turns a sweep at a mule's pace");
        helper.assertTrue(Breeds.isDraft(trained), "an ox is a draft animal: hard work doesn't make it hungrier");
        helper.assertFalse(trained.canFallInLove(), "oxen don't breed");
        helper.assertTrue(new ItemStack(Items.WHEAT).is(Oxen.FOOD) && new ItemStack(Items.HAY_BLOCK).is(Oxen.FOOD), "oxen eat wheat and hay");
        cleanUp(helper);
    }

    // ---- at work

    @GameTest(template = FIELD)
    public static void aTrainedOxPloughsAnExtraRowAndHardlySlows(GameTestHelper helper) {
        lawn(helper);
        OxEntity ox = ox(helper, 4.5, true);
        Player leader = player(helper, 8.5);
        helper.assertTrue(HorsePloughs.hitch(ox, leader, new ItemStack(HorsePloughs.ITEM.get())), "the plough should hitch to a trained ox");
        HorsePloughEntity plough = HorsePloughEntity.of(ox);
        helper.assertTrue(plough != null, "the ox should have a plough");
        ox.setLeashedTo(leader, true);
        plough.setLowered(true);

        helper.startSequence()
                .thenExecuteFor(40, () -> {
                    step(ox, 0.0F);
                    leader.moveTo(leader.getX(), leader.getY(), leader.getZ() + STEP);
                })
                .thenExecute(() -> {
                    // A horse ploughs the row it's in (x 4) and the one to its right (x 3); behind an ox the one to its left (x 5) too.
                    for (int z = 3; z <= 10; z++) {
                        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(3, 0, z));
                        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(4, 0, z));
                        helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(5, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(2, 0, z));
                        helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(6, 0, z));
                    }
                    AttributeInstance speed = ox.getAttribute(Attributes.MOVEMENT_SPEED);
                    double drag = speed.getModifier(HorseImplements.DRAG).amount();
                    double horse = -HorsePloughs.drag();
                    helper.assertTrue(Math.abs(drag - horse * Oxen.dragShare(ox)) < 1.0E-6 && drag > horse,
                            "the plough should slow an ox a quarter as much as a horse, got " + drag + " against " + horse);
                    helper.assertTrue(ox.isWorking(), "the ox is at work, in its yoke");
                })
                .thenSucceed();
    }

    // ---- saving and spawning

    @GameTest(template = FIELD)
    public static void anOxKeepsItsCoatAndTrainingAndASpawnEggOneComesTrained(GameTestHelper helper) {
        lawn(helper);
        OxEntity ox = ox(helper, 4.5, false);
        ox.setCoat(OxEntity.Coat.FAWN);
        ox.setTraining(42);
        CompoundTag tag = ox.saveWithoutId(new CompoundTag());
        OxEntity copy = Oxen.ENTITY.get().create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(copy.getCoat() == OxEntity.Coat.FAWN && copy.training() == 42, "it should keep its coat and training");

        OxEntity hatched = Oxen.ENTITY.get().spawn(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 12)), MobSpawnType.SPAWN_EGG);
        helper.assertTrue(hatched != null && hatched.isTrained(), "an ox from a spawn egg comes trained");
        cleanUp(helper);
    }

    // ---- helpers

    private static void lawn(GameTestHelper helper) {
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 22; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** A grown ox on the line down the field at {@code z}, facing down it (+z), with its AI off; trained, if {@code trained}. */
    private static OxEntity ox(GameTestHelper helper, double z, boolean trained) {
        OxEntity ox = helper.spawn(Oxen.ENTITY.get(), new Vec3(LINE_X, 1.0, z));
        ox.setNoAi(true);
        if (trained) {
            ox.finishTraining();
        }
        face(ox, 0.0F);
        return ox;
    }

    private static void face(OxEntity ox, float yaw) {
        ox.setYRot(yaw);
        ox.yRotO = yaw;
        ox.yBodyRot = yaw;
        ox.yBodyRotO = yaw;
        ox.setYHeadRot(yaw);
    }

    /** Walks the ox a step on, turning {@code turn} degrees first. */
    private static void step(OxEntity ox, float turn) {
        float yaw = ox.yBodyRot + turn;
        face(ox, yaw);
        Vec3 step = FarmWagonEntity.forward(yaw).scale(STEP);
        ox.setPos(ox.getX() + step.x, ox.getY(), ox.getZ() + step.z);
    }

    /** A player standing beside the line at {@code z}. */
    private static Player player(GameTestHelper helper, double z) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(LINE_X + 2.0, 1.0, z));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.Entity.class, bounds,
                entity -> !(entity instanceof Player)).forEach(net.minecraft.world.entity.Entity::discard);
        helper.succeed();
    }
}
