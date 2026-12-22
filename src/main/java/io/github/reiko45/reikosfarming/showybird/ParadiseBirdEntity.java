package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.badger.Badgers;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A bird of paradise. The cocks are the most dressed-up birds there are, and each kind shows off in its own way: the greater throws a
 * fountain of golden plumes up over his back; the superb snaps his cape up round his head and is a black disc with a bright blue smile;
 * and Wilson's, with a bald blue head and two curled wires for a tail, stands bolt upright and flashes his green breast. The hens are
 * brown. See {@link ShowyBirds}.
 *
 * <p>Watch one to the end and you're lucky for a while ({@code paradiseLuckTime}); villagers who watch are so taken with it that they put
 * out fresh goods, once a day. Now and then he lets fall a Paradise Plume.
 */
public class ParadiseBirdEntity extends StageBird {
    public static final String GREATER = "greater";
    public static final String SUPERB = "superb";
    public static final String WILSONS = "wilsons";
    public static final List<String> KINDS = List.of(GREATER, SUPERB, WILSONS);
    private static final String DAY_TAG = "reikosfarming:paradise_day";

    public ParadiseBirdEntity(EntityType<? extends ParadiseBirdEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new DisplayGoal());
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new WatchGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new NapGoal());
        goalSelector.addGoal(7, new ForageGoal(600));
        goalSelector.addGoal(8, new StageFlitGoal(800));
        goalSelector.addGoal(9, new StrollGoal(0.9));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return KINDS.get(Math.max(0, random.nextInt(4) - 1));
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ShowyBirds.PARADISE_BIRD_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 4000;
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
        return ShowyBirds.PARADISE_BIRD_CALL.get();
    }

    @Override
    protected Item plume() {
        return ShowyBirds.PARADISE_PLUME.get();
    }

    @Override
    protected double plumeChance() {
        return ShowyBirds.paradisePlumeChance();
    }

    @Override
    protected void perform(ServerLevel level, int ticks) {
        if (ticks % 40 == 4) {
            playSound(call(), 1.2F, getVoicePitch() * 1.1F);
        }
        if (getKind().equals(SUPERB) && ticks % 16 == 0) {
            playSound(ShowyBirds.PARADISE_BIRD_SNAP.get(), 0.8F, 1.0F); // his feathers click as he hops round her
        }
    }

    @Override
    protected void watched(ServerLevel level, Player player) {
        int time = ShowyBirds.paradiseLuckTime();
        if (time > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, time, 0, true, false, true));
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.4, 0.5, 0.4, 0.0);
        }
    }

    /** The villagers who saw it put out fresh goods, once a day. */
    @Override
    protected void bow(ServerLevel level) {
        long day = Badgers.dayOf(level);
        for (Villager villager : level.getEntitiesOfClass(Villager.class, getBoundingBox().inflate(AUDIENCE, 5.0, AUDIENCE), Villager::isAlive)) {
            VillagerProfession profession = villager.getVillagerData().getProfession();
            var data = villager.getPersistentData();
            if (villager.isBaby() || profession == VillagerProfession.NONE || profession == VillagerProfession.NITWIT || data.contains(DAY_TAG) && data.getLong(DAY_TAG) == day) {
                continue;
            }
            data.putLong(DAY_TAG, day);
            villager.restock();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, villager.getX(), villager.getY() + 1.4, villager.getZ(), 8, 0.4, 0.4, 0.4, 0.0);
        }
    }
}
