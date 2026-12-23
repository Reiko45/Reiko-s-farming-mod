package io.github.reiko45.reikosfarming.client;

import java.util.EnumSet;
import java.util.Set;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * Round wheels for the machines and carts. A wheel is a square whose texture is cut out round, with a ring of plates about it for its tread
 * (or its iron tyre) and a hub through its middle. It turns about the x axis.
 *
 * <p>One patch of the texture, starting at {@code u, v}, holds all of it: the plate, under it the hub, and under those the wheel's two sides.
 */
record MachineWheels(int u, int v) {
    private static final Set<Direction> SIDES = EnumSet.of(Direction.EAST, Direction.WEST);

    static MachineWheels at(int u, int v) {
        return new MachineWheels(u, v);
    }

    /**
     * Adds a wheel to {@code parent}. All sizes are in pixels.
     *
     * @param plates how many plates go round it
     * @param tread how thick they are
     * @param hub how wide the hub is, or 0 for none; it sticks out a little either side
     */
    PartDefinition wheel(PartDefinition parent, String name, float radius, float width, int plates, float tread, float hub, PartPose pose) {
        float disc = Math.max(0.5F, width - 0.5F);
        CubeListBuilder middle = CubeListBuilder.create().texOffs(u, v)
                .addBox(-disc / 2.0F, -radius, -radius, disc, radius * 2.0F, radius * 2.0F, SIDES);
        // The plates are rounded up to half a pixel, so that they meet and the texture sits square on them.
        float length = Mth.ceil(4.0F * radius * Mth.sin(Mth.PI / plates) / Mth.cos(Mth.PI / plates)) / 2.0F;
        if (hub > 0.0F) {
            middle.texOffs(u, v + Mth.ceil(length + tread)).addBox(-width / 2.0F - 0.5F, -hub / 2.0F, -hub / 2.0F, width + 1.0F, hub, hub);
        }
        PartDefinition wheel = parent.addOrReplaceChild(name, middle, pose);
        for (int i = 0; i < plates; i++) {
            // Every other plate is a hair wider, so that their sides don't flicker where they overlap.
            wheel.addOrReplaceChild("plate_" + i, CubeListBuilder.create().texOffs(u, v)
                            .addBox(-width / 2.0F, -radius, -length / 2.0F, width, tread, length, new CubeDeformation(i % 2 * 0.02F, 0.0F, 0.0F)),
                    PartPose.rotation(i * Mth.TWO_PI / plates, 0.0F, 0.0F));
        }
        return wheel;
    }
}
