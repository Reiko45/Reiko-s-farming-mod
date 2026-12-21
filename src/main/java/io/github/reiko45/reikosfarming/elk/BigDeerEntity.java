package io.github.reiko45.reikosfarming.elk;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.deer.Deer;
import io.github.reiko45.reikosfarming.deer.FallowDeerEntity;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * What elk and moose have in common: the big deer of the northern woods. Bulls grow antlers each year and shed them; cows
 * don't. Wild ones come to trust you when you feed them by hand, and only trusting ones settle down to breed, their calves born
 * trusting. See {@link ElkEntity}, {@link MooseEntity} and {@link ElkMoose}.
 *
 * <ul>
 *   <li>A grown bull's year ({@code antlerYear} days, as a fallow buck's) goes bare, then velvet, then hard antler, and at its
 *       end he sheds them: two antlers drop where he stands. While he's sick his velvet stops growing.</li>
 *   <li>Its coat ({@link #getCoat}) is one of the kind's own, kept as a number; a calf takes after one parent or the other.</li>
 * </ul>
 */
public abstract class BigDeerEntity extends Animal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BigDeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BULL = SynchedEntityData.defineId(BigDeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ANTLERS = SynchedEntityData.defineId(BigDeerEntity.class, EntityDataSerializers.INT);
    /** How many antlers a bull drops at the end of his year. */
    public static final int ANTLERS_SHED = 2;
    /** The entity events for being won over (hearts) and for taking food but staying wild (smoke), as for wolves. */
    private static final byte WON_OVER = 7;
    private static final byte STILL_WARY = 6;

    /** What a bull has on his head. */
    public enum Antlers {
        /** Nothing: a cow, a calf, or a bull who has just shed. */
        NONE,
        /** Growing, in soft velvet. */
        VELVET,
        /** Full grown and hard. */
        HARD;

        public static Antlers byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    /** Whether it's used to people: won over by hand, born tame, or from a spawn egg. */
    private boolean tame;
    /** Ticks until a grown bull's antlers move on to the next part of his year. */
    public long antlerTime;

    protected BigDeerEntity(EntityType<? extends BigDeerEntity> type, Level level) {
        super(type, level);
        this.antlerTime = (long) (Deer.antlerYear() * FallowDeerEntity.BARE_SHARE);
    }

    // ---- what each kind says for itself

    /** What it eats, breeds on, follows, and is won over with. */
    protected abstract TagKey<Item> food();

    /** The antler a bull of this kind sheds. */
    public abstract Item shedAntler();

    /** The names of this kind's coats, in order: the first is the usual one. */
    protected abstract String[] coatNames();

    /** A coat for one met in the wild, or come from a spawn egg. */
    protected abstract int wildCoat(RandomSource random);

    /** A new calf of this kind, or null. */
    @Nullable
    protected abstract BigDeerEntity newCalf(ServerLevel level);

    /** The coat a calf of this and {@code partner} is born in: by default one parent's or the other's. */
    protected int calfCoat(BigDeerEntity partner) {
        return random.nextBoolean() ? partner.getCoat() : getCoat();
    }

    // ---- synced state

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_BULL, false);
        builder.define(DATA_ANTLERS, Antlers.NONE.ordinal());
    }

    /** Its coat, as a number into {@link #coatNames}. */
    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().length ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    public String coatName() {
        return coatNames()[getCoat()];
    }

    /** Whether it's a bull, who grows antlers; a cow doesn't. */
    public boolean isBull() {
        return entityData.get(DATA_BULL);
    }

    public void setBull(boolean bull) {
        entityData.set(DATA_BULL, bull);
        if (!bull) {
            setAntlers(Antlers.NONE);
        }
    }

    public Antlers getAntlers() {
        return Antlers.byId(entityData.get(DATA_ANTLERS));
    }

    public void setAntlers(Antlers antlers) {
        entityData.set(DATA_ANTLERS, antlers.ordinal());
    }

    /** Whether it trusts people: it can breed, and doesn't run off or turn on them. */
    public boolean isTame() {
        return tame;
    }

    public void setTame(boolean tame) {
        this.tame = tame;
    }

    // ---- the antler year

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive() && isBull() && !isBaby()) {
            // A sick bull's velvet stops growing.
            // A bull that's had his salt at a Salt Lick today grows his velvet twice as fast.
            if (getAntlers() != Antlers.VELVET || !AnimalCare.isSick(this)) {
                antlerTime -= io.github.reiko45.reikosfarming.ranch.RangeGame.antlerGrowth(this);
            }
            if (antlerTime <= 0) {
                nextAntlers();
            }
        }
    }

    /**
     * Moves a grown bull on to the next part of his year: bare to velvet, velvet to hard, and hard antlers shed (two antlers
     * drop) to bare again. Returns how many antlers he shed.
     */
    public int nextAntlers() {
        long year = Deer.antlerYear();
        switch (getAntlers()) {
            case NONE -> {
                setAntlers(Antlers.VELVET);
                antlerTime = (long) (year * FallowDeerEntity.VELVET_SHARE);
            }
            case VELVET -> {
                setAntlers(Antlers.HARD);
                antlerTime = (long) (year * FallowDeerEntity.HARD_SHARE);
            }
            case HARD -> {
                setAntlers(Antlers.NONE);
                antlerTime = (long) (year * FallowDeerEntity.BARE_SHARE);
                ItemStack antlers = new ItemStack(shedAntler(), ANTLERS_SHED);
                FarmLedger.recordGoods(this, null, antlers);
                spawnAtLocation(antlers, getBbHeight() * 0.8F);
                playSound(SoundEvents.SKELETON_STEP, 1.2F, 0.5F);
                return ANTLERS_SHED;
            }
        }
        return 0;
    }

    /** Whether it's a grown bull in hard antler: the rut, when bulls call. */
    public boolean isInHardAntler() {
        return isBull() && !isBaby() && getAntlers() == Antlers.HARD;
    }

    // ---- winning it over

    /**
     * Food from your hand wins a wild one over, now and then ({@code deerTameChance}, twice as often the day it's had its salt
     * at a Salt Lick): hearts when it does, a puff of smoke when it takes the food and stays wild. A tame one is fed and bred as
     * usual.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!tame && isFood(stack)) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                boolean won = random.nextDouble() < io.github.reiko45.reikosfarming.ranch.RangeGame.tameChance(this);
                if (won) {
                    setTame(true);
                    setTarget(null);
                }
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WON_OVER || id == STILL_WARY) {
            ParticleOptions particle = id == WON_OVER ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 7; i++) {
                level().addParticle(particle, getRandomX(0.8), getRandomY() + 0.5, getRandomZ(0.8),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    /** Only trusting ones settle down to breed. */
    @Override
    public boolean canFallInLove() {
        return tame && super.canFallInLove();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        BigDeerEntity calf = newCalf(level);
        if (calf != null) {
            calf.setCoat(partner instanceof BigDeerEntity other ? calfCoat(other) : getCoat());
            calf.setBull(random.nextBoolean());
            calf.setTame(true);
        }
        return calf;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setCoat(wildCoat(random));
        setBull(random.nextBoolean());
        // Out in the wild they're wary; any other way one comes about (born, a spawn egg, a command), it's tame.
        setTame(spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION);
        if (isBull()) {
            // A bull met in the wild is somewhere in his year.
            long year = Deer.antlerYear();
            double into = random.nextDouble();
            double bare = FallowDeerEntity.BARE_SHARE;
            double velvet = FallowDeerEntity.VELVET_SHARE;
            if (into < bare) {
                setAntlers(Antlers.NONE);
                antlerTime = (long) (year * (bare - into)) + 1;
            } else if (into < bare + velvet) {
                setAntlers(Antlers.VELVET);
                antlerTime = (long) (year * (bare + velvet - into)) + 1;
            } else {
                setAntlers(Antlers.HARD);
                antlerTime = (long) (year * (1.0 - into)) + 1;
            }
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        tag.putBoolean("Bull", isBull());
        tag.putInt("Antlers", getAntlers().ordinal());
        tag.putLong("AntlerTime", antlerTime);
        tag.putBoolean("Tame", tame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        String coat = tag.getString("Coat");
        String[] names = coatNames();
        for (int i = 0; i < names.length; i++) {
            if (names[i].equals(coat)) {
                setCoat(i);
            }
        }
        setBull(tag.getBoolean("Bull"));
        setAntlers(isBull() ? Antlers.byId(tag.getInt("Antlers")) : Antlers.NONE);
        if (tag.contains("AntlerTime")) {
            antlerTime = tag.getLong("AntlerTime");
        }
        tame = tag.getBoolean("Tame");
    }
}
