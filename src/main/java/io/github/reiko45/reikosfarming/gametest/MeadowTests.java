package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.ApiaryColony;
import io.github.reiko45.reikosfarming.bees.BeeQueens;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.fruit.CitrusKind;
import io.github.reiko45.reikosfarming.fruit.CitrusPotBlock;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.Bloom;
import io.github.reiko45.reikosfarming.meadow.HoneyFlavor;
import io.github.reiko45.reikosfarming.meadow.MeadowSurvey;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.meadow.SeedMixItem;
import io.github.reiko45.reikosfarming.meadow.WildflowerKind;
import io.github.reiko45.reikosfarming.meadow.WildflowerSproutBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/**
 * Tests for wildflower meadows: seed mixes and the sprouts they scatter, the five wildflowers, the flowers bees feed on round
 * a hive, flavoured honey from Apiaries, beehives, Honey Frames and dispensers, and what flavoured honey does.
 *
 * <p>The meadow tests use the big empty field, so the eight blocks a hive looks round stay inside the test.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MeadowTests {
    private static final String FIELD = "golem_field";
    private static final BlockPos HIVE = new BlockPos(7, 1, 7);
    private static final BlockPos SOWN = new BlockPos(2, 0, 2);

    private MeadowTests() {
    }

    // --- Seed mixes and wildflowers

    @GameTest(template = "empty")
    public static void seedMixesScatterSproutsThatBloomIntoTheirFlower(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
        helper.setBlock(SOWN.above().east(), Blocks.SHORT_GRASS);

        // Thrown on the grass, a Lavender mix brings up lavender sprouts round about, and is used up.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack mix = new ItemStack(Meadows.seedMix(WildflowerKind.LAVENDER), 2);
        int sprouts = 0;
        for (int tries = 0; tries < 20 && sprouts == 0; tries++) {
            useOn(helper, player, mix, SOWN);
            sprouts = sprouts(helper);
        }
        helper.assertTrue(sprouts > 0, "a seed mix should bring up sprouts");
        helper.assertTrue(mix.getCount() < 2, "scattering a mix should use a bag");
        List<BlockPos> sprouted = new ArrayList<>();
        BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(4, 1, 4))).forEach(pos -> {
            BlockState state = level.getBlockState(pos);
            if (state.is(Meadows.WILDFLOWER_SPROUT.get())) {
                helper.assertTrue(state.getValue(WildflowerSproutBlock.BLOOM) == Bloom.LAVENDER, "a Lavender mix should sow lavender, got "
                        + state.getValue(WildflowerSproutBlock.BLOOM));
                sprouted.add(pos.immutable());
            }
        });

        // Each sprout blooms into lavender, by itself in time or with bone meal.
        BlockPos first = sprouted.get(0);
        WildflowerSproutBlock.bloom(level, first, level.getBlockState(first));
        helper.assertTrue(level.getBlockState(first).is(Meadows.flower(WildflowerKind.LAVENDER)), "the sprout should bloom into lavender");
        for (BlockPos pos : sprouted.subList(1, sprouted.size())) {
            BlockState sprout = level.getBlockState(pos);
            WildflowerSproutBlock block = Meadows.WILDFLOWER_SPROUT.get();
            helper.assertTrue(block.isValidBonemealTarget(level, pos, sprout), "bone meal should bring a sprout on");
            block.performBonemeal(level, level.getRandom(), pos, sprout);
            helper.assertTrue(level.getBlockState(pos).is(Meadows.flower(WildflowerKind.LAVENDER)), "bone meal should bloom it into lavender");
        }

        // The Meadow mix sows any meadow flower; a mix on stone does nothing.
        helper.setBlock(SOWN.above(), Blocks.STONE);
        ItemStack meadowMix = new ItemStack(Meadows.MEADOW_SEED_MIX.get());
        useOn(helper, player, meadowMix, SOWN.above());
        helper.assertTrue(meadowMix.getCount() == 1, "a mix thrown on stone should be kept");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wildflowersMakeMixesDyesAndPotsAndGrowWild(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (WildflowerKind kind : WildflowerKind.values()) {
            Item flower = Meadows.flower(kind).asItem();
            BlockState state = Meadows.flower(kind).defaultBlockState();
            helper.assertTrue(state.is(BlockTags.FLOWERS) && state.is(BlockTags.SMALL_FLOWERS), kind + " should be a small flower bees know");
            helper.assertTrue(new ItemStack(flower).is(ItemTags.SMALL_FLOWERS), kind + " should be a small flower item");
            helper.assertTrue(MeadowSurvey.flavorOf(state) == kind.honey(), kind + " should give " + kind.honey() + " honey");

            // Two flowers and wheat seeds make two bags of its mix; one flower makes its dye.
            ItemStack mix = craft(level, CraftingInput.of(3, 1, List.of(new ItemStack(flower), new ItemStack(flower), new ItemStack(Items.WHEAT_SEEDS))));
            helper.assertTrue(mix.is(Meadows.seedMix(kind)) && mix.getCount() == 2, "two " + kind + " and wheat seeds should make two mixes, got " + mix);
            ItemStack dye = craft(level, CraftingInput.of(1, 1, List.of(new ItemStack(flower))));
            helper.assertTrue(dye.getItem() instanceof DyeItem dyeItem && dyeItem.getDyeColor() == kind.dye(), kind + " should make " + kind.dye() + " dye, got " + dye);

            // It goes in a flower pot, and grows wild somewhere.
            BlockPos pot = new BlockPos(1 + kind.ordinal() % 3, 1, 1 + kind.ordinal() / 3);
            helper.setBlock(pot, Blocks.FLOWER_POT);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack held = new ItemStack(flower);
            player.setItemInHand(InteractionHand.MAIN_HAND, held);
            BlockPos at = helper.absolutePos(pot);
            helper.getBlockState(pot).useItemOn(held, level, player, InteractionHand.MAIN_HAND,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            helper.assertBlockPresent(Meadows.POTTED_FLOWERS.get(kind).get(), pot);
            helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getTag(Meadows.wildBiomes(kind))
                    .map(tag -> tag.size() > 0).orElse(false), kind + " should grow wild in some biomes");
            helper.assertTrue(new ItemStack(flower).getItemHolder().getData(NeoForgeDataMaps.COMPOSTABLES) != null, kind + " should compost");
        }
        helper.assertTrue(level.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.MEADOW)
                .is(Meadows.wildBiomes(WildflowerKind.LAVENDER)), "lavender should grow wild in meadows");

        // Any three small flowers and wheat seeds make three of the Meadow mix.
        ItemStack meadow = craft(level, CraftingInput.of(2, 2, List.of(new ItemStack(Items.DANDELION), new ItemStack(Items.CORNFLOWER),
                new ItemStack(Meadows.flower(WildflowerKind.CLOVER)), new ItemStack(Items.WHEAT_SEEDS))));
        helper.assertTrue(meadow.is(Meadows.MEADOW_SEED_MIX.get()) && meadow.getCount() == 3, "three flowers and wheat seeds should make three Meadow mixes, got " + meadow);

        // Wandering traders sell the mixes, and everything is in the creative tab.
        List<VillagerTrades.ItemListing> generic = new ArrayList<>();
        NeoForge.EVENT_BUS.post(new WandererTradesEvent(generic, new ArrayList<>(), level.registryAccess()));
        helper.assertTrue(generic.stream().map(listing -> listing.getOffer(null, level.getRandom()))
                .anyMatch(offer -> offer != null && offer.getResult().getItem() instanceof SeedMixItem), "wandering traders should sell seed mixes");
        for (var item : Meadows.ITEMS) {
            helper.assertTrue(ModRegistries.creativeTabItems().stream().anyMatch(listed -> listed.get() == item.get()), item.getId() + " should be in the tab");
        }
        helper.succeed();
    }

    // --- Flavoured honey

    @GameTest(template = FIELD)
    public static void theFlowersRoundAHiveFlavourItsHoney(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        grass(helper);
        helper.setBlock(HIVE, Bees.APIARY.get().defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        BlockPos hive = helper.absolutePos(HIVE);

        // A few flowers aren't enough for any flavour: plain honey.
        List<BlockPos> ring = ring();
        for (int i = 0; i < MeadowSurvey.MIN_FLOWERS - 1; i++) {
            helper.setBlock(ring.get(i), Meadows.flower(WildflowerKind.LAVENDER));
        }
        MeadowSurvey few = MeadowSurvey.around(level, hive);
        helper.assertTrue(few.flowers() == MeadowSurvey.MIN_FLOWERS - 1 && few.flavor() == null, "too few flowers give plain honey, got " + few);
        helper.assertTrue(Meadows.honeyFrom(level, hive).is(Items.HONEY_BOTTLE), "and a bottle fills with plain honey");

        // Mostly lavender: lavender honey, from the Apiary with a glass bottle.
        helper.setBlock(ring.get(MeadowSurvey.MIN_FLOWERS - 1), Meadows.flower(WildflowerKind.LAVENDER));
        helper.setBlock(ring.get(MeadowSurvey.MIN_FLOWERS), Blocks.DANDELION);
        MeadowSurvey lavender = MeadowSurvey.around(level, hive);
        helper.assertTrue(lavender.flavor() == HoneyFlavor.LAVENDER && !lavender.isMeadow(), "six lavender and a dandelion give lavender honey, got " + lavender);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.getBlockState(HIVE).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(hive), Direction.NORTH, hive, false));
        helper.assertTrue(player.getMainHandItem().is(Meadows.HONEYS.get(HoneyFlavor.LAVENDER).get()),
                "the Apiary should fill a bottle with Lavender Honey, got " + player.getMainHandItem());
        helper.assertTrue(helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "and its honey should be taken");

        // A mix of flowers, as many as a meadow: Wildflower Honey.
        for (int i = MeadowSurvey.MIN_FLOWERS + 1; i < MeadowSurvey.MEADOW_FLOWERS + 2; i++) {
            helper.setBlock(ring.get(i), i % 2 == 0 ? Blocks.POPPY : Meadows.flower(WildflowerKind.CLOVER));
        }
        MeadowSurvey mixed = MeadowSurvey.around(level, hive);
        helper.assertTrue(mixed.isMeadow() && mixed.flavor() == HoneyFlavor.WILDFLOWER, "a mixed meadow gives Wildflower Honey, got " + mixed);

        // Sunflowers in flower and citrus trees in blossom count; a sunflower crop still growing, or a tree in a pot not yet in
        // blossom, doesn't.
        CropBlock sunflower = Sunflowers.SUNFLOWER_CROP.get();
        BlockState pot = GreenhouseFruits.CITRUS_POT.get().defaultBlockState().setValue(CitrusPotBlock.TREE, CitrusKind.LEMON);
        helper.assertTrue(MeadowSurvey.isFlower(sunflower.getStateForAge(sunflower.getMaxAge())), "a ripe sunflower crop is a flower");
        helper.assertTrue(MeadowSurvey.flavorOf(sunflower.getStateForAge(sunflower.getMaxAge())) == HoneyFlavor.SUNFLOWER, "for Sunflower Honey");
        helper.assertFalse(MeadowSurvey.isFlower(sunflower.getStateForAge(0)), "a young one isn't");
        helper.assertTrue(MeadowSurvey.flavorOf(Blocks.SUNFLOWER.defaultBlockState()) == HoneyFlavor.SUNFLOWER, "vanilla sunflowers make it too");
        helper.assertTrue(MeadowSurvey.isFlower(pot.setValue(CitrusPotBlock.AGE, CitrusPotBlock.BLOSSOM_AGE)), "a citrus tree in blossom is a flower");
        helper.assertTrue(MeadowSurvey.flavorOf(pot.setValue(CitrusPotBlock.AGE, CitrusPotBlock.BLOSSOM_AGE)) == HoneyFlavor.CITRUS, "for Citrus Blossom Honey");
        helper.assertFalse(MeadowSurvey.isFlower(pot.setValue(CitrusPotBlock.AGE, CitrusPotBlock.GROWN_AGE)), "a tree not yet in blossom isn't");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aWildBeehiveInAMeadowGivesFlavouredHoneyToo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        grass(helper);
        helper.setBlock(HIVE, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        List<BlockPos> ring = ring();
        for (int i = 0; i < 8; i++) {
            helper.setBlock(ring.get(i), Meadows.flower(WildflowerKind.CLOVER));
        }
        BlockPos hive = helper.absolutePos(HIVE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        helper.getBlockState(HIVE).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(hive), Direction.NORTH, hive, false));
        ItemStack honey = player.getMainHandItem().is(Items.GLASS_BOTTLE) ? findInInventory(player, Meadows.HONEYS.get(HoneyFlavor.CLOVER).get())
                : player.getMainHandItem();
        helper.assertTrue(honey.is(Meadows.HONEYS.get(HoneyFlavor.CLOVER).get()), "a beehive among clover should give Clover Honey, got " + honey);

        // A dispenser's bottle at a full hive fills with it too.
        BlockPos dispenser = HIVE.east();
        helper.setBlock(HIVE, Blocks.BEEHIVE.defaultBlockState().setValue(BeehiveBlock.HONEY_LEVEL, BeehiveBlock.MAX_HONEY_LEVELS));
        helper.setBlock(dispenser, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.WEST));
        DispenserBlockEntity container = (DispenserBlockEntity) helper.getBlockEntity(dispenser);
        container.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
        helper.pulseRedstone(dispenser.above(), 2);
        helper.succeedWhen(() -> {
            boolean filled = false;
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                filled |= container.getItem(slot).is(Meadows.HONEYS.get(HoneyFlavor.CLOVER).get());
            }
            helper.assertTrue(filled, "a dispensed bottle should fill with Clover Honey");
            helper.assertTrue(helper.getBlockState(HIVE).getValue(BeehiveBlock.HONEY_LEVEL) == 0, "and empty the hive");
        });
    }

    @GameTest(template = FIELD)
    public static void honeyFramesFillWithTheMeadowsHoney(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        grass(helper);
        helper.setBlock(HIVE, Bees.APIARY.get());
        List<BlockPos> ring = ring();
        for (int i = 0; i < 8; i++) {
            helper.setBlock(ring.get(i), Meadows.flower(WildflowerKind.HEATHER));
        }
        BeehiveBlockEntity hive = (BeehiveBlockEntity) helper.getBlockEntity(HIVE);
        BlockPos pos = helper.absolutePos(HIVE);
        BeeQueens.addFrame(hive);
        ApiaryColony colony = BeeQueens.colony(hive);
        for (int i = 0; i < BeeQueens.FRAME_TRIPS * 2 && colony.filledFrames() == 0; i++) {
            BeeQueens.deliver(level, pos, hive, level.getRandom());
        }
        helper.assertTrue(colony.filledFrames() == 1, "the frame should fill");
        ItemStack frame = BeeQueens.takeOne(hive);
        while (!frame.isEmpty() && !frame.is(BeeQueens.HONEY_FRAME.get())) {
            frame = BeeQueens.takeOne(hive); // Royal Jelly comes out first
        }
        helper.assertTrue(frame.is(BeeQueens.HONEY_FRAME.get()) && frame.get(Meadows.HONEY_FLAVOR.get()) == HoneyFlavor.HEATHER,
                "a frame filled among heather should carry Heather Honey, got " + frame + " " + frame.getComponents());

        // It drains into Heather Honey; a plain frame into plain honey.
        ItemStack honey = craft(level, CraftingInput.of(3, 1, List.of(frame.copyWithCount(1), new ItemStack(Items.GLASS_BOTTLE),
                new ItemStack(Items.GLASS_BOTTLE))));
        helper.assertTrue(honey.is(Meadows.HONEYS.get(HoneyFlavor.HEATHER).get()) && honey.getCount() == 2,
                "a heather frame should drain into two Heather Honey, got " + honey);
        ItemStack plain = craft(level, CraftingInput.of(3, 1, List.of(new ItemStack(BeeQueens.HONEY_FRAME.get()), new ItemStack(Items.GLASS_BOTTLE),
                new ItemStack(Items.GLASS_BOTTLE))));
        helper.assertTrue(plain.is(Items.HONEY_BOTTLE) && plain.getCount() == 2, "a plain frame should drain into two honey bottles, got " + plain);
        ItemStack comb = craft(level, CraftingInput.of(1, 1, List.of(frame.copyWithCount(1))));
        helper.assertTrue(comb.is(Items.HONEYCOMB), "any frame should still give honeycomb, got " + comb);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void flavouredHoneyIsHoneyAndDoesItsOwnThing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (HoneyFlavor flavor : HoneyFlavor.values()) {
            ItemStack honey = Meadows.honey(flavor);
            helper.assertTrue(honey.is(Meadows.FLAVORED_HONEYS) && honey.is(Meadows.HONEY_BOTTLES) && honey.is(Tags.Items.DRINKS_HONEY)
                    && honey.is(Brewing.MEAD_HONEYS), flavor + " honey should be in the honey tags");
            helper.assertTrue(honey.getCraftingRemainingItem().is(Items.GLASS_BOTTLE), flavor + " honey should leave its bottle in recipes");
            ItemStack sugar = craft(level, CraftingInput.of(1, 1, List.of(honey.copy())));
            helper.assertTrue(sugar.is(Items.SUGAR) && sugar.getCount() == 3, flavor + " honey should make three sugar, got " + sugar);
        }
        helper.assertTrue(new ItemStack(Items.HONEY_BOTTLE).is(Meadows.HONEY_BOTTLES), "plain honey is a honey bottle too");
        helper.assertTrue(Meadows.honey(HoneyFlavor.LAVENDER).is(Drinks.HANGOVER_CURES), "Lavender Honey settles a hangover");
        helper.assertTrue(Meadows.honey(HoneyFlavor.CLOVER).is(Canning.SWEETENERS), "flavoured honey sweetens jam");

        // Recipes that took a honey bottle take any honey.
        ItemStack granola = craft(level, CraftingInput.of(2, 2, List.of(new ItemStack(Drying.DRIED_GRAIN.get()), new ItemStack(Drying.DRIED_GRAIN.get()),
                new ItemStack(Drying.DRIED_FRUIT.get()), Meadows.honey(HoneyFlavor.BUCKWHEAT))));
        helper.assertTrue(granola.is(Drying.GRANOLA_BAR.get()), "granola bars should take Buckwheat Honey, got " + granola);
        ItemStack block = craft(level, CraftingInput.of(2, 2, List.of(Meadows.honey(HoneyFlavor.CLOVER), Meadows.honey(HoneyFlavor.CLOVER),
                Meadows.honey(HoneyFlavor.CITRUS), Meadows.honey(HoneyFlavor.FIREWEED))));
        helper.assertTrue(block.is(Items.HONEY_BLOCK), "four flavoured honeys should make a honey block, got " + block);

        // Drinking them: Lavender calms nausea and tipsiness, Heather toughens, Fireweed wards off fire; the bottle comes back.
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400));
        player.addEffect(new MobEffectInstance(Drinks.TIPSY, 400));
        ItemStack left = Meadows.honey(HoneyFlavor.LAVENDER).finishUsingItem(level, player);
        helper.assertFalse(player.hasEffect(MobEffects.CONFUSION) || player.hasEffect(Drinks.TIPSY), "Lavender Honey should settle nausea and tipsiness");
        helper.assertTrue(left.is(Items.GLASS_BOTTLE), "drinking honey should leave the bottle, got " + left);
        Meadows.honey(HoneyFlavor.HEATHER).finishUsingItem(level, player);
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "Heather Honey should give Resistance");
        Meadows.honey(HoneyFlavor.FIREWEED).finishUsingItem(level, player);
        helper.assertTrue(player.hasEffect(MobEffects.FIRE_RESISTANCE), "Fireweed Honey should give Fire Resistance");
        helper.assertTrue(Meadows.honey(HoneyFlavor.CLOVER).getFoodProperties(player).saturation()
                > new ItemStack(Items.HONEY_BOTTLE).getFoodProperties(player).saturation(), "Clover Honey should be more filling");
        for (var item : Meadows.HONEY_ITEMS) {
            helper.assertTrue(ModRegistries.creativeTabItems().stream().anyMatch(listed -> listed.get() == item.get()), item.getId() + " should be in the tab");
        }
        helper.succeed();
    }

    // --- Helpers

    /** A floor of grass under the field, so flowers have somewhere to stand. */
    private static void grass(GameTestHelper helper) {
        for (int x = 1; x < 14; x++) {
            for (int z = 1; z < 14; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
            }
        }
    }

    /** Spots round the hive, two to four blocks off, kept away from the field's edges. */
    private static List<BlockPos> ring() {
        List<BlockPos> spots = new ArrayList<>();
        for (int x = 3; x <= 11; x++) {
            for (int z = 3; z <= 11; z++) {
                int dx = Math.abs(x - HIVE.getX());
                int dz = Math.abs(z - HIVE.getZ());
                if (Math.max(dx, dz) >= 2) {
                    spots.add(new BlockPos(x, 1, z));
                }
            }
        }
        return spots;
    }

    private static int sprouts(GameTestHelper helper) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 1, 0)), helper.absolutePos(new BlockPos(4, 1, 4)))) {
            if (helper.getLevel().getBlockState(pos).is(Meadows.WILDFLOWER_SPROUT.get())) {
                count++;
            }
        }
        return count;
    }

    private static void useOn(GameTestHelper helper, Player player, ItemStack stack, BlockPos at) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(at);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false)));
    }

    private static ItemStack findInInventory(Player player, Item item) {
        NonNullList<ItemStack> items = player.getInventory().items;
        return items.stream().filter(stack -> stack.is(item)).findFirst().orElse(ItemStack.EMPTY);
    }

    private static ItemStack craft(ServerLevel level, CraftingInput grid) {
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid, level.registryAccess())).orElse(ItemStack.EMPTY);
    }
}
