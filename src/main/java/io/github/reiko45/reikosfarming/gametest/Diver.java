package io.github.reiko45.reikosfarming.gametest;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/**
 * Somebody in the water for the tests of sea animals: on the world's list of players, so that whoever looks for the nearest one finds them,
 * and, unlike other pretend players, one that can be hurt. They keep exactly where they're put.
 */
final class Diver extends FakePlayer {
    private boolean wet = true;
    private int hurts;

    private Diver(ServerLevel level) {
        super(level, new GameProfile(UUID.randomUUID(), "diver"));
    }

    /** One at {@code x}, {@code y}, {@code z} of the test's yard, under water. */
    static Diver in(GameTestHelper helper, double x, double y, double z) {
        Diver diver = new Diver(helper.getLevel());
        diver.setGameMode(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(new Vec3(x, y, z));
        diver.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        helper.getLevel().addNewPlayer(diver);
        return diver;
    }

    /** One on dry land. */
    static Diver ashore(GameTestHelper helper, double x, double y, double z) {
        Diver diver = in(helper, x, y, z);
        diver.wet = false;
        return diver;
    }

    /** Goes up to {@code one} with {@code stack}, or with nothing. Returns what's in their hand after. */
    ItemStack give(LivingEntity one, ItemStack stack) {
        setItemInHand(InteractionHand.MAIN_HAND, stack);
        one.interact(this, InteractionHand.MAIN_HAND);
        return getMainHandItem();
    }

    /** How many times they've been hurt. */
    int hurts() {
        return hurts;
    }

    void leave() {
        serverLevel().removePlayerImmediately(this, Entity.RemovalReason.DISCARDED);
    }

    @Override
    public boolean isInWater() {
        return wet;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        hurts++;
        setHealth(Math.max(1.0F, getHealth() - amount));
        return true;
    }
}
