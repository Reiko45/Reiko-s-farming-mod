package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.crawly.CrawlyEntity;
import io.github.reiko45.reikosfarming.crawly.ScorpionEntity;
import io.github.reiko45.reikosfarming.crawly.StickInsectEntity;
import io.github.reiko45.reikosfarming.crawly.TerrariumBlock;
import io.github.reiko45.reikosfarming.crawly.TerrariumBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Draws whoever lives in a {@link TerrariumBlock Terrarium}: mostly sitting still, now and then off to another corner of it. */
public class TerrariumRenderer implements BlockEntityRenderer<TerrariumBlockEntity> {
    /** How big it is, to one running about. A stick insect's a long thing. */
    private static final float SIZE = 0.66F;
    private static final float LONG = 0.56F;
    /** The top of the earth, and how far from the middle it goes. */
    private static final float FLOOR = 3.05F / 16.0F;
    private static final float ROOM = 0.13F;
    /** How long it stays in a corner, in ticks, and how long it takes to get to the next. */
    private static final int STAY = 170;
    private static final int WALK = 22;
    /** How steep the twig in a stick insect's is, in degrees: see the block's model. */
    private static final float TWIG = 22.5F;

    private final EntityRenderDispatcher dispatcher;

    public TerrariumRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getEntityRenderer();
    }

    @Override
    public void render(TerrariumBlockEntity tank, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        CrawlyEntity guest = tank.shown();
        if (guest == null || tank.getLevel() == null) {
            return;
        }
        long seed = tank.getBlockPos().asLong();
        int now = (int) (tank.getLevel().getGameTime() % 1_728_000L) + Math.floorMod(seed * 31L, STAY);
        boolean glows = tank.getBlockState().getValue(TerrariumBlock.GLOWING);
        if (guest instanceof ScorpionEntity scorpion) {
            scorpion.setGlow(glows ? 1.0F : 0.0F);
        }
        pose.pushPose();
        pose.translate(0.5F, FLOOR, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-tank.getBlockState().getValue(TerrariumBlock.FACING).toYRot()));
        float size = (guest instanceof StickInsectEntity ? LONG : SIZE) / guest.getScale();
        float turn;
        if (guest instanceof StickInsectEntity) {
            // Up the twig, and it doesn't go anywhere.
            keepStep(guest, now, 0.0F);
            pose.translate(0.0F, 3.65F / 16.0F, 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(TWIG));
            turn = -90.0F;
        } else {
            int spell = now / STAY;
            float gone = Mth.clamp((now % STAY + partialTick) / WALK, 0.0F, 1.0F);
            Spot from = spot(seed, spell - 1);
            Spot to = spot(seed, spell);
            keepStep(guest, now, gone > 0.0F && gone < 1.0F ? 0.45F : 0.0F);
            pose.translate(Mth.lerp(gone, from.x, to.x), 0.0F, Mth.lerp(gone, from.z, to.z));
            turn = Mth.rotLerp(Math.min(1.0F, gone * 1.4F), from.turn, to.turn);
        }
        guest.setYRot(turn);
        guest.yRotO = turn;
        guest.yBodyRot = turn;
        guest.yBodyRotO = turn;
        guest.yHeadRot = turn;
        guest.yHeadRotO = turn;
        pose.scale(size, size, size);
        dispatcher.setRenderShadow(false);
        dispatcher.render(guest, 0.0, 0.0, 0.0, turn, partialTick, pose, buffers, glows ? LightTexture.FULL_BRIGHT : light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }

    /** One tick of its legs for each that has gone by, however many times it's drawn in between. */
    private static void keepStep(CrawlyEntity guest, int now, float speed) {
        if (guest.tickCount != now) {
            guest.tickCount = now;
            guest.walkAnimation.update(speed, 0.5F);
        }
    }

    /** Where it is, and how it's turned, in its {@code spell}th spell of sitting still. */
    private static Spot spot(long seed, int spell) {
        RandomSource random = RandomSource.create(seed * 341873128712L + spell * 132897987541L);
        random.nextInt();
        // Mostly it looks out at you.
        return new Spot((random.nextFloat() * 2.0F - 1.0F) * ROOM, (random.nextFloat() * 2.0F - 1.0F) * ROOM * 0.8F, (random.nextFloat() * 2.0F - 1.0F) * 80.0F);
    }

    private record Spot(float x, float z, float turn) {
    }
}
