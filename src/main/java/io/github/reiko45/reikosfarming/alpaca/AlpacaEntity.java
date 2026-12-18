package io.github.reiko45.reikosfarming.alpaca;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.IShearable;

/**
 * An alpaca: a small, woolly cousin of the llama, with a long neck, banana ears, a fluffy topknot and a deep, soft fleece in one
 * of eight natural shades ({@link AlpacaShade}). It hums, keeps with its herd, and eats and breeds on wheat and hay.
 *
 * <ul>
 *   <li>Shears take two to four Alpaca Fiber in its shade ({@link #onSheared}). Shorn, it's thin-necked and slim, its topknot
 *       left on, until the fleece grows back: by itself, with a hay bale by hand, or with a feed from a trough.</li>
 *   <li>A cria takes after one parent, now and then in a shade between them ({@link AlpacaShade#blend}).</li>
 *   <li>An alpaca of a breed ({@link Breeds}) shears its own way: a Huacaya gives a fiber more, a Suri's locks grow back in half the
 *       time, and a Paco-Vicuña is always vicuña fawn ({@link #fleeceShade}).</li>
 *   <li>Killed in its fleece, it drops a fiber.</li>
 * </ul>
 */
public class AlpacaEntity extends Animal implements IShearable {
    private static final EntityDataAccessor<Integer> DATA_SHADE = SynchedEntityData.defineId(AlpacaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHORN = SynchedEntityData.defineId(AlpacaEntity.class, EntityDataSerializers.BOOLEAN);

    /** When a shorn alpaca's fleece has grown back, as a game time; 0 if it has its fleece. */
    private long fleeceBack;

    public AlpacaEntity(EntityType<? extends AlpacaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.15, stack -> stack.is(Alpacas.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new StayWithHerdGoal(this, 1.0));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SHADE, AlpacaShade.WHITE.id());
        builder.define(DATA_SHORN, false);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Alpacas.FOOD);
    }

    // --- Its voice

    @Override
    protected SoundEvent getAmbientSound() {
        return Alpacas.AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.LLAMA_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.LLAMA_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.LLAMA_STEP, 0.12F, 1.2F);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    // --- Its fleece

    public AlpacaShade getShade() {
        return AlpacaShade.byId(entityData.get(DATA_SHADE));
    }

    public void setShade(AlpacaShade shade) {
        entityData.set(DATA_SHADE, shade.id());
    }

    /**
     * The shade its fleece shears (and its crias take after) in: a Paco-Vicuña's is always vicuña fawn, whatever shade it was
     * born with; any other alpaca's is its own.
     */
    public AlpacaShade fleeceShade() {
        return Breeds.is(this, AnimalBreed.PACO_VICUNA) ? AlpacaShade.FAWN : getShade();
    }

    /** Whether its fleece has been shorn and hasn't grown back yet. Works on the client too. */
    public boolean isShorn() {
        return entityData.get(DATA_SHORN);
    }

    /** Whether it can be shorn now: grown, healthy and in its full fleece. */
    public boolean readyForShearing() {
        return isAlive() && !isBaby() && !isShorn() && !AnimalCare.isSick(this);
    }

    /** Ticks until a shorn alpaca's fleece grows back by itself, or 0 if it has it. */
    public long ticksUntilFleece() {
        return isShorn() && fleeceBack != 0L ? Math.max(0L, fleeceBack - level().getGameTime()) : 0L;
    }

    /** Gives a shorn alpaca its fleece back, as hay or a feed from a trough does. */
    public void regrowFleece() {
        entityData.set(DATA_SHORN, false);
        fleeceBack = 0L;
    }

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return readyForShearing();
    }

    /**
     * Shears its fleece, by {@code player} (null for a Shearing Station), for two to four Alpaca Fiber in its shade (more from a
     * happy alpaca, or a Huacaya). On the client, or if it can't be shorn, it changes nothing and gives nothing.
     */
    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        if (level.isClientSide() || !readyForShearing()) {
            return List.of();
        }
        int count = Alpacas.MIN_FIBER + random.nextInt(Alpacas.EXTRA_FIBER + 1) + AnimalCare.extraWool(this) + Breeds.extraFiber(this);
        ItemStack fiber = Alpacas.fiberFrom(fleeceShade(), count);
        entityData.set(DATA_SHORN, true);
        fleeceBack = level.getGameTime() + Breeds.fleeceRegrowTime(this, Alpacas.fleeceRegrowTime());
        level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 1.1F);
        FarmLedger.recordGoods(this, player, fiber);
        return List.of(fiber);
    }

    // --- Right-clicking

    /**
     * A hay bale by hand gives a shorn alpaca its fleece back (and is a meal). Shears on an alpaca that's shorn, or poorly, say so;
     * otherwise they shear it (through {@link IShearable}).
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (HayBaling.isHayBale(stack) && isShorn() && !isBaby() && !AnimalCare.isSick(this)) {
            if (!level().isClientSide()) {
                regrowFleece();
                AnimalCare.feed(this, AnimalCare.MEAL);
                stack.consume(1, player);
                playSound(SoundEvents.LLAMA_EAT, 1.0F, 1.1F);
                gameEvent(GameEvent.EAT, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (Shearing.isShears(stack) && !isBaby() && !readyForShearing()) {
            if (!level().isClientSide()) {
                if (AnimalCare.isSick(this)) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.no_fiber", getDisplayName()), true);
                } else {
                    String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, ticksUntilFleece()),
                            level().tickRateManager().tickrate());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.alpaca.shorn", wait), true);
                }
            }
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isShorn() && fleeceBack != 0L && level().getGameTime() >= fleeceBack) {
            regrowFleece();
        }
    }

    /** Killed in its fleece, a grown alpaca drops a fiber in its shade. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!isBaby() && !isShorn()) {
            spawnAtLocation(Alpacas.fiberFrom(fleeceShade(), 1));
        }
    }

    // --- Being born and spawned

    @Nullable
    @Override
    public AlpacaEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AlpacaEntity cria = Alpacas.ENTITY.get().create(level);
        if (cria != null) {
            AlpacaShade mine = fleeceShade();
            AlpacaShade theirs = otherParent instanceof AlpacaEntity other ? other.fleeceShade() : mine;
            AlpacaShade between = AlpacaShade.blend(mine, theirs);
            cria.setShade(between != null && random.nextFloat() < Alpacas.BLEND_CHANCE ? between : random.nextBoolean() ? mine : theirs);
        }
        return cria;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setShade(AlpacaShade.random(random));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Shade", getShade().getSerializedName());
        tag.putBoolean("Shorn", isShorn());
        if (fleeceBack != 0L) {
            tag.putLong("FleeceBack", fleeceBack);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Shade")) {
            setShade(AlpacaShade.byName(tag.getString("Shade")));
        }
        entityData.set(DATA_SHORN, tag.getBoolean("Shorn"));
        fleeceBack = tag.getLong("FleeceBack");
    }
}
