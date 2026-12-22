package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.critter.KeptAnimal;
import io.github.reiko45.reikosfarming.smallpet.BirdcageBlock;
import io.github.reiko45.reikosfarming.smallpet.BirdcageBlockEntity;
import io.github.reiko45.reikosfarming.smallpet.CageBird;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;

/** The bird in a Birdcage, on its perch: it hops round every so often, and looks about. */
public class BirdcageRenderer implements BlockEntityRenderer<BirdcageBlockEntity> {
    /** How high its perch is in a cage that stands, in pixels. */
    private static final float PERCH = 4.2F;
    private static final float SIZE = 0.95F;
    /** How long it sits one way round, and how long it takes to hop round, in ticks. */
    private static final int STAY = 170;
    private static final float HOP = 5.0F;

    private final EntityRenderDispatcher dispatcher;

    public BirdcageRenderer(BlockEntityRendererProvider.Context context) {
        this.dispatcher = context.getEntityRenderer();
    }

    @Override
    public void render(BirdcageBlockEntity cage, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        CageBird bird = cage.guest();
        if (bird == null || cage.getLevel() == null) {
            return;
        }
        long seed = cage.getBlockPos().asLong();
        float now = bird.tickCount + Math.floorMod(seed, 977) + partialTick;
        int spell = Mth.floor(now / STAY);
        float gone = Mth.clamp((now - spell * STAY) / HOP, 0.0F, 1.0F);
        float turn = Mth.rotLerp(gone, way(seed, spell - 1), way(seed, spell));
        boolean hops = way(seed, spell - 1) != way(seed, spell);
        float head = Mth.sin(now * 0.023F) > 0.2F ? Mth.sin(Mth.floor(now / 27.0F) * 2.4F) * 40.0F : 0.0F;
        pose.pushPose();
        pose.translate(0.5F + place(seed, spell) * 0.06F, (PERCH + (cage.getBlockState().getValue(BirdcageBlock.HANGING) ? 1.0F : 0.0F) + (hops ? Mth.sin(gone * Mth.PI) * 1.2F : 0.0F)) / 16.0F, 0.5F);
        pose.scale(SIZE, SIZE, SIZE);
        KeptAnimal.face(bird, turn, head, 0.0F);
        dispatcher.setRenderShadow(false);
        dispatcher.render(bird, 0.0, 0.0, 0.0, turn, partialTick, pose, buffers, light);
        dispatcher.setRenderShadow(true);
        pose.popPose();
    }

    /** Which way it looks in its {@code spell}th spell of sitting still: its perch only lets it sit two ways. */
    private static float way(long seed, int spell) {
        return Math.floorMod((seed ^ spell) * 0x9E3779B97F4A7C15L >> 17, 3) == 0 ? 0.0F : 180.0F;
    }

    private static int place(long seed, int spell) {
        return Math.floorMod((seed + spell) * 0x9E3779B97F4A7C15L >> 21, 5) - 2;
    }
}
