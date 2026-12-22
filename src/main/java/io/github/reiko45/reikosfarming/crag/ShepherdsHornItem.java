package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.dog.Herding;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * A Shepherd's Horn, made from the horn tip a bighorn ram had knocked off. Blow it, and the grazing stock within
 * {@code shepherdsHornRadius} blocks ({@link CragAnimals#ANSWERS_HORN}: cattle, sheep, yaks, bighorns and the like) comes to you, and
 * stays round you for {@value #CALL_TIME} ticks, wherever you walk. Wild ones that don't trust you yet won't, nor any on a lead.
 */
public class ShepherdsHornItem extends Item {
    /** How long a call lasts, in ticks. */
    public static final int CALL_TIME = 600;
    /** Ticks before it can be blown again. */
    public static final int COOLDOWN = 100;
    /** How close they come. */
    private static final double CLOSE = 3.5;
    private static final int STEP = 20;

    /** Someone the stock is coming to, and till when. */
    private record Call(LivingEntity shepherd, List<PathfinderMob> flock, long until) {
    }

    /** One call each: blowing it again calls afresh. */
    private static final Map<UUID, Call> CALLS = new HashMap<>();

    public ShepherdsHornItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.TOOT_HORN;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 40;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (level instanceof ServerLevel server) {
            int coming = blow(server, player).size();
            player.displayClientMessage(Component.translatable(coming == 0 ? "item.reikosfarming.shepherds_horn.nobody"
                    : coming == 1 ? "item.reikosfarming.shepherds_horn.one" : "item.reikosfarming.shepherds_horn.coming", coming), true);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(stack);
    }

    /** {@code shepherd} blows the horn. Returns the animals that are coming. */
    public static List<PathfinderMob> blow(ServerLevel level, LivingEntity shepherd) {
        level.playSound(null, shepherd.getX(), shepherd.getY(), shepherd.getZ(), CragAnimals.SHEPHERDS_HORN_CALL.get(), SoundSource.PLAYERS, 3.0F,
                0.97F + level.getRandom().nextFloat() * 0.06F);
        double reach = CragAnimals.hornRadius();
        List<PathfinderMob> flock = new ArrayList<>(level.getEntitiesOfClass(PathfinderMob.class, shepherd.getBoundingBox().inflate(reach, 16.0, reach),
                mob -> answers(mob) && mob.distanceToSqr(shepherd) <= reach * reach));
        Call call = new Call(shepherd, flock, level.getGameTime() + CALL_TIME);
        CALLS.put(shepherd.getUUID(), call);
        flock.forEach(mob -> come(mob, shepherd));
        return flock;
    }

    /** Whether {@code mob} comes when the horn's blown. */
    private static boolean answers(PathfinderMob mob) {
        return mob.isAlive() && mob.getType().is(CragAnimals.ANSWERS_HORN) && Herding.canBeDriven(mob)
                && !(mob instanceof CragAnimal wild && !wild.isTame()) && !(mob instanceof TamableAnimal pet && pet.isOrderedToSit());
    }

    private static void come(PathfinderMob mob, LivingEntity shepherd) {
        if (mob.distanceToSqr(shepherd) > CLOSE * CLOSE) {
            // The way a dog drives them, but to the shepherd.
            Herding.drive(mob, shepherd.blockPosition(), STEP * 2, 1.3);
        }
    }

    /** Once a second, those who've been called go on to wherever the shepherd is now. */
    static void onLevelTick(LevelTickEvent.Post event) {
        if (CALLS.isEmpty() || !(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % STEP != 0) {
            return;
        }
        CALLS.values().removeIf(call -> {
            if (call.shepherd.level() != level) {
                return call.shepherd.isRemoved();
            }
            if (call.shepherd.isRemoved() || !call.shepherd.isAlive() || level.getGameTime() >= call.until) {
                return true;
            }
            call.flock.removeIf(mob -> !answers(mob) || mob.level() != level);
            call.flock.forEach(mob -> come(mob, call.shepherd));
            return call.flock.isEmpty();
        });
    }

    static void onServerStopped(ServerStoppedEvent event) {
        CALLS.clear();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.shepherds_horn.hint").withStyle(ChatFormatting.GRAY));
    }
}
