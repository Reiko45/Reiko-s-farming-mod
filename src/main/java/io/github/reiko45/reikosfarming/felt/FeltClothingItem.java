package io.github.reiko45.reikosfarming.felt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.knitting.ColdWeather;
import io.github.reiko45.reikosfarming.knitting.YarnKind;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;

/**
 * A piece of felt clothing, worn like armour: the Felt Hat on your head, and Felt Slippers or Felt Boots on your feet. Each keeps
 * out some of the cold ({@link ColdWeather}), in the colour of the felt it was made from; its felt ({@link Felting#FELT_FIBER})
 * puts its name in front ("Yak Felt Boots") and changes how it wears (see {@link YarnKind}).
 *
 * <ul>
 *   <li>The hat sheds falling snow ({@link Felting#SHEDS_SNOW}): snow falling doesn't chill whoever wears it.</li>
 *   <li>Slippers are soft underfoot ({@link Felting#QUIET_STEPS}): sculk sensors and wardens don't hear the steps, or the
 *       landing after a jump.</li>
 *   <li>Boots walk over powder snow without sinking in, like leather boots.</li>
 * </ul>
 */
public class FeltClothingItem extends ArmorItem {
    /** Which piece it is, which picks the texture drawn on the wearer. */
    public enum Look implements StringRepresentable {
        HAT("hat"),
        SLIPPERS("slippers"),
        BOOTS("boots");

        private final String name;

        Look(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    private final Look look;

    public FeltClothingItem(Holder<ArmorMaterial> material, Type type, Look look, Properties properties) {
        super(material, type, properties);
        this.look = look;
    }

    public Look look() {
        return look;
    }

    /** "Wool Felt Hat", "Yak Felt Boots". */
    @Override
    public Component getName(ItemStack stack) {
        return Felting.pieceName(stack, super.getName(stack));
    }

    /** {@code reikosfarming:textures/models/armor/felt_<piece>.png}, tinted the felt's colour. */
    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return ReikosFarming.id("textures/models/armor/felt_" + look.getSerializedName() + ".png");
    }

    /** Felt boots tread powder snow like leather boots do. */
    @Override
    public boolean canWalkOnPowderedSnow(ItemStack stack, LivingEntity wearer) {
        return look == Look.BOOTS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int warmth = ColdWeather.warmthOf(stack);
        if (warmth > 0) {
            tooltip.add(Component.translatable("item.reikosfarming.knitwear.warmth", warmth).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
        YarnKind fiber = Felting.fiberOf(stack);
        if (fiber != YarnKind.WOOL) {
            tooltip.add(Component.translatable("item.reikosfarming.felt_goods." + fiber.getSerializedName()).withStyle(ChatFormatting.GRAY));
        }
    }

    // --- Soft steps

    /** Whether {@code entity}'s steps make no sound a sculk sensor hears: it wears Felt Slippers (or anything in the tag). */
    public static boolean stepsQuietly(Entity entity) {
        return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).is(Felting.QUIET_STEPS);
    }

    /** Hushes the footsteps, and the landings, of whoever wears Felt Slippers. */
    static void onGameEvent(VanillaGameEvent event) {
        Holder<GameEvent> heard = event.getVanillaEvent();
        if ((heard.is(GameEvent.STEP.key()) || heard.is(GameEvent.HIT_GROUND.key())) && stepsQuietly(event.getCause())) {
            event.setCanceled(true);
        }
    }
}
