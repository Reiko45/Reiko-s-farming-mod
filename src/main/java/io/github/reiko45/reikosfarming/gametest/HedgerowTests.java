package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.ApiaryBlock;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.hedge.HedgeBirds;
import io.github.reiko45.reikosfarming.hedge.HedgeBlock;
import io.github.reiko45.reikosfarming.hedge.HedgeKind;
import io.github.reiko45.reikosfarming.hedge.HedgeWhipBlock;
import io.github.reiko45.reikosfarming.hedge.HedgerowFeature;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.liqueur.InfusionJarBlockEntity;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Tests for hedgerows: whips growing into hedges that join each other and fences, their year of blossom and berries, picking and
 * trimming them, thorns, the birds that keep bugs off crops, bees, Sloe Gin and wild hedgerows. Each test clears its hedges away
 * before it ends, so their birds and flowers don't reach the tests next door.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HedgerowTests {
    private static final BlockPos FIRST = new BlockPos(1, 1, 2);
    private static final BlockPos SECOND = new BlockPos(2, 1, 2);
    private static final BlockPos FENCE = new BlockPos(3, 1, 2);

    private HedgerowTests() {
    }

    @GameTest(template = "empty")
    public static void whipsGrowIntoAHedgeThatJoinsItsNeighboursAndFences(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            ground(helper);
            helper.setBlock(FENCE, Blocks.OAK_FENCE);
            helper.setBlock(FIRST, HedgeKind.HAWTHORN.hedge().defaultBlockState());
            helper.setBlock(SECOND, HedgeKind.HAWTHORN.whip());
            HedgeWhipBlock whip = HedgeKind.HAWTHORN.whip();
            for (int stage = 0; stage < HedgeWhipBlock.MAX_AGE; stage++) {
                whip.grow(level, helper.absolutePos(SECOND), helper.getBlockState(SECOND));
            }
            helper.assertBlockProperty(SECOND, HedgeWhipBlock.AGE, HedgeWhipBlock.MAX_AGE);
            whip.grow(level, helper.absolutePos(SECOND), helper.getBlockState(SECOND));
            BlockState hedge = helper.getBlockState(SECOND);
            helper.assertTrue(hedge.is(HedgeKind.HAWTHORN.hedge()), "a grown whip fills out into a hedge, got " + hedge);
            helper.assertTrue(hedge.getValue(FenceBlock.WEST) && hedge.getValue(FenceBlock.EAST),
                    "joined to the hedge on one side and the fence on the other, got " + hedge);
            helper.assertBlockProperty(FIRST, FenceBlock.EAST, true);
            helper.assertBlockProperty(FENCE, FenceBlock.WEST, true);
            helper.assertTrue(hedge.is(BlockTags.FENCES) && hedge.is(BlockTags.WOODEN_FENCES), "mobs can't jump it and leads tie to it");
            helper.assertTrue(hedge.getCollisionShape(level, helper.absolutePos(SECOND)).max(Direction.Axis.Y) > 1.0,
                    "it stands taller than a jump");
            // A blackthorn hedge joins the hawthorn: a hedgerow can mix them.
            helper.setBlock(SECOND.north(), HedgeKind.BLACKTHORN.hedge().grownAt(level, helper.absolutePos(SECOND.north())));
            helper.assertBlockProperty(SECOND.north(), FenceBlock.SOUTH, true);
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hedgesFruitAndArePickedButThornsScratch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            ground(helper);
            helper.setBlock(FIRST, HedgeKind.BLACKTHORN.hedge().defaultBlockState().setValue(HedgeBlock.AGE, HedgeBlock.RIPE));
            Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
            bare.setHealth(20.0F);
            helper.useBlock(FIRST, bare);
            helper.assertBlockProperty(FIRST, HedgeBlock.AGE, HedgeBlock.LEAF);
            int sloes = dropped(helper, Hedgerows.SLOES.get().getDefaultInstance());
            helper.assertTrue(sloes >= 2 && sloes <= 4, "two to four sloes, got " + sloes);
            helper.assertTrue(bare.getHealth() < 20.0F, "picking blackthorn bare-handed scratches");
            helper.useBlock(FIRST, bare);
            helper.assertTrue(dropped(helper, Hedgerows.SLOES.get().getDefaultInstance()) == sloes, "nothing more to pick in leaf");

            // In overalls, no scratch.
            Player dressed = helper.makeMockPlayer(GameType.SURVIVAL);
            dressed.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Sewing.FARM_OVERALLS.get()));
            dressed.setHealth(20.0F);
            helper.setBlock(FIRST, helper.getBlockState(FIRST).setValue(HedgeBlock.AGE, HedgeBlock.RIPE));
            helper.useBlock(FIRST, dressed);
            helper.assertTrue(dressed.getHealth() == 20.0F, "overalls keep the thorns off");

            // An elder's flowers can be picked in blossom, its berries when ripe.
            helper.setBlock(SECOND, HedgeKind.ELDER.hedge().defaultBlockState().setValue(HedgeBlock.AGE, HedgeBlock.BLOSSOM));
            helper.useBlock(SECOND, bare);
            helper.assertTrue(dropped(helper, Hedgerows.ELDERFLOWERS.get().getDefaultInstance()) >= 2, "elderflowers come off in blossom");
            helper.assertBlockProperty(SECOND, HedgeBlock.AGE, HedgeBlock.LEAF);
            helper.setBlock(SECOND, helper.getBlockState(SECOND).setValue(HedgeBlock.AGE, HedgeBlock.RIPE));
            List<ItemStack> picked = new ArrayList<>();
            helper.assertTrue(HedgeBlock.pick(level, helper.absolutePos(SECOND), helper.getBlockState(SECOND), null, picked::add), "ripe elder");
            helper.assertTrue(picked.size() == 1 && picked.get(0).is(HedgeKind.ELDER.berries()), "elderberries, got " + picked);
            // A hawthorn in blossom has nothing to pick yet; bone meal brings it on.
            helper.setBlock(SECOND, HedgeKind.HAWTHORN.hedge().defaultBlockState().setValue(HedgeBlock.AGE, HedgeBlock.BLOSSOM));
            helper.assertFalse(HedgeBlock.pick(level, helper.absolutePos(SECOND), helper.getBlockState(SECOND), null, picked::add),
                    "hawthorn flowers aren't for picking");
            HedgeKind.HAWTHORN.hedge().performBonemeal(level, level.getRandom(), helper.absolutePos(SECOND), helper.getBlockState(SECOND));
            helper.assertBlockProperty(SECOND, HedgeBlock.AGE, HedgeBlock.GREEN);
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void shearsTrimAWhipOffAGrownOutHedge(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            ground(helper);
            helper.setBlock(FIRST, HedgeKind.ELDER.hedge().defaultBlockState().setValue(HedgeBlock.AGE, HedgeBlock.GREEN));
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
            useHeld(helper, player, FIRST);
            helper.assertBlockProperty(FIRST, HedgeBlock.AGE, HedgeBlock.LEAF);
            helper.assertTrue(dropped(helper, HedgeKind.ELDER.whip().asItem().getDefaultInstance()) == 1, "one whip trimmed off");
            helper.assertTrue(player.getMainHandItem().getDamageValue() == 1, "the shears wear a little");
            useHeld(helper, player, FIRST);
            helper.assertTrue(dropped(helper, HedgeKind.ELDER.whip().asItem().getDefaultInstance()) == 1,
                    "a hedge just trimmed has nothing to trim until it grows out again");
            helper.assertTrue(level.getBlockState(helper.absolutePos(FIRST)).is(Hedgerows.HEDGES_TAG), "and stays a hedge");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thornyHedgesScratchMonstersButNotLivestock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Zombie zombie = null;
        Zombie byElder = null;
        Cow cow = null;
        try {
            ground(helper);
            helper.setBlock(FIRST, HedgeKind.HAWTHORN.hedge().defaultBlockState());
            helper.setBlock(new BlockPos(3, 1, 2), HedgeKind.ELDER.hedge().defaultBlockState());
            zombie = pressedAgainst(helper, EntityType.ZOMBIE, new Vec3(1.5, 1, 1.65));
            byElder = pressedAgainst(helper, EntityType.ZOMBIE, new Vec3(3.5, 1, 1.65));
            cow = pressedAgainst(helper, EntityType.COW, new Vec3(1.5, 1, 3.2));
            HedgeBlock.scratch(zombie);
            HedgeBlock.scratch(byElder);
            HedgeBlock.scratch(cow);
            helper.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "a zombie pushing into hawthorn gets scratched");
            helper.assertTrue(byElder.getHealth() == byElder.getMaxHealth(), "elder has no thorns");
            helper.assertTrue(cow.getHealth() == cow.getMaxHealth(), "livestock are fenced in, not hurt");
            helper.assertTrue(level.damageSources().source(Hedgerows.HEDGE_THORNS).is(Sewing.THORNY), "hedge thorns count as thorns");
        } finally {
            for (var mob : new net.minecraft.world.entity.Mob[] {zombie, byElder, cow}) {
                if (mob != null) {
                    mob.discard();
                }
            }
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void birdsInAHedgeKeepPestsOffCropsNearby(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos crop = new BlockPos(3, 1, 3);
        BlockPos at = helper.absolutePos(crop);
        double chance = Config.HEDGE_BIRD_CHANCE.get();
        try {
            Config.HEDGE_BIRD_CHANCE.set(1.0);
            helper.setBlock(crop.below(), Blocks.FARMLAND);
            helper.setBlock(crop, Blocks.WHEAT);
            helper.assertFalse(HedgeBirds.watchOver(level, at), "no hedge, no birds");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.PESTS), "pests settle with no birds about");

            ground(helper);
            helper.setBlock(FIRST, HedgeKind.HAWTHORN.hedge().defaultBlockState());
            helper.assertTrue(HedgeBirds.watchOver(level, at), "a hedge's birds watch over crops nearby");
            helper.assertFalse(CropDiseases.tick(level, at, helper.getBlockState(crop), level.random, 0.0), "the crop grows on");
            helper.assertTrue(CropDiseases.getAffliction(level, at) == null, "the birds ate the pests");
            helper.assertFalse(CropDiseases.infect(level, at, Affliction.PESTS), "and new pests don't settle");
            helper.assertTrue(CropDiseases.infect(level, at, Affliction.BLIGHT), "birds do nothing about blight");
        } finally {
            Config.HEDGE_BIRD_CHANCE.set(chance);
            CropDiseases.forget(level, at);
            helper.setBlock(crop, Blocks.AIR);
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beesTakeHedgesForFlowers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos apiary = new BlockPos(4, 1, 4);
        try {
            ground(helper);
            helper.setBlock(FIRST, HedgeKind.ELDER.hedge().defaultBlockState().setValue(HedgeBlock.AGE, HedgeBlock.BLOSSOM));
            helper.assertTrue(helper.getBlockState(FIRST).is(BlockTags.FLOWERS) && helper.getBlockState(FIRST).is(BlockTags.BEE_GROWABLES),
                    "bees feed on hedges and help them on");
            helper.assertTrue(ApiaryBlock.hasFlowersNearby(level, helper.absolutePos(apiary)), "an Apiary counts a hedge as flowers");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sloesSteepInGinIntoSloeGin(GameTestHelper helper) {
        BlockPos jarPos = new BlockPos(2, 1, 2);
        helper.setBlock(jarPos, Liqueurs.INFUSION_JAR.get());
        InfusionJarBlockEntity jar = helper.getBlockEntity(jarPos);
        jar.add(new ItemStack(Spirits.GIN.get()), false);
        jar.add(new ItemStack(Hedgerows.SLOES.get()), false);
        jar.add(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(jar.currentRecipe().map(recipe -> recipe.result().is(Hedgerows.SLOE_GIN.get())).orElse(false),
                "gin, sloes and sugar steep into Sloe Gin, not plain berry liqueur");
        jar.steep(1_000_000);
        ItemStack gin = jar.takeLiqueur();
        helper.assertTrue(gin.is(Hedgerows.SLOE_GIN.get()) && gin.is(Liqueurs.LIQUEURS), "Sloe Gin is a liqueur, got " + gin);

        // Other spirits with sloes make berry liqueur, as before.
        helper.setBlock(jarPos, Blocks.AIR);
        helper.setBlock(jarPos, Liqueurs.INFUSION_JAR.get());
        InfusionJarBlockEntity other = helper.getBlockEntity(jarPos);
        other.add(new ItemStack(Spirits.VODKA.get()), false);
        other.add(new ItemStack(Hedgerows.SLOES.get()), false);
        other.add(new ItemStack(Items.SUGAR), false);
        helper.assertTrue(other.currentRecipe().map(recipe -> recipe.result().is(Liqueurs.BERRY_LIQUEUR.get())).orElse(false),
                "vodka and sloes make Berry Liqueur");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildHedgerowsGrowInAJoinedRowInFruit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        try {
            for (int x = 0; x < 5; x++) {
                for (int z = 0; z < 5; z++) {
                    helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
                }
            }
            HedgerowFeature.Config config = new HedgerowFeature.Config(HedgeKind.HAWTHORN.hedge(), ConstantInt.of(3));
            helper.assertTrue(Hedgerows.HEDGEROW_FEATURE.get().place(config, level, level.getChunkSource().getGenerator(),
                    RandomSource.create(7), helper.absolutePos(new BlockPos(2, 1, 2))), "a hedgerow grows");
            List<BlockState> row = new ArrayList<>();
            BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(4, 1, 4))).forEach(pos -> {
                if (level.getBlockState(pos).is(HedgeKind.HAWTHORN.hedge())) {
                    row.add(level.getBlockState(pos));
                }
            });
            helper.assertTrue(row.size() == 3, "three hedges in a row, got " + row.size());
            helper.assertTrue(row.stream().allMatch(HedgeBlock::isRipe), "in fruit");
            long joins = row.stream().mapToLong(state -> Direction.Plane.HORIZONTAL.stream()
                    .filter(side -> state.getValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(side))).count()).sum();
            helper.assertTrue(joins == 4, "joined end to end, got " + joins + " joins");
        } finally {
            clear(helper);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wanderingTradersSellWhips(GameTestHelper helper) {
        var event = new net.neoforged.neoforge.event.village.WandererTradesEvent(new ArrayList<>(), new ArrayList<>(),
                helper.getLevel().registryAccess());
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        List<ItemStack> sold = new ArrayList<>();
        for (var listing : event.getGenericTrades()) {
            var offer = listing.getOffer(null, helper.getLevel().getRandom());
            if (offer != null) {
                sold.add(offer.getResult());
            }
        }
        for (HedgeKind kind : HedgeKind.values()) {
            helper.assertTrue(sold.stream().anyMatch(stack -> stack.is(kind.whip().asItem())), "a trader sells " + kind + " whips");
        }
        helper.succeed();
    }

    /** Grass under the hedges' row. */
    private static void ground(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            helper.setBlock(new BlockPos(x, 0, 2), Blocks.GRASS_BLOCK);
        }
    }

    /** Takes every hedge, whip and fence out of the test's space, and anything dropped. */
    private static void clear(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(BlockPos.ZERO), helper.absolutePos(new BlockPos(4, 2, 4)))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(Hedgerows.HEDGES_TAG) || state.getBlock() instanceof HedgeWhipBlock || state.is(Blocks.OAK_FENCE)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            }
        }
        level.getEntitiesOfClass(ItemEntity.class, area(helper)).forEach(ItemEntity::discard);
    }

    private static AABB area(GameTestHelper helper) {
        return new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(5, 3, 5).inflate(1);
    }

    /** How many of {@code item} lie dropped in the test's space. */
    private static int dropped(GameTestHelper helper, ItemStack item) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, area(helper)).stream()
                .filter(entity -> entity.getItem().is(item.getItem())).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    /** Uses what {@code player} holds on the block at {@code pos}, as a right-click does. */
    private static void useHeld(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getBlockState(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false);
        state.useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
    }

    /** A mob of {@code type} at {@code relative}, walking into whatever is beside it, on a tick it may be scratched. */
    private static <T extends net.minecraft.world.entity.Mob> T pressedAgainst(GameTestHelper helper, EntityType<T> type, Vec3 relative) {
        T mob = helper.spawnWithNoFreeWill(type, relative);
        mob.horizontalCollision = true;
        mob.tickCount = 20;
        mob.setPos(helper.absoluteVec(relative));
        return mob;
    }
}
