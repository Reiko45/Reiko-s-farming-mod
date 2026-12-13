package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.parlor.MilkingMachineBlock;
import io.github.reiko45.reikosfarming.parlor.MilkingMachineBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws a Milking Machine's hose out to the animal it's milking: a black rubber tube from the hook at the machine's front,
 * sagging on its way to the animal's udder, for as long as the hose is on. The machine itself is a block model.
 */
public class MilkingMachineRenderer implements BlockEntityRenderer<MilkingMachineBlockEntity> {
    /** Points along the hose. */
    private static final int SEGMENTS = 24;
    /** Half the hose's thickness, in blocks. */
    private static final float HALF_WIDTH = 0.035F;
    /** Where the hose leaves the machine: out from its middle towards the front, and up from its floor, in blocks. */
    private static final double HOOK_OUT = 5.5 / 16.0;
    private static final double HOOK_UP = 9.0 / 16.0;

    public MilkingMachineRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(MilkingMachineBlockEntity machine, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        Animal animal = machine.hoseTarget();
        BlockState state = machine.getBlockState();
        if (animal == null || machine.getLevel() == null || !(state.getBlock() instanceof MilkingMachineBlock)) {
            return;
        }
        Direction facing = state.getValue(MilkingMachineBlock.FACING);
        BlockPos pos = machine.getBlockPos();
        Vec3 start = new Vec3(0.5 + facing.getStepX() * HOOK_OUT, HOOK_UP, 0.5 + facing.getStepZ() * HOOK_OUT);
        Vec3 udder = animal.getPosition(partialTick).add(0.0, animal.getBbHeight() * 0.38, 0.0).subtract(pos.getX(), pos.getY(), pos.getZ());
        Vec3 span = udder.subtract(start);
        double length = span.length();
        if (length < 0.05) {
            return;
        }
        int endLight = LevelRenderer.getLightColor(machine.getLevel(), BlockPos.containing(animal.getPosition(partialTick).add(0, 0.5, 0)));
        float sag = (float) (0.15 + 0.08 * length);
        // Across the hose, flat on the ground, for the ribbon seen from above.
        Vec3 across = new Vec3(-span.z, 0.0, span.x);
        across = across.lengthSqr() < 1.0E-6 ? new Vec3(HALF_WIDTH, 0, 0) : across.normalize().scale(HALF_WIDTH);

        VertexConsumer buffer = buffers.getBuffer(RenderType.leash());
        Matrix4f matrix = pose.last().pose();
        // One ribbon standing up, then one lying flat, drawn as one strip like a lead: it reads as a round tube.
        for (int i = 0; i <= SEGMENTS; i++) {
            vertexPair(buffer, matrix, start, span, sag, i, 0.0F, HALF_WIDTH, 0.0F, packedLight, endLight, false);
        }
        for (int i = SEGMENTS; i >= 0; i--) {
            vertexPair(buffer, matrix, start, span, sag, i, (float) across.x, 0.0F, (float) across.z, packedLight, endLight, true);
        }
    }

    private static void vertexPair(VertexConsumer buffer, Matrix4f matrix, Vec3 start, Vec3 span, float sag, int index, float dx, float dy,
            float dz, int startLight, int endLight, boolean flat) {
        float t = (float) index / SEGMENTS;
        float x = (float) (start.x + span.x * t);
        float y = (float) (start.y + span.y * t) - sag * 4.0F * t * (1.0F - t);
        float z = (float) (start.z + span.z * t);
        int block = (int) Mth.lerp(t, LightTexture.block(startLight), LightTexture.block(endLight));
        int sky = (int) Mth.lerp(t, LightTexture.sky(startLight), LightTexture.sky(endLight));
        int light = LightTexture.pack(block, sky);
        // Black rubber, every other segment a shade lighter so the tube's turns show.
        float shade = index % 2 == (flat ? 1 : 0) ? 0.16F : 0.11F;
        buffer.addVertex(matrix, x - dx, y + dy, z - dz).setColor(shade, shade, shade * 1.05F, 1.0F).setLight(light);
        buffer.addVertex(matrix, x + dx, y - dy, z + dz).setColor(shade, shade, shade * 1.05F, 1.0F).setLight(light);
    }

    @Override
    public AABB getRenderBoundingBox(MilkingMachineBlockEntity machine) {
        int radius = Config.SPEC.isLoaded() ? Config.MILKING_MACHINE_RADIUS.get() : Config.MILKING_MACHINE_RADIUS.getDefault();
        return new AABB(machine.getBlockPos()).inflate(radius + 2);
    }
}
