package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.pack.SaddlebagContainer;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Donkey;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Tests for donkeys and mules as pack animals: Saddlebags going on and coming off still packed, the harvest picked up on
 * the way, hoppers reaching into the bags, the bags dropped by an animal that dies, and pack strings tied with a lead.
 */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PackAnimalTests {
    private static final String FIELD = "golem_field";
    private static final int SIZE = 15;

    private PackAnimalTests() {
    }

    // ---- saddlebags on and off

    @GameTest(template = FIELD)
    public static void saddlebagsGoOnTamedGrownDonkeysAndMulesOnly(GameTestHelper helper) {
        floor(helper);
        Donkey donkey = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(3, 1, 3)));
        Mule mule = tame(helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(6, 1, 3)));
        Donkey wild = helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(9, 1, 3));
        Donkey foal = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(3, 1, 7)));
        foal.setAge(-24000);
        Donkey chested = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(6, 1, 7)));
        chested.setChest(true);
        AbstractHorse horse = tame(helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(9, 1, 7)));

        helper.assertTrue(PackAnimals.putOn(donkey, bags()), "a tamed donkey should take saddlebags");
        helper.assertTrue(PackAnimals.hasBags(donkey), "and carry them");
        helper.assertTrue(PackAnimals.putOn(mule, bags()), "so should a tamed mule");
        assertWhy(helper, PackAnimals.whyNoBags(donkey), "item.reikosfarming.saddlebags.already");
        assertWhy(helper, PackAnimals.whyNoBags(wild), "item.reikosfarming.saddlebags.untamed");
        assertWhy(helper, PackAnimals.whyNoBags(foal), "item.reikosfarming.saddlebags.too_young");
        assertWhy(helper, PackAnimals.whyNoBags(chested), "item.reikosfarming.saddlebags.has_chest");
        assertWhy(helper, PackAnimals.whyNoBags(horse), "item.reikosfarming.saddlebags.not_pack_animal");
        for (AbstractHorse refused : List.of(wild, foal, chested, horse)) {
            helper.assertFalse(PackAnimals.putOn(refused, bags()), refused.getName().getString() + " shouldn't take saddlebags");
            helper.assertFalse(PackAnimals.hasBags(refused), refused.getName().getString() + " shouldn't carry saddlebags");
        }
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void saddlebagsComeOffStillPacked(GameTestHelper helper) {
        floor(helper);
        Donkey donkey = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(4, 1, 4)));
        Mule mule = tame(helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(9, 1, 4)));
        Player player = player(helper, new Vec3(4.5, 1, 6.5));

        // Right-clicking with the bags buckles them on, already holding wheat.
        ItemStack packed = bags();
        packed.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.WHEAT, 10))));
        player.setItemInHand(InteractionHand.MAIN_HAND, packed);
        player.interactOn(donkey, InteractionHand.MAIN_HAND);
        helper.assertTrue(PackAnimals.hasBags(donkey), "right-clicking should buckle the bags on");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the bags should leave the hand");
        SaddlebagContainer inside = PackAnimals.bags(donkey);
        helper.assertTrue(inside.getContainerSize() == PackAnimals.BAG_SLOTS, "the bags should hold " + PackAnimals.BAG_SLOTS + " stacks");
        helper.assertTrue(inside.getItem(0).is(Items.WHEAT) && inside.getItem(0).getCount() == 10, "the wheat should come with them, has " + inside.getItem(0));
        inside.addItem(new ItemStack(Items.CARROT, 5));

        // No chest while it carries bags.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHEST));
        player.interactOn(donkey, InteractionHand.MAIN_HAND);
        helper.assertFalse(donkey.hasChest(), "a donkey with saddlebags shouldn't take a chest too");
        helper.assertTrue(player.getMainHandItem().is(Items.CHEST), "and the chest should stay in hand");

        // Sneaking with shears unbuckles them, still packed.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.setShiftKeyDown(true);
        player.interactOn(donkey, InteractionHand.MAIN_HAND);
        helper.assertFalse(PackAnimals.hasBags(donkey), "sneaking with shears should take the bags off");
        ItemStack off = player.getInventory().items.stream().filter(stack -> stack.is(PackAnimals.SADDLEBAGS_ITEM.get())).findFirst()
                .orElse(ItemStack.EMPTY);
        helper.assertFalse(off.isEmpty(), "the bags should go to the player");
        ItemContainerContents contents = off.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(count(contents, Items.WHEAT) == 10 && count(contents, Items.CARROT) == 5,
                "the bags should still hold the wheat and carrots, hold " + contents.nonEmptyStream().toList());

        // And they carry it all to the next animal.
        helper.assertTrue(PackAnimals.putOn(mule, off), "the mule should take them");
        helper.assertTrue(count(PackAnimals.bags(mule), Items.CARROT) == 5, "the carrots should go with the bags");
        helper.succeed();
    }

    // ---- the harvest picked up on the way

    @GameTest(template = FIELD, timeoutTicks = 200)
    public static void aLedDonkeyPicksUpTheHarvestItWalksOver(GameTestHelper helper) {
        floor(helper);
        Donkey led = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(3, 1, 3)));
        Donkey tethered = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(10, 1, 10)));
        PackAnimals.putOn(led, bags());
        PackAnimals.putOn(tethered, bags());
        Player player = player(helper, new Vec3(3.5, 1, 5.5));
        led.setLeashedTo(player, true);
        helper.assertTrue(PackAnimals.isLed(led), "a donkey on a lead is being led");
        helper.assertFalse(PackAnimals.isLed(tethered), "one standing free isn't");

        helper.spawnItem(Items.WHEAT, new Vec3(3.5, 1, 3.5));
        helper.spawnItem(Items.EGG, new Vec3(3.5, 1, 3.5));
        ItemEntity stone = helper.spawnItem(Items.COBBLESTONE, new Vec3(3.5, 1, 3.5));
        helper.spawnItem(Items.WHEAT, new Vec3(10.5, 1, 10.5));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    SaddlebagContainer bags = PackAnimals.bags(led);
                    helper.assertTrue(count(bags, Items.WHEAT) == 1 && count(bags, Items.EGG) == 1,
                            "the led donkey should pick up the wheat and the egg");
                })
                .thenIdle(PackAnimals.PICKUP_INTERVAL * 2)
                .thenExecute(() -> {
                    helper.assertTrue(stone.isAlive() && count(PackAnimals.bags(led), Items.COBBLESTONE) == 0, "but leave the cobblestone");
                    helper.assertTrue(PackAnimals.bags(tethered).isEmpty(), "a donkey nobody leads shouldn't pick anything up");
                })
                .thenSucceed();
    }

    @GameTest(template = FIELD)
    public static void hoppersReachIntoTheBags(GameTestHelper helper) {
        floor(helper);
        Mule mule = tame(helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(5, 1, 5)));
        IItemHandler before = mule.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, null);
        helper.assertTrue(before == null || before.getSlots() != PackAnimals.BAG_SLOTS, "a mule without bags has no bags to reach into");
        PackAnimals.putOn(mule, bags());
        IItemHandler handler = mule.getCapability(Capabilities.ItemHandler.ENTITY_AUTOMATION, null);
        helper.assertTrue(handler != null && handler.getSlots() == PackAnimals.BAG_SLOTS, "a hopper should reach the bags' 18 slots");
        ItemStack left = handler.insertItem(0, new ItemStack(Items.POTATO, 16), false);
        helper.assertTrue(left.isEmpty(), "the potatoes should go in");
        helper.assertTrue(count(PackAnimals.bags(mule), Items.POTATO) == 16, "and be in the bags");
        helper.succeed();
    }

    @GameTest(template = FIELD)
    public static void aDonkeyThatDiesDropsItsBagsStillPacked(GameTestHelper helper) {
        floor(helper);
        Donkey donkey = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(7, 1, 7)));
        PackAnimals.putOn(donkey, bags());
        PackAnimals.bags(donkey).addItem(new ItemStack(Items.BEETROOT, 7));
        donkey.kill();
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, donkey.getBoundingBox().inflate(3.0),
                item -> item.getItem().is(PackAnimals.SADDLEBAGS_ITEM.get()));
        helper.assertTrue(dropped.size() == 1, "the donkey should drop its saddlebags, dropped " + dropped.size());
        ItemContainerContents contents = dropped.getFirst().getItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        helper.assertTrue(count(contents, Items.BEETROOT) == 7, "with the beetroots still in them");
        helper.succeed();
    }

    // ---- pack strings

    @GameTest(template = FIELD)
    public static void aLeadTiesPackAnimalsNoseToTail(GameTestHelper helper) {
        floor(helper);
        Donkey first = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(3, 1, 3)));
        Mule second = tame(helper.spawnWithNoFreeWill(EntityType.MULE, new BlockPos(3, 1, 6)));
        Donkey third = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(3, 1, 9)));
        Donkey fourth = tame(helper.spawnWithNoFreeWill(EntityType.DONKEY, new BlockPos(7, 1, 9)));
        AbstractHorse horse = tame(helper.spawnWithNoFreeWill(EntityType.HORSE, new BlockPos(7, 1, 4)));
        Player player = player(helper, new Vec3(5.5, 1, 3.5));
        first.setLeashedTo(player, true);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LEAD, 8));
        player.interactOn(second, InteractionHand.MAIN_HAND);
        helper.assertTrue(second.getLeashHolder() == first, "a lead should tie the mule on behind the donkey you lead");
        helper.assertTrue(player.getMainHandItem().getCount() == 7, "using up a lead");
        player.interactOn(third, InteractionHand.MAIN_HAND);
        helper.assertTrue(third.getLeashHolder() == second, "the next one ties on at the back");
        helper.assertTrue(PackAnimals.string(first).equals(List.of(first, second, third)), "the string should run donkey, mule, donkey");
        helper.assertTrue(PackAnimals.tieOn(player, horse) == null, "a horse doesn't go in a pack string");

        int length = Config.PACK_STRING_LENGTH.get();
        Config.PACK_STRING_LENGTH.set(3);
        try {
            player.interactOn(fourth, InteractionHand.MAIN_HAND);
            helper.assertTrue(fourth.getLeashHolder() == player, "with the string full, the lead goes on the usual way");
        } finally {
            Config.PACK_STRING_LENGTH.set(length);
        }

        // Shears cut one loose; the ones behind stay tied to it.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
        player.interactOn(second, InteractionHand.MAIN_HAND);
        helper.assertFalse(second.isLeashed(), "shears should cut the mule loose");
        helper.assertTrue(third.getLeashHolder() == second, "the donkey behind stays tied to the mule");
        helper.assertTrue(PackAnimals.string(first).equals(List.of(first)), "the string should be just the first donkey now");
        helper.assertFalse(PackAnimals.cutLoose(first, player), "shears don't cut the lead in your own hand");
        helper.assertTrue(first.getLeashHolder() == player, "the first donkey stays on your lead");
        helper.succeed();
    }

    // ---- helpers

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.SMOOTH_STONE);
            }
        }
    }

    private static <T extends AbstractHorse> T tame(T animal) {
        animal.setTamed(true);
        return animal;
    }

    private static ItemStack bags() {
        return new ItemStack(PackAnimals.SADDLEBAGS_ITEM.get());
    }

    /** A survival player standing at {@code pos} in the test, near enough to hold a lead. */
    static Player player(GameTestHelper helper, Vec3 pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(pos);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    private static void assertWhy(GameTestHelper helper, Component why, String key) {
        helper.assertTrue(why != null && why.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key),
                "expected " + key + ", got " + why);
    }

    private static int count(ItemContainerContents contents, Item item) {
        return contents.nonEmptyStream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int count(SaddlebagContainer bags, Item item) {
        return bags.countItem(item);
    }
}
