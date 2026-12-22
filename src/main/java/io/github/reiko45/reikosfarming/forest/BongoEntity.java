package io.github.reiko45.reikosfarming.forest;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.WallowGoal;
import io.github.reiko45.reikosfarming.savanna.Wallower;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A bongo: the biggest and brightest of the forest antelopes, chestnut red with thin white stripes, and a pair of horns that wind once
 * round. Cows have them too. An old bull goes dark, nearly black in front.
 *
 * <ul>
 *   <li>Off through the undergrowth it lays its horns flat along its back so they don't catch.</li>
 *   <li>It's mad about salt, and comes to a Salt Lick. In the heat of the day it wallows in mud.</li>
 *   <li>Its colour isn't fast. When it's wet, white wool rubbed on a friendly one comes away red, {@code bongoDyeUses} times a day.</li>
 * </ul>
 */
public class BongoEntity extends ForestGrazer implements Wallower {
    public static final List<String> COATS = List.of("chestnut");
    /** How far off it goes for mud, how long it wallows, how long the mud stays on, and how long it takes to dry off, in ticks. */
    public static final int WALLOW_SEARCH = 14;
    public static final int WALLOW_TIME = 120;
    public static final long MUD_TIME = 12000L;
    public static final int DRYING_TIME = 1200;

    private static final EntityDataAccessor<Boolean> DATA_MUDDY = SynchedEntityData.defineId(BongoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALLOWING = SynchedEntityData.defineId(BongoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BOLTING = SynchedEntityData.defineId(BongoEntity.class, EntityDataSerializers.BOOLEAN);

    /** Until when it's caked in mud: a game time. */
    private long muddyUntil;
    private int wetTicks;
    /** The last day anyone rubbed wool on it, and how often they have that day. */
    private long dyeDay = -1L;
    private int dyed;
    /** Client side: how far down in the mud it is, and how far back it has laid its horns. */
    private final Ease wallow = new Ease(0.08F);
    private final Ease bolting = new Ease(0.15F);

    public BongoEntity(EntityType<? extends BongoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(8, new WallowGoal<>(this, WALLOW_SEARCH, WALLOW_TIME));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MUDDY, false);
        builder.define(DATA_WALLOWING, false);
        builder.define(DATA_BOLTING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** Whether it's an old bull, gone dark. Works on the client too. */
    public boolean isDark() {
        return isMale() && !isBaby();
    }

    @Override
    protected TagKey<Item> food() {
        return ForestGrazers.BONGO_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 8.0F;
    }

    @Override
    protected int herdFull() {
        return 6;
    }

    @Override
    protected double runSpeed() {
        return 1.9;
    }

    /** Whether it's running with its horns laid back. Works on the client too. */
    public boolean isBolting() {
        return entityData.get(DATA_BOLTING);
    }

    // --- Mud

    @Override
    public boolean isMuddy() {
        return entityData.get(DATA_MUDDY);
    }

    /** Whether it's down in the mud. Works on the client too. */
    public boolean isWallowing() {
        return entityData.get(DATA_WALLOWING);
    }

    @Override
    public void setWallowing(boolean wallowing) {
        entityData.set(DATA_WALLOWING, wallowing);
    }

    @Override
    public void getMuddy() {
        muddyUntil = level().getGameTime() + MUD_TIME;
        entityData.set(DATA_MUDDY, true);
    }

    @Override
    public boolean wantsMud() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !isMuddy() && time > 3500 && time < 11000 && !level().isRaining() && !isFleeing() && !isLeashed() && !isLying();
    }

    // --- Its colour

    /** Whether it's wet through, from the rain or a river or a bucket. */
    public boolean isWet() {
        return wetTicks > 0;
    }

    /** It's wet through, which washes off any mud. */
    public void soak() {
        wetTicks = DRYING_TIME;
        entityData.set(DATA_MUDDY, false);
    }

    /** How much more wool will take its colour today. */
    public int dyeLeft() {
        int uses = ForestGrazers.bongoDyeUses();
        return Bears.dayOf(level()) == dyeDay ? Math.max(0, uses - dyed) : uses;
    }

    /** What {@code white} turns into, rubbed on a wet bongo, or nothing if it doesn't take. */
    public static ItemStack reddened(ItemStack white) {
        return white.is(Items.WHITE_WOOL) ? new ItemStack(Items.RED_WOOL) : white.is(Items.WHITE_CARPET) ? new ItemStack(Items.RED_CARPET) : ItemStack.EMPTY;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isTrusting() && !isBaby()) {
            if (stack.is(Items.WATER_BUCKET)) {
                if (level() instanceof ServerLevel level) {
                    soak();
                    level.sendParticles(ParticleTypes.SPLASH, getX(), getY(0.9), getZ(), 40, getBbWidth() * 0.5, 0.2, getBbWidth() * 0.5, 0.1);
                    playSound(SoundEvents.BUCKET_EMPTY, 1.0F, 1.0F);
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            ItemStack red = reddened(stack);
            if (!red.isEmpty()) {
                if (level().isClientSide()) {
                    return InteractionResult.CONSUME;
                }
                if (!isWet() || dyeLeft() <= 0) {
                    player.displayClientMessage(Component.translatable(isWet() ? "entity.reikosfarming.bongo.faded"
                            : "entity.reikosfarming.bongo.dry"), true);
                    return InteractionResult.CONSUME;
                }
                rub(player, hand, stack, red);
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    private void rub(Player player, InteractionHand hand, ItemStack white, ItemStack red) {
        long today = Bears.dayOf(level());
        if (today != dyeDay) {
            dyeDay = today;
            dyed = 0;
        }
        dyed++;
        player.setItemInHand(hand, ItemUtils.createFilledResult(white, player, red));
        playSound(SoundEvents.DYE_USE, 1.0F, 1.0F);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            wallow.tick(isWallowing());
            bolting.tick(isBolting());
            return;
        }
        if (isMuddy() && level().getGameTime() >= muddyUntil) {
            entityData.set(DATA_MUDDY, false);
        }
        if (isInWaterRainOrBubble()) {
            soak();
        } else if (wetTicks > 0) {
            if (--wetTicks % 30 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY(0.5), getZ(), 2, getBbWidth() * 0.4, 0.2, getBbWidth() * 0.4, 0.0);
            }
        }
        if (isBolting() != isFleeing()) {
            entityData.set(DATA_BOLTING, isFleeing());
        }
    }

    /** How far down in the mud it is, 0 to 1. Client side. */
    public float getWallow(float partialTick) {
        return wallow.at(partialTick);
    }

    /** How far back it has laid its horns, 0 to 1. Client side. */
    public float getBolting(float partialTick) {
        return bolting.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : ForestGrazers.BONGO_GRUNT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 420;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return ForestGrazers.BONGO_GRUNT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return ForestGrazers.BONGO_BLEAT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ForestGrazers.BONGO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ForestGrazers.BONGO_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HORSE_STEP, 0.1F, 1.1F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isMuddy()) {
            tag.putLong("MuddyUntil", muddyUntil);
        }
        tag.putInt("Wet", wetTicks);
        tag.putLong("DyeDay", dyeDay);
        tag.putInt("Dyed", dyed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        muddyUntil = tag.getLong("MuddyUntil");
        entityData.set(DATA_MUDDY, muddyUntil > level().getGameTime());
        wetTicks = tag.getInt("Wet");
        dyeDay = tag.contains("DyeDay") ? tag.getLong("DyeDay") : -1L;
        dyed = tag.getInt("Dyed");
    }
}
