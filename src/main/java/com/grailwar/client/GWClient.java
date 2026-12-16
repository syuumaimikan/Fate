package com.grailwar.client;

import com.grailwar.GrailWar;
import com.grailwar.client.NPClashCinematic;
import com.grailwar.client.gui.HudOverlay;
import com.grailwar.client.gui.ScreenFx;
import com.grailwar.client.particle.FxParticle;
import com.grailwar.client.renderer.*;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWBlockEntities;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.particle.FxParticleType;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.core.particles.ParticleType;

/** Mod-bus client setup: renderers, particle providers, key mappings and HUD layers. */
@EventBusSubscriber(modid = GrailWar.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GWClient {
    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        for (ServantType t : ServantType.values()) {
            EntityType<ServantEntity> type = (EntityType<ServantEntity>) t.entityType();
            e.registerEntityRenderer(type, ctx -> new ServantRenderer<>(ctx, t));
        }
        e.registerEntityRenderer(GWEntities.PEGASUS.get(), PegasusRenderer::new);
        e.registerEntityRenderer(GWEntities.SHIROU.get(), ShirouRenderer::new);
        e.registerEntityRenderer(GWEntities.RIVAL_MASTER.get(), com.grailwar.client.renderer.RivalMasterRenderer::new);
        e.registerEntityRenderer(GWEntities.MAGUS_BROKER.get(), com.grailwar.client.renderer.MagusBrokerRenderer::new);
        e.registerEntityRenderer(GWEntities.SPARTOI.get(), SpartoiRenderer::new);
        e.registerEntityRenderer(GWEntities.PHANTOM.get(), PhantomRenderer::new);
        e.registerEntityRenderer(GWEntities.MAHOYO_CONSTRUCT.get(), MahoyoConstructRenderer::new);
        e.registerEntityRenderer(GWEntities.GATE_WEAPON.get(), GateWeaponRenderer::new);
        e.registerEntityRenderer(GWEntities.THROWN_SPEAR.get(), ThrownSpearRenderer::new);
        e.registerEntityRenderer(GWEntities.MAGIC_BOLT.get(), MagicBoltRenderer::new);
        e.registerEntityRenderer(GWEntities.SPELL_BOLT.get(), com.grailwar.client.renderer.SpellBoltRenderer::new);
        e.registerBlockEntityRenderer(GWBlockEntities.SUMMONING_CIRCLE.get(), SummoningCircleRenderer::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent e) {
        for (DeferredHolder<ParticleType<?>, ? extends ParticleType<?>> h : GWParticles.PARTICLES.getEntries()) {
            if (h.get() instanceof FxParticleType t) e.registerSpriteSet(t, FxParticle.Provider::new);
        }
    }

    @SubscribeEvent
    public static void shaders(net.neoforged.neoforge.client.event.RegisterShadersEvent e) throws java.io.IOException {
        e.registerShader(new net.minecraft.client.renderer.ShaderInstance(e.getResourceProvider(), GrailWar.id("fx_particle"),
                com.mojang.blaze3d.vertex.DefaultVertexFormat.PARTICLE), s -> FxParticle.shader = s);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent e) {
        e.register(Keys.NP);
        e.register(Keys.ATTACK);
        e.register(Keys.STANCE);
        e.register(Keys.SPIRIT);
        e.register(Keys.SEALS);
        e.register(Keys.POSSESS);
        e.register(Keys.SHADER);
        e.register(Keys.ROSTER);
        e.register(Keys.CAST);
        e.register(Keys.SPELLS);
        e.register(Keys.WHEEL);
        e.register(Keys.ARTS);
        for (var k : Keys.SKILLS) e.register(k);
    }

    @SubscribeEvent
    public static void gui(RegisterGuiLayersEvent e) {
        // Grades the rendered world (and speedlines) before any HUD element is drawn.
        e.registerBelowAll(GrailWar.id("phantasm_screen"), com.grailwar.client.vfx.PhantasmDirector::renderScreen);
        e.registerAboveAll(GrailWar.id("master_hud"), HudOverlay::render);
        e.registerAboveAll(GrailWar.id("skill_hud"), com.grailwar.client.gui.SkillHud::render);
        e.registerAboveAll(GrailWar.id("magus_hud"), com.grailwar.client.gui.MagusHud::render);
        e.registerAboveAll(GrailWar.id("screen_fx"), ScreenFx::render);
        e.registerAboveAll(GrailWar.id("skill_wheel"), com.grailwar.client.gui.SkillWheel::render);
        // NP Clash split-screen cinematic (topmost layer)
        e.registerAboveAll(GrailWar.id("np_clash_cinematic"), (guiGraphics, deltaTracker) -> NPClashCinematic.render(guiGraphics, deltaTracker));
    }

    private GWClient() {}
}
