package io.github.reiko45.reikosfarming.caskwood;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.MapColor;

/**
 * The wood a Spirit Cask is coopered from. A spirit (or a fortified wine) that ages in a cask takes on its wood: the bottles
 * drawn off carry a {@link CaskWoods#CASK_FINISH cask finish}, a taste and an effect of their own on top of the spirit's.
 *
 * <ul>
 *   <li>Oak, the classic: vanilla and toast. The spirit's own effects last a quarter longer.</li>
 *   <li>Spruce: resin and pine, and Fire Resistance to warm you.</li>
 *   <li>Birch: light and honeyed, and Speed.</li>
 *   <li>Cherry: sweet cherry and almond, and Regeneration. Its open grain gives up its taste quickly: it ages half as fast
 *       again.</li>
 *   <li>Acacia: spice and dried fruit, and Haste.</li>
 *   <li>Dark oak: smoke and dark chocolate, and Strength. It's dense, and ages a quarter slower.</li>
 * </ul>
 */
public enum CaskWood implements StringRepresentable {
    OAK(1.0, null, 0, ChatFormatting.GOLD, MapColor.COLOR_BROWN, ItemTags.OAK_LOGS),
    SPRUCE(1.0, MobEffects.FIRE_RESISTANCE, 1200, ChatFormatting.DARK_GREEN, MapColor.PODZOL, ItemTags.SPRUCE_LOGS),
    BIRCH(1.0, MobEffects.MOVEMENT_SPEED, 1200, ChatFormatting.YELLOW, MapColor.SAND, ItemTags.BIRCH_LOGS),
    CHERRY(1.5, MobEffects.REGENERATION, 200, ChatFormatting.LIGHT_PURPLE, MapColor.TERRACOTTA_WHITE, ItemTags.CHERRY_LOGS),
    ACACIA(1.0, MobEffects.DIG_SPEED, 1200, ChatFormatting.RED, MapColor.COLOR_ORANGE, ItemTags.ACACIA_LOGS),
    DARK_OAK(0.75, MobEffects.DAMAGE_BOOST, 600, ChatFormatting.DARK_RED, MapColor.COLOR_BROWN, ItemTags.DARK_OAK_LOGS);

    public static final StringRepresentable.EnumCodec<CaskWood> CODEC = StringRepresentable.fromEnum(CaskWood::values);
    public static final StreamCodec<ByteBuf, CaskWood> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[i], CaskWood::ordinal);

    /** How much longer an oak-finished spirit's own effects last. */
    public static final float OAK_LONGER = 1.25F;

    private final double speed;
    @Nullable
    private final Holder<MobEffect> effect;
    private final int ticks;
    private final ChatFormatting color;
    private final MapColor mapColor;
    private final TagKey<Item> logs;

    CaskWood(double speed, @Nullable Holder<MobEffect> effect, int ticks, ChatFormatting color, MapColor mapColor, TagKey<Item> logs) {
        this.speed = speed;
        this.effect = effect;
        this.ticks = ticks;
        this.color = color;
        this.mapColor = mapColor;
        this.logs = logs;
    }

    /** How many times as fast spirits age in a cask of this wood. */
    public double speed() {
        return speed;
    }

    /** The effect this wood's finish adds when the spirit is drunk, or null for oak, which makes the spirit's own last longer. */
    @Nullable
    public Holder<MobEffect> effect() {
        return effect;
    }

    /** How long {@link #effect} lasts, in ticks. */
    public int ticks() {
        return ticks;
    }

    /** The colour of the finish's tooltip line. */
    public ChatFormatting color() {
        return color;
    }

    public MapColor mapColor() {
        return mapColor;
    }

    /** The logs a cask of this wood is coopered from. */
    public TagKey<Item> logs() {
        return logs;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
