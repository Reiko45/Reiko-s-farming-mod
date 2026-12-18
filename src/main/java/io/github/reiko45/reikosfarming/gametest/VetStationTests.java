package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.grazing.Paddock;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.vet.Examination;
import io.github.reiko45.reikosfarming.vet.HealthSigns;
import io.github.reiko45.reikosfarming.vet.Injuries;
import io.github.reiko45.reikosfarming.vet.Vet;
import io.github.reiko45.reikosfarming.vet.VetBenchBlockEntity;
import io.github.reiko45.reikosfarming.vet.VetBenchMenu;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for the vet station: wounds and lame legs, how animals heal, Bandages, Splints, Dewormers and Animal Vaccines, the
 * Vet Bench treating its patients from its cabinet, and the Stethoscope.
 *
 * <p>Like the animal care tests, most call {@link Injuries#checkOn} themselves instead of waiting for the look every
 * {@value Injuries#CHECK_INTERVAL} ticks, and move an injury into the past with {@link Injuries#backdate}.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VetStationTests {
    private static final BlockPos BENCH = new BlockPos(0, 1, 0);
    /** Within the bench's reach. */
    private static final BlockPos PATIENT = new BlockPos(2, 1, 1);
    /** Out of the bench's reach, but on its board. */
    private static final BlockPos FAR = new BlockPos(4, 1, 4);

    private VetStationTests() {
    }

    // --- Injuries

    @GameTest(template = "empty")
    public static void hardBlowsWoundAndHardFallsLame(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DamageSources sources = helper.getLevel().damageSources();
        double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);

        cow.hurt(sources.playerAttack(player), 1.0F);
        helper.assertFalse(Injuries.isWounded(cow), "a light blow shouldn't wound the cow");
        cow.invulnerableTime = 0;
        cow.hurt(sources.playerAttack(player), 3.0F);
        helper.assertTrue(Injuries.hasOpenWound(cow), "a hard blow should leave an open wound");
        helper.assertTrue(Injuries.sicknessFactor(cow) == Injuries.WOUND_SICKNESS, "an open wound should fester");
        helper.assertTrue(mentions(AnimalCare.reasons(cow), "care.reikosfarming.reason.wound"), "its status should say it's wounded");

        cow.invulnerableTime = 0;
        cow.hurt(sources.fall(), 1.0F);
        helper.assertFalse(Injuries.isLame(cow), "a short fall shouldn't lame it");
        cow.invulnerableTime = 0;
        cow.hurt(sources.fall(), 3.0F);
        helper.assertTrue(Injuries.needsSplint(cow), "a hard fall should lame it");
        helper.assertTrue(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) < speed, "a lame cow should limp");
        helper.assertTrue(Injuries.moodShift(cow) == Injuries.MOOD_WOUND + Injuries.MOOD_LAME, "both should sour its mood");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aBandageDressesAWoundAndItClosesSooner(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        int healTime = Config.WOUND_HEAL_TIME.get();
        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        AnimalCare.setFullness(cow, 90.0F);
        cow.setHealth(4.0F);
        Injuries.wound(cow);

        Player player = playerWith(helper, new ItemStack(Vet.BANDAGE.get(), 2));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(Injuries.record(cow).isBandaged(), "the bandage should dress the wound");
        helper.assertTrue(cow.getHealth() == 4.0F + Injuries.BANDAGE_HEALING, "dressing it should heal some at once");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one bandage should be used");
        helper.assertTrue(Injuries.sicknessFactor(cow) == 1.0, "a dressed wound shouldn't fester");
        helper.assertTrue(Injuries.moodShift(cow) == Injuries.MOOD_TREATED, "a dressed wound should bother it less");
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a dressed wound doesn't need another bandage");

        Injuries.backdate(cow, healTime / Injuries.TREATED_MENDING - 1);
        Injuries.checkOn(level, cow);
        helper.assertTrue(Injuries.isWounded(cow), "the dressed wound shouldn't have closed yet");
        Injuries.backdate(cow, 1);
        Injuries.checkOn(level, cow);
        helper.assertFalse(Injuries.isWounded(cow), "a dressed wound should close four times sooner");

        Cow other = helper.spawn(EntityType.COW, FAR);
        Injuries.wound(other);
        Injuries.backdate(other, healTime / Injuries.TREATED_MENDING);
        Injuries.checkOn(level, other);
        helper.assertTrue(Injuries.hasOpenWound(other), "an open wound should take longer");
        Injuries.backdate(other, healTime);
        Injuries.checkOn(level, other);
        helper.assertFalse(Injuries.isWounded(other), "an open wound should close by itself in the end");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void animalsHealByThemselvesWhenFedAndWell(GameTestHelper helper) {
        int healTime = Config.ANIMAL_HEAL_TIME.get();
        if (injuriesAreOff(helper) || healTime == 0) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        int checks = (healTime + Injuries.CHECK_INTERVAL - 1) / Injuries.CHECK_INTERVAL;
        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        AnimalCare.setFullness(cow, 90.0F);
        cow.setHealth(5.0F);
        checkOn(level, cow, checks - 1);
        helper.assertTrue(cow.getHealth() == 5.0F, "it shouldn't have healed yet");
        checkOn(level, cow, 1);
        helper.assertTrue(cow.getHealth() == 6.0F, "a fed, well cow should heal half a heart every animalHealTime ticks");

        Injuries.wound(cow);
        checkOn(level, cow, checks);
        helper.assertTrue(cow.getHealth() == 6.0F, "an open wound should keep it from healing");
        Injuries.mend(cow);
        AnimalCare.setFullness(cow, 10.0F);
        checkOn(level, cow, checks);
        helper.assertTrue(cow.getHealth() == 6.0F, "a hungry cow shouldn't heal");
        AnimalCare.setFullness(cow, 90.0F);
        checkOn(level, cow, checks);
        helper.assertTrue(cow.getHealth() == 7.0F, "fed again, it should heal again");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aSplintIsSetOnlyAtAVetBench(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawn(EntityType.COW, FAR);
        double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Injuries.lame(cow);
        double limping = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Player player = playerWith(helper, new ItemStack(Vet.SPLINT.get(), 2));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(Injuries.needsSplint(cow), "a splint should only be set at a Vet Bench");
        helper.assertTrue(player.getMainHandItem().getCount() == 2, "no splint should be used away from a bench");

        helper.setBlock(new BlockPos(2, 1, 2), Vet.VET_BENCH.get());
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(Injuries.record(cow).isSplinted(), "at the bench the splint should be set");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one splint should be used");
        double splinted = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(splinted > limping && splinted < speed, "a splinted leg should limp less");

        Injuries.backdate(cow, Config.LAME_HEAL_TIME.get() / Injuries.TREATED_MENDING);
        Injuries.checkOn(level, cow);
        helper.assertFalse(Injuries.isLame(cow), "a splinted leg should mend four times sooner");
        helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "mended, it should walk freely");
        cleanUp(helper);
    }

    // --- Prevention

    @GameTest(template = "empty")
    public static void vaccinatedAnimalsDontFallSick(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed(); // sickness is turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        Cow vaccinated = helper.spawn(EntityType.COW, PATIENT);
        Cow unvaccinated = helper.spawn(EntityType.COW, FAR);
        for (Cow cow : List.of(vaccinated, unvaccinated)) {
            AnimalCare.setFullness(cow, 90.0F);
            AnimalCare.setMood(cow, 5.0F);
        }
        Player player = playerWith(helper, new ItemStack(Vet.ANIMAL_VACCINE.get(), 2));
        player.interactOn(vaccinated, InteractionHand.MAIN_HAND);
        helper.assertTrue(Injuries.isVaccinated(vaccinated), "the vaccine should take");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one vaccine should be used");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the vaccine should leave its bottle");
        player.interactOn(vaccinated, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a vaccinated cow doesn't need another dose");

        double chance = Config.ANIMAL_SICKNESS_CHANCE.get();
        Config.ANIMAL_SICKNESS_CHANCE.set(1.0);
        try {
            for (int i = 0; i < 3; i++) {
                AnimalCare.checkOn(level, vaccinated);
                AnimalCare.checkOn(level, unvaccinated);
            }
        } finally {
            Config.ANIMAL_SICKNESS_CHANCE.set(chance);
        }
        helper.assertTrue(AnimalCare.isSick(unvaccinated), "an unhappy cow should fall sick at a sure chance");
        helper.assertFalse(AnimalCare.isSick(vaccinated), "a vaccinated cow shouldn't fall sick");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void aDewormerClearsWorms(GameTestHelper helper) {
        if (!Config.ANIMAL_CARE.get() || !RotationalGrazing.enabled()) {
            helper.succeed(); // animal care or rotational grazing is turned off in this world's config
            return;
        }
        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        giveWorms(helper, cow);
        helper.assertTrue(RotationalGrazing.hasWorms(cow), "the cow should have worms from its paddock");

        Player player = playerWith(helper, new ItemStack(Vet.DEWORMER.get(), 2));
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertFalse(RotationalGrazing.hasWorms(cow), "the dewormer should clear its worms");
        helper.assertTrue(Injuries.isDewormed(cow), "it should stay dewormed a while");
        helper.assertFalse(Injuries.record(cow).hasWorms(), "the client should hear it has no worms");
        helper.assertTrue(RotationalGrazing.sicknessFactor(cow) <= 1.0, "dewormed, its paddock shouldn't make it sickly");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "one dose should be used");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1, "the dewormer should leave its bottle");
        player.interactOn(cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a dewormed cow doesn't need another dose");
        cleanUp(helper);
    }

    // --- The Vet Bench

    @GameTest(template = "empty")
    public static void theBenchTreatsAPatientFromItsCabinet(GameTestHelper helper) {
        if (injuriesAreOff(helper) || !Config.ANIMAL_SICKNESS.get()) {
            helper.succeed();
            return;
        }
        VetBenchBlockEntity bench = placeBench(helper);
        bench.setItem(0, new ItemStack(AnimalCare.ANIMAL_TONIC.get()));
        bench.setItem(1, new ItemStack(Vet.BANDAGE.get(), 2));
        bench.setItem(2, new ItemStack(Vet.SPLINT.get()));
        bench.setItem(3, new ItemStack(Vet.DEWORMER.get()));
        bench.setItem(4, new ItemStack(AnimalCare.GROOMING_BRUSH.get()));
        bench.setItem(5, new ItemStack(HerbDrying.HERBAL_REMEDY.get()));
        bench.setItem(6, new ItemStack(Vet.ANIMAL_VACCINE.get()));

        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        AnimalCare.setFullness(cow, 90.0F);
        AnimalCare.setSick(cow, true);
        Injuries.wound(cow);
        Injuries.lame(cow);
        boolean worms = RotationalGrazing.enabled();
        if (worms) {
            giveWorms(helper, cow);
        }
        boolean ticks = Ticks.infest(cow);
        cow.setHealth(3.0F);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VetBenchMenu menu = (VetBenchMenu) bench.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null && menu.isPatient(cow), "the cow should be the bench's patient");
        helper.assertTrue(menu.canTreat(cow), "the cabinet should have what the cow needs");
        helper.assertTrue(menu.clickMenuButton(player, cow.getId()), "Treat should treat the patient");

        helper.assertFalse(AnimalCare.isSick(cow), "the tonic should cure it");
        helper.assertTrue(Injuries.record(cow).isBandaged(), "its wound should be dressed");
        helper.assertTrue(Injuries.record(cow).isSplinted(), "its leg should be set");
        helper.assertTrue(cow.hasEffect(MobEffects.REGENERATION), "the Herbal Remedy should heal it");
        helper.assertTrue(Injuries.isVaccinated(cow), "it should be vaccinated while it's there");
        if (worms) {
            helper.assertFalse(RotationalGrazing.hasWorms(cow), "it should be dewormed");
        }
        if (ticks) {
            helper.assertFalse(Ticks.hasTicks(cow), "its ticks should be combed out");
            helper.assertTrue(bench.getItem(4).getDamageValue() == 1, "combing should wear the brush");
        }
        helper.assertTrue(bench.countItem(Vet.BANDAGE.get()) == 1, "one bandage should be used");
        helper.assertTrue(bench.countItem(Vet.SPLINT.get()) == 0, "the splint should be used");
        int bottles = 3 + (worms ? 1 : 0); // tonic, remedy, vaccine and dewormer
        helper.assertTrue(bench.countItem(Items.GLASS_BOTTLE) == bottles, "the bottles should go back in the cabinet, "
                + bench.countItem(Items.GLASS_BOTTLE) + " of " + bottles);
        helper.assertFalse(menu.canTreat(cow), "there should be nothing left the cabinet can do for it");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theBoardListsTheNeediestFirstButTreatsOnlyPatients(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        VetBenchBlockEntity bench = placeBench(helper);
        bench.setItem(0, new ItemStack(Vet.BANDAGE.get(), 4));
        Cow near = helper.spawn(EntityType.COW, PATIENT);
        Cow far = helper.spawn(EntityType.COW, FAR);
        AnimalCare.setFullness(near, 90.0F);
        AnimalCare.setFullness(far, 90.0F);
        Injuries.wound(far);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        VetBenchMenu menu = (VetBenchMenu) bench.createMenu(0, player.getInventory(), player);
        List<Animal> herd = menu.herd();
        helper.assertTrue(herd.contains(near) && herd.contains(far), "both cows should be on the board");
        helper.assertTrue(herd.indexOf(far) < herd.indexOf(near), "the wounded cow should come before the well one");
        helper.assertTrue(HealthSigns.of(far).need() > HealthSigns.of(near).need(), "the wounded cow should need more seeing to");

        helper.assertFalse(menu.isPatient(far), "a cow across the yard isn't the bench's patient");
        helper.assertFalse(menu.clickMenuButton(player, far.getId()), "the bench shouldn't treat a cow that wasn't brought to it");
        helper.assertTrue(Injuries.hasOpenWound(far), "its wound should still be open");
        helper.assertTrue(bench.countItem(Vet.BANDAGE.get()) == 4, "no bandage should be used");

        Injuries.wound(near);
        helper.assertTrue(menu.clickMenuButton(player, near.getId()), "the patient should be treated");
        helper.assertTrue(Injuries.record(near).isBandaged(), "the patient's wound should be dressed");
        helper.assertTrue(bench.countItem(Vet.BANDAGE.get()) == 3, "one bandage should be used");
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theCabinetTakesOnlyVetSupplies(GameTestHelper helper) {
        placeBench(helper);
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BENCH), null);
        helper.assertTrue(handler != null, "hoppers and pipes should reach the cabinet");
        helper.assertTrue(handler.insertItem(0, new ItemStack(Items.DIRT), false).getCount() == 1, "the cabinet shouldn't take dirt");
        for (ItemStack supply : List.of(new ItemStack(Vet.BANDAGE.get()), new ItemStack(Vet.SPLINT.get()),
                new ItemStack(Vet.DEWORMER.get()), new ItemStack(Vet.ANIMAL_VACCINE.get()), new ItemStack(AnimalCare.ANIMAL_TONIC.get()),
                new ItemStack(HerbDrying.HERBAL_REMEDY.get()), new ItemStack(AnimalCare.GROOMING_BRUSH.get()))) {
            helper.assertTrue(VetBenchBlockEntity.accepts(supply), supply.getHoverName().getString() + " should go in the cabinet");
        }
        helper.assertTrue(handler.insertItem(0, new ItemStack(Vet.BANDAGE.get()), false).isEmpty(), "the cabinet should take a bandage");
        helper.assertFalse(VetBenchBlockEntity.accepts(new ItemStack(Vet.STETHOSCOPE.get())), "the Stethoscope stays in hand");
        helper.succeed();
    }

    // --- The Stethoscope

    @GameTest(template = "empty")
    public static void theStethoscopeFindsWhatsWrong(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        Cow well = helper.spawn(EntityType.COW, FAR);
        List<Component> findings = Examination.findings(well);
        helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.no_injuries"), "a well cow should have no injuries");
        helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.not_vaccinated"), "it shouldn't be vaccinated yet");

        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        Injuries.wound(cow);
        Injuries.lame(cow);
        Injuries.vaccinate(cow);
        boolean ticks = Ticks.infest(cow);
        cow.setHealth(5.0F);
        Player player = playerWith(helper, new ItemStack(Vet.STETHOSCOPE.get()));
        helper.assertTrue(player.interactOn(cow, InteractionHand.MAIN_HAND).consumesAction(), "the Stethoscope should examine the cow");
        helper.assertTrue(player.getMainHandItem().is(Vet.STETHOSCOPE.get()), "the Stethoscope isn't used up");

        findings = Examination.findings(cow);
        helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.wound_open"), "it should find the open wound");
        helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.leg_lame"), "it should find the lame leg");
        helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.vaccinated"), "it should say it's vaccinated");
        if (ticks) {
            helper.assertTrue(mentions(findings, "vet.reikosfarming.exam.ticks"), "it should find the ticks");
        }
        helper.assertTrue(findings.stream().anyMatch(line -> line.getString().contains("2.5 / 5")), "it should read 2.5 of 5 hearts");
        cleanUp(helper);
    }

    // --- Saving and settings

    @GameTest(template = "empty")
    public static void vetRecordsAreSavedWithTheAnimal(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        Cow well = helper.spawn(EntityType.COW, FAR);
        CompoundTag wellTag = well.saveWithoutId(new CompoundTag());
        helper.assertFalse(wellTag.getCompound("neoforge:attachments").contains(Vet.RECORD.getId().toString()),
                "a blank record shouldn't be saved");

        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        Injuries.wound(cow);
        Injuries.bandage(cow);
        Injuries.lame(cow);
        Injuries.splint(cow);
        Injuries.vaccinate(cow);
        Injuries.deworm(cow);
        CompoundTag tag = cow.saveWithoutId(new CompoundTag());
        Cow copy = EntityType.COW.create(helper.getLevel());
        copy.load(tag);
        helper.assertTrue(Injuries.record(copy).isBandaged() && Injuries.record(copy).isSplinted(), "its treated injuries should load");
        helper.assertTrue(Injuries.record(copy).woundedAt() == Injuries.record(cow).woundedAt(), "when it was wounded should load");
        helper.assertTrue(Injuries.isVaccinated(copy) && Injuries.isDewormed(copy), "its vaccine and dewormer should load");
        copy.discard();
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void turningInjuriesOffMendsThem(GameTestHelper helper) {
        if (injuriesAreOff(helper)) {
            return;
        }
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawn(EntityType.COW, PATIENT);
        double speed = cow.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Injuries.wound(cow);
        Injuries.lame(cow);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Config.ANIMAL_INJURIES.set(false);
        try {
            Injuries.checkOn(level, cow);
            helper.assertFalse(Injuries.record(cow).isWounded() || Injuries.record(cow).isLame(), "turned off, injuries should mend");
            helper.assertTrue(Math.abs(cow.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-6, "it should walk freely");
            cow.hurt(level.damageSources().playerAttack(player), 3.0F);
            helper.assertFalse(Injuries.record(cow).isWounded(), "turned off, a blow shouldn't wound");
        } finally {
            Config.ANIMAL_INJURIES.set(true);
        }
        cleanUp(helper);
    }

    // --- Helpers

    private static boolean injuriesAreOff(GameTestHelper helper) {
        if (!Injuries.enabled()) {
            helper.succeed(); // animal care or injuries are turned off in this world's config
            return true;
        }
        return false;
    }

    private static void checkOn(ServerLevel level, Animal animal, int times) {
        for (int i = 0; i < times; i++) {
            Injuries.checkOn(level, animal);
        }
    }

    /** Puts {@code animal} in a wormy paddock for a while. */
    private static void giveWorms(GameTestHelper helper, Animal animal) {
        animal.setData(RotationalGrazing.PADDOCK,
                new RotationalGrazing.PaddockMark(helper.getLevel().getGameTime() + 1000L, Paddock.Condition.FAIR, true));
    }

    private static VetBenchBlockEntity placeBench(GameTestHelper helper) {
        helper.setBlock(BENCH, Vet.VET_BENCH.get());
        return helper.getBlockEntity(BENCH);
    }

    private static Player playerWith(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    /** Whether any of {@code lines} is, or holds, the translation {@code key}. */
    private static boolean mentions(List<Component> lines, String key) {
        return lines.stream().anyMatch(line -> mentions(line, key));
    }

    private static boolean mentions(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents translatable) {
            if (translatable.getKey().equals(key)) {
                return true;
            }
            for (Object arg : translatable.getArgs()) {
                if (arg instanceof Component inner && mentions(inner, key)) {
                    return true;
                }
            }
        }
        return component.getSiblings().stream().anyMatch(sibling -> mentions(sibling, key));
    }

    /** Removes the test's animals and anything dropped, then passes the test. */
    private static void cleanUp(GameTestHelper helper) {
        AABB bounds = helper.getBounds().inflate(1);
        helper.getLevel().getEntitiesOfClass(Animal.class, bounds).forEach(Animal::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, bounds).forEach(ItemEntity::discard);
        helper.succeed();
    }
}
