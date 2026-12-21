package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlock;
import io.github.reiko45.reikosfarming.critter.LiveTrapBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Draws what's inside a Live Trap: the bait lying on the treadle plate at the back, and the animal it has caught, crouched
 * inside facing the door. (The cage itself is the block's model.)
 */
public class LiveTrapRenderer implements BlockEntityRenderer<LiveTrapBlockEntity> {
    /** The animal shown in each trap, made from its saved data, and the data it was made from. */
    private static final Map<LiveTrapBlockEntity, Shown> SHOWN = new WeakHashMap<>();
    /** How big the animal's drawn, so a raccoon fits in the cage. */
    private static final float ANIMAL_SCALE = 0.5F;

    private final EntityRenderDispatcher entityRenderer;
    private final ItemRenderer itemRenderer;

    private record Shown(CompoundTag data, Entity entity) {
    }

    public LiveTrapRenderer(BlockEntityRendererProvider.Context context) {
        this.entityRenderer = context.getEntityRenderer();
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(LiveTrapBlockEntity trap, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Level level = trap.getLevel();
        if (level == null) {
            return;
        }
        Direction facing = trap.getBlockState().getValue(LiveTrapBlock.FACING);
        ItemStack bait = trap.bait();
        if (!bait.isEmpty()) {
            pose.pushPose();
            pose.translate(0.5F, 0.07F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            pose.translate(0.0F, 0.0F, -0.2F); // on the plate, toward the back
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(0.35F, 0.35F, 0.35F);
            itemRenderer.renderStatic(bait, ItemDisplayContext.FIXED, light, overlay, pose, buffers, level, 0);
            pose.popPose();
        }
        Entity animal = shown(trap, level);
        if (animal != null) {
            pose.pushPose();
            pose.translate(0.5F, 0.07F, 0.5F);
            float yaw = facing.toYRot();
            if (animal instanceof LivingEntity living) {
                living.yBodyRot = yaw;
                living.yBodyRotO = yaw;
                living.yHeadRot = yaw;
                living.yHeadRotO = yaw;
            }
            animal.setYRot(yaw);
            animal.yRotO = yaw;
            animal.tickCount = (int) (level.getGameTime() % 24000L);
            pose.scale(ANIMAL_SCALE, ANIMAL_SCALE, ANIMAL_SCALE);
            entityRenderer.render(animal, 0.0, 0.0, 0.0, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }
    }

    /** The animal to draw in {@code trap}, made anew whenever what's in it changes; null if it's empty. */
    @Nullable
    private static Entity shown(LiveTrapBlockEntity trap, Level level) {
        if (!trap.hasAnimal()) {
            SHOWN.remove(trap);
            return null;
        }
        CompoundTag data = trap.animal();
        Shown shown = SHOWN.get(trap);
        if (shown == null || !shown.data().equals(data)) {
            Entity entity = EntityType.create(data, level).orElse(null);
            if (entity == null) {
                return null;
            }
            shown = new Shown(data.copy(), entity);
            SHOWN.put(trap, shown);
        }
        return shown.entity();
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
