package io.github.reiko45.reikosfarming.arctic;

import io.github.reiko45.reikosfarming.sealife.AirBreather;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import io.github.reiko45.reikosfarming.shore.Shores;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A small whale of the pack ice, a narwhal or a beluga: it has no fin on its back, so it can swim close under the ice, and it comes up
 * for air by breaking a hole in it with its head ({@code arcticAnimalsBreakIce}). It goes about in a pod, comes to chum, and eats fish
 * from the hand, after which it trusts people.
 */
public abstract class IceWhale extends AirBreather {
    /** Not saved. */
    private int holes;

    protected IceWhale(EntityType<? extends IceWhale> type, Level level) {
        super(type, level);
    }

    @Override
    protected float turnRate() {
        return 5.0F;
    }

    @Override
    protected int hungerTime() {
        return 4800;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 12;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return kind == SeaBaitEntity.Kind.CHUM;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey);
    }

    /** How many blocks of ice it has broken. */
    public int holes() {
        return holes;
    }

    @Override
    protected boolean isLidded() {
        return ArcticLife.isLidded(this);
    }

    /** It breaks the ice over it with its head. */
    @Override
    protected boolean openLid() {
        int broken = level() instanceof ServerLevel level ? ArcticLife.breakIceOver(level, this) : 0;
        holes += broken;
        return broken > 0;
    }

    /** Breaks {@code pos}, if it's ice and it may. */
    protected boolean breakIce(BlockPos pos) {
        if (level() instanceof ServerLevel level && ArcticLife.breakIce(level, pos, this)) {
            holes++;
            return true;
        }
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    /** Blubber keeps the cold out. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ArcticLife.ICE_WHALE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ArcticLife.ICE_WHALE_HURT.get();
    }
}
