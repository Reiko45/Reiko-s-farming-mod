package io.github.reiko45.reikosfarming.shorebird;

import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A pelican (see {@link Shorebirds}), with a bill that holds more than its belly can.
 *
 * <ul>
 *   <li>A brown pelican flies up over a fish and dives on it headlong; a white one paddles up and scoops it out of the water
 *       ({@link FishGoal}). It eats when it's hungry, and keeps up to {@value #POUCH} fish in its pouch for later.</li>
 *   <li>Feed it a fish and it trusts you: then an empty hand gets you everything in its pouch.</li>
 *   <li>It lives on a {@link DockPilingBlock Dock Piling} if there's one by the water, and goes back to it to rest.</li>
 * </ul>
 */
public class PelicanEntity extends ShoreBird {
    /** How many fish its pouch holds. */
    public static final int POUCH = 3;
    /** How far off it sees a fish, in blocks. */
    public static final int SIGHT = 20;
    /** How high over the water it dives from, in blocks. */
    public static final double DIVE_HEIGHT = 7.0;
    /** How long it takes to scoop a fish up and swallow it down into its pouch, in ticks. */
    public static final int SCOOP_TIME = 30;

    private static final EntityDataAccessor<Byte> DATA_POUCH = SynchedEntityData.defineId(PelicanEntity.class, EntityDataSerializers.BYTE);

    /** A kind of pelican. */
    public enum Kind {
        /** A brown pelican: grey-brown, with a white and yellow head. It dives. */
        BROWN("brown"),
        /** A white pelican: white, with black in its wings and an orange bill. It scoops. */
        WHITE("white");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byName(String name) {
            return name.equals("white") ? WHITE : BROWN;
        }
    }

    /** What it's doing: nothing in particular, diving with its wings back, scooping, or showing what's in its pouch. */
    public enum Action {
        NONE, DIVING, SCOOPING, GIVING
    }

    private final List<ItemStack> pouch = new ArrayList<>();
    private int actionLeft;
    /** Not saved. */
    private int caught;
    private int dives;

    public PelicanEntity(EntityType<? extends PelicanEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new FishGoal());
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new SoarGoal(2600));
        goalSelector.addGoal(6, new RoamGoal(1000));
        goalSelector.addGoal(7, new PaddleGoal());
        goalSelector.addGoal(8, new RandomStrollGoal(this, 0.8, 160) {
            @Override
            public boolean canUse() {
                return !isOnPiling() && super.canUse();
            }
        });
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POUCH, (byte) 0);
    }

    public Kind getKind() {
        return kindId() == 1 ? Kind.WHITE : Kind.BROWN;
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void act(Action action, int ticks) {
        setActionId(action.ordinal());
        actionLeft = ticks;
    }

    @Override
    protected int hungerTime() {
        return 5000;
    }

    @Override
    protected double flushRadius() {
        return 4.0;
    }

    @Override
    protected double cruise() {
        return 0.36;
    }

    @Override
    protected SoundEvent call() {
        return Shorebirds.PELICAN_GRUNT.get();
    }

    public int caught() {
        return caught;
    }

    public int dives() {
        return dives;
    }

    // --- Its pouch

    /** How many fish are in its pouch. Works on the client too. */
    public int pouchCount() {
        return entityData.get(DATA_POUCH);
    }

    public List<ItemStack> pouch() {
        return List.copyOf(pouch);
    }

    /** Puts {@code fish} in its pouch, if there's room. Returns whether there was. */
    public boolean stow(ItemStack fish) {
        if (pouch.size() >= POUCH || fish.isEmpty()) {
            return false;
        }
        pouch.add(fish.copyWithCount(1));
        entityData.set(DATA_POUCH, (byte) pouch.size());
        return true;
    }

    /** Empties its pouch at {@code to}'s feet. Returns how many fish there were. */
    public int emptyPouch(Vec3 to) {
        int count = pouch.size();
        for (ItemStack fish : pouch) {
            var item = spawnAtLocation(fish, 0.5F);
            if (item != null) {
                item.setDeltaMovement(to.subtract(position()).scale(0.12).add(0.0, 0.18, 0.0));
            }
        }
        pouch.clear();
        entityData.set(DATA_POUCH, (byte) 0);
        return count;
    }

    /** It has caught {@code fish}: down it goes if it's hungry, else into its pouch. */
    public void catchFish(Entity fish) {
        ItemStack stack = Otters.catchOf(fish);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, fish.getX(), SeaAnimal.surfaceOver(level(), fish.blockPosition()), fish.getZ(), 24, 0.4, 0.1, 0.4, 0.15);
        }
        fish.discard();
        caught++;
        playSound(Shorebirds.PELICAN_SCOOP.get(), 1.0F, getVoicePitch());
        if (isHungry() || !stow(stack)) {
            fed();
            heal(4.0F);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (actionLeft > 0 && --actionLeft == 0) {
            setActionId(0);
        }
        if (tickCount % 40 == 0 && isHungry() && !pouch.isEmpty() && !isFlying()) {
            pouch.removeLast();
            entityData.set(DATA_POUCH, (byte) pouch.size());
            fed();
            heal(4.0F);
            act(Action.SCOOPING, SCOOP_TIME);
        }
    }

    /** Whether it's up on its piling, where it stays put. */
    private boolean isOnPiling() {
        return getHome() != null && getHome().above().closerToCenterThan(position().add(0.0, 0.5, 0.0), 1.0);
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !DockPilingBlock.isTop(level, home)) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos piling : Shores.blocksNear(level, Shorebirds.PILING_POI.getKey(), blockPosition(), RANGE)) {
                if (DockPilingBlock.takeIn(level, piling, this)) {
                    break;
                }
            }
        }
    }

    // --- Hand feeding and chicks

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.isEmpty() && !isBaby() && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide()) {
                boolean gave = isTrusting() && pouchCount() > 0;
                player.displayClientMessage(net.minecraft.network.chat.Component.translatable("entity.reikosfarming.pelican."
                        + (!isTrusting() ? "wary" : gave ? "gave" : "empty"), pouchCount()), true);
                if (gave) {
                    act(Action.GIVING, SCOOP_TIME);
                    emptyPouch(player.position());
                    playSound(Shorebirds.PELICAN_GRUNT.get(), 0.9F, getVoicePitch());
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            setTrusting(true);
            act(Action.SCOOPING, SCOOP_TIME);
            playSound(Shorebirds.PELICAN_SCOOP.get(), 0.8F, getVoicePitch());
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        PelicanEntity chick = Shorebirds.PELICAN.get().create(level);
        if (chick != null) {
            chick.setKind(otherParent instanceof PelicanEntity other && random.nextBoolean() ? other.getKind() : getKind());
            chick.setTrusting(true);
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        // Brown ones keep to the sea, white ones to swamps and lakes, mostly.
        boolean coast = level.getBiome(blockPosition()).is(Shores.COASTS);
        setKind(level.getRandom().nextInt(4) == 0 == coast ? Kind.WHITE : Kind.BROWN);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        emptyPouch(position());
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        ListTag fish = new ListTag();
        pouch.forEach(stack -> fish.add(stack.save(registryAccess())));
        tag.put("Pouch", fish);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        pouch.clear();
        for (Tag fish : tag.getList("Pouch", Tag.TAG_COMPOUND)) {
            ItemStack stack = ItemStack.parseOptional(registryAccess(), (CompoundTag) fish);
            if (!stack.isEmpty() && pouch.size() < POUCH) {
                pouch.add(stack);
            }
        }
        entityData.set(DATA_POUCH, (byte) pouch.size());
    }

    // --- Fishing

    /** The nearest wild fish within {@value #SIGHT} blocks it could get at from the top of the water, or null. */
    @Nullable
    public Entity findPrey() {
        Entity best = null;
        for (Entity fish : level().getEntities(this, getBoundingBox().inflate(SIGHT, 10.0, SIGHT), Shores::isWildFish)) {
            if (SeaAnimal.surfaceOver(level(), fish.blockPosition()) - fish.getY() < 4.5 && (best == null || fish.distanceToSqr(this) < best.distanceToSqr(this))) {
                best = fish;
            }
        }
        return best;
    }

    /** Hungry, or with room in its pouch, it goes fishing: the brown one from the air, the white one from the water. */
    private final class FishGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;
        private boolean stooping;

        FishGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || isFlying() || !isOut() || isInLove() || pouch.size() >= POUCH || (tickCount + getId()) % 20 > 1
                    || !isHungry() && random.nextInt(8) != 0) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && ticks < 400 && Shores.isWildFish(prey) && (isFlying() || getKind() == Kind.WHITE);
        }

        @Override
        public void start() {
            ticks = 0;
            stooping = false;
            if (getKind() == Kind.BROWN || !isInWater()) {
                takeOff();
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            double top = SeaAnimal.surfaceOver(level(), prey.blockPosition());
            Vec3 over = new Vec3(prey.getX(), top, prey.getZ());
            double flat = over.subtract(position()).horizontalDistance();
            if (getKind() == Kind.WHITE) {
                scoop(over, flat);
            } else {
                dive(over, flat);
            }
        }

        private void dive(Vec3 over, double flat) {
            if (!stooping) {
                steer(over.add(0.0, DIVE_HEIGHT, 0.0), 0.4);
                if (flat < 1.2 && getY() > over.y + DIVE_HEIGHT * 0.75) {
                    stooping = true;
                    act(Action.DIVING, 60);
                }
                return;
            }
            steer(over.add(0.0, -2.0, 0.0), 0.95);
            if (isInWater()) {
                dives++;
                splashDown();
                grab();
            } else if (onGround()) {
                prey = null;
            }
        }

        private void scoop(Vec3 over, double flat) {
            if (isFlying()) {
                // Down on the water first, a little way off.
                steer(over.add(0.0, 0.0, 0.0), 0.34);
                if (isInWater()) {
                    land();
                    splashDown();
                }
                return;
            }
            getMoveControl().setWantedPosition(over.x, getY(), over.z, 1.3);
            if (flat < 1.5) {
                act(Action.SCOOPING, SCOOP_TIME);
                grab();
            }
        }

        private void grab() {
            if (prey != null && prey.position().subtract(position()).horizontalDistance() < 2.6 && prey.getY() > getY() - 5.0) {
                catchFish(prey);
            }
            prey = null;
            if (isFlying()) {
                land();
            }
            act(Action.SCOOPING, SCOOP_TIME);
        }

        private void splashDown() {
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.3, getZ(), 50, 0.6, 0.2, 0.6, 0.2);
                level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() - 0.3, getZ(), 20, 0.4, 0.4, 0.4, 0.1);
            }
            playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.6F, 1.2F);
        }

        @Override
        public void stop() {
            prey = null;
            if (isFlying() && getLanding() == null) {
                release();
            }
        }
    }

    /** How far its bill's open, from 0 to 1. Client side. */
    public float billAmount(float partialTick) {
        Action action = getAction();
        return action == Action.SCOOPING || action == Action.GIVING ? Mth.sin(Mth.clamp(actionTicks(partialTick) / SCOOP_TIME, 0.0F, 1.0F) * Mth.PI) : 0.0F;
    }
}
