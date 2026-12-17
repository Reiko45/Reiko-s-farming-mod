package io.github.reiko45.reikosfarming.plough;

import io.github.reiko45.reikosfarming.fieldstone.StonyGround;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A Horse Plough: a walking plough of the old kind, an ash beam with a coulter, an iron share and a polished mouldboard under
 * it, two long handles, a little gauge wheel at the front, and a whippletree the traces run from to a horse, donkey, mule or
 * camel. It breaks ground into farmland before there's a Farm Tractor. It's hitched, driven and set to work as every
 * {@link HorseImplementEntity horse-drawn tool} is; raised, it's tipped up on its side, so it doesn't plough up the way to the
 * field.
 *
 * <p>With the share in the ground, going forward with someone riding or leading the animal, it ploughs a strip
 * {@code horsePloughWidth} rows wide where it cuts (the row it's in, then the row to its right, the side its mouldboard turns the
 * soil over to, then the row to its left): grass, dirt, coarse and rooted dirt, podzol, mycelium and paths into farmland, the
 * grass and flowers on them turned under. Crops, and anything else in the way, stop it. Like any new ground it turns up stones
 * now and then. The animal leans into its traces and walks {@code horsePloughDrag} slower (a Harness makes up some of that),
 * and gets hungry twice as fast. Every block wears the share, which is kept in the plough's item: worn blunt, it ploughs no
 * more until it's mended with iron at an anvil or a Blacksmith's Forge.
 */
public class HorsePloughEntity extends HorseImplementEntity {
    /** How far the nose is ahead of where it cuts, its own position: the point of the share. */
    public static final double NOSE_FORWARD = 20.0 / 16.0;
    /** The gauge wheel's radius, in blocks. */
    public static final double WHEEL_RADIUS = 3.5 / 16.0;

    public HorsePloughEntity(EntityType<? extends HorsePloughEntity> type, Level level) {
        super(type, level);
    }

    /** The plough {@code animal} is pulling, if it's pulling one. */
    @Nullable
    public static HorsePloughEntity of(Entity animal) {
        return pulledBy(animal, HorsePloughEntity.class);
    }

    @Override
    protected String kind() {
        return "plough";
    }

    @Override
    protected Item implementItem() {
        return HorsePloughs.ITEM.get();
    }

    @Override
    public double noseForward() {
        return NOSE_FORWARD;
    }

    @Override
    public int width() {
        return HorsePloughs.width();
    }

    @Override
    public double drag() {
        return HorsePloughs.drag();
    }

    @Override
    protected double wheelRadius() {
        return WHEEL_RADIUS;
    }

    @Override
    protected SoundEvent workSound() {
        return SoundEvents.HOE_TILL;
    }

    /** It ploughs only with an edge on its share. */
    @Override
    protected boolean ready() {
        return !isBlunt();
    }

    @Override
    protected Component notReadyMessage() {
        return Component.translatable("plough.reikosfarming.blunt", getName());
    }

    @Override
    protected boolean workAt(ServerLevel level, BlockPos ground, Player driver) {
        return till(level, ground, driver, this);
    }

    @Override
    protected void worked(ServerLevel level, Player driver) {
        wearShare(level, driver);
    }

    /** Its item was always saved under "Plough". */
    @Override
    protected String itemTag() {
        return "Plough";
    }

    // ---- ploughing

    /**
     * Ploughs the ground at {@code ground} into farmland for {@code driver}, turning the grass and flowers on it under, if it's
     * ground a plough breaks ({@code reikosfarming:plowable}), nothing else is in the way and the driver may change it. Like any
     * new ground, it turns up a stone now and then. Returns whether it ploughed it.
     */
    public static boolean till(ServerLevel level, BlockPos ground, Player driver, @Nullable Entity actor) {
        BlockState soil = level.getBlockState(ground);
        if (!soil.is(ModTags.Blocks.PLOWABLE)) {
            return false;
        }
        BlockPos above = ground.above();
        BlockState cover = level.getBlockState(above);
        boolean turnUnder = !cover.isAir();
        if (turnUnder && !PlowEntity.isPlowedUnder(cover)) {
            return false; // crops, saplings, anything solid: left alone
        }
        if (!AttachmentEntity.mayChange(level, ground, driver) || turnUnder && !AttachmentEntity.mayChange(level, above, driver)) {
            return false;
        }
        if (turnUnder) {
            level.setBlock(above, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        BlockState farmland = Blocks.FARMLAND.defaultBlockState();
        level.setBlock(ground, farmland, Block.UPDATE_ALL_IMMEDIATE);
        level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(actor != null ? actor : driver, farmland));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), ground.getX() + 0.5, ground.getY() + 1.0,
                ground.getZ() + 0.5, 4, 0.3, 0.05, 0.3, 0.0);
        StonyGround.turnUp(level, ground, level.random);
        return true;
    }

    /** Wears the share a little for a block ploughed ({@code horsePloughWear}; Unbreaking spares it), but not in creative. */
    private void wearShare(ServerLevel level, Player driver) {
        double chance = HorsePloughs.wear();
        if (driver.getAbilities().instabuild || chance <= 0.0 || chance < 1.0 && random.nextDouble() >= chance) {
            return;
        }
        ItemStack share = item();
        int wear = EnchantmentHelper.processDurabilityChange(level, share, 1);
        if (wear > 0) {
            share.setDamageValue(Math.min(share.getDamageValue() + wear, share.getMaxDamage()));
        }
    }

    /** Whether its share is worn blunt: it ploughs no more until it's mended. */
    public boolean isBlunt() {
        ItemStack share = item();
        return share.isDamageableItem() && share.getDamageValue() >= share.getMaxDamage();
    }

    /** How worn its share is, 0 new to 1 blunt. */
    public float wear() {
        ItemStack share = item();
        return share.isDamageableItem() ? (float) share.getDamageValue() / share.getMaxDamage() : 0.0F;
    }

    /** How far it's tipped up on its side, 0 upright with the share in the ground to 1 lying on its landside, for drawing it. */
    public float tip(float partialTick) {
        return raised(partialTick);
    }
}
