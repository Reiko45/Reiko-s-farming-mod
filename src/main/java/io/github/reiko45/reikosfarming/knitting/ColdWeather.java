package io.github.reiko45.reikosfarming.knitting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.coldframe.Frost;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * The cold, for players, in places cold enough to snow (snowy plains and taigas, ice spikes, frozen rivers, and high up on
 * mountains). Out there, the frost creeps in on whoever isn't dressed for it, the same frost as powder snow: the edges of
 * the view ice over and steps grow slower.
 *
 * <p>How cold it is ({@link #coldness}): 1 for being out under the sky, and 1 more for each of night, falling snow and a
 * biome colder than freezing (snowy taigas, groves, slopes and peaks); 2 more for being in the water, roof or no roof.
 * Indoors and dry, it isn't cold at all.
 *
 * <p>What keeps you warm ({@link #warmth}): what you wear, by the {@code reikosfarming:warmth} data map (a Knit Cap, Scarf or
 * Socks 1, a Sweater 2, any leather armour piece 1, and 1 more for each piece knitted from llama yarn, 2 from yak yarn); a hot
 * drink or a bowl of soup ({@link Knitting#WARMTH}, 2 for {@code warmthTime} ticks); and standing by a fire
 * ({@value #FIRESIDE_WARMTH}).
 *
 * <p>Each point of cold past your warmth lets the frost in a quarter of the way to frozen, up to {@code coldWeatherMaxChill}
 * (three quarters, which never hurts). Turned off with {@code coldWeatherChill}. Knitted clothes, like leather, also stop
 * powder snow freezing you.
 */
public final class ColdWeather {
    /** How warm a piece of clothing keeps you: {@code {"warmth": 2}}. */
    public record Warmth(int warmth) {
        public static final Codec<Warmth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.intRange(0, 16).fieldOf("warmth").forGetter(Warmth::warmth)
        ).apply(instance, Warmth::new));
    }

    /**
     * How warm each piece of clothing keeps you when worn: data map {@code reikosfarming:warmth}, in
     * {@code data/<namespace>/data_maps/item/warmth.json}. The mod gives the knitted clothes and leather armour warmth.
     */
    public static final DataMapType<Item, Warmth> WARMTH_MAP = DataMapType.builder(ReikosFarming.id("warmth"),
            Registries.ITEM, Warmth.CODEC).synced(Warmth.CODEC, false).build();

    /** How far towards frozen each point of cold past a player's warmth takes them. */
    public static final float CHILL_PER_POINT = 0.25F;
    /** The warmth of each level of {@link Knitting#WARMTH}. */
    public static final int WARMTH_PER_LEVEL = 2;
    /** The warmth of standing by a fire, and how near is near enough, in blocks. */
    public static final int FIRESIDE_WARMTH = 4;
    public static final int FIRESIDE_REACH = 3;
    /** Ticks between working out how cold a player is. */
    public static final int CHECK_INTERVAL = 20;
    /** Ticks for each tick of frost the cold adds, while it's creeping in. 4 takes three quarters of the way in 21 seconds. */
    public static final int CREEP_INTERVAL = 4;
    /** The frost the game itself takes off each tick a player is out of powder snow. */
    private static final int THAW_PER_TICK = 2;

    private ColdWeather() {
    }

    // --- How cold

    /** How cold it is where {@code player} is: 0 where it's warm enough, or indoors and dry. */
    public static int coldness(Player player) {
        Level level = player.level();
        BlockPos feet = player.blockPosition();
        Biome biome = level.getBiome(feet).value();
        if (!biome.coldEnoughToSnow(feet)) {
            return 0;
        }
        BlockPos head = BlockPos.containing(player.getEyePosition());
        int cold = 0;
        if (level.canSeeSky(head)) {
            cold++;
            if (level.isNight()) {
                cold++;
            }
            // A felt hat sheds falling snow, so snow falling on you makes it no colder.
            if (Frost.isSnowing(level, head) && !player.getItemBySlot(EquipmentSlot.HEAD).is(Felting.SHEDS_SNOW)) {
                cold++;
            }
            if (biome.getBaseTemperature() < 0.0F) {
                cold++;
            }
        }
        if (player.isInWater() && !HotSprings.isSoaking(player)) {
            cold += 2;
        }
        return cold;
    }

    // --- How warm

    /** How warm {@code player} is against the cold: what they wear, a hot drink, and a fire nearby. */
    public static int warmth(Player player) {
        int warmth = clothingWarmth(player);
        MobEffectInstance warmed = player.getEffect(Knitting.WARMTH);
        if (warmed != null) {
            warmth += WARMTH_PER_LEVEL * (warmed.getAmplifier() + 1);
        }
        if (isByAFire(player.level(), player.blockPosition())) {
            warmth += FIRESIDE_WARMTH;
        }
        return warmth;
    }

    /** The warmth of everything {@code entity} wears. */
    public static int clothingWarmth(LivingEntity entity) {
        int warmth = 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                warmth += warmthOf(entity.getItemBySlot(slot));
            }
        }
        return warmth;
    }

    /**
     * How warm {@code stack} keeps whoever wears it: its {@code reikosfarming:warmth}, and 1 more if it's knitted or felted from
     * llama fiber, 2 from yak or bison.
     */
    public static int warmthOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return 0;
        }
        Warmth warmth = stack.getItemHolder().getData(WARMTH_MAP);
        if (warmth == null || warmth.warmth() <= 0) {
            return 0;
        }
        YarnKind yarn = stack.get(Knitting.KNIT_YARN.get());
        if (yarn == null) {
            yarn = stack.get(Felting.FELT_FIBER.get());
        }
        return warmth.warmth() + (yarn == null ? 0 : yarn.extraWarmth());
    }

    /** Whether there's something burning within {@value #FIRESIDE_REACH} blocks of {@code pos} to warm yourself at. */
    public static boolean isByAFire(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-FIRESIDE_REACH, -1, -FIRESIDE_REACH),
                pos.offset(FIRESIDE_REACH, 2, FIRESIDE_REACH))) {
            if (isBurning(level.getBlockState(near))) {
                return true;
            }
        }
        return false;
    }

    /** Whether {@code state} warms whoever stands by it: fire and lava always, campfires and furnaces while they're lit. */
    public static boolean isBurning(BlockState state) {
        return state.is(Knitting.WARMING_BLOCKS)
                && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT));
    }

    // --- The frost

    /**
     * The frost, in ticks, that {@code coldness} against {@code warmth} takes a player of {@code ticksToFreeze} towards: a
     * quarter of the way for each point of cold past their warmth, up to {@code coldWeatherMaxChill}.
     */
    public static int chillFor(int coldness, int warmth, int ticksToFreeze) {
        int past = coldness - warmth;
        if (past <= 0) {
            return 0;
        }
        double share = Math.min(Config.COLD_WEATHER_MAX_CHILL.get(), past * CHILL_PER_POINT);
        return Mth.floor(share * ticksToFreeze);
    }

    /** The frost the cold is taking {@code player} towards now: none in creative or spectator mode, or with the cold turned off. */
    public static int chillFor(Player player) {
        if (!Config.COLD_WEATHER_CHILL.get() || player.isCreative() || player.isSpectator()) {
            return 0;
        }
        return chillFor(coldness(player), warmth(player), player.getTicksRequiredToFreeze());
    }

    /**
     * A player's frost after one more tick of cold that's taking them towards {@code chill}: it creeps up a tick when
     * {@code creep}, or thaws as usual down to {@code chill}.
     */
    public static int nextFrost(int frost, int chill, boolean creep) {
        if (frost < chill) {
            return creep ? frost + 1 : frost;
        }
        return Math.max(chill, frost - THAW_PER_TICK);
    }

    /**
     * Before each player's tick: once a second, how cold they are; then, while it's chilling them, frost that the game won't
     * thaw away. (The game thaws {@value #THAW_PER_TICK} ticks of frost later in the tick, so this adds them first.)
     */
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (player.tickCount % CHECK_INTERVAL == 0) {
            int chill = chillFor(player);
            player.setData(Knitting.CHILL, chill);
            if (chill > 0 && !player.getData(Knitting.TOLD_ABOUT_CHILL)) {
                player.setData(Knitting.TOLD_ABOUT_CHILL, true);
                player.displayClientMessage(Component.translatable("message.reikosfarming.getting_cold"), true);
            }
        }
        int chill = player.getData(Knitting.CHILL);
        if (chill <= 0 || player.isDeadOrDying() || player.isInPowderSnow && player.canFreeze()) {
            return;
        }
        int frost = nextFrost(player.getTicksFrozen(), chill, player.tickCount % CREEP_INTERVAL == 0);
        player.setTicksFrozen(frost + THAW_PER_TICK);
    }

    // --- Warming up

    /** Whether eating or drinking {@code stack} warms you through: a hot drink or soup that wasn't chilled, or a cup of one. */
    public static boolean isWarming(ItemStack stack) {
        return Drinkware.servedDrink(stack).is(Knitting.WARMING_FOODS) && !ChilledDrinks.isChilled(stack);
    }

    /** A hot drink or a bowl of soup thaws the frost and keeps you warm for {@code warmthTime} ticks. */
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !isWarming(event.getItem())) {
            return;
        }
        entity.setTicksFrozen(0);
        entity.addEffect(new MobEffectInstance(Knitting.WARMTH, Config.WARMTH_TIME.get(), 0));
    }
}
