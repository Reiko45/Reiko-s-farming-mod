package io.github.reiko45.reikosfarming.mushroomlog;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The woods a Shiitake or Oyster Log can be: the vanilla logs with their bark on. A log keeps its wood when it's inoculated,
 * so a birch log grown through with oyster mushrooms still looks like birch.
 */
public enum LogWood implements StringRepresentable {
    OAK(Blocks.OAK_LOG),
    SPRUCE(Blocks.SPRUCE_LOG),
    BIRCH(Blocks.BIRCH_LOG),
    JUNGLE(Blocks.JUNGLE_LOG),
    ACACIA(Blocks.ACACIA_LOG),
    DARK_OAK(Blocks.DARK_OAK_LOG),
    MANGROVE(Blocks.MANGROVE_LOG),
    CHERRY(Blocks.CHERRY_LOG);

    private final Block log;

    LogWood(Block log) {
        this.log = log;
    }

    /** The plain log of this wood: what a mushroom is pushed into, and whose bark the mushroom log shows. */
    public Block log() {
        return log;
    }

    /**
     * Vanilla's model of this log lying along {@code axis}, which the mushroom log's own model is drawn over: the upright log,
     * or the lying one (turned by {@link #turnsModel}). Cherry has a model of its own for each way it lies.
     */
    public ResourceLocation logModel(Direction.Axis axis) {
        String name = getSerializedName() + "_log";
        if (this == CHERRY) {
            return ResourceLocation.withDefaultNamespace("block/" + name + "_" + axis.getSerializedName());
        }
        return ResourceLocation.withDefaultNamespace("block/" + name + (axis == Direction.Axis.Y ? "" : "_horizontal"));
    }

    /** Whether {@link #logModel} lying down is turned to lie along its axis, as vanilla's blockstates do for all but cherry. */
    public boolean turnsModel() {
        return this != CHERRY;
    }

    /** The bark texture. */
    public ResourceLocation sideTexture() {
        return ResourceLocation.withDefaultNamespace("block/" + getSerializedName() + "_log");
    }

    /** The rings on the cut ends. */
    public ResourceLocation endTexture() {
        return ResourceLocation.withDefaultNamespace("block/" + getSerializedName() + "_log_top");
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The wood whose plain log {@code block} is, or null if it isn't one a mushroom grows in. */
    @Nullable
    public static LogWood of(Block block) {
        for (LogWood wood : values()) {
            if (wood.log == block) {
                return wood;
            }
        }
        return null;
    }
}
