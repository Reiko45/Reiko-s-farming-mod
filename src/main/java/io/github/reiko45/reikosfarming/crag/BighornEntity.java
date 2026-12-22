package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.badger.Badgers;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A bighorn sheep: tan or brown with a white rump and muzzle. A ram has great horns curled right round past his cheeks; a ewe has
 * short spikes. Rams fight ({@link RamBoutGoal}), once a day at most ({@code bighornRamsClash}), and a horn with its tip knocked off
 * grows it back in {@value #REGROW_TIME} ticks. See {@link CragAnimals}.
 */
public class BighornEntity extends CragAnimal {
    /** How long a broken horn tip takes to grow back, in ticks: three days. */
    public static final int REGROW_TIME = 72000;
    private static final List<String> COATS = List.of("brown", "tan", "dark");
    private static final EntityDataAccessor<Boolean> DATA_RAM = SynchedEntityData.defineId(BighornEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BROOMED = SynchedEntityData.defineId(BighornEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(BighornEntity.class, EntityDataSerializers.BYTE);

    /** What a ram's doing in a fight. */
    public enum Action {
        NONE, DRAWING_OFF, GLARING, REARING, CHARGING, RECOILING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** The bout it's in, or null. */
    @Nullable
    RamBoutGoal.Bout bout;
    private long lastBoutDay = Long.MIN_VALUE;
    /** Ticks till its horn tips have grown back. */
    private int regrow;
    /** How many times it has cracked heads. Not saved. */
    private int clashes;
    /** Client side: how long it has been doing what it's doing. */
    private Action shown = Action.NONE;
    private int actionTicks;

    public BighornEntity(EntityType<? extends BighornEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return baseAttributes().add(Attributes.MAX_HEALTH, 16.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(6, new RamBoutGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RAM, false);
        builder.define(DATA_BROOMED, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    @Override
    protected int wildCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : 2;
    }

    @Override
    protected void born(RandomSource random) {
        setRam(random.nextBoolean());
    }

    public boolean isRam() {
        return entityData.get(DATA_RAM);
    }

    public void setRam(boolean ram) {
        entityData.set(DATA_RAM, ram);
    }

    /** Whether its horn tips have been knocked off, and aren't back yet. */
    public boolean isBroomed() {
        return entityData.get(DATA_BROOMED);
    }

    void breakTip() {
        entityData.set(DATA_BROOMED, true);
        regrow = REGROW_TIME;
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    // --- Fighting

    /** Whether it can go on with a fight: a grown ram with nothing better to do. */
    boolean canFight() {
        return isAlive() && isRam() && !isBaby() && !isBolting() && !isInLove() && !isLeashed() && !isPassenger() && !isInWater() && !isLeaping();
    }

    /** Whether it'd start one: once a day. */
    boolean isUpForIt() {
        return CragAnimals.ramsClash() && bout == null && canFight() && lastBoutDay != Badgers.dayOf(level());
    }

    void foughtToday() {
        lastBoutDay = Badgers.dayOf(level());
    }

    void countClash() {
        clashes++;
    }

    public int clashes() {
        return clashes;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Action action = getAction();
            actionTicks = action == shown ? actionTicks + 1 : 0;
            shown = action;
        } else if (regrow > 0 && --regrow == 0) {
            entityData.set(DATA_BROOMED, false);
        }
    }

    /** Client side: how many ticks it has been doing what it's doing. */
    public int getActionTicks() {
        return actionTicks;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(CragAnimals.BIGHORN_FOOD);
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return CragAnimals.BIGHORN_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return CragAnimals.BIGHORN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CragAnimals.BIGHORN_DEATH.get();
    }

    @Override
    protected SoundEvent leapSound() {
        return CragAnimals.BIGHORN_SNORT.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ram", isRam());
        tag.putInt("HornRegrow", regrow);
        if (lastBoutDay != Long.MIN_VALUE) {
            tag.putLong("LastBoutDay", lastBoutDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRam(tag.getBoolean("Ram"));
        regrow = tag.getInt("HornRegrow");
        entityData.set(DATA_BROOMED, regrow > 0);
        lastBoutDay = tag.contains("LastBoutDay") ? tag.getLong("LastBoutDay") : Long.MIN_VALUE;
    }
}
