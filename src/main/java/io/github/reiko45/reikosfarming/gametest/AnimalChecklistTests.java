package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklist;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklistPayload;
import io.github.reiko45.reikosfarming.checklist.Habitat;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** Tests for the Animal Checklist: what's on it, where its animals are listed, and finding them by looking. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnimalChecklistTests {
    private AnimalChecklistTests() {
    }

    private static AnimalChecklist.Checklist checklist(GameTestHelper helper) {
        return AnimalChecklist.current(helper.getLevel().getServer());
    }

    private static EntityType<?> ours(String name) {
        return BuiltInRegistries.ENTITY_TYPE.getOptional(ReikosFarming.id(name)).orElseThrow();
    }

    @GameTest(template = "empty")
    public static void everyAnimalIsOnTheListByItself(GameTestHelper helper) {
        AnimalChecklist.Checklist checklist = checklist(helper);
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String mod = BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace();
            boolean living = DefaultAttributes.hasSupplier(type);
            if (mod.equals(ReikosFarming.MOD_ID) && living && type.getCategory() != MobCategory.MONSTER && !type.is(AnimalChecklist.IGNORED)) {
                helper.assertTrue(checklist.byType().containsKey(type), type + " should be on the checklist without being added");
            }
            if ((!living || !type.getCategory().isFriendly()) && !type.is(AnimalChecklist.EXTRA)) {
                helper.assertFalse(checklist.byType().containsKey(type), type + " isn't an animal");
            }
        }
        for (EntityType<?> type : List.of(EntityType.VILLAGER, EntityType.PLAYER, EntityType.ARMOR_STAND, EntityType.IRON_GOLEM,
                EntityType.WANDERING_TRADER, EntityType.TADPOLE, EntityType.ZOMBIE, ours("farm_golem"), ours("farm_wagon"))) {
            helper.assertFalse(checklist.byType().containsKey(type), type + " should be left off the checklist");
        }
        int bySection = checklist.sections().values().stream().mapToInt(List::size).sum();
        helper.assertTrue(bySection == checklist.size(), "every animal should be in exactly one section");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void animalsAreListedWhereTheyLive(GameTestHelper helper) {
        AnimalChecklist.Checklist checklist = checklist(helper);
        Map<EntityType<?>, Habitat> homes = Map.ofEntries(
                Map.entry(EntityType.COW, Habitat.WIDESPREAD), Map.entry(EntityType.PANDA, Habitat.JUNGLE),
                Map.entry(EntityType.BAT, Habitat.CAVES), Map.entry(EntityType.AXOLOTL, Habitat.CAVES),
                Map.entry(EntityType.GOAT, Habitat.MOUNTAINS), Map.entry(EntityType.FROG, Habitat.WETLANDS),
                Map.entry(EntityType.TURTLE, Habitat.SHORE), Map.entry(EntityType.TROPICAL_FISH, Habitat.OCEAN), Map.entry(EntityType.STRIDER, Habitat.ELSEWHERE),
                Map.entry(EntityType.SNIFFER, Habitat.FARM), Map.entry(ours("elephant"), Habitat.SAVANNA),
                Map.entry(ours("rattlesnake"), Habitat.DESERT), Map.entry(ours("squirrel"), Habitat.FOREST),
                Map.entry(ours("musk_ox"), Habitat.SNOW), Map.entry(ours("wild_horse"), Habitat.PLAINS),
                Map.entry(ours("alligator"), Habitat.WETLANDS), Map.entry(ours("anglerfish"), Habitat.OCEAN),
                Map.entry(ours("olm"), Habitat.CAVES), Map.entry(ours("hermit_crab"), Habitat.SHORE),
                Map.entry(ours("leafcutter_ant"), Habitat.FARM), Map.entry(ours("butterfly"), Habitat.FARM));
        homes.forEach((type, home) -> {
            AnimalChecklist.Entry entry = checklist.byType().get(type);
            helper.assertTrue(entry != null && entry.habitat() == home, type + " should be under " + home + ", but is " + entry);
            helper.assertTrue(entry.biomes().isEmpty() == (home == Habitat.FARM), type + " should have its biomes: " + entry.biomes());
        });
        helper.succeed();
    }

    /** A player ten blocks from {@code animal}, looking at it. */
    private static Player watcher(GameTestHelper helper, Mob animal) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(helper.absoluteVec(new Vec3(11.5, 2, 6.5)));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, animal.getBoundingBox().getCenter());
        return player;
    }

    private static Mob still(GameTestHelper helper, EntityType<? extends Mob> type) {
        Mob animal = helper.spawnWithNoFreeWill(type, new Vec3(1.5, 2, 6.5));
        animal.setNoGravity(true);
        return animal;
    }

    private static void wall(GameTestHelper helper, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(6, 2, 0), new BlockPos(6, 4, 12))) {
            helper.setBlock(pos.immutable(), block);
        }
    }

    @GameTest(template = "dog_yard")
    public static void aGoodLookFindsAnAnimalOnce(GameTestHelper helper) {
        Mob pig = still(helper, EntityType.PIG);
        Player player = watcher(helper, pig);
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);

        player.setYRot(player.getYRot() + 180);
        player.setYHeadRot(player.getYRot());
        AnimalChecklist.look(player);
        helper.assertFalse(AnimalChecklist.found(player).contains(key), "an animal behind your back isn't found");

        player.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        wall(helper, Blocks.STONE);
        AnimalChecklist.look(player);
        helper.assertFalse(AnimalChecklist.found(player).contains(key), "an animal behind a wall isn't found");

        wall(helper, Blocks.GLASS);
        AnimalChecklist.look(player);
        helper.assertTrue(AnimalChecklist.found(player).contains(key), "an animal behind glass should be found");
        helper.assertTrue(AnimalChecklist.find(player, List.of(EntityType.PIG)) == 0, "it's only new once");
        wall(helper, Blocks.AIR);
        helper.succeed();
    }

    @GameTest(template = "dog_yard")
    public static void aSpyglassFindsAnimalsFartherOff(GameTestHelper helper) {
        Mob pig = still(helper, EntityType.PIG);
        Player player = watcher(helper, pig);
        ResourceLocation key = BuiltInRegistries.ENTITY_TYPE.getKey(EntityType.PIG);
        int range = Config.ANIMAL_CHECKLIST_RANGE.get();
        try {
            Config.ANIMAL_CHECKLIST_RANGE.set(5);
            AnimalChecklist.look(player);
            helper.assertFalse(AnimalChecklist.found(player).contains(key), "ten blocks is too far off with a range of five");

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SPYGLASS));
            player.startUsingItem(InteractionHand.MAIN_HAND);
            player.setYRot(player.getYRot() + 20);
            player.setYHeadRot(player.getYRot());
            AnimalChecklist.look(player);
            helper.assertFalse(AnimalChecklist.found(player).contains(key), "a spyglass only shows what it's pointed at");

            player.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
            AnimalChecklist.look(player);
            helper.assertTrue(AnimalChecklist.found(player).contains(key), "a pig in the spyglass should be found");
        } finally {
            Config.ANIMAL_CHECKLIST_RANGE.set(range);
        }
        helper.succeed();
    }

    @GameTest(template = "dog_yard")
    public static void theChecklistCanBeTurnedOff(GameTestHelper helper) {
        Player player = watcher(helper, still(helper, EntityType.PIG));
        try {
            Config.ANIMAL_CHECKLIST.set(false);
            helper.assertTrue(AnimalChecklist.look(player) == 0, "nothing should be found with the checklist off");
        } finally {
            Config.ANIMAL_CHECKLIST.set(true);
        }
        helper.assertTrue(AnimalChecklist.look(player) >= 1, "and the pig once it's on again");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void findingEveryAnimalFillsTheChecklist(GameTestHelper helper) {
        AnimalChecklist.Checklist checklist = checklist(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List<AnimalChecklist.Entry> forest = checklist.sections().get(Habitat.FOREST);
        AnimalChecklist.find(player, forest.stream().map(AnimalChecklist.Entry::type).collect(Collectors.toSet()));
        Set<ResourceLocation> found = AnimalChecklist.found(player);
        helper.assertTrue(checklist.complete(Habitat.FOREST, found) && !checklist.complete(Habitat.OCEAN, found) && !checklist.complete(found),
                "only the forest should be full");
        helper.assertTrue(checklist.found(found) == forest.size(), "the count should be the forest's");
        AnimalChecklist.find(player, checklist.byType().keySet());
        helper.assertTrue(checklist.complete(AnimalChecklist.found(player)), "every animal should be found");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theListReachesTheClientWhole(GameTestHelper helper) {
        AnimalChecklist.Checklist checklist = checklist(helper);
        AnimalChecklistPayload sent = new AnimalChecklistPayload(true, checklist.entries(), List.of(ReikosFarming.id("elephant")));
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        AnimalChecklistPayload.STREAM_CODEC.encode(buffer, sent);
        int size = buffer.readableBytes();
        AnimalChecklistPayload received = AnimalChecklistPayload.STREAM_CODEC.decode(buffer);
        helper.assertTrue(received.equals(sent), "the list should arrive as it was sent");
        helper.assertTrue(size < 32768, "the list should be small to send, but is " + size + " bytes");
        helper.succeed();
    }
}
