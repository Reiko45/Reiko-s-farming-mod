package io.github.reiko45.reikosfarming.river;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.sealife.AirBreather;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A river dolphin: long in the beak, small in the eye, and pink. It's born grey, and gets pinker the older it grows and the better it eats
 * (see {@link RiverLife}).
 *
 * <ul>
 *   <li>It has eaten out of people's hands along the river for as long as anyone remembers, and it's a fair trade: whoever feeds it a fish
 *       gets help with the next few they angle for ({@link #helps}), as it drives the shoal towards the hook
 *       ({@code riverDolphinCatchChance}).</li>
 *   <li>Now and then it thinks a fish deserves a present ({@code riverDolphinGiftChance}), and brings one up from the bottom
 *       ({@link GiftGoal}).</li>
 *   <li>It likes to swim on its back. And it eats piranhas, so they leave you alone with one about.</li>
 * </ul>
 */
public class RiverDolphinEntity extends AirBreather {
    private static final EntityDataAccessor<Integer> DATA_ROSE = SynchedEntityData.defineId(RiverDolphinEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(RiverDolphinEntity.class, EntityDataSerializers.ITEM_STACK);
    /** How many meals it takes to turn from dusky to pink, and to a bright rose. */
    public static final int PINK_AT = 4;
    public static final int ROSY_AT = 12;
    /** How many catches it helps with for a fish. */
    public static final int CATCHES_FOR_A_FISH = 8;
    /** How far off a friend it still brings something to, in blocks. */
    public static final double FRIEND_RANGE = 28.0;
    public static final int PLAY_TIME = 90;
    /** How long it noses about on the bottom for a present, in ticks. */
    public static final int SEARCH_TIME = 40;

    /** What it's doing: nothing in particular, breathing, clicking away at something, or swimming on its back for the fun of it. */
    public enum Action {
        NONE, BREATHING, CLICKING, PLAYING
    }

    /** Who it's helping to fish, and how many more catches. */
    @Nullable
    private UUID friend;
    private int helps;
    /** Whether it's off to find a present. */
    private boolean giving;
    /** Not saved. */
    private int gifts;

    public RiverDolphinEntity(EntityType<? extends RiverDolphinEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreatheGoal());
        goalSelector.addGoal(2, new GiftGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.2));
        goalSelector.addGoal(4, new FeedGoal(4));
        goalSelector.addGoal(5, new HuntGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new PodGoal());
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F, 0.05F));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROSE, 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is and what it's doing

    /** The name of its skin's texture: a calf's grey, and it goes from dusky to pink to rosy. */
    public String coat() {
        return "river_dolphin/" + (isBaby() ? "calf" : getRose() < PINK_AT ? "dusky" : getRose() < ROSY_AT ? "pink" : "rosy");
    }

    /** How many good meals have gone into its colour. */
    public int getRose() {
        return entityData.get(DATA_ROSE);
    }

    public void setRose(int rose) {
        entityData.set(DATA_ROSE, Mth.clamp(rose, 0, ROSY_AT));
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    @Override
    protected int breathingAction() {
        return Action.BREATHING.ordinal();
    }

    @Override
    protected float turnRate() {
        return 7.0F;
    }

    @Override
    protected int hungerTime() {
        return 4800;
    }

    @Override
    protected int shallowest() {
        return 0;
    }

    @Override
    protected int deepest() {
        return 6;
    }

    @Override
    protected SoundEvent voice() {
        return RiverLife.RIVER_DOLPHIN_CALL.get();
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return kind == SeaBaitEntity.Kind.CHUM;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey);
    }

    @Override
    public void fed() {
        super.fed();
        if (!isBaby()) {
            setRose(getRose() + 1);
        }
    }

    // --- A fish for a favour

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    protected void handFed(Player player, ItemStack food) {
        fed();
        friend = player.getUUID();
        helps = CATCHES_FOR_A_FISH;
        act(Action.CLICKING.ordinal(), 40);
        if (!isBaby() && getCarried().isEmpty() && random.nextDouble() < RiverLife.giftChance()) {
            giving = true;
        }
    }

    /** Whether it'll help {@code player} with what they're angling for. */
    public boolean helps(Player player) {
        return helps > 0 && player.getUUID().equals(friend) && isInWater() && !isBaby();
    }

    /** How many more catches it'll help with. */
    public int helpsLeft() {
        return helps;
    }

    /** It has been at work round a hook at {@code hook}. */
    public void helped(Vec3 hook) {
        helps--;
        act(Action.CLICKING.ordinal(), 50);
        playSound(voice(), 1.0F, 1.2F);
        spray(ParticleTypes.SPLASH, new Vec3(hook.x, surfaceOver(level(), BlockPos.containing(hook)), hook.z), 16, 0.7, 0.1, 0.15);
        spray(ParticleTypes.BUBBLE, hook.add(0.0, -0.4, 0.0), 12, 0.7, 0.2, 0.05);
    }

    /** It goes and finds a present for whoever's near. */
    public void bringPresent() {
        giving = true;
    }

    public int gifts() {
        return gifts;
    }

    /** What it has in its mouth, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack);
    }

    private void giveTo(Player player) {
        BehaviorUtils.throwItem(this, getCarried(), player.position().add(0.0, 0.3, 0.0));
        carry(ItemStack.EMPTY);
        gifts++;
        playSound(voice(), 1.0F, 1.1F);
        spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.3, 0.0), 3, 0.4, 0.2, 0.02);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(getCarried());
        carry(ItemStack.EMPTY);
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && getCarried().isEmpty();
    }

    // --- On its back

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && getAction() == Action.NONE && isUnderWay() && random.nextInt(600) == 0) {
            act(Action.PLAYING.ordinal(), PLAY_TIME);
        }
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (isInWater() && getAction() == Action.NONE) {
            act(Action.CLICKING.ordinal(), 30);
        }
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    // --- Calves

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setRose(random.nextInt(ROSY_AT + 3));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        RiverDolphinEntity calf = RiverLife.RIVER_DOLPHIN.get().create(level);
        if (calf != null) {
            calf.setTrusting(true);
        }
        return calf;
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return RiverLife.RIVER_DOLPHIN_CALL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return RiverLife.RIVER_DOLPHIN_CALL.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Rose", getRose());
        tag.putInt("Helps", helps);
        tag.putBoolean("Giving", giving);
        if (friend != null) {
            tag.putUUID("Friend", friend);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRose(tag.getInt("Rose"));
        helps = tag.getInt("Helps");
        giving = tag.getBoolean("Giving");
        friend = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        carry(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
    }

    // --- Goals

    /** It goes down to the bottom, noses about there, and brings whoever's nearest what it finds. */
    private final class GiftGoal extends Goal {
        @Nullable
        private Player taker;
        @Nullable
        private Vec3 bottom;
        private int ticks;
        private int searching;

        GiftGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || !giving && getCarried().isEmpty()) {
                return false;
            }
            taker = nearest(Player.class, FRIEND_RANGE, player -> !player.isSpectator());
            return taker != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && (giving || !getCarried().isEmpty()) && taker != null && taker.isAlive() && taker.level() == level() && ticks < 1200;
        }

        @Override
        public void start() {
            ticks = 0;
            searching = 0;
            bottom = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (!getCarried().isEmpty()) {
                bring();
            } else if (giving) {
                search();
            }
        }

        private void search() {
            if (bottom == null) {
                BlockPos here = BlockPos.containing(getX() + random.nextInt(7) - 3, getY() + 0.2, getZ() + random.nextInt(7) - 3);
                if (Shores.isWater(level(), here)) {
                    Vec3 spot = Vec3.atBottomCenterOf(here.below(waterUnder(level(), here, 24) - 1)).add(0.0, 0.1, 0.0);
                    if (isClearTo(spot)) {
                        bottom = spot;
                    }
                }
                if (bottom == null && ticks > 60) {
                    bottom = position();
                }
                return;
            }
            if (searching == 0 && position().distanceToSqr(bottom) > Mth.square(0.9 + getBbWidth() * 0.5) && ticks < 300) {
                swimTo(bottom, 1.5);
                return;
            }
            if (searching++ == 0) {
                act(Action.CLICKING.ordinal(), SEARCH_TIME);
            }
            if (searching % 8 == 0) {
                BlockState floor = level().getBlockState(BlockPos.containing(position().add(0.0, -0.4, 0.0)));
                if (!floor.isAir() && floor.getFluidState().isEmpty()) {
                    spray(new BlockParticleOption(ParticleTypes.BLOCK, floor), position(), 8, 0.4, 0.1, 0.05);
                }
            }
            if (searching >= SEARCH_TIME && level() instanceof ServerLevel level) {
                giving = false;
                List<ItemStack> found = ArcticLife.forage(level, RiverDolphinEntity.this, RiverLife.GIFT_LOOT);
                carry(found.isEmpty() ? ItemStack.EMPTY : found.getFirst());
                ticks = 0;
            }
        }

        private void bring() {
            if (taker == null) {
                return;
            }
            getLookControl().setLookAt(taker);
            // As near as the water goes; from there it tosses it.
            double flat = taker.position().subtract(position()).horizontalDistance();
            if (flat < 2.4 || horizontalCollision && flat < 9.0 && ticks > 40 || ticks > 500) {
                giveTo(taker);
                return;
            }
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.2, getZ()));
            swimTo(new Vec3(taker.getX(), Math.min(taker.getY(), top - getBbHeight() * 0.85), taker.getZ()), 1.6);
        }

        @Override
        public void stop() {
            taker = null;
        }
    }
}
