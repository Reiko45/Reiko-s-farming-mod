package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crawly.Crawlies;
import io.github.reiko45.reikosfarming.crawly.LeafcutterAntEntity;
import io.github.reiko45.reikosfarming.crawly.Surfaces;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/** Draws a leafcutter ant, whichever way up it is, and what it's carrying: a piece of leaf the colour of the plant it's from, and who's riding on that. */
public class LeafcutterAntRenderer extends EntityRenderer<LeafcutterAntEntity> {
    public static final ModelLayerLocation LEAF_LAYER = new ModelLayerLocation(ReikosFarming.id("leafcutter_leaf"), "main");
    static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/leafcutter_ant.png");
    private static final ResourceLocation LEAF_TEXTURE = ReikosFarming.id("textures/entity/leafcutter_leaf.png");
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);
    /** How big a soldier is, and a rider, to a worker. */
    private static final float SOLDIER = 1.45F;
    private static final float RIDER = 0.42F;
    /** How high the leaf stands, in model units. */
    private static final float LEAF = 10.5F;

    private final LeafcutterAntModel model;
    private final LeafcutterAntModel rider;
    private final ModelPart leaf;
    private final ItemRenderer items;
    private final Map<BlockState, Integer> colours = new HashMap<>();
    private final ItemStack egg = new ItemStack(Crawlies.STICK_INSECT_EGG.get());

    public LeafcutterAntRenderer(EntityRendererProvider.Context context) {
        super(context);
        model = new LeafcutterAntModel(context.bakeLayer(LeafcutterAntModel.LAYER));
        rider = new LeafcutterAntModel(context.bakeLayer(LeafcutterAntModel.LAYER));
        leaf = context.bakeLayer(LEAF_LAYER);
        items = context.getItemRenderer();
        shadowRadius = 0.12F;
        shadowStrength = 0.6F;
    }

    /** The piece of leaf: a half moon, with a fold down the middle of it. */
    public static LayerDefinition createLeafLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition leaf = parts.addOrReplaceChild("leaf", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        leaf.addOrReplaceChild("left_half", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -10.8F, 0.0F, 6.0F, 11.0F, 0.0F, ONE_FACE),
                PartPose.rotation(0.0F, 0.28F, 0.0F));
        leaf.addOrReplaceChild("right_half", CubeListBuilder.create().texOffs(12, 0).addBox(-6.0F, -10.8F, 0.0F, 6.0F, 11.0F, 0.0F, ONE_FACE),
                PartPose.rotation(0.0F, -0.28F, 0.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ResourceLocation getTextureLocation(LeafcutterAntEntity ant) {
        return TEXTURE;
    }

    /** Turns {@code pose} so that up in it is {@code up}, and a model drawn in it looks {@code heading}. The two must be at right angles. */
    static void stand(PoseStack pose, Vec3 up, Vec3 heading) {
        Vec3 right = heading.cross(up);
        pose.mulPose(new Quaternionf().setFromNormalized(new Matrix3f((float) right.x, (float) right.y, (float) right.z, (float) up.x, (float) up.y, (float) up.z,
                (float) -heading.x, (float) -heading.y, (float) -heading.z)));
    }

    static void stand(PoseStack pose, Direction up, float turn) {
        stand(pose, Vec3.atLowerCornerOf(up.getNormal()), Surfaces.heading(up, turn).normalize());
    }

    /** From the way the world is to the way models are: {@code size} times as big, upside down, with their feet on the ground. */
    static void toModel(PoseStack pose, float size) {
        pose.scale(-size, -size, size);
        pose.translate(0.0F, -1.501F, 0.0F);
    }

    @Override
    public void render(LeafcutterAntEntity ant, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        stand(pose, ant.getUp(), Mth.rotLerp(partialTick, ant.yRotO, ant.getYRot()));
        toModel(pose, LeafcutterAntModel.SCALE * (ant.isSoldier() ? SOLDIER : 1.0F));
        float age = ant.tickCount + partialTick;
        model.setupAnim(ant, 0.0F, 0.0F, age, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        BlockState load = ant.getLoad();
        if (load != null) {
            renderLoad(ant, load, age, pose, buffers, light);
        } else if (ant.hasEgg()) {
            model.toJaws(pose);
            pose.translate(0.0F, -0.12F, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            pose.scale(0.9F, 0.9F, 0.9F);
            items.renderStatic(egg, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, ant.level(), ant.getId());
        }
        pose.popPose();
        super.render(ant, entityYaw, partialTick, pose, buffers, light);
    }

    /** The leaf stands up over it like a sail, edge on to where it's going, swaying as it walks. */
    private void renderLoad(LeafcutterAntEntity ant, BlockState load, float age, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        model.toJaws(pose);
        pose.mulPose(Axis.XP.rotation(-0.35F + Mth.sin(age * 0.21F) * 0.05F));
        pose.mulPose(Axis.ZP.rotation(Mth.sin(age * 0.17F + ant.getId()) * 0.12F));
        // Not quite edge on: from the front there'd be nothing to see of it.
        pose.mulPose(Axis.YP.rotation(1.15F));
        leaf.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(LEAF_TEXTURE)), light, OverlayTexture.NO_OVERLAY, colour(ant, load));
        if (ant.hasRider()) {
            pose.translate(0.0F, -LEAF / 16.0F, 0.0F);
            pose.mulPose(Axis.YP.rotation(Mth.HALF_PI + Mth.sin(age * 0.05F) * 0.4F));
            pose.scale(RIDER, RIDER, RIDER);
            pose.translate(0.0F, -1.501F, 0.0F);
            rider.pose(Mth.sin(age * 0.05F) * 4.0F, age + 40.0F, false, false, false);
            rider.renderToBuffer(pose, buffers.getBuffer(rider.renderType(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    /** What colour a piece of {@code plant} is: as its picture is on the whole, and as the biome makes it. */
    private int colour(LeafcutterAntEntity ant, BlockState plant) {
        int whole = colours.computeIfAbsent(plant, LeafcutterAntRenderer::average);
        int tint = Minecraft.getInstance().getBlockColors().getColor(plant, ant.level(), ant.blockPosition(), 0);
        return tint == -1 ? whole : FastColor.ARGB32.multiply(whole, 0xFF000000 | tint);
    }

    /** The average of all that's painted in the picture of {@code plant}, made a bit brighter, as a leaf is in the sun. */
    private static int average(BlockState plant) {
        TextureAtlasSprite sprite = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(plant);
        long red = 0;
        long green = 0;
        long blue = 0;
        int count = 0;
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y);
                if (FastColor.ABGR32.alpha(pixel) > 128) {
                    red += FastColor.ABGR32.red(pixel);
                    green += FastColor.ABGR32.green(pixel);
                    blue += FastColor.ABGR32.blue(pixel);
                    count++;
                }
            }
        }
        if (count == 0) {
            return -1;
        }
        return FastColor.ARGB32.color(255, brighter(red / count), brighter(green / count), brighter(blue / count));
    }

    private static int brighter(long shade) {
        return (int) Math.min(255, shade * 3 / 2 + 12);
    }
}
