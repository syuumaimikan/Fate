package com.grailwar.client.render;

import com.grailwar.GrailWar;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Emissive render types for effects: additive glow and soft alpha, both unlit and without depth writes. */
public final class GWRenderTypes {
    private static final RenderStateShard.ShaderStateShard SHADER = new RenderStateShard.ShaderStateShard(GameRenderer::getPositionTexColorShader);
    private static final Map<ResourceLocation, RenderType> ADD = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> ALPHA = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> ADD_TOP = new HashMap<>();
    private static final Map<ResourceLocation, RenderType> SOLID = new HashMap<>();

    public static final ResourceLocation GLOW = vfx("glow");
    public static final ResourceLocation FLARE = vfx("flare");
    public static final ResourceLocation BEAM = vfx("beam");
    public static final ResourceLocation SHOCKWAVE = vfx("shockwave");
    public static final ResourceLocation SLASH = vfx("slash");
    public static final ResourceLocation HEX = vfx("hex");
    public static final ResourceLocation NOISE = vfx("noise");
    public static final ResourceLocation WIND = vfx("wind");
    public static final ResourceLocation GATE = vfx("gate_ripple");
    public static final ResourceLocation CHAIN = vfx("chain");
    public static final ResourceLocation GROUND_CRACK = vfx("ground_crack");
    public static final ResourceLocation ROCK = vfx("rock");
    public static final ResourceLocation VEINS = vfx("veins");
    public static final ResourceLocation[] CIRCLES = {vfx("circle_summon"), vfx("circle_caster"), vfx("circle_rune"), vfx("circle_blood"), GATE};

    public static ResourceLocation vfx(String name) {
        return GrailWar.id("textures/vfx/" + name + ".png");
    }

    /** Additive blending (src_alpha, one): light that never darkens. */
    public static RenderType additive(ResourceLocation tex) {
        return ADD.computeIfAbsent(tex, t -> RenderType.create("grailwar_additive", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, false, RenderType.CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(t, false, false))
                        .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .createCompositeState(false)));
    }

    /** Additive, drawn over everything (for flares that must bloom through geometry). */
    public static RenderType additiveTop(ResourceLocation tex) {
        return ADD_TOP.computeIfAbsent(tex, t -> RenderType.create("grailwar_additive_top", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 1024, false, false, RenderType.CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(t, false, false))
                        .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                        .createCompositeState(false)));
    }

    /** Ordinary alpha blending, unlit — for smoke, cracks and dark energy. */
    public static RenderType alpha(ResourceLocation tex) {
        return ALPHA.computeIfAbsent(tex, t -> RenderType.create("grailwar_alpha", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, true, RenderType.CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(t, false, false))
                        .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .createCompositeState(false)));
    }

    /** Opaque, unlit, depth-writing — for solid conjured matter (earth spikes) shaded by hand. */
    public static RenderType solid(ResourceLocation tex) {
        return SOLID.computeIfAbsent(tex, t -> RenderType.create("grailwar_solid", DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS, 4096, false, false, RenderType.CompositeState.builder()
                        .setShaderState(SHADER)
                        .setTextureState(new RenderStateShard.TextureStateShard(t, false, false))
                        .setTransparencyState(RenderStateShard.NO_TRANSPARENCY)
                        .setWriteMaskState(RenderStateShard.COLOR_DEPTH_WRITE)
                        .setCullState(RenderStateShard.NO_CULL)
                        .setDepthTestState(RenderStateShard.LEQUAL_DEPTH_TEST)
                        .createCompositeState(false)));
    }

    private GWRenderTypes() {}
}
