package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import java.util.Map;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.world.entity.animal.Cow;

/**
 * The humps, dewlaps, ears and horns of the cattle of the hot lands, drawn over the vanilla cow: laid out like vanilla's cow model
 * (the same parts at the same pivots, and a calf drawn the same way), so it takes the cow's pose and walk straight from it. Each
 * breed has its own group of parts on the head and the body, and only the cow's own breed's show ({@link #showBreed}); its
 * texture is {@code textures/entity/breed/<breed>_features.png}. Its vanilla horns are left blank on its skin.
 *
 * <ul>
 *   <li><b>Brahman:</b> a great hump over the shoulders, a deep dewlap hanging from the throat, long drooping ears, and short
 *       horns curving up.</li>
 *   <li><b>Gir:</b> a hump and a dewlap, a domed forehead, long ears hanging close to the face, and horns that sweep out and back
 *       from the sides of the head and turn up at the tips.</li>
 *   <li><b>Nelore:</b> a hump and a dewlap, short ears held out level, and short, stubby horns.</li>
 *   <li><b>Ankole-Watusi:</b> a small hump, short level ears, and the biggest horns of any cow: thick at the root, they sweep up and
 *       out and turn in at the tips, a lyre as wide as the cow is long.</li>
 * </ul>
 *
 * <p>A calf has its hump, dewlap and ears, but no horns yet.
 */
public class ZebuFeaturesModel extends QuadrupedModel<Cow> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("zebu_features"), "main");

    private static final String[] GROUPS = {"brahman", "gir", "nelore", "watusi"};
    private static final Map<AnimalBreed, String> GROUP_OF = Map.of(AnimalBreed.BRAHMAN, "brahman", AnimalBreed.GIR, "gir",
            AnimalBreed.NELORE, "nelore", AnimalBreed.ANKOLE_WATUSI, "watusi");

    private final ModelPart[] headGroups = new ModelPart[GROUPS.length];
    private final ModelPart[] bodyGroups = new ModelPart[GROUPS.length];
    private final ModelPart[] horns = new ModelPart[GROUPS.length];

    public ZebuFeaturesModel(ModelPart root) {
        // As vanilla's cow model: a calf's head drawn bigger and lower, its body half size.
        super(root, false, 10.0F, 4.0F, 2.0F, 2.0F, 24);
        for (int i = 0; i < GROUPS.length; i++) {
            headGroups[i] = head.getChild(GROUPS[i]);
            bodyGroups[i] = body.getChild(GROUPS[i]);
            horns[i] = headGroups[i].getChild("horns");
        }
    }

    /** Whether {@code breed} has features drawn by this model. */
    public static boolean hasFeatures(AnimalBreed breed) {
        return GROUP_OF.containsKey(breed);
    }

    /** Shows only {@code breed}'s parts (none for a breed without them). */
    public void showBreed(AnimalBreed breed) {
        String group = GROUP_OF.get(breed);
        for (int i = 0; i < GROUPS.length; i++) {
            boolean shown = GROUPS[i].equals(group);
            headGroups[i].visible = shown;
            bodyGroups[i].visible = shown;
        }
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, -8.0F));
        // The body is turned on its side as vanilla's is: its local +z is the back and -z the belly, its local -y the front.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0.0F, 5.0F, 2.0F, (float) (Math.PI / 2), 0.0F, 0.0F));
        for (String leg : new String[] {"right_hind_leg", "left_hind_leg", "right_front_leg", "left_front_leg"}) {
            root.addOrReplaceChild(leg, CubeListBuilder.create(), PartPose.offset(leg.startsWith("right") ? -4.0F : 4.0F, 12.0F,
                    leg.contains("hind") ? 7.0F : -6.0F));
        }
        brahman(head.addOrReplaceChild("brahman", CubeListBuilder.create(), PartPose.ZERO),
                body.addOrReplaceChild("brahman", CubeListBuilder.create(), PartPose.ZERO));
        gir(head.addOrReplaceChild("gir", CubeListBuilder.create(), PartPose.ZERO),
                body.addOrReplaceChild("gir", CubeListBuilder.create(), PartPose.ZERO));
        nelore(head.addOrReplaceChild("nelore", CubeListBuilder.create(), PartPose.ZERO),
                body.addOrReplaceChild("nelore", CubeListBuilder.create(), PartPose.ZERO));
        watusi(head.addOrReplaceChild("watusi", CubeListBuilder.create(), PartPose.ZERO),
                body.addOrReplaceChild("watusi", CubeListBuilder.create(), PartPose.ZERO));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static void brahman(PartDefinition head, PartDefinition body) {
        // A great hump over the shoulders, rounded on top, and a deep dewlap from the throat down past the brisket.
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -9.5F, 3.0F, 8.0F, 6.0F, 3.0F)
                        .texOffs(24, 0).addBox(-3.0F, -8.5F, 6.0F, 6.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-1.5F, -12.0F, -10.0F, 3.0F, 3.0F, 8.0F), PartPose.ZERO);
        // Long ears hanging down and out from the sides of the head.
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(36, 10).addBox(-1.0F, 0.0F, -1.5F, 1.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(-4.0F, -2.0F, -2.5F, 0.2F, 0.0F, 0.45F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(36, 10).mirror().addBox(0.0F, 0.0F, -1.5F, 1.0F, 6.0F, 3.0F),
                PartPose.offsetAndRotation(4.0F, -2.0F, -2.5F, 0.2F, 0.0F, -0.45F));
        // Short horns from the top corners of the head, curving up.
        head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(16, 21).addBox(-5.0F, -5.5F, -4.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(24, 21).addBox(-5.0F, -8.5F, -3.5F, 1.0F, 3.0F, 1.0F)
                        .mirror()
                        .texOffs(16, 21).addBox(3.0F, -5.5F, -4.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(24, 21).addBox(4.0F, -8.5F, -3.5F, 1.0F, 3.0F, 1.0F),
                PartPose.ZERO);
    }

    private static void gir(PartDefinition head, PartDefinition body) {
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-3.0F, -9.5F, 3.0F, 6.0F, 5.0F, 3.0F), PartPose.ZERO);
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                .texOffs(22, 10).addBox(-1.0F, -11.5F, -8.0F, 2.0F, 3.0F, 5.0F), PartPose.ZERO);
        // The domed forehead, bulging over the face.
        head.addOrReplaceChild("dome", CubeListBuilder.create()
                .texOffs(0, 21).addBox(-3.0F, -4.5F, -6.5F, 6.0F, 3.0F, 2.0F), PartPose.ZERO);
        // Long ears hanging close to the face, a little forward.
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(44, 10).addBox(-1.0F, 0.0F, -1.5F, 1.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(-4.0F, -1.5F, -3.5F, -0.1F, 0.0F, 0.2F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                        .texOffs(44, 10).mirror().addBox(0.0F, 0.0F, -1.5F, 1.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(4.0F, -1.5F, -3.5F, -0.1F, 0.0F, -0.2F));
        // Horns sweeping out and back from the sides of the head, turning up at the tips.
        head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(36, 21).addBox(-6.0F, -4.5F, -3.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(44, 21).addBox(-7.0F, -4.0F, -1.0F, 2.0F, 2.0F, 3.0F)
                        .texOffs(54, 21).addBox(-6.5F, -6.0F, 1.5F, 1.0F, 3.0F, 1.0F)
                        .mirror()
                        .texOffs(36, 21).addBox(4.0F, -4.5F, -3.0F, 2.0F, 2.0F, 2.0F)
                        .texOffs(44, 21).addBox(5.0F, -4.0F, -1.0F, 2.0F, 2.0F, 3.0F)
                        .texOffs(54, 21).addBox(5.5F, -6.0F, 1.5F, 1.0F, 3.0F, 1.0F),
                PartPose.ZERO);
    }

    private static void nelore(PartDefinition head, PartDefinition body) {
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-3.0F, -9.5F, 3.0F, 6.0F, 5.0F, 3.0F), PartPose.ZERO);
        body.addOrReplaceChild("dewlap", CubeListBuilder.create()
                .texOffs(22, 10).addBox(-1.0F, -11.5F, -8.0F, 2.0F, 3.0F, 5.0F), PartPose.ZERO);
        levelEars(head);
        // Short, stubby horns straight up.
        head.addOrReplaceChild("horns", CubeListBuilder.create()
                        .texOffs(28, 21).addBox(-4.5F, -7.0F, -4.0F, 2.0F, 3.0F, 2.0F)
                        .mirror()
                        .texOffs(28, 21).addBox(2.5F, -7.0F, -4.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO);
    }

    private static void watusi(PartDefinition head, PartDefinition body) {
        body.addOrReplaceChild("hump", CubeListBuilder.create()
                .texOffs(40, 8).addBox(-2.5F, -9.0F, 3.0F, 5.0F, 4.0F, 2.0F), PartPose.ZERO);
        levelEars(head);
        // Each horn: four pieces, each a little thinner, each turned a little further up from the last, from a thick root that
        // leans far out from the top of the head to a tip that turns back in: a lyre as wide as the cow is long.
        PartDefinition horns = head.addOrReplaceChild("horns", CubeListBuilder.create(), PartPose.ZERO);
        for (int side = -1; side <= 1; side += 2) {
            String name = side < 0 ? "right_horn" : "left_horn";
            // A right horn (at -x) leans out with a negative z rotation, a left one with a positive; each piece above turns back.
            float back = -side;
            PartDefinition root = horns.addOrReplaceChild(name, CubeListBuilder.create()
                            .texOffs(0, 32).mirror(side > 0).addBox(-2.0F, -6.0F, -2.0F, 4.0F, 6.0F, 4.0F),
                    PartPose.offsetAndRotation(3.0F * side, -3.5F, -3.0F, -0.25F, 0.0F, 1.05F * side));
            PartDefinition middle = root.addOrReplaceChild(name + "_2", CubeListBuilder.create()
                            .texOffs(16, 32).mirror(side > 0).addBox(-1.5F, -6.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, 0.0F, 0.0F, 0.3F * back));
            PartDefinition upper = middle.addOrReplaceChild(name + "_3", CubeListBuilder.create()
                            .texOffs(28, 32).mirror(side > 0).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, 0.0F, 0.0F, 0.35F * back));
            upper.addOrReplaceChild(name + "_tip", CubeListBuilder.create()
                            .texOffs(36, 32).mirror(side > 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, 0.1F, 0.0F, 0.45F * back));
        }
    }

    /** Short ears held out level from the sides of the head. */
    private static void levelEars(PartDefinition head) {
        head.addOrReplaceChild("ears", CubeListBuilder.create()
                        .texOffs(52, 10).addBox(-7.0F, -3.5F, -2.5F, 3.0F, 1.0F, 2.0F)
                        .mirror()
                        .texOffs(52, 10).addBox(4.0F, -3.5F, -2.5F, 3.0F, 1.0F, 2.0F),
                PartPose.ZERO);
    }

    @Override
    public void setupAnim(Cow cow, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(cow, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (ModelPart horn : horns) {
            horn.visible = !young; // a calf's horns haven't grown yet
        }
    }
}
