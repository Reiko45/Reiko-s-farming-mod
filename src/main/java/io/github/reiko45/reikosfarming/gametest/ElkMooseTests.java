package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.AntlerMountBlock;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.elk.ElkEntity;
import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.elk.MooseEntity;
import io.github.reiko45.reikosfarming.elk.MooseWadeGoal;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for elk and moose: winning them over, calves and coats, the bull's antler year and his antlers' goods, an elk herd
 * bolting, a moose charging and guarding her calf, wading, where they live and what they give.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ElkMooseTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private ElkMooseTests() {
    }

    // --- Taming and breeding

    @GameTest(template = "empty")
    public static void feedingWinsElkAndMooseOver(GameTestHelper helper) {
        double chance = Config.DEER_TAME_CHANCE.get();
        try {
            Config.DEER_TAME_CHANCE.set(1.0);
            ElkEntity elk = elk(helper, SPOT);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            helper.assertTrue(elk.scares(player), "a wild elk should keep away from someone with nothing for it");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WHEAT, 2));
            helper.assertFalse(elk.scares(player), "but not from someone holding wheat");
            helper.assertFalse(elk.canFallInLove(), "a wild elk won't breed");
            elk.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(elk.isTame() && player.getMainHandItem().getCount() == 1, "fed wheat, the elk should trust the player");
            helper.assertTrue(elk.canFallInLove(), "and will breed");

            MooseEntity moose = moose(helper, SPOT);
            helper.assertTrue(moose.charges(), "a grown wild moose stands its ground");
            for (Item food : List.of(Basketry.WILLOW_WITHY.get(), Items.LILY_PAD, Items.OAK_LEAVES, Items.APPLE)) {
                helper.assertTrue(moose.isFood(new ItemStack(food)), "a moose should browse " + food);
            }
            helper.assertFalse(moose.isFood(new ItemStack(Items.WHEAT)), "but not eat wheat");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Basketry.WILLOW_WITHY.get(), 2));
            moose.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(moose.isTame(), "fed willow, the moose should trust the player");
            helper.assertFalse(moose.charges(), "and a trusting moose never charges");
        } finally {
            Config.DEER_TAME_CHANCE.set(chance);
        }
        cleanUp(helper);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void calvesAreBornTrustingAndTakeAfterAParent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ElkEntity tan = elk(helper, SPOT);
        ElkEntity dark = elk(helper, SPOT);
        tan.setCoat(ElkEntity.TAN);
        dark.setCoat(ElkEntity.DARK);
        tan.setTame(true);
        dark.setTame(true);
        Set<Integer> coats = new HashSet<>();
        boolean bulls = false;
        boolean cows = false;
        for (int i = 0; i < 40; i++) {
            ElkEntity calf = (ElkEntity) tan.getBreedOffspring(level, dark);
            helper.assertTrue(calf != null && calf.isTame(), "an elk calf of trusting elk should be born trusting");
            coats.add(calf.getCoat());
            bulls |= calf.isBull();
            cows |= !calf.isBull();
        }
        helper.assertTrue(coats.equals(Set.of(ElkEntity.TAN, ElkEntity.DARK)), "elk calves should take after either parent, saw " + coats);
        helper.assertTrue(bulls && cows, "there should be bulls and cows among the calves");

        MooseEntity white = moose(helper, SPOT);
        MooseEntity alsoWhite = moose(helper, SPOT);
        MooseEntity brown = moose(helper, SPOT);
        white.setCoat(MooseEntity.WHITE);
        alsoWhite.setCoat(MooseEntity.WHITE);
        brown.setCoat(MooseEntity.BROWN);
        boolean whiteCalf = false;
        boolean brownCalf = false;
        for (int i = 0; i < 40; i++) {
            MooseEntity calf = (MooseEntity) white.getBreedOffspring(level, alsoWhite);
            helper.assertTrue(calf != null && calf.isTame(), "a moose calf should be born trusting");
            whiteCalf |= calf.getCoat() == MooseEntity.WHITE;
            brownCalf |= calf.getCoat() == MooseEntity.BROWN;
            MooseEntity mixed = (MooseEntity) white.getBreedOffspring(level, brown);
            helper.assertTrue(mixed != null && mixed.getCoat() == MooseEntity.BROWN, "a white and a brown moose have brown calves");
        }
        helper.assertTrue(whiteCalf && brownCalf, "two white moose should have white calves and brown ones");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Antlers

    @GameTest(template = "empty")
    public static void bullsGrowAndShedTheirAntlers(GameTestHelper helper) {
        ElkEntity bull = elk(helper, SPOT);
        bull.setBull(true);
        bull.setAntlers(BigDeerEntity.Antlers.NONE);
        helper.assertTrue(bull.nextAntlers() == 0 && bull.getAntlers() == BigDeerEntity.Antlers.VELVET, "a bull grows antlers in velvet");
        helper.assertTrue(bull.nextAntlers() == 0 && bull.isInHardAntler(), "which harden for the rut");
        helper.assertTrue(bull.nextAntlers() == BigDeerEntity.ANTLERS_SHED && bull.getAntlers() == BigDeerEntity.Antlers.NONE,
                "and then he sheds them");
        helper.assertTrue(dropped(helper, ElkMoose.ELK_ANTLER.get()) == 2, "two Elk Antlers should drop");
        MooseEntity moose = moose(helper, SPOT);
        moose.setBull(true);
        moose.setAntlers(BigDeerEntity.Antlers.HARD);
        helper.assertTrue(moose.nextAntlers() == BigDeerEntity.ANTLERS_SHED, "a moose bull sheds his antlers too");
        helper.assertTrue(dropped(helper, ElkMoose.MOOSE_ANTLER.get()) == 2, "two Moose Antlers should drop");

        ElkEntity growing = elk(helper, SPOT);
        ElkEntity cow = elk(helper, SPOT);
        growing.setBull(true);
        growing.setAntlers(BigDeerEntity.Antlers.NONE);
        cow.setBull(false);
        growing.antlerTime = 1;
        cow.antlerTime = 1;
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(growing.getAntlers() == BigDeerEntity.Antlers.VELVET, "a bull's antler year runs on by itself");
            helper.assertTrue(cow.getAntlers() == BigDeerEntity.Antlers.NONE, "a cow grows no antlers");
            cleanUp(helper);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void elkAndMooseAntlersMakeTheirOwnMounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(craftsMount(level, ElkMoose.ELK_ANTLER.get()).is(ElkMoose.ELK_ANTLER_MOUNT_ITEM.get()),
                "two elk antlers on a slab should make an Elk Antler Mount");
        helper.assertTrue(craftsMount(level, ElkMoose.MOOSE_ANTLER.get()).is(ElkMoose.MOOSE_ANTLER_MOUNT_ITEM.get()),
                "two moose antlers on a slab should make a Moose Antler Mount");
        helper.assertTrue(craftsMount(level, Deer.SHED_ANTLER.get()).is(Deer.ANTLER_MOUNT_ITEM.get()),
                "two shed fallow antlers still make the plain Antler Mount");
        for (Item antler : List.of(ElkMoose.ELK_ANTLER.get(), ElkMoose.MOOSE_ANTLER.get())) {
            helper.assertTrue(new ItemStack(antler).is(Reindeer.ANTLERS), antler + " should cut into handles and grind like any antler");
        }
        var recipes = level.getRecipeManager();
        for (String id : List.of("elk_antler_mount", "moose_antler_mount", "antler_mount", "antler_handle", "antler_chandelier")) {
            helper.assertTrue(recipes.byKey(ReikosFarming.id(id)).isPresent(), "recipe " + id + " should load");
        }
        BlockPos mount = new BlockPos(2, 1, 2);
        helper.setBlock(mount.south(), Blocks.OAK_PLANKS);
        for (var block : List.of(ElkMoose.ELK_ANTLER_MOUNT.get(), ElkMoose.MOOSE_ANTLER_MOUNT.get())) {
            var facingNorth = block.defaultBlockState().setValue(AntlerMountBlock.FACING, Direction.NORTH);
            helper.assertTrue(facingNorth.canSurvive(level, helper.absolutePos(mount)), block + " should hang on a wall");
        }
        helper.setBlock(mount.south(), Blocks.AIR);
        helper.succeed();
    }

    // --- The herd

    @GameTest(template = "empty")
    public static void whenOneElkIsHurtTheHerdBolts(GameTestHelper helper) {
        ElkEntity hurt = elk(helper, new BlockPos(1, 1, 1));
        ElkEntity near = elk(helper, new BlockPos(3, 1, 3));
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(1, 1, 3));
        helper.assertFalse(near.isBolting(), "a calm herd isn't running");
        hurt.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
        helper.assertTrue(hurt.isBolting(), "the hurt elk should bolt");
        helper.assertTrue(near.isBolting(), "and the herd round it should bolt with it");
        helper.assertTrue(near.boltingFrom() != null && near.boltingFrom().distanceToSqr(golem.position()) < 0.01,
                "running away from whatever hurt it");
        golem.discard();
        cleanUp(helper);
        helper.succeed();
    }

    // --- A moose stands its ground

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aHurtMooseChargesWhoeverHurtIt(GameTestHelper helper) {
        MooseEntity bull = helper.spawn(ElkMoose.MOOSE.get(), new BlockPos(1, 1, 1));
        MooseEntity tame = helper.spawn(ElkMoose.MOOSE.get(), new BlockPos(3, 1, 1));
        bull.setBull(true);
        tame.setTame(true);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 1, 3));
        helper.assertTrue(bull.charges() && !tame.charges(), "a wild moose stands its ground, a trusting one doesn't");
        boolean before = Config.MOOSE_CHARGE.get();
        try {
            Config.MOOSE_CHARGE.set(false);
            helper.assertFalse(bull.charges(), "with mooseCharge off moose only walk away");
        } finally {
            Config.MOOSE_CHARGE.set(before);
        }
        if (!before) {
            golem.discard();
            cleanUp(helper);
            helper.succeed();
            return;
        }
        // Hurt a little after they're spawned (a hurt in a mob's first tick has the same timestamp its goals start from).
        helper.runAfterDelay(10, () -> {
            bull.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
            tame.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(bull.getTarget() == golem, "the hurt moose turns on whoever hurt it");
            helper.assertTrue(tame.getTarget() == null, "a trusting moose doesn't");
            golem.discard();
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aCowMooseGuardsHerCalf(GameTestHelper helper) {
        MooseEntity cow = moose(helper, new BlockPos(1, 1, 1));
        cow.setBull(false);
        MooseEntity calf = moose(helper, new BlockPos(3, 1, 3));
        calf.setAge(-24000);
        helper.assertTrue(cow.calves().contains(calf), "the calf should be hers to guard");
        Player near = helper.makeMockPlayer(GameType.SURVIVAL);
        near.moveTo(calf.getX() + 2.0, calf.getY(), calf.getZ());
        Player far = helper.makeMockPlayer(GameType.SURVIVAL);
        far.moveTo(calf.getX() + MooseEntity.CALF_GUARD + 2.0, calf.getY(), calf.getZ());
        Player creative = helper.makeMockPlayer(GameType.CREATIVE);
        creative.moveTo(calf.getX() + 1.0, calf.getY(), calf.getZ());
        helper.assertTrue(cow.threatAmong(List.of(far, near)) == near, "she should turn on someone who comes close to her calf");
        helper.assertTrue(cow.threatAmong(List.of(far)) == null, "but not on someone keeping their distance");
        helper.assertTrue(cow.threatAmong(List.of(creative)) == null, "nor on a player in creative");
        helper.assertTrue(calf.threatAmong(List.of(near)) == null, "a calf guards nothing");
        cow.setBull(true);
        helper.assertTrue(cow.threatAmong(List.of(near)) == null, "and a bull leaves calves to their mothers");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Wading

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void aMooseWadesInShallowWaterAndLovesIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos shallow = new BlockPos(2, 1, 2);
        // A one-block pool with a floor, walled in so it doesn't run off.
        List<BlockPos> pool = List.of(shallow.below(), shallow.north(), shallow.south(), shallow.east(), shallow.west());
        pool.forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        helper.setBlock(shallow, Blocks.WATER);
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.WATER);
        }
        helper.assertTrue(MooseWadeGoal.isWadeable(level, helper.absolutePos(shallow)), "a moose can stand in shallow water");
        helper.assertFalse(MooseWadeGoal.isWadeable(level, helper.absolutePos(new BlockPos(4, 3, 4))), "but not in water three deep");
        helper.assertTrue(helper.absolutePos(shallow).equals(MooseWadeGoal.findWade(level, helper.absolutePos(new BlockPos(0, 1, 0)))),
                "a moose looking for a wade should find the shallow water");
        for (int y = 1; y <= 3; y++) {
            helper.setBlock(new BlockPos(4, y, 4), Blocks.AIR);
        }
        MooseEntity moose = moose(helper, shallow);
        helper.assertTrue(moose.wantsAWade() && !moose.hadAWadeToday(), "a moose that's never waded wants to");
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(moose.isWading(), "standing in the water it's wading");
            helper.assertTrue(moose.hadAWadeToday() && !moose.wantsAWade(), "and it remembers its wade");
            helper.assertTrue(AnimalCare.isGrazing(moose), "browsing the water plants counts as grazing");
            if (Config.ANIMAL_CARE.get()) {
                helper.assertTrue(AnimalCare.reasons(moose).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents
                        contents && contents.getKey().equals("care.reikosfarming.reason.waded")), "and its mood says it had a wade");
            }
            cleanUp(helper);
            helper.setBlock(shallow, Blocks.AIR);
            pool.forEach(pos -> helper.setBlock(pos, Blocks.AIR));
            helper.succeed();
        });
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void elkAndMooseAreFarmAnimalsOfTheNorthWoods(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.MEADOW)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), ElkMoose.ELK.get()), "elk should spawn in " + key.location());
        }
        for (var key : List.of(Biomes.TAIGA, Biomes.SNOWY_TAIGA, Biomes.SWAMP)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), ElkMoose.MOOSE.get()), "moose should spawn in " + key.location());
        }
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), ElkMoose.ELK.get())
                || RatiteTests.spawns(biomes.getOrThrow(Biomes.DESERT), ElkMoose.MOOSE.get()), "neither lives in the desert");
        EntityType<?> elk = ElkMoose.ELK.get();
        EntityType<?> moose = ElkMoose.MOOSE.get();
        for (EntityType<?> type : List.of(elk, moose)) {
            helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED), "a Feeding Trough should feed " + type);
            helper.assertTrue(type.is(FarmDogs.HERDS), "the Farm Dog should herd " + type);
            helper.assertTrue(type.is(AnimalCare.CARED_FOR), type + " should be looked after by animal care");
            helper.assertTrue(type.is(Tanning.HIDE_ANIMALS), type + " should leave a Raw Hide for tanning");
        }
        helper.assertTrue(elk.is(GameFences.LEAPERS) && !moose.is(GameFences.LEAPERS), "an elk leaps fences, a moose doesn't");
        helper.assertTrue(moose.is(Tanning.BIG_HIDE_ANIMALS) && !elk.is(Tanning.BIG_HIDE_ANIMALS), "a moose's hide makes two Raw Hides");
        elk(helper, SPOT).kill();
        moose(helper, SPOT).kill();
        helper.assertTrue(dropped(helper, Deer.RAW_VENISON.get()) >= 3, "elk and moose should give venison");
        cleanUp(helper);
        helper.succeed();
    }

    // --- Helpers

    private static ElkEntity elk(GameTestHelper helper, BlockPos pos) {
        ElkEntity elk = helper.spawn(ElkMoose.ELK.get(), pos);
        elk.setNoAi(true);
        return elk;
    }

    private static MooseEntity moose(GameTestHelper helper, BlockPos pos) {
        MooseEntity moose = helper.spawn(ElkMoose.MOOSE.get(), pos);
        moose.setNoAi(true);
        return moose;
    }

    /** What two of {@code antler} on an oak slab ("A A" over " S ") craft into. */
    private static ItemStack craftsMount(ServerLevel level, Item antler) {
        ItemStack a = new ItemStack(antler);
        CraftingInput input = CraftingInput.of(3, 2, List.of(a, ItemStack.EMPTY, a.copy(), ItemStack.EMPTY, new ItemStack(Items.OAK_SLAB),
                ItemStack.EMPTY));
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static int dropped(GameTestHelper helper, Item item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, helper.getBounds().inflate(2), drop -> drop.getItem().is(item))
                .stream().mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static void cleanUp(GameTestHelper helper) {
        var area = helper.getBounds().inflate(4);
        helper.getLevel().getEntitiesOfClass(BigDeerEntity.class, area).forEach(Entity::discard);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
    }
}
