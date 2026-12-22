package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.crawly.Surfaces.Foothold;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A live tarantula, scorpion or stick insect in the hand, just as it was. Use it on a block to put it down there, or on a Terrarium. */
public class CrawlyItem extends Item {
    private final Supplier<? extends EntityType<? extends CrawlyEntity>> type;
    private final int kind;

    public CrawlyItem(Supplier<? extends EntityType<? extends CrawlyEntity>> type, int kind, Properties properties) {
        super(properties);
        this.type = type;
        this.kind = kind;
    }

    public int kind() {
        return kind;
    }

    public EntityType<? extends CrawlyEntity> type() {
        return type.get();
    }

    /** The animal that {@code stack} is, not in the world yet. */
    @Nullable
    public static CrawlyEntity make(Level level, ItemStack stack) {
        if (!(stack.getItem() instanceof CrawlyItem item)) {
            return null;
        }
        CrawlyEntity crawly = item.type().create(level);
        if (crawly != null) {
            crawly.readItem(stack);
        }
        return crawly;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Direction side = context.getClickedFace();
        BlockPos spot = context.getLevel().getBlockState(context.getClickedPos()).getCollisionShape(context.getLevel(), context.getClickedPos()).isEmpty()
                ? context.getClickedPos() : context.getClickedPos().relative(side);
        if (context.getPlayer() != null && !context.getPlayer().mayUseItemAt(spot, side, context.getItemInHand())
                || !context.getLevel().getBlockState(spot).getCollisionShape(context.getLevel(), spot).isEmpty()) {
            return InteractionResult.PASS;
        }
        if (context.getLevel() instanceof ServerLevel level) {
            CrawlyEntity crawly = make(level, context.getItemInHand());
            if (crawly == null) {
                return InteractionResult.FAIL;
            }
            Vec3 at = context.getClickLocation();
            crawly.moveTo(at.x, side == Direction.UP ? at.y : spot.getY() + 0.05, at.z, context.getRotation(), 0.0F);
            crawly.setPersistenceRequired();
            Foothold hold = new Foothold(spot, side.getOpposite());
            if (crawly instanceof StickInsectEntity insect && hold.isGood(level) && (side != Direction.UP || StickInsectEntity.isPlant(level, hold))) {
                insect.clingTo(hold, side.getAxis() == Direction.Axis.Y ? context.getRotation() : 0.0F);
            } else if (side != Direction.UP) {
                crawly.moveTo(spot.getX() + 0.5, spot.getY() + 0.05, spot.getZ() + 0.5, context.getRotation(), 0.0F);
            }
            crawly.yBodyRot = crawly.getYRot();
            crawly.yHeadRot = crawly.getYRot();
            level.addFreshEntity(crawly);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SPIDER_STEP, SoundSource.NEUTRAL, 0.5F, 1.6F);
            context.getItemInHand().consume(1, context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomData data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        for (String thing : List.of("Trusting", "Bald", "Eggs", "Young", "Age")) {
            if (data.contains(thing)) {
                tooltip.add(Component.translatable("item.reikosfarming.crawly." + thing.toLowerCase(java.util.Locale.ROOT)).withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        }
        String family = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type()).getPath();
        tooltip.add(Component.translatable("item.reikosfarming." + family + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
