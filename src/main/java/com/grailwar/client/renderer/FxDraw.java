package com.grailwar.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

/** Local-space quads for entity renderers (pose already at the entity). */
final class FxDraw {
    static void quadXY(VertexConsumer vc, PoseStack pose, float hw, float hh, int color) {
        Matrix4f m = pose.last().pose();
        vc.addVertex(m, -hw, -hh, 0).setUv(0, 0).setColor(color);
        vc.addVertex(m, -hw, hh, 0).setUv(0, 1).setColor(color);
        vc.addVertex(m, hw, hh, 0).setUv(1, 1).setColor(color);
        vc.addVertex(m, hw, -hh, 0).setUv(1, 0).setColor(color);
    }

    static int argb(int rgb, float a) {
        return (Math.max(0, Math.min(255, (int) (a * 255))) << 24) | (rgb & 0xFFFFFF);
    }

    private FxDraw() {}
}
