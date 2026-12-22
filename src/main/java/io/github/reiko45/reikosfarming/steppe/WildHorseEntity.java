package io.github.reiko45.reikosfarming.steppe;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.predator.GuardLivestockGoal;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A wild horse of the steppe, Przewalski's: stocky and dun, with a pale muzzle, dark legs and a stiff brush of a mane that never falls over.
 * No one ever broke its forebears. See {@link Steppes}.
 *
 * <ul>
 *   <li>It lives in a band of mares with a stallion, and keeps well away from people. He puts himself between them and any wolf, coyote or
 *       cat, and sends it off with a kick ({@link GuardLivestockGoal}).</li>
 *   <li>Nobody gets on its back until it has had {@code wildHorseGentleMeals} meals out of a hand. After that it's broken in like any
 *       other horse, and there's none tougher.</li>
 *   <li>In the winter it paws the snow away to get at the grass ({@code wildHorsesPawSnow}).</li>
 *   <li>A tame mare with a foal at foot can be milked into a bottle, once every {@code mareMilkTime} ticks: Mare's Milk, that sours into
 *       {@link Steppes#KUMIS Kumis}.</li>
 * </ul>
 */
public class WildHorseEntity extends AbstractHorse {
    /** How far off a wild one keeps from people, in blocks; half that if they crouch. */
    public static final float SHY_DISTANCE = 12.0F;
    /** How near its dam a foal has to be for her to have milk, in blocks. */
    public static final double FOAL_NEAR = 12.0;
    /** The fewest half hearts one has; it may have up to {@value #EXTRA_HEALTH} more. */
    public static final int BASE_HEALTH = 22;
    public static final int EXTRA_HEALTH = 10;
    public static final List<String> COATS = List.of("dun", "red_dun", "pale_dun");
    private static final byte STILL_WARY = 6;

    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(WildHorseEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(WildHorseEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many meals it has had out of a hand, and ticks till she has milk again. */
    private int gentled;
    private int dryFor;

    public WildHorseEntity(EntityType<? extends WildHorseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes().add(Attributes.ATTACK_DAMAGE, 4.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new GuardLivestockGoal(this) {
            @Override
            public boolean canUse() {
                return isMale() && super.canUse();
            }

            @Override
            public void start() {
                setEating(false);
                super.start();
            }
        });
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.2, 1.6, this::scares));
        goalSelector.addGoal(5, new KeepWithHerdGoal<>(this, WildHorseEntity.class, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_MALE, false);
    }

    /** Tough, but no racehorse. */
    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BASE_HEALTH + random.nextInt(EXTRA_HEALTH + 1));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(generateSpeed(random::nextDouble));
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(generateJumpStrength(random::nextDouble) * 0.9);
    }

    // --- What it looks like

    public String coat() {
        int coat = entityData.get(DATA_COAT);
        return COATS.get(coat >= 0 && coat < COATS.size() ? coat : 0);
    }

    public void setCoat(String coat) {
        entityData.set(DATA_COAT, (byte) Math.max(0, COATS.indexOf(coat)));
    }

    /** Whether it's a stallion. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    // --- Being wild

    /** Whether it has eaten out of a hand often enough to let someone on its back. */
    public boolean isGentled() {
        return isTamed() || gentled >= Steppes.gentleMeals();
    }

    public int getGentled() {
        return gentled;
    }

    public void setGentled(int meals) {
        gentled = meals;
    }

    /** Whether this wild one keeps away from {@code entity}: someone in plain sight without food for it in hand. */
    public boolean scares(LivingEntity entity) {
        return entity instanceof Player player && !isGentled() && !isLeashed() && !isVehicle() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)
                && !player.isHolding(this::isFood) && !(player.isCrouching() && distanceToSqr(player) > SHY_DISTANCE * SHY_DISTANCE * 0.25);
    }

    @Override
    protected void doPlayerRide(Player player) {
        if (!isGentled()) {
            if (!level().isClientSide()) {
                makeMad();
                player.displayClientMessage(Component.translatable("entity.reikosfarming.wild_horse.too_wild"), true);
            }
            return;
        }
        super.doPlayerRide(player);
    }

    /** Horse armor doesn't fit it. */
    @Override
    public boolean canUseSlot(net.minecraft.world.entity.EquipmentSlot slot) {
        return slot != net.minecraft.world.entity.EquipmentSlot.BODY && super.canUseSlot(slot);
    }

    @Override
    public boolean isBodyArmorItem(ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (stack.is(Items.GLASS_BOTTLE) && isTamed() && !isBaby() && !isMale()) {
            if (!client) {
                milkInto(player, hand, stack);
            }
            return InteractionResult.sidedSuccess(client);
        }
        boolean opening = !isBaby() && isTamed() && player.isSecondaryUseActive();
        if (!isVehicle() && !opening && !stack.isEmpty()) {
            if (isFood(stack)) {
                if (!isGentled() && !isBaby()) {
                    if (!client) {
                        fedByHand(player, stack);
                    }
                    return InteractionResult.sidedSuccess(client);
                }
                return fedFood(player, stack);
            }
            if (!isTamed()) {
                makeMad();
                return InteractionResult.sidedSuccess(client);
            }
        }
        return super.mobInteract(player, hand);
    }

    /** A wild one eats out of {@code player}'s hand, and minds people a little less. */
    private void fedByHand(Player player, ItemStack stack) {
        if (!handleEating(player, stack)) {
            heal(1.0F);
            setEating(true);
        }
        stack.consume(1, player);
        gentled++;
        setPersistenceRequired();
        if (isGentled()) {
            modifyTemper(20);
            level().broadcastEntityEvent(this, (byte) 7);
            player.displayClientMessage(Component.translatable("entity.reikosfarming.wild_horse.gentled"), true);
        } else {
            level().broadcastEntityEvent(this, STILL_WARY);
        }
    }

    // --- Milk

    /** Whether she has a foal at foot. */
    public boolean hasFoal() {
        return !level().getEntitiesOfClass(WildHorseEntity.class, getBoundingBox().inflate(FOAL_NEAR, 6.0, FOAL_NEAR),
                other -> other.isBaby() && other.isAlive()).isEmpty();
    }

    /** Whether she has milk to spare: a tame, grown mare with a foal, that hasn't been milked lately. */
    public boolean hasMilk() {
        return isTamed() && !isMale() && !isBaby() && dryFor <= 0 && hasFoal();
    }

    private void milkInto(Player player, InteractionHand hand, ItemStack bottle) {
        if (AnimalCare.refusesMilk(this)) {
            player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", getDisplayName()), true);
        } else if (!hasMilk()) {
            player.displayClientMessage(Component.translatable("entity.reikosfarming.wild_horse." + (hasFoal() ? "milked" : "no_foal")), true);
        } else {
            ItemStack milk = AnimalCare.milkFrom(this, new ItemStack(Steppes.MARE_MILK.get()));
            FarmLedger.recordGoods(this, player, milk);
            dryFor = Steppes.mareMilkTime();
            playSound(SoundEvents.COW_MILK, 1.0F, 1.1F);
            player.setItemInHand(hand, ItemUtils.createFilledResult(bottle, player, milk));
            gameEvent(GameEvent.ENTITY_INTERACT, player);
        }
    }

    /** She has milk again in {@code ticks}. */
    public void setDryFor(int ticks) {
        dryFor = ticks;
    }

    // --- Snow

    /** It scrapes the snow off the grass at {@code pos} and gets its head down. Returns whether there was any. */
    public boolean pawSnow(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(Blocks.SNOW) || state.getValue(SnowLayerBlock.LAYERS) > 4 || !level.getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
            return false;
        }
        level.removeBlock(pos, false);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 14, 0.3, 0.1, 0.3, 0.08);
        level.playSound(null, pos, SoundEvents.SNOW_BREAK, getSoundSource(), 0.8F, 0.8F);
        setEating(true);
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (dryFor > 0) {
            dryFor--;
        }
        if ((tickCount + getId()) % 40 == 0 && random.nextInt(6) == 0 && !isVehicle() && !isEating() && onGround() && Steppes.wildHorsesPawSnow()
                && EventHooks.canEntityGrief(level, this)) {
            // Just ahead, under its nose.
            BlockPos nose = BlockPos.containing(getX() - Mth.sin(yBodyRot * Mth.DEG_TO_RAD) * 1.1, getY() + 0.1, getZ() + Mth.cos(yBodyRot * Mth.DEG_TO_RAD) * 1.1);
            if (!pawSnow(level, nose)) {
                pawSnow(level, blockPosition());
            }
        }
    }

    // --- Foals

    /** Only with its own kind, a stallion with a mare. */
    @Override
    public boolean canMate(Animal other) {
        return other != this && other instanceof WildHorseEntity horse && horse.isMale() != isMale() && canParent() && horse.canParent();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        WildHorseEntity foal = Steppes.WILD_HORSE.get().create(level);
        if (foal != null) {
            foal.setCoat(partner instanceof WildHorseEntity other && random.nextBoolean() ? other.coat() : coat());
            foal.setMale(random.nextBoolean());
            foal.setGentled(Steppes.gentleMeals()); // born to people
            setOffspringAttributes(partner, foal);
        }
        return foal;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        int roll = random.nextInt(10);
        setCoat(COATS.get(roll < 6 ? 0 : roll < 8 ? 1 : 2));
        // One stallion to a band.
        boolean first = groupData == null;
        setMale(first || random.nextInt(8) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds: a horse's, deeper

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getEatingSound() {
        return SoundEvents.HORSE_EAT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.HORSE_ANGRY;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.92F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coat());
        tag.putBoolean("Male", isMale());
        tag.putInt("Gentled", gentled);
        tag.putInt("DryFor", dryFor);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        setMale(tag.getBoolean("Male"));
        gentled = tag.getInt("Gentled");
        dryFor = tag.getInt("DryFor");
    }
}
