package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.Tags;

/**
 * A Saint Bernard: a mountain of a dog, that finds people in trouble. Give it a barrel to wear under its chin and fill that with
 * something to warm you ({@code reikosfarming:rescue_keg_drinks}: spirits, liqueurs and hot drinks), and when you're badly hurt or
 * freezing it comes running to give you a swig: it mends and warms you. Following, it looks after you; at work, anyone
 * {@code rescueDogRadius} blocks round its spot. The frost doesn't trouble it.
 */
public class SaintBernardEntity extends PetDogEntity {
    /** How many swigs the keg holds, and how many a bottle fills. */
    public static final int KEG_SIZE = 9;
    public static final int SWIGS_PER_DRINK = 3;
    /** How long a swig mends you for, and warms you, in ticks; and how long it is before the same dog gives another. */
    public static final int MEND_TIME = 100;
    public static final int WARM_TIME = 1200;
    public static final int NEXT_SWIG = 400;
    /** How far off it notices its owner's in trouble, in blocks. */
    public static final double WATCH_RANGE = 24.0;
    private static final List<DogCoat> COATS = List.of(DogCoat.RED_AND_WHITE, DogCoat.MAHOGANY);
    private static final EntityDataAccessor<Byte> DATA_KEG = SynchedEntityData.defineId(SaintBernardEntity.class, EntityDataSerializers.BYTE);
    private static final byte NO_KEG = -1;

    private int rescues;
    private long restUntil;

    public SaintBernardEntity(EntityType<? extends SaintBernardEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(36.0, 0.31, 5.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KEG, NO_KEG);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new RescueGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.rescueDogRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.saint_bernard";
    }

    @Override
    protected Component workStatus() {
        return hasKeg() ? Component.translatable("dog.reikosfarming.status.saint_bernard", getDisplayName(), swigs(), KEG_SIZE, rescues)
                : Component.translatable("dog.reikosfarming.status.saint_bernard.no_keg", getDisplayName());
    }

    /** Following you, it tells you how much there is in its keg too. */
    @Override
    public Component status() {
        return hasKeg() && getMode() != Mode.WORK ? Component.translatable("dog.reikosfarming.status.saint_bernard", getDisplayName(), swigs(), KEG_SIZE, rescues)
                : super.status();
    }

    // --- Its keg

    public boolean hasKeg() {
        return entityData.get(DATA_KEG) != NO_KEG;
    }

    /** How many swigs there are left in its keg. */
    public int swigs() {
        return Math.max(0, entityData.get(DATA_KEG));
    }

    /** Hangs a keg on it with {@code swigs} in it, or takes its keg off with {@code -1}. */
    public void setKeg(int swigs) {
        entityData.set(DATA_KEG, (byte) Math.clamp(swigs, NO_KEG, KEG_SIZE));
    }

    /** How many times it has come to somebody's rescue. */
    public int rescues() {
        return rescues;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        boolean barrel = held.is(Tags.Items.BARRELS_WOODEN) && !hasKeg();
        boolean fill = held.is(PetDogs.KEG_DRINKS) && hasKeg() && swigs() < KEG_SIZE;
        boolean off = held.is(Tags.Items.TOOLS_SHEAR) && hasKeg();
        if (!isTame() || isBaby() || !isOwnedBy(player) || !barrel && !fill && !off) {
            return super.mobInteract(player, hand);
        }
        if (level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (barrel) {
            held.consume(1, player);
            setKeg(0);
            playSound(SoundEvents.ARMOR_EQUIP_WOLF.value(), 1.0F, 0.9F);
            player.displayClientMessage(Component.translatable("dog.reikosfarming.saint_bernard.keg_on", getDisplayName()), true);
        } else if (fill) {
            ItemStack empty = held.hasCraftingRemainingItem() ? held.getCraftingRemainingItem() : new ItemStack(Items.GLASS_BOTTLE);
            held.consume(1, player);
            if (!player.getAbilities().instabuild && !player.getInventory().add(empty)) {
                player.drop(empty, false);
            }
            setKeg(swigs() + SWIGS_PER_DRINK);
            playSound(SoundEvents.BOTTLE_EMPTY, 1.0F, 0.9F);
            player.displayClientMessage(Component.translatable("dog.reikosfarming.saint_bernard.filled", getDisplayName(), swigs(), KEG_SIZE), true);
        } else {
            setKeg(NO_KEG);
            spawnAtLocation(new ItemStack(Items.BARREL));
            playSound(SoundEvents.ARMOR_UNEQUIP_WOLF, 1.0F, 0.9F);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (hasKeg()) {
            spawnAtLocation(new ItemStack(Items.BARREL));
        }
    }

    // --- To the rescue

    /** Whether {@code player} could do with a swig: badly hurt, or going stiff with cold. */
    public static boolean isInTrouble(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().invulnerable && !player.hasEffect(MobEffects.REGENERATION)
                && (player.getHealth() <= player.getMaxHealth() * 0.4F || player.getTicksFrozen() >= player.getTicksRequiredToFreeze() * 3 / 4);
    }

    /** Who it would go to help: its owner, when it's with them; anyone in its field, at work. Null if they're all right. */
    @Nullable
    public Player casualty() {
        if (!hasKeg() || swigs() <= 0 || isBaby() || level().getGameTime() < restUntil || isPassenger() || isLeashed()) {
            return null;
        }
        if (isWorking()) {
            return level().getEntitiesOfClass(Player.class, field(), SaintBernardEntity::isInTrouble).stream()
                    .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        }
        return isKeepingCompany() && ownerWithin(WATCH_RANGE) instanceof Player owner && isInTrouble(owner) ? owner : null;
    }

    /** A swig from the keg for {@code player}: it mends them, thaws them and warms them through. */
    public void giveSwig(Player player) {
        setKeg(swigs() - 1);
        rescues++;
        restUntil = level().getGameTime() + NEXT_SWIG;
        player.setTicksFrozen(0);
        player.heal(4.0F);
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, MEND_TIME, 1), this);
        player.addEffect(new MobEffectInstance(Knitting.WARMTH, WARM_TIME), this);
        player.displayClientMessage(Component.translatable("dog.reikosfarming.saint_bernard.swig", getDisplayName()), true);
        level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_DRINK, getSoundSource(), 0.8F, 1.0F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 2.1, player.getZ(), 4, 0.3, 0.2, 0.3, 0.0);
        }
    }

    /** All that fur. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    protected SoundEvent getBarkSound() {
        return WorkingDogs.GUARDIAN_BARK.get();
    }

    @Override
    protected float pitchScale() {
        return 0.9F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Keg", entityData.get(DATA_KEG));
        tag.putInt("Rescues", rescues);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKeg(tag.contains("Keg") ? tag.getByte("Keg") : NO_KEG);
        rescues = tag.getInt("Rescues");
    }

    /** To whoever's in trouble, as fast as it can. */
    private final class RescueGoal extends Goal {
        @Nullable
        private Player casualty;
        private int nextLook;
        private int ticks;

        RescueGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            casualty = isOrderedToSit() ? null : casualty();
            return casualty != null;
        }

        @Override
        public boolean canContinueToUse() {
            return casualty != null && ticks < 400 && isInTrouble(casualty) && swigs() > 0 && !isOrderedToSit()
                    && casualty.level() == level();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            workingAt(true);
            bark();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(casualty, 30.0F, 30.0F);
            double reach = getBbWidth() * 0.5 + 1.6;
            if (distanceToSqr(casualty) <= reach * reach) {
                getNavigation().stop();
                giveSwig(casualty);
                casualty = null;
            } else if (ticks++ % 5 == 0) {
                getNavigation().moveTo(casualty, 1.6);
            }
        }

        @Override
        public void stop() {
            casualty = null;
            workingAt(false);
            getNavigation().stop();
        }
    }
}
