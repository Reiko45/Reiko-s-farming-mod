package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.forest.ForestGrazer;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Deer Call: a bit of roe antler and a reed that peeps like a doe. Every deer within {@code deerCallRadius} that hears it (entity tag
 * {@code comes_to_deer_call}) puts up its head and comes to see who's there. Stand still, or have something nice to eat on you: it stops
 * a few blocks off for a good look, and it's still a wild deer.
 */
public class DeerCallItem extends Item {
    /** How long it is before it can be blown again, and how long a deer goes looking, in ticks. */
    public static final int COOLDOWN = 200;
    public static final int CURIOUS_TIME = 360;
    /** How near a deer comes, in blocks. */
    public static final double LOOK_DISTANCE = 5.0;

    public DeerCallItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server) {
            int called = call(server, player);
            level.playSound(null, player.getX(), player.getEyeY(), player.getZ(), Woodlands.DEER_CALL_PEEP.get(), SoundSource.PLAYERS, 1.6F, 0.95F + level.random.nextFloat() * 0.1F);
            player.displayClientMessage(Component.translatable(called == 0 ? "item.reikosfarming.deer_call.none" : "item.reikosfarming.deer_call.heard", called), true);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.startUsingItem(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 24;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    /** Every deer near enough to {@code caller} to hear it comes to see. Returns how many. */
    public static int call(ServerLevel level, LivingEntity caller) {
        double radius = Woodlands.deerCallRadius();
        int called = 0;
        for (PathfinderMob deer : level.getEntitiesOfClass(PathfinderMob.class, caller.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob.getType().is(Woodlands.COMES_TO_DEER_CALL) && !mob.isLeashed() && !mob.isVehicle() && mob.distanceToSqr(caller) <= radius * radius)) {
            come(deer, caller);
            called++;
        }
        return called;
    }

    /** {@code deer} goes to see who's calling. */
    public static void come(PathfinderMob deer, LivingEntity caller) {
        if (deer instanceof ForestGrazer grazer) {
            grazer.setAsleep(false);
            grazer.setLying(false);
        }
        ComeAndSeeGoal goal = goalOf(deer);
        if (goal == null) {
            goal = new ComeAndSeeGoal(deer);
            deer.goalSelector.addGoal(1, goal);
        }
        goal.look(caller);
    }

    @Nullable
    private static ComeAndSeeGoal goalOf(PathfinderMob deer) {
        for (WrappedGoal wrapped : deer.goalSelector.getAvailableGoals()) {
            if (wrapped.getGoal() instanceof ComeAndSeeGoal goal) {
                return goal;
            }
        }
        return null;
    }

    /** Whether {@code deer} is on its way to see who called. */
    public static boolean isCurious(PathfinderMob deer) {
        ComeAndSeeGoal goal = goalOf(deer);
        return goal != null && goal.canUse();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.deer_call.hint").withStyle(ChatFormatting.GRAY));
    }

    /** It comes up through the trees, a few steps at a time, and stops to look. It's given to a deer the first time it's called. */
    private static final class ComeAndSeeGoal extends Goal {
        private final PathfinderMob deer;
        @Nullable
        private LivingEntity caller;
        private long until;
        private int repath;

        ComeAndSeeGoal(PathfinderMob deer) {
            this.deer = deer;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        void look(LivingEntity caller) {
            this.caller = caller;
            until = deer.level().getGameTime() + CURIOUS_TIME;
        }

        @Override
        public boolean canUse() {
            return caller != null && caller.isAlive() && caller.level() == deer.level() && deer.level().getGameTime() < until && deer.getLastHurtByMob() == null
                    && !deer.isLeashed() && deer.distanceToSqr(caller) < 64.0 * 64.0;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (caller == null) {
                return;
            }
            deer.getLookControl().setLookAt(caller, 30.0F, 30.0F);
            if (deer.distanceToSqr(caller) <= LOOK_DISTANCE * LOOK_DISTANCE) {
                deer.getNavigation().stop();
            } else if (--repath <= 0) {
                repath = adjustedTickDelay(20);
                Vec3 to = caller.position();
                var way = WayThere.plan(deer, caller.blockPosition(), (int) LOOK_DISTANCE - 1);
                if (way != null) {
                    deer.getNavigation().moveTo(way, 1.0);
                } else {
                    deer.getNavigation().moveTo(to.x, to.y, to.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            deer.getNavigation().stop();
            if (caller != null && deer.level().getGameTime() >= until) {
                caller = null;
            }
        }
    }
}
