package io.github.reiko45.reikosfarming.reef;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A starfish: five arms with hundreds of tiny feet under them, which hold it to the floor, a wall or a ceiling ({@link #getFace}) while
 * it creeps along, a few blocks a day (see {@link ReefLife}). Hurt, it lets go of an arm and grows another ({@code starfishArmTime}).
 * Pick one up with an empty hand, and stick it wherever you like.
 */
public class StarfishEntity extends ClingingAnimal {
    private static final EntityDataAccessor<Byte> DATA_COLOUR = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ARMS = SynchedEntityData.defineId(StarfishEntity.class, EntityDataSerializers.BYTE);

    public static final int ARMS = 5;
    private static final int ALL_ARMS = 0b11111;
    /** How fast it creeps, in blocks a tick, and how long it rests between two goes at it, in ticks. */
    public static final double PACE = 0.005;
    public static final int REST_TIME = 300;
    /** Half as wide as it is, and as thick, in blocks. */
    private static final double HALF = 0.24;
    private static final double THICK = 0.16;

    /** The colours they come in. */
    public enum Colour implements StringRepresentable {
        ORANGE, CRIMSON, PURPLE, BLUE, GOLDEN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Colour byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : ORANGE;
        }

        public static Colour byName(String name) {
            for (Colour colour : values()) {
                if (colour.getSerializedName().equals(name)) {
                    return colour;
                }
            }
            return ORANGE;
        }

        static Colour wild(RandomSource random) {
            return byId(random.nextInt(values().length));
        }
    }

    /** Ticks till the next arm's whole again. */
    private int armTicks;

    public StarfishEntity(EntityType<? extends StarfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4.0).add(Attributes.MOVEMENT_SPEED, 0.01).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected double half() {
        return HALF;
    }

    @Override
    protected double thick() {
        return THICK;
    }

    @Override
    protected double pace() {
        return PACE;
    }

    @Override
    protected int restTime() {
        return REST_TIME;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, (byte) 0);
        builder.define(DATA_ARMS, (byte) ALL_ARMS);
    }

    // --- What it is

    public Colour getColour() {
        return Colour.byId(entityData.get(DATA_COLOUR));
    }

    public void setColour(Colour colour) {
        entityData.set(DATA_COLOUR, (byte) colour.ordinal());
    }

    /** Whether it has arm {@code arm}, from 0 to 4. */
    public boolean hasArm(int arm) {
        return (entityData.get(DATA_ARMS) >> arm & 1) != 0;
    }

    public int arms() {
        return Integer.bitCount(entityData.get(DATA_ARMS) & ALL_ARMS);
    }

    public void setArms(int bits) {
        entityData.set(DATA_ARMS, (byte) (bits & ALL_ARMS));
        armTicks = ReefLife.starfishArmTime();
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (arms() < ARMS && --armTicks <= 0) {
            growArm();
        }
    }

    private void growArm() {
        for (int arm = 0; arm < ARMS; arm++) {
            if (!hasArm(arm)) {
                setArms(entityData.get(DATA_ARMS) | 1 << arm);
                heal(1.0F);
                return;
            }
        }
    }

    /** It gives up an arm sooner than let itself be eaten. The last one it keeps. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && arms() > 1) {
            int arm = random.nextInt(ARMS);
            while (!hasArm(arm)) {
                arm = (arm + 1) % ARMS;
            }
            setArms(entityData.get(DATA_ARMS) & ~(1 << arm));
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.1, getZ(), 6, 0.15, 0.05, 0.15, 0.05);
            }
        }
        return hurt;
    }

    // --- Picked up

    /** An empty hand picks it off. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty()) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            player.setItemInHand(hand, asItem());
            playSound(SoundEvents.SLIME_BLOCK_BREAK, 0.4F, 1.6F);
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** It, in the hand: with its name, and as many arms as it has. */
    public ItemStack asItem() {
        ItemStack stack = new ItemStack(ReefLife.starfishItem(getColour()));
        if (hasCustomName()) {
            stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        }
        if (arms() < ARMS) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putByte("Arms", entityData.get(DATA_ARMS)));
        }
        return stack;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ReefLife.starfishItem(getColour()));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setColour(Colour.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected float getSoundVolume() {
        return 0.3F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Colour", getColour().getSerializedName());
        tag.putByte("Arms", entityData.get(DATA_ARMS));
        tag.putInt("ArmTicks", armTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColour(Colour.byName(tag.getString("Colour")));
        entityData.set(DATA_ARMS, tag.contains("Arms") ? tag.getByte("Arms") : (byte) ALL_ARMS);
        armTicks = tag.contains("ArmTicks") ? tag.getInt("ArmTicks") : ReefLife.starfishArmTime();
    }
}
