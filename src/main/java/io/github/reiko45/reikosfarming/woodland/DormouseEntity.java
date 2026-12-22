package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A hazel dormouse: a ball of gold no bigger than an apple, with great black eyes, when they're open.
 *
 * <ul>
 *   <li>It sleeps all day, and where there's snow it sleeps day and night till it's somewhere warmer ({@code dormiceHibernate}). It likes a
 *       {@linkplain Woodlands#DORMOUSE_BOX Dormouse Box}, and lays up what it has found there.</li>
 *   <li>Asleep, nothing wakes it: anybody can pick it up with an empty hand, and put it down somewhere else.</li>
 *   <li>It's catching, both ways. When its owner goes to bed within {@value #SNUG_RANGE} blocks a tame one drops off on the spot, and whoever
 *       sleeps the night near a sleeping dormouse, or with one in their pocket, wakes better rested than they've ever been
 *       ({@code dormouseRestTime}).</li>
 * </ul>
 */
public class DormouseEntity extends BoxSleeper {
    public static final List<String> COATS = List.of("golden", "honey", "russet");
    /** How near one has to sleep for a good night's rest, in blocks. */
    public static final int SNUG_RANGE = 8;

    public DormouseEntity(EntityType<? extends DormouseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeUpGoal());
        goalSelector.addGoal(3, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new BoxGoal());
        goalSelector.addGoal(8, new RoostGoal());
        goalSelector.addGoal(9, new CurlUpGoal());
        goalSelector.addGoal(10, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(11, new FollowOwnerGoal(this, 1.3, 9.0F, 3.0F));
        goalSelector.addGoal(12, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(13, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(14, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(15, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Woodlands.DORMOUSE_FOOD;
    }

    @Override
    public SleepBoxBlock.Kind box() {
        return SleepBoxBlock.Kind.DORMOUSE;
    }

    @Override
    protected double spring() {
        return 0.27;
    }

    /** Asleep it takes no notice of anybody. */
    @Override
    public boolean isScary(LivingEntity entity) {
        return !isAsleep() && super.isScary(entity);
    }

    // --- Sleep

    /** Whether it's cold enough at {@code pos} to sleep till it's over. */
    public static boolean hibernates(Level level, BlockPos pos) {
        return Woodlands.dormiceHibernate() && level.getBiome(pos).value().coldEnoughToSnow(pos);
    }

    /** By day, and all winter. */
    public static boolean sleepsNow(Level level, BlockPos pos) {
        return !level.isNight() || hibernates(level, pos);
    }

    /** Whether its owner has gone to bed near by. */
    private boolean isOwnerAsleep() {
        return isTame() && getOwner() instanceof Player owner && owner.isSleeping() && distanceToSqr(owner) < SNUG_RANGE * SNUG_RANGE;
    }

    @Override
    public boolean isBedtime() {
        return super.isBedtime() || isOwnerAsleep();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && !isAsleep() && onGround() && !isInWater() && isOwnerAsleep()) {
            getNavigation().stop();
            setAsleep(true);
        }
        if (level().isClientSide() && isAsleep() && random.nextInt(50) == 0) {
            // A tiny snore.
            level().addParticle(ParticleTypes.NOTE, getX(), getY() + 0.5, getZ(), 0.6, 0.0, 0.0);
        }
    }

    /** Whether there's a dormouse asleep near {@code pos}, in the open, in its box, or in somebody's pocket. */
    public static boolean isOneAsleepNear(ServerLevel level, BlockPos pos, @Nullable Player sleeper) {
        if (!level.getEntitiesOfClass(DormouseEntity.class, new AABB(pos).inflate(SNUG_RANGE), dormouse -> dormouse.isAlive() && dormouse.isAsleep()).isEmpty()) {
            return true;
        }
        if (sleeper != null && sleeper.getInventory().contains(stack -> stack.is(Woodlands.SLEEPING_DORMOUSE.get()))) {
            return true;
        }
        return Shores.blocksNear(level, SleepBoxBlock.Kind.DORMOUSE.poi(), pos, SNUG_RANGE).stream()
                .anyMatch(at -> level.getBlockEntity(at) instanceof SleepBoxBlockEntity box && box.isOccupied());
    }

    /** {@code player} slept as sound as a dormouse, and feels it. Returns whether they do: not if that's turned off. */
    public static boolean rest(Player player) {
        int time = Woodlands.dormouseRestTime();
        if (time <= 0) {
            return false;
        }
        player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, time, 0));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, time, 0));
        player.displayClientMessage(Component.translatable("entity.reikosfarming.dormouse.rested"), true);
        return true;
    }

    // --- In the hand

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAsleep()) {
            if (player.getItemInHand(hand).isEmpty() && hand == InteractionHand.MAIN_HAND) {
                if (!level().isClientSide()) {
                    pickUp(player);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            // It can't be woken for its dinner.
            return InteractionResult.PASS;
        }
        return super.mobInteract(player, hand);
    }

    /** Into {@code player}'s pocket, without waking. */
    public void pickUp(Player player) {
        ItemStack stack = asItem();
        playSound(Woodlands.DORMOUSE_SNORE.get(), 0.6F, 1.0F);
        setNoGravity(false);
        discard();
        player.getInventory().placeItemBackInInventory(stack);
    }

    /** It, asleep in the hand. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(Woodlands.SLEEPING_DORMOUSE.get());
        KeptAnimal.putOn(stack, KeptAnimal.pack(this), getCustomName());
        return stack;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? Woodlands.DORMOUSE_SNORE.get() : Woodlands.DORMOUSE_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Woodlands.DORMOUSE_SQUEAK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Woodlands.DORMOUSE_SQUEAK.get();
    }
}
