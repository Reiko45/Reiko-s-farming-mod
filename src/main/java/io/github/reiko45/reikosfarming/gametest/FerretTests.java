package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ferret.FerretEntity;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for working ferrets: taming and telling one what to do, catching mice and wild rabbits (and leaving kept rabbits be),
 * keeping mice away from food stores, the Ferret Box, and kits and coats. The hunts run in a batch of their own, each ferret
 * kept to its own test's space; keeping mice off a store has a batch of its own too, so no other test's mouse is near it.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FerretTests {
    private static final String HUNT = "ferret_hunt";
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private FerretTests() {
    }

    // --- Taming, and what it's told to do

    @GameTest(template = "empty")
    public static void aFerretTakesToYouAndDoesAsItsTold(GameTestHelper helper) {
        FerretEntity ferret = ferret(helper, SPOT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(ferret.isFood(new ItemStack(Items.CHICKEN)) && ferret.isFood(new ItemStack(Items.EGG)),
                "a ferret eats raw meat and eggs");
        helper.assertFalse(ferret.isFood(new ItemStack(Items.CARROT)), "not carrots");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHICKEN, 64));
        for (int i = 0; i < 40 && !ferret.isTame(); i++) {
            ferret.mobInteract(player, InteractionHand.MAIN_HAND);
        }
        helper.assertTrue(ferret.isTame() && ferret.isOwnedBy(player), "fed raw meat, the ferret should take to the player");
        helper.assertTrue(ferret.getMode() == FerretEntity.Mode.SIT, "and curl up where it is");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        ferret.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ferret.getMode() == FerretEntity.Mode.FOLLOW, "right-clicked, it follows");
        ferret.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ferret.getMode() == FerretEntity.Mode.WORK && ferret.isWorking(), "right-clicked again, it works");
        helper.assertTrue(ferret.blockPosition().equals(ferret.getHome()), "where it stands");
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        ferret.mobInteract(stranger, InteractionHand.MAIN_HAND);
        helper.assertTrue(ferret.getMode() == FerretEntity.Mode.WORK, "a stranger can't tell it what to do");
        ferret.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(ferret.getMode() == FerretEntity.Mode.SIT && !ferret.isWorking(), "and once more, it stays");

        // What it has caught, its spot and its coat keep through a save.
        ServerLevel level = helper.getLevel();
        ferret.setMode(FerretEntity.Mode.WORK);
        ferret.setCoat(FerretEntity.Coat.CINNAMON);
        ferret.caught(Mice.ENTITY.get().create(level));
        ferret.caught(EntityType.RABBIT.create(level));
        helper.assertTrue(ferret.isDancing(), "a catch sets it dancing");
        CompoundTag saved = new CompoundTag();
        ferret.saveWithoutId(saved);
        FerretEntity copy = Ferrets.ENTITY.get().create(level);
        copy.load(saved);
        helper.assertTrue(copy.getMode() == FerretEntity.Mode.WORK && ferret.getHome().equals(copy.getHome()), "its work keeps through a save");
        helper.assertTrue(copy.miceCaught() == 1 && copy.rabbitsCaught() == 1, "and so does its tally");
        helper.assertTrue(copy.getCoat() == FerretEntity.Coat.CINNAMON && copy.isOwnedBy(player), "and its coat and owner");
        cleanUp(helper);
        helper.succeed();
    }

    // --- The hunt

    @GameTest(template = "empty", batch = HUNT, timeoutTicks = 400)
    public static void aWorkingFerretCatchesAMouse(GameTestHelper helper) {
        FerretEntity ferret = workingFerret(helper, new BlockPos(1, 1, 1));
        MouseEntity mouse = helper.spawn(Mice.ENTITY.get(), new BlockPos(3, 1, 3));
        // A mouse that can't run, so the test is of the ferret's hunting and not of a chase.
        mouse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        helper.succeedWhen(() -> {
            helper.assertTrue(!mouse.isAlive(), "the working ferret should catch the mouse");
            helper.assertTrue(ferret.miceCaught() == 1, "and count it, counts " + ferret.miceCaught());
            cleanUp(helper);
        });
    }

    @GameTest(template = FarmDogTests.YARD, batch = HUNT, timeoutTicks = 600)
    public static void aWorkingFerretCatchesWildRabbitsButLeavesKeptOnesBe(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        FerretEntity ferret = workingFerret(helper, new BlockPos(12, 1, 12));
        Rabbit wild = helper.spawn(EntityType.RABBIT, new BlockPos(16, 1, 12));
        Rabbit named = helper.spawn(EntityType.RABBIT, new BlockPos(8, 1, 12));
        named.setCustomName(Component.literal("Thumper"));
        for (Rabbit rabbit : List.of(wild, named)) {
            rabbit.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        }
        Rabbit killer = EntityType.RABBIT.create(level);
        killer.setVariant(Rabbit.Variant.EVIL);
        helper.assertTrue(FerretEntity.isPrey(wild) && FerretEntity.isPrey(Mice.ENTITY.get().create(level)),
                "wild rabbits and mice are fair game");
        helper.assertFalse(FerretEntity.isPrey(named), "a named rabbit is someone's pet");
        helper.assertFalse(FerretEntity.isPrey(killer), "and a ferret knows better than to take on the killer bunny");
        helper.succeedWhen(() -> {
            helper.assertTrue(!wild.isAlive(), "the working ferret should catch the wild rabbit");
            helper.assertTrue(ferret.rabbitsCaught() == 1, "and count it, counts " + ferret.rabbitsCaught());
            helper.assertTrue(named.isAlive(), "but leave the named rabbit be");
            cleanUp(helper);
        });
    }

    // --- Keeping mice off the stores (a batch of its own)

    @GameTest(template = "empty", batch = "ferret_store")
    public static void aWorkingFerretKeepsMiceAwayFromAStore(GameTestHelper helper) {
        if (!Mice.enabled()) {
            helper.succeed(); // mice are turned off in this world's config
            return;
        }
        ServerLevel level = helper.getLevel();
        MiceTests.placeSilo(helper, SPOT).setContents(10, 0);
        BlockPos store = helper.absolutePos(SPOT);
        helper.assertFalse(Ferrets.watchesOver(level, store), "with no ferret about, nothing watches the silo");
        FerretEntity ferret = workingFerret(helper, new BlockPos(0, 1, 0));
        helper.assertTrue(Ferrets.watchesOver(level, store) && Mice.isGuarded(level, store), "a working ferret keeps watch over its field");
        Component note = Mice.statusNote(level, store);
        helper.assertTrue(note != null && note.getContents() instanceof TranslatableContents contents
                && contents.getKey().equals("mice.reikosfarming.ferret_guarded"), "and the silo says so, it says " + note);
        helper.assertTrue(Mice.tryMoveIn(level, store, level.getRandom(), 1.0) == null, "so no mouse moves in");
        ferret.setMode(FerretEntity.Mode.SIT);
        helper.assertFalse(Ferrets.watchesOver(level, store), "a ferret curled up asleep keeps no watch");
        ferret.discard();
        MiceTests.cleanUp(helper);
        helper.succeed();
    }

    // --- The Ferret Box

    @GameTest(template = "empty")
    public static void aFerretBoxCarriesYourFerretOutToWork(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        FerretEntity ferret = ferret(helper, new BlockPos(1, 1, 1));
        ferret.tameBy(player);
        ferret.setCoat(FerretEntity.Coat.SILVER);
        Player stranger = helper.makeMockPlayer(GameType.SURVIVAL);
        stranger.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ferrets.FERRET_BOX.get()));
        InteractionResult refused = stranger.getMainHandItem().interactLivingEntity(stranger, ferret, InteractionHand.MAIN_HAND);
        helper.assertTrue(!refused.consumesAction() && ferret.isAlive(), "a stranger can't box someone else's ferret");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Ferrets.FERRET_BOX.get()));
        player.getMainHandItem().interactLivingEntity(player, ferret, InteractionHand.MAIN_HAND);
        helper.assertTrue(ferret.isRemoved() && WickerCarrierItem.isFull(player.getMainHandItem()), "its owner's box should take it");

        helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        FerretEntity released = letOut(helper, player, new BlockPos(3, 1, 3));
        helper.assertTrue(released != null && released.isOwnedBy(player) && released.getCoat() == FerretEntity.Coat.SILVER,
                "let out, it's the same ferret");
        helper.assertTrue(released.getMode() == FerretEntity.Mode.WORK && helper.absolutePos(new BlockPos(3, 2, 3)).equals(released.getHome()),
                "and it sets to work where it was let out");
        helper.assertFalse(WickerCarrierItem.isFull(player.getMainHandItem()), "the box is empty again");

        // A trader's ferret comes in a box, and is yours once you let it out.
        ItemStack bought = Ferrets.boxed();
        helper.assertTrue(bought.is(Ferrets.FERRET_BOX.get()) && WickerCarrierItem.carriedType(bought) == Ferrets.ENTITY.get(),
                "a wandering trader sells a ferret in a Ferret Box");
        helper.assertTrue(bought.has(MiniAnimals.CARRIED_ANIMAL.get()), "with the ferret in it");
        player.setItemInHand(InteractionHand.MAIN_HAND, bought);
        helper.setBlock(new BlockPos(1, 1, 3), Blocks.STONE);
        FerretEntity fresh = letOut(helper, player, new BlockPos(1, 1, 3));
        helper.assertTrue(fresh != null && fresh != released && fresh.isTame() && fresh.isOwnedBy(player),
                "a bought ferret is yours as you let it out");
        helper.assertTrue(fresh.getMode() == FerretEntity.Mode.WORK, "and it starts work at once");
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.AIR);
        helper.setBlock(new BlockPos(1, 1, 3), Blocks.AIR);
        cleanUp(helper);
        helper.succeed();
    }

    // --- Where they live, and kits

    @GameTest(template = "empty")
    public static void ferretsLiveInTheWoodsAndKitsTakeAfterTheirParents(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.FOREST, Biomes.BIRCH_FOREST, Biomes.MEADOW, Biomes.TAIGA)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), Ferrets.ENTITY.get()), "ferrets should live in " + key.location());
        }
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), Ferrets.ENTITY.get()), "not in the desert");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        FerretEntity jill = ferret(helper, SPOT);
        FerretEntity hob = ferret(helper, SPOT);
        jill.tameBy(player);
        hob.tameBy(player);
        jill.setCoat(FerretEntity.Coat.ALBINO);
        hob.setCoat(FerretEntity.Coat.ALBINO);
        for (int i = 0; i < 20; i++) {
            FerretEntity kit = (FerretEntity) jill.getBreedOffspring(level, hob);
            helper.assertTrue(kit != null && kit.getCoat() == FerretEntity.Coat.ALBINO, "two albinos only have albino kits");
            helper.assertTrue(kit.isTame() && kit.isOwnedBy(player), "a tame pair's kits are born the owner's");
        }
        hob.setCoat(FerretEntity.Coat.SABLE);
        boolean sable = false;
        for (int i = 0; i < 40; i++) {
            sable |= ((FerretEntity) jill.getBreedOffspring(level, hob)).getCoat() == FerretEntity.Coat.SABLE;
        }
        helper.assertTrue(sable, "a sable and an albino have sable kits too");
        helper.assertTrue(level.getRecipeManager().byKey(ReikosFarming.id("ferret_box")).isPresent(), "the Ferret Box recipe should load");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Helpers

    private static FerretEntity ferret(GameTestHelper helper, BlockPos pos) {
        FerretEntity ferret = helper.spawn(Ferrets.ENTITY.get(), pos);
        ferret.setNoAi(true);
        return ferret;
    }

    /** A tame ferret told to work at {@code pos}, whose field is kept to this test's space. */
    private static FerretEntity workingFerret(GameTestHelper helper, BlockPos pos) {
        FerretEntity ferret = helper.spawn(Ferrets.ENTITY.get(), pos);
        ferret.tameBy(helper.makeMockPlayer(GameType.SURVIVAL));
        // A test's bounds start a block above the floor its animals stand on.
        ferret.setFieldLimit(helper.getBounds().inflate(0.0, 2.0, 0.0));
        ferret.setMode(FerretEntity.Mode.WORK);
        return ferret;
    }

    /** Lets the ferret in {@code player}'s box out on top of the block at {@code floor}, and returns it. */
    private static FerretEntity letOut(GameTestHelper helper, Player player, BlockPos floor) {
        BlockPos abs = helper.absolutePos(floor);
        UseOnContext context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0.0, 0.5, 0.0), Direction.UP, abs, false));
        Ferrets.FERRET_BOX.get().useOn(context);
        Vec3 spot = Vec3.atBottomCenterOf(abs.above());
        return helper.getLevel().getEntitiesOfClass(FerretEntity.class, helper.getBounds().inflate(1),
                found -> found.position().distanceToSqr(spot) < 0.01).stream().findFirst().orElse(null);
    }

    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(2);
        helper.getLevel().getEntitiesOfClass(FerretEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(MouseEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(Rabbit.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, area).forEach(Entity::discard);
    }
}
