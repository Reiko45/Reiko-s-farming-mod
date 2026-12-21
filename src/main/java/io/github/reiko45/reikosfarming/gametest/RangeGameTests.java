package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.ranch.MuleDeerEntity;
import io.github.reiko45.reikosfarming.ranch.PronghornEntity;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import io.github.reiko45.reikosfarming.ranch.SaltLickBlock;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for mule deer, pronghorn and the Salt Lick: winning them over, a startled mule deer herd stotting away, a pronghorn's
 * flared rump sending its band flying, bucks shedding antlers and horns, the Salt Lick drawing animals for a daily lick and what
 * a lick does, its salt wearing and being built back up, and where the game lives and what it gives.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RangeGameTests {
    private static final BlockPos SPOT = new BlockPos(2, 1, 2);

    private RangeGameTests() {
    }

    // --- Winning them over

    @GameTest(template = "empty")
    public static void muleDeerAndPronghornAreWonOverByHand(GameTestHelper helper) {
        double chance = Config.DEER_TAME_CHANCE.get();
        try {
            Config.DEER_TAME_CHANCE.set(1.0);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            MuleDeerEntity deer = muleDeer(helper, SPOT);
            helper.assertTrue(deer.scares(player), "a wild mule deer keeps away from someone with nothing for it");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DEAD_BUSH, 2));
            helper.assertFalse(deer.scares(player), "but not from someone holding sagebrush");
            deer.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(deer.isTame() && deer.canFallInLove(), "fed by hand, it trusts the player and will breed");

            PronghornEntity pronghorn = pronghorn(helper, SPOT);
            helper.assertFalse(pronghorn.isFood(new ItemStack(Items.DEAD_BUSH)), "a pronghorn doesn't eat sagebrush");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DANDELION, 2));
            pronghorn.mobInteract(player, InteractionHand.MAIN_HAND);
            helper.assertTrue(pronghorn.isTame(), "fed wildflowers, a pronghorn trusts the player");
            PronghornEntity fawn = (PronghornEntity) pronghorn.getBreedOffspring(helper.getLevel(), pronghorn(helper, SPOT));
            helper.assertTrue(fawn != null && fawn.isTame(), "a fawn is born trusting");
        } finally {
            Config.DEER_TAME_CHANCE.set(chance);
        }
        cleanUp(helper);
    }

    // --- Taking fright

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aStartledMuleDeerHerdStotsAway(GameTestHelper helper) {
        MuleDeerEntity hurt = helper.spawn(RangeGame.MULE_DEER.get(), new BlockPos(1, 1, 1));
        MuleDeerEntity near = helper.spawn(RangeGame.MULE_DEER.get(), new BlockPos(3, 1, 3));
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(0, 1, 3));
        hurt.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
        helper.assertTrue(hurt.isBolting() && near.isBolting(), "hurt one, and the herd round it bolts");
        helper.succeedWhen(() -> {
            helper.assertTrue(hurt.bounds() + near.bounds() > 0, "a bolting mule deer springs away on all four feet");
            golem.discard();
            cleanUp(helper);
        });
    }

    @GameTest(template = "empty")
    public static void aPronghornFlaresItsRumpAndTheBandFlies(GameTestHelper helper) {
        PronghornEntity first = pronghorn(helper, SPOT);
        PronghornEntity band = pronghorn(helper, new BlockPos(4, 1, 4));
        MuleDeerEntity other = muleDeer(helper, new BlockPos(0, 1, 4));
        helper.assertFalse(first.isFlaring() || band.isBolting(), "a calm band isn't running");
        Vec3 danger = helper.absoluteVec(new Vec3(0.5, 1.0, 0.5));
        first.takeFright(danger);
        helper.assertTrue(first.isFlaring(), "the first to see danger flares its white rump");
        helper.assertTrue(band.isBolting() && band.boltingFrom().distanceToSqr(danger) < 0.01, "and its band flies from the danger");
        helper.assertFalse(other.isBolting(), "but a mule deer doesn't take its cue from a pronghorn");
        helper.assertTrue(PronghornEntity.HERD_ALARM > MuleDeerEntity.HERD_ALARM && PronghornEntity.SHY_DISTANCE > MuleDeerEntity.SHY_DISTANCE,
                "a pronghorn is the shyer, and its alarm carries further");
        cleanUp(helper);
    }

    // --- Antlers and horns

    @GameTest(template = "empty")
    public static void bucksShedAntlersAndHornsForTheirMounts(GameTestHelper helper) {
        MuleDeerEntity buck = muleDeer(helper, SPOT);
        buck.setBull(true);
        buck.setAntlers(BigDeerEntity.Antlers.HARD);
        helper.assertTrue(buck.nextAntlers() == BigDeerEntity.ANTLERS_SHED && buck.getAntlers() == BigDeerEntity.Antlers.NONE,
                "a mule deer buck sheds his antlers");
        PronghornEntity pronghorn = pronghorn(helper, SPOT);
        pronghorn.setBull(true);
        pronghorn.setAntlers(BigDeerEntity.Antlers.HARD);
        pronghorn.nextAntlers();
        helper.assertTrue(dropped(helper, RangeGame.MULE_DEER_ANTLER.get()) == 2 && dropped(helper, RangeGame.PRONGHORN_HORN.get()) == 2,
                "two antlers, and two horn sheaths");
        ServerLevel level = helper.getLevel();
        helper.assertTrue(craftsMount(level, RangeGame.MULE_DEER_ANTLER.get()).is(RangeGame.MULE_DEER_ANTLER_MOUNT_ITEM.get()),
                "two mule deer antlers on a slab make their mount");
        helper.assertTrue(craftsMount(level, RangeGame.PRONGHORN_HORN.get()).is(RangeGame.PRONGHORN_HORN_MOUNT_ITEM.get()),
                "and two pronghorn horns theirs");
        cleanUp(helper);
    }

    // --- The Salt Lick

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aSaltLickDrawsACowOverForALick(GameTestHelper helper) {
        helper.setBlock(SPOT, RangeGame.SALT_LICK.get());
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(0, 1, 0));
        helper.assertFalse(RangeGame.saltedToday(cow), "a cow starts with no salt");
        helper.succeedWhen(() -> {
            helper.assertTrue(RangeGame.saltedToday(cow), "the cow walks over to the Salt Lick for a lick");
            helper.assertTrue(RangeGame.moodShift(helper.getLevel(), cow) >= RangeGame.MOOD_SALT, "and it cheers her up");
            helper.assertTrue(AnimalCare.reasons(cow).stream().anyMatch(reason -> reason.getContents() instanceof TranslatableContents key
                    && key.getKey().equals("care.reikosfarming.reason.salt_lick")), "which the care report says");
            cow.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void saltMakesGameEasierToWinAndQuickerToGrow(GameTestHelper helper) {
        double chance = Config.DEER_TAME_CHANCE.get();
        try {
            Config.DEER_TAME_CHANCE.set(0.1);
            MuleDeerEntity deer = muleDeer(helper, SPOT);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            Vec3 at = deer.position().add(8.0, 0.0, 0.0);
            player.moveTo(at.x, at.y, at.z);
            helper.assertTrue(deer.scares(player) && Math.abs(RangeGame.tameChance(deer) - 0.1) < 1.0E-9,
                    "unsalted, it keeps its distance and is hard to win");
            deer.setData(RangeGame.LAST_LICK, helper.getLevel().getGameTime());
            helper.assertTrue(RangeGame.saltedToday(deer), "after a lick it's salted for the day");
            helper.assertFalse(deer.scares(player), "salted, it lets someone come closer");
            helper.assertTrue(Math.abs(RangeGame.tameChance(deer) - 0.2) < 1.0E-9, "and is twice as easily won over");
            deer.setBull(true);
            deer.setAntlers(BigDeerEntity.Antlers.VELVET);
            helper.assertTrue(RangeGame.antlerGrowth(deer) == RangeGame.SALTED_VELVET_GROWTH, "and grows its velvet twice as fast");
            deer.setData(RangeGame.LAST_LICK, helper.getLevel().getGameTime() - RangeGame.SALT_DAY - 1);
            helper.assertFalse(RangeGame.saltedToday(deer), "a day later it wants salt again");
        } finally {
            Config.DEER_TAME_CHANCE.set(chance);
        }
        cleanUp(helper);
    }

    @GameTest(template = "empty")
    public static void theSaltWearsAwayAndSaltBuildsItBack(GameTestHelper helper) {
        helper.setBlock(SPOT, RangeGame.SALT_LICK.get());
        BlockPos pos = helper.absolutePos(SPOT);
        ServerLevel level = helper.getLevel();
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(1, 1, 1));
        for (int i = 0; i < 400 && SaltLickBlock.hasSalt(level.getBlockState(pos)); i++) {
            RangeGame.lick(cow, pos);
        }
        BlockState worn = level.getBlockState(pos);
        helper.assertTrue(worn.getValue(SaltLickBlock.WEAR) == SaltLickBlock.BARE, "licked long enough, the salt is gone");
        helper.assertFalse(RangeGame.lick(cow, pos), "and there's nothing left to lick");
        helper.assertTrue(RangeGame.nearestLick(level, pos.east(2), 24).isEmpty(), "a bare lick draws nothing");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HerbPreserves.SALT.get(), 2));
        helper.useBlock(SPOT, player);
        helper.assertTrue(level.getBlockState(pos).getValue(SaltLickBlock.WEAR) == SaltLickBlock.BARE - 1
                && player.getMainHandItem().getCount() == 1, "a handful of salt builds it back up a step");
        helper.assertTrue(RangeGame.nearestLick(level, pos.east(2), 24).isPresent(), "and it draws animals again");

        // Broken, it keeps how worn it is.
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        BlockItemStateProperties state = drops.isEmpty() ? null : drops.get(0).get(DataComponents.BLOCK_STATE);
        helper.assertTrue(state != null && Integer.valueOf(SaltLickBlock.BARE - 1).equals(state.get(SaltLickBlock.WEAR)),
                "a broken Salt Lick keeps its wear, got " + drops);
        cow.discard();
        cleanUp(helper);
    }

    // --- Where they live, and what they give

    @GameTest(template = "empty")
    public static void muleDeerAndPronghornAreGameOfTheDryPlains(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.SAVANNA_PLATEAU, Biomes.WOODED_BADLANDS)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), RangeGame.MULE_DEER.get()), "mule deer should live in " + key.location());
        }
        for (var key : List.of(Biomes.SAVANNA, Biomes.SAVANNA_PLATEAU)) {
            helper.assertTrue(RatiteTests.spawns(biomes.getOrThrow(key), RangeGame.PRONGHORN.get()), "pronghorn should live in " + key.location());
        }
        helper.assertFalse(RatiteTests.spawns(biomes.getOrThrow(Biomes.TAIGA), RangeGame.PRONGHORN.get()), "but not in the taiga");
        EntityType<?> deer = RangeGame.MULE_DEER.get();
        EntityType<?> pronghorn = RangeGame.PRONGHORN.get();
        for (EntityType<?> type : List.of(deer, pronghorn)) {
            helper.assertTrue(type.is(ModTags.EntityTypes.EATS_ANIMAL_FEED) && type.is(AnimalCare.CARED_FOR) && type.is(Tanning.HIDE_ANIMALS)
                    && type.is(RangeGame.SALT_LICK_VISITORS), type + " should be farm stock that visits a Salt Lick");
        }
        helper.assertTrue(deer.is(GameFences.LEAPERS) && !pronghorn.is(GameFences.LEAPERS), "a mule deer leaps fences, a pronghorn doesn't");
        muleDeer(helper, SPOT).kill();
        pronghorn(helper, SPOT).kill();
        helper.assertTrue(dropped(helper, Deer.RAW_VENISON.get()) >= 2, "both give venison");
        cleanUp(helper);
    }

    // --- Helpers

    private static MuleDeerEntity muleDeer(GameTestHelper helper, BlockPos pos) {
        MuleDeerEntity deer = helper.spawn(RangeGame.MULE_DEER.get(), pos);
        deer.setNoAi(true);
        return deer;
    }

    private static PronghornEntity pronghorn(GameTestHelper helper, BlockPos pos) {
        PronghornEntity pronghorn = helper.spawn(RangeGame.PRONGHORN.get(), pos);
        pronghorn.setNoAi(true);
        return pronghorn;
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
        helper.succeed();
    }
}
