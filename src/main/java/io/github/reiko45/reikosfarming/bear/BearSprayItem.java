package io.github.reiko45.reikosfarming.bear;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.FastColor;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Bear Spray: hot pepper in a can. A puff is an orange cloud that reaches {@value #RANGE} blocks: any bear, or other wild raider
 * ({@link Bears#SPRAY_REPELS}), caught in it turns tail and runs, however angry it was, and keeps off for a good while. It does
 * them no harm, and people, pets and farm animals only sneeze.
 */
public class BearSprayItem extends Item {
    /** How many puffs there are in a can. */
    public static final int PUFFS = 12;
    /** How far a puff reaches, in blocks. */
    public static final double RANGE = 7.0;
    /** How wide it spreads, as the cosine of the angle off its line. */
    public static final double SPREAD = 0.75;
    /** Ticks between puffs. */
    public static final int COOLDOWN = 20;
    /** How long whatever it hits runs for, in ticks. */
    public static final int RUN_TIME = 200;
    /** A hot orange. */
    public static final int COLOR = 0xE2652A;

    public BearSprayItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.getCooldowns().addCooldown(this, COOLDOWN);
        if (level instanceof ServerLevel server) {
            puff(server, player.getEyePosition().subtract(0.0, 0.25, 0.0), player.getLookAngle(), player);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** One puff from {@code from} along {@code look}. Returns the animals it sent running. */
    public static List<Mob> puff(ServerLevel level, Vec3 from, Vec3 look, LivingEntity sprayer) {
        Vec3 line = look.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : look.normalize();
        List<Mob> hit = new ArrayList<>();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(from, from).inflate(RANGE),
                mob -> mob != sprayer && mob.isAlive() && mob.getType().is(Bears.SPRAY_REPELS) && !isTame(mob))) {
            Vec3 to = mob.getBoundingBox().getCenter().subtract(from);
            double distance = to.length() - mob.getBbWidth() * 0.5;
            if (distance <= RANGE && (distance < 1.0 || to.normalize().dot(line) >= SPREAD)) {
                repel(mob, sprayer.position());
                hit.add(mob);
            }
        }
        ColorParticleOption mist = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, FastColor.ARGB32.opaque(COLOR));
        for (int i = 0; i < 40; i++) {
            double along = 0.6 + level.getRandom().nextDouble() * (RANGE - 1.0);
            Vec3 at = from.add(line.scale(along));
            level.sendParticles(mist, at.x, at.y, at.z, 1, 0.12 * along, 0.1 * along, 0.12 * along, 0.0);
        }
        level.playSound(null, from.x, from.y, from.z, Bears.SPRAY.get(), SoundSource.PLAYERS, 1.0F,
                0.95F + level.getRandom().nextFloat() * 0.1F);
        return hit;
    }

    /** Whether it's somebody's pet: a pet wolf isn't a raider, and only sneezes. */
    private static boolean isTame(Mob mob) {
        return mob instanceof OwnableEntity pet && pet.getOwnerUUID() != null;
    }

    /** {@code mob} gets a face full: it forgets whatever it was after and runs. */
    public static void repel(Mob mob, Vec3 from) {
        mob.setTarget(null);
        if (mob instanceof BearEntity bear) {
            bear.spray(from);
        } else if (mob instanceof SafariAnimal animal) {
            animal.spray(from);
        } else if (mob instanceof NightCritter critter) {
            critter.repel(from, RUN_TIME);
        } else if (mob instanceof PathfinderMob other) {
            Herding.scare(other, from);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.reikosfarming.bear_spray.hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.reikosfarming.bear_spray.puffs", stack.getMaxDamage() - stack.getDamageValue())
                .withStyle(ChatFormatting.GRAY));
    }
}
