package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A hornbill: a great bill with a helmet on it, and wings that whoosh like a steam train. Great and rhinoceros hornbills live in the
 * jungle, and the little yellow-billed one on the savanna. See {@link ShowyBirds}.
 *
 * <ul>
 *   <li>They eat fruit, from your hand and off a Fruit Table.</li>
 *   <li>Once you've fed a pair that lives in a {@link NestHollowBlock Nest Hollow}, the hen walls herself up inside it with her egg, and
 *       her mate brings her fruit a piece at a time ({@code hornbillForageTime}) till the chick is ready to come out. He takes it from a
 *       Fruit Table near by, or finds it in the woods; he never touches your crops.</li>
 * </ul>
 */
public class HornbillEntity extends HollowBird {
    public static final String GREAT = "great";
    public static final String RHINOCEROS = "rhinoceros";
    public static final String YELLOW_BILLED = "yellow_billed";
    public static final List<String> KINDS = List.of(GREAT, RHINOCEROS, YELLOW_BILLED);
    /** How far from the nest he looks for a Fruit Table. */
    public static final int TABLE_RANGE = 24;
    /** How long he picks about for fruit in the woods, in ticks. */
    private static final int PICK_TIME = 50;
    /** How close he has to be to something to have got there. */
    private static final double THERE = 2.6;

    private long nextFruit;
    /** Where he's gone to look for fruit. Not saved. */
    @Nullable
    private Vec3 pickingAt;

    public HornbillEntity(EntityType<? extends HornbillEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new ShutInGoal());
        goalSelector.addGoal(3, new ProvideGoal());
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new NapGoal());
        goalSelector.addGoal(6, new ForageGoal(700));
        goalSelector.addGoal(7, new HollowFlitGoal(900));
        goalSelector.addGoal(8, new StrollGoal(0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(BiomeTags.IS_SAVANNA) ? YELLOW_BILLED : random.nextInt(3) == 0 ? RHINOCEROS : GREAT;
    }

    @Override
    public String coat() {
        return isBaby() ? "young" : getKind();
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ShowyBirds.HORNBILL_FOOD;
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
        return 0.34;
    }

    @Override
    protected SoundEvent call() {
        return ShowyBirds.HORNBILL_HONK.get();
    }

    @Override
    protected float getSoundVolume() {
        return getKind().equals(YELLOW_BILLED) ? 0.6F : 1.0F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (getKind().equals(YELLOW_BILLED) ? 1.45F : 1.0F);
    }

    /** Each beat of its wings goes whoosh: you hear it before you see it. */
    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isFlying() && flightTicks() % 14 == 5) {
            playSound(ShowyBirds.HORNBILL_WHOOSH.get(), getKind().equals(YELLOW_BILLED) ? 0.35F : 0.9F, 0.9F + random.nextFloat() * 0.15F);
        }
    }

    // --- Shutting herself in

    /** Her mate: a cock that lives in the same hollow. */
    @Nullable
    private HornbillEntity mate(ServerLevel level) {
        return getHome() == null ? null : level.getEntitiesOfClass(HornbillEntity.class, getBoundingBox().inflate(RANGE + 8.0),
                bird -> bird != this && bird.isAlive() && !bird.isBaby() && bird.isFemale() != isFemale() && getHome().equals(bird.getHome())).stream().findFirst().orElse(null);
    }

    /** Whether she'd shut herself in now: she has a mate and a hollow with nothing in it, and one of them has been fed by someone. */
    public boolean wantsToNest(ServerLevel level) {
        if (!isFemale() || isBaby() || getHome() == null || !isOut()) {
            return false;
        }
        NestHollowBlockEntity hollow = NestHollowBlock.at(level, getHome());
        if (hollow == null || !hollow.isReady(level)) {
            return false;
        }
        HornbillEntity mate = mate(level);
        return mate != null && (isTrusting() || mate.isTrusting());
    }

    /** She flies home, and goes in. */
    private final class ShutInGoal extends Goal {
        ShutInGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isIdle() && canFly() && random.nextInt(reducedTickDelay(80)) == 0 && level() instanceof ServerLevel level && wantsToNest(level);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (!(level() instanceof ServerLevel level) || getHome() == null) {
                return;
            }
            NestHollowBlockEntity hollow = NestHollowBlock.at(level, getHome());
            if (!isAtHome()) {
                flyTo(NestHollowBlock.perch(getHome()), 3.0);
            } else if (hollow != null) {
                hollow.seal(level, HornbillEntity.this);
            }
        }
    }

    // --- Bringing her fruit

    /** Back and forth: to a Fruit Table or into the trees for a piece of fruit, and home to the slit in the mud with it. */
    private final class ProvideGoal extends Goal {
        private int picking;

        ProvideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Nullable
        private NestHollowBlockEntity hungryNest() {
            NestHollowBlockEntity hollow = isFemale() || getHome() == null ? null : NestHollowBlock.at(level(), getHome());
            return hollow != null && hollow.wantsFood() ? hollow : null;
        }

        @Override
        public boolean canUse() {
            return isIdle() && canFly() && isOut() && random.nextInt(reducedTickDelay(20)) == 0 && hungryNest() != null
                    && (!getCarried().isEmpty() || level().getGameTime() >= nextFruit);
        }

        @Override
        public boolean canContinueToUse() {
            return picking > 0 && !isFlying();
        }

        @Override
        public void start() {
            picking = 0;
            NestHollowBlockEntity hollow = hungryNest();
            if (hollow == null || !(level() instanceof ServerLevel level) || getHome() == null) {
                return;
            }
            if (!getCarried().isEmpty()) {
                bringHome(level, hollow);
                return;
            }
            FruitTableBlockEntity table = Jungles.tablesNear(level, getHome(), TABLE_RANGE).stream().filter(at -> at.has(HornbillEntity.this::isFood)).findFirst().orElse(null);
            if (table != null) {
                Vec3 top = Vec3.atBottomCenterOf(table.getBlockPos().above());
                if (position().distanceToSqr(top) < THERE) {
                    carry(table.take(HornbillEntity.this::isFood));
                    pickingAt = null;
                } else {
                    flyTo(top, 3.0);
                }
            } else if (pickingAt == null || position().distanceToSqr(pickingAt) > THERE) {
                pickingAt = landingNear(Vec3.atCenterOf(getHome()), 6.0, 16.0, pos -> true);
                if (pickingAt != null) {
                    flyTo(pickingAt, 3.0);
                }
            } else {
                picking = PICK_TIME;
                setAction(Action.FORAGING);
            }
        }

        private void bringHome(ServerLevel level, NestHollowBlockEntity hollow) {
            if (!isAtHome()) {
                flyTo(NestHollowBlock.perch(getHome()), 3.0);
                return;
            }
            hollow.feed(level, getCarried(), null);
            carry(ItemStack.EMPTY);
            nextFruit = level.getGameTime() + ShowyBirds.hornbillForageTime();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (picking > 0 && --picking == 0 && level() instanceof ServerLevel level) {
                pickingAt = null;
                carry(ShowyBirds.roll(level, ShowyBirds.HORNBILL_FORAGING, position(), HornbillEntity.this).stream().findFirst().orElse(ItemStack.EMPTY));
            }
        }

        @Override
        public void stop() {
            picking = 0;
            HornbillEntity.this.stop(Action.FORAGING);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextFruit", nextFruit);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextFruit = tag.getLong("NextFruit");
    }
}
