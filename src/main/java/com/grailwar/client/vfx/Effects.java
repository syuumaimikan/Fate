package com.grailwar.client.vfx;

import com.grailwar.GWConfig;

import com.grailwar.client.gui.ScreenFx;
import com.grailwar.client.render.Draw;
import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.grailwar.client.render.Draw.*;

/** Every world-space effect kind. Field meanings follow {@link VfxKind}. */
public final class Effects {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    @Nullable
    static Effect create(VfxKind kind, VfxPayload p, ClientLevel level) {
        return switch (kind) {
            case CIRCLE -> new Circle(p, level);
            case BEAM -> new Beam(p, level);
            case SHOCKWAVE -> new Shockwave(p, level);
            case SLASH -> new Slash(p, level);
            case DOME -> new Dome(p, level);
            case PILLAR -> new Pillar(p, level);
            case LIGHTNING -> new Lightning(p, level);
            case GATHER -> new Gather(p, level);
            case BURST -> new Burst(p, level);
            case CHAIN -> new Chain(p, level);
            case GROUND_CRACK -> new GroundCrack(p, level);
            case SPIRAL -> new Spiral(p, level);
            case FLARE -> new Flare(p, level);
            case AURA -> new Aura(p, level);
            case SPIKE -> new Spike(p, level);
            case PETAL -> new PetalShield(p, level);
            case RUPTURE -> new Rupture(p, level);
            case MOON_OIL -> new MoonOil(p, level);
            case PROJECTION_WIRES -> new FateScenes.Projection(p, level);
            case UBW_FIELD -> new FateScenes.SwordField(p, level);
            case VAULT_STORM -> new FateScenes.VaultStorm(p, level);
            case VAULT_CANOPY -> new FateScenes.VaultCanopy(p, level);
            case PLOY_FLOCK -> new FateScenes.PloyFlock(p, level);
            case PLOY_EGG -> new FateScenes.PloyEgg(p, level);
            case WANDERSNATCH -> new FateScenes.RoseHound(p, level);
            case GRAND_ILLUSION -> new FateScenes.GrandIllusion(p, level);
            case ENKIDU_GARDEN -> new NoblePhantasms.EnkiduGarden(p, level);
            case EA_DRAW -> new NoblePhantasms.EaDraw(p, level);
            case EA_PRESSURE -> new NoblePhantasms.EaPressure(p, level);
            case EXCALIBUR_CHARGE -> new NoblePhantasms.ExcaliburCharge(p, level);
            case ENKIDU_LANCE -> new NoblePhantasms.EnkiduLance(p, level);
            case ZABANIYA_HAND -> new NoblePhantasms.Zabaniya(p, level);
            case CALADBOLG_DRAW -> new NoblePhantasms.CaladbolgDraw(p, level);
            case CALADBOLG_BLAST -> new NoblePhantasms.CaladbolgBlast(p, level);
            case SEA_FIEND -> new SeaFiend(p, level);
            case COMBAT_SURGE -> new CombatSurge(p, level);
            case PHOTON_RAY -> new NoblePhantasms.PhotonRay(p, level);
            case SOLAR_SPEAR -> new NoblePhantasms.SolarSpear(p, level);
            case HANGING_GARDENS -> new FateScenes.HangingGardens(p, level);
            case CAMELOT_GATE -> new FateScenes.CamelotGate(p, level);
            case GOLDEN_THEATER -> new FateScenes.GoldenTheater(p, level);
            case TAMAMO_MIRROR -> new NoblePhantasms.TamamoMirror(p, level);
            case ACHILLES_CHARIOT -> new NoblePhantasms.AchillesChariot(p, level);
            case ORION_MOON -> new NoblePhantasms.OrionMoon(p, level);
            case ORION_HEARTS -> new NoblePhantasms.OrionHearts(p, level);
            case VLAD_STAKE -> new NoblePhantasms.VladStake(p, level);
            case IONIOI_FIELD -> new FateScenes.IonioiField(p, level);
            case GOD_HAND_REVIVE -> new NoblePhantasms.HeraclesRevival(p, level);
            case ARCUEID_MOON_FIELD -> new NoblePhantasms.ArcueidMoonField(p, level);
            case CIEL_SCRIPTURE -> new NoblePhantasms.CielScripture(p, level);
            case ASTOLFO_HORN -> new NoblePhantasms.AstolfoHorn(p, level);
            case ASTOLFO_BOOK -> new NoblePhantasms.AstolfoBook(p, level);
            case JEANNE_BANNER -> new NoblePhantasms.JeanneBanner(p, level);
            case DEATH_LINES -> new NoblePhantasms.DeathLines(p, level);
            case AOKO_STAR_FIELD -> new FateScenes.AokoStarField(p, level);
            case KARNA_SOLAR_GROUND -> new NoblePhantasms.KarnaSolarGround(p, level);
            case KARNA_SOLAR_IMPACT -> new NoblePhantasms.KarnaSolarImpact(p, level);
            case GENSAI_MOON_FIELD -> new NoblePhantasms.GensaiMoonField(p, level);
            case LILITH_SHEARS -> new GrandOrderScenes.LilithShears(p, level);
            case METATRON_SERAPH -> new GrandOrderScenes.MetatronSeraph(p, level);
            case CHALDEAS_GLOBE -> new GrandOrderScenes.ChaldeasGlobe(p, level);
            case NOAH_ARK -> new GrandOrderScenes.NoahArk(p, level);
            case VORTIGERN_ABYSS -> new GrandOrderScenes.VortigernAbyss(p, level);
            case AVALON_BELL -> new GrandOrderScenes.AvalonBell(p, level);
            case LORDLESS_CAMELOT -> new GrandOrderScenes.LordlessCamelot(p, level);
            case YEW_TREE -> new NoblePhantasms.YewTree(p, level);
            case LENS_STREAK -> new PhantasmFx.LensStreak(p, level);
            case SUN_WHEEL -> new PhantasmFx.SunWheel(p, level);
            case SKY_PILLAR -> new PhantasmFx.SkyPillar(p, level);
            case MACH_RINGS -> new PhantasmFx.MachRings(p, level);
            case DEBRIS_LIFT -> new PhantasmFx.DebrisLift(p, level);
            case MOLTEN_FIELD -> new PhantasmFx.MoltenField(p, level);
            case BLUEPRINT_GRID -> new PhantasmFx.BlueprintGrid(p, level);
            case FIRE_SWEEP -> new PhantasmFx.FireSweep(p, level);
            case TORRENT -> new PhantasmFx.Torrent(p, level);
            case CELESTIAL_CROSS -> new PhantasmFx.CelestialCross(p, level);
            case TREASURY_LATTICE -> new PhantasmFx.TreasuryLattice(p, level);
            case TORII -> new PhantasmFx.Torii(p, level);
            case CLOCK_DIAL -> new PhantasmFx.ClockDial(p, level);
            case CREST_WINGS -> new PhantasmFx.CrestWings(p, level);
            case MAGIC_CREST -> new PhantasmFx.MagicCrest(p, level);
            case GLASS_BELL -> new PhantasmFx.GlassBell(p, level);
            case STAR_SHELL -> new PhantasmFx.StarShell(p, level);
            case KICKSHAW_PARADE -> new PhantasmFx.KickshawParade(p, level);
            case TSUBAME_CAGE -> new PhantasmFx.TsubameCage(p, level);
            case RULE_BREAKER -> new PhantasmFx.RuleBreaker(p, level);
            case BLOCK_DEBRIS -> GWConfig.BLOCK_DEBRIS.get() ? new PhantasmFx.BlockDebris(p, level) : null;
            // New cinematic effects
            case TIME_DILATION -> new TimeDilation(p, level);
            case CHROMATIC_ABERR -> new ChromaticAberration(p, level);
            case SCREEN_DISTORT -> new ScreenDistort(p, level);
            case PARTICLE_TRAIL -> new ParticleTrail(p, level);
            case THREAD -> new Strand(p, level);
            case CAST_POSE -> {
                com.grailwar.client.CastPoses.start(p.entity(), p.variant(), p.duration());
                yield null;
            }
            case MAGIC_CIRCLE_3D -> new MagicCircle3D(p, level);
            case REALITY_MARBLE -> new RealityMarble(p, level);
            case NP_CINEMATIC -> new NPCinematic(p, level);
            case COMBO_FINISHER -> new ComboFinisher(p, level);
            case COUNTER_CLASH -> new CounterClash(p, level);
            case CRITICAL_HIT -> new CriticalHit(p, level);
            case VOLUMETRIC_LIGHT -> new VolumetricLight(p, level);
            default -> null;
        };
    }

    // ===================================================================== base
    public abstract static class Effect {
        final VfxPayload p;
        final Vec3 pos;
        final Vec3 dir;
        final int life;
        int age;
        @Nullable final Entity follow;
        final Vec3 offset;
        final long seed;
        final RandomSource rand;
        /** Whole-effect size multiplier about {@link #origin}: geometry, particles and their speed. */
        float scale = 1f;

        Effect(VfxPayload p, ClientLevel level) {
            this.p = p;
            this.pos = new Vec3(p.x(), p.y(), p.z());
            this.dir = new Vec3(p.dx(), p.dy(), p.dz());
            this.life = Math.max(1, p.duration());
            this.follow = p.entity() >= 0 ? level.getEntity(p.entity()) : null;
            this.offset = follow != null ? pos.subtract(follow.position()) : Vec3.ZERO;
            this.seed = Double.doubleToLongBits(p.x() * 31 + p.z() * 17 + p.y()) ^ p.kind() * 9973L ^ System.nanoTime();
            this.rand = RandomSource.create(seed);
        }

        Vec3 origin(float pt) {
            if (follow != null && !follow.isRemoved()) return follow.getPosition(pt).add(offset);
            return pos;
        }

        float time(float pt) {
            return age + pt;
        }

        float t(float pt) {
            return Mth.clamp((age + pt) / life, 0, 1);
        }

        Vec3 normal() {
            return dir.lengthSqr() < 1e-6 ? UP : dir.normalize();
        }

        void tick(ClientLevel level) {}

        void render(VfxManager.Ctx ctx, float pt) {}
    }

    // ===================================================================== CIRCLE
    static final class Circle extends Effect {
        final float phase;

        Circle(VfxPayload p, ClientLevel l) {
            super(p, l);
            phase = rand.nextFloat() * 360;
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 3 == 0 && p.a() > 1.2f) {
                Vec3 n = normal();
                Vec3 c = origin(1).add(n.scale(p.c() * age));
                Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360).scale(p.a() * (0.6 + rand.nextDouble() * 0.4));
                VfxManager.spawn(level, VfxManager.options(Vfx.P_GLOW, argb(p.color2(), 0.8f), 0.08f + p.a() * 0.015f, 18), c.add(d), n.scale(0.03));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float fin = p.d() > 0 ? Mth.clamp(time / p.d(), 0, 1) : 1;
            float alpha = easeOut(fin) * Mth.clamp((1 - t) / 0.25f, 0, 1);
            if (alpha <= 0.003f) return;
            Vec3 n = normal();
            Vec3 c = origin(pt).add(n.scale(p.c() * time)).add(n.scale(0.01));
            float r = p.a() * (0.7f + 0.3f * easeOut(fin));
            int tex = Mth.clamp(p.variant(), 0, GWRenderTypes.CIRCLES.length - 1);
            Matrix4f m = ctx.m();
            Vec3[] e = rotated(n, phase + time * p.b());
            VertexConsumer vc = ctx.add(GWRenderTypes.CIRCLES[tex]);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), alpha));
            Vec3[] e2 = rotated(n, -phase * 0.5f - time * p.b() * 0.6f);
            quad(vc, m, c.add(n.scale(0.01)), e2[0].scale(r * 1.06f), e2[1].scale(r * 1.06f), argb(p.color2(), alpha * 0.3f));
            vc = ctx.add(GWRenderTypes.GLOW);
            float pulse = 1 + 0.08f * Mth.sin(time * 0.35f);
            quad(vc, m, c, e[0].scale(r * 1.25f * pulse), e[1].scale(r * 1.25f * pulse), argb(p.color(), alpha * 0.28f));
        }
    }

    static Vec3[] rotated(Vec3 n, float deg) {
        Vec3 e1 = VfxMath.onArc(n, deg);
        Vec3 e2 = n.cross(e1).normalize();
        return new Vec3[]{e1, e2};
    }

    static final class PetalShield extends Effect {
        private static final int PETALS = 7;
        private static final int SEGMENTS = 12;
        private final Vec3 facing;

        PetalShield(VfxPayload p, ClientLevel level) {
            super(p, level);
            facing = normal();
        }

        @Override
        void tick(ClientLevel level) {
            if (p.variant() != 1 || age % 2 != 0 || age >= PETALS * 2) return;
            Vec3 ray = VfxMath.onArc(facing, 90 + (age / 2) * (360f / PETALS));
            Vec3 tip = origin(1).add(ray.scale(p.a() * 0.75));
            for (int i = 0; i < 5; i++) {
                Vec3 scatter = VfxManager.randomDir(rand).scale(0.12);
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SHARD, i < 2 ? p.color2() : p.color(), 0.15f, 16),
                        tip.add(scatter), ray.scale(0.18).add(facing.scale(0.15)).add(scatter));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            Vec3 origin = origin(pt);
            Vec3[] axes = VfxMath.basis(facing);
            VertexConsumer lines = ctx.add(GWRenderTypes.BEAM);
            for (int petal = 0; petal < PETALS; petal++) {
                float stagger = petal * 0.72f;
                boolean shattering = p.variant() == 1;
                float opening = shattering ? 1 : easeInOut((time - stagger) / 9);
                float breakage = shattering ? easeOut((time - petal * 2) / 6) : 0;
                float alpha = opening * (1 - breakage) * Math.min(1, (life - time) / 5);
                if (alpha <= 0.01f) continue;
                double angle = Math.PI / 2 + petal * (Math.PI * 2 / PETALS) + (1 - opening) * 0.55;
                Vec3 ray = axes[0].scale(Math.cos(angle)).add(axes[1].scale(Math.sin(angle)));
                Vec3 tangent = facing.cross(ray);
                Vec3 base = origin.add(ray.scale(breakage * 0.65)).add(facing.scale(breakage * 0.9));
                Vec3 left = base;
                Vec3 right = base;
                for (int i = 1; i <= SEGMENTS; i++) {
                    float s = i / (float) SEGMENTS;
                    double bow = Math.sin(Math.PI * s);
                    double folded = 1.1 * (1 - opening);
                    Vec3 spine = base.add(ray.scale(p.a() * s * Math.max(0.13, opening)))
                            .add(facing.scale((0.45 + folded) * bow + folded * s - 0.24 * s));
                    Vec3 margin = tangent.scale(p.a() * 0.25 * bow * (0.2 + opening * 0.8));
                    Vec3 nextLeft = spine.subtract(margin);
                    Vec3 nextRight = spine.add(margin);
                    int rim = argb(s < 0.65f ? p.color() : p.color2(), alpha * 0.9f);
                    ribbon(lines, ctx.m(), left, nextLeft, 0.055f, 0.05f, 0, 1, rim, rim);
                    ribbon(lines, ctx.m(), right, nextRight, 0.055f, 0.05f, 0, 1, rim, rim);
                    int fill = argb(p.color(), alpha * (0.20f + (float) bow * 0.21f));
                    v(lines, ctx.m(), left, 0.5f, 0.5f, fill);
                    v(lines, ctx.m(), right, 0.5f, 0.5f, fill);
                    v(lines, ctx.m(), nextRight, 0.5f, 0.5f, fill);
                    v(lines, ctx.m(), nextLeft, 0.5f, 0.5f, fill);
                    left = nextLeft;
                    right = nextRight;
                }
            }
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), origin, 0.63f, 0,
                    argb(p.color2(), envelope(t(pt), 0.12f, 0.55f) * 0.85f));
        }
    }

    static final class Rupture extends Effect {
        Rupture(VfxPayload p, ClientLevel level) {
            super(p, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float reach = easeOut(time / 13);
            float fade = envelope(t(pt), 0.05f, 0.65f);
            if (reach < 0.01f || fade < 0.01f) return;
            Vec3 center = origin(pt);
            Vec3 axis = normal();
            Vec3[] basis = VfxMath.basis(axis);
            Vec3 top = center.add(axis.scale(p.b()));
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            for (int helix = 0; helix < 2; helix++) {
                Vec3 last = center;
                int color = argb(helix == 0 ? p.color() : p.color2(), fade);
                for (int i = 1; i <= 36; i++) {
                    float progress = reach * i / 36;
                    double angle = helix * Math.PI + progress * Math.PI * 5 - time * 0.15;
                    double radius = 0.14 + 0.70 * Math.sin(Math.PI * progress);
                    Vec3 next = center.add(axis.scale(p.b() * progress))
                            .add(basis[0].scale(Math.cos(angle) * radius))
                            .add(basis[1].scale(Math.sin(angle) * radius));
                    ribbon(light, ctx.m(), last, next, 0.42f, 0.36f, 0, 1, color, color);
                    last = next;
                }
            }
            if (time >= 7) {
                float spread = easeOut((time - 7) / 18);
                float radius = 0.6f + p.a() * spread;
                VertexConsumer ringLight = ctx.add(GWRenderTypes.BEAM);
                ring(ringLight, ctx.m(), top, basis[0], basis[1], radius * 0.91f, radius, 64,
                        argb(p.color2(), 0.25f * fade), argb(p.color2(), fade));
                ring(ringLight, ctx.m(), top.add(axis.scale(0.04)), basis[0], basis[1],
                        radius * 0.74f, radius * 0.96f, 64, argb(p.color(), 0.03f), argb(p.color(), 0.6f * fade));
            }
        }
    }

    static final class MoonOil extends Effect {
        MoonOil(VfxPayload p, ClientLevel level) {
            super(p, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float alpha = envelope(t(pt), 0.22f, 0.33f);
            if (alpha < 0.01f) return;
            switch (p.variant()) {
                case 0 -> carnival(ctx, pt, alpha);
                case 2, 3 -> snarkDisc(ctx, pt, alpha);
                case 4 -> oilDrop(ctx, pt, alpha);
                default -> moon(ctx, pt, alpha);
            }
        }

        private void snarkDisc(VfxManager.Ctx ctx, float pt, float alpha) {
            Vec3 center = origin(pt);
            float radius = p.a() * (0.92f + 0.08f * alpha);
            VertexConsumer sky = ctx.alpha(GWRenderTypes.GLOW);
            int dark = withAlpha(p.variant() == 3 ? 0x182F2C : 0x807A3C, alpha * 0.94f);
            for (int j = 0; j < 42; j++) {
                double t0 = j * Math.PI / 21, t1 = (j + 1) * Math.PI / 21;
                Vec3 piece = p.variant() == 3 ? moonPiece(center, radius, j / 7, pt) : center;
                Vec3 a = piece.add(camRight.scale(Math.cos(t0) * radius)).add(camUp.scale(Math.sin(t0) * radius));
                Vec3 b = piece.add(camRight.scale(Math.cos(t1) * radius)).add(camUp.scale(Math.sin(t1) * radius));
                v(sky, ctx.m(), piece, 0.5f, 0.5f, dark);
                v(sky, ctx.m(), a, 0.5f, 0.5f, dark);
                v(sky, ctx.m(), b, 0.5f, 0.5f, dark);
                v(sky, ctx.m(), piece, 0.5f, 0.5f, dark);
            }
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            if (p.variant() == 3) {
                int chip = argb(p.color2(), alpha * 0.85f);
                for (int i = 0; i < 6; i++) {
                    double angle = i * Math.PI / 3;
                    Vec3 piece = moonPiece(center, radius, i, pt);
                    Vec3 rim = piece.add(camRight.scale(radius * Math.cos(angle))).add(camUp.scale(radius * Math.sin(angle)));
                    Vec3 cut = piece.lerp(rim, 0.53).add(camUp.scale(radius * 0.11));
                    ribbon(light, ctx.m(), piece, cut, 0.065f, 0.15f, 0, 1, chip, chip);
                    ribbon(light, ctx.m(), cut, rim, 0.15f, 0.11f, 0, 1, chip, chip);
                }
            } else {
                ring(light, ctx.m(), center, camRight, camUp, radius * 0.92f, radius * 1.07f, 52,
                        argb(p.color(), alpha * 0.35f), argb(p.color2(), alpha));
            }
            if (p.variant() != 3 && age > 31) {
                int gleam = argb(p.color2(), alpha * 0.76f);
                for (int i : new int[]{-1, 1}) {
                    Vec3 eye = center.add(camRight.scale(i * radius * 0.34)).add(camUp.scale(radius * 0.19));
                    ribbon(light, ctx.m(), eye.subtract(camRight.scale(radius * 0.16)), eye.add(camRight.scale(radius * 0.15))
                            .add(camUp.scale(radius * i * 0.12)), 0.21f, 0.11f, 0, 1, gleam, gleam);
                }
                Vec3 jaw = center.subtract(camUp.scale(radius * 0.32));
                ribbon(light, ctx.m(), jaw.subtract(camRight.scale(radius * 0.41)), jaw.add(camRight.scale(radius * 0.41)),
                        0.16f, 0.13f, 0, 1, gleam, gleam);
            }
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), center, radius * 1.65f, 0, argb(p.color(), alpha * 0.31f));
        }

        private Vec3 moonPiece(Vec3 center, float radius, int index, float pt) {
            double angle = (index + 0.5) * Math.PI / 3;
            float spread = easeOut(time(pt) / 19) * radius * 0.59f;
            return center.add(camRight.scale(Math.cos(angle) * spread))
                    .add(camUp.scale(Math.sin(angle) * spread - spread * 0.27));
        }

        private void oilDrop(VfxManager.Ctx ctx, float pt, float alpha) {
            float progress = t(pt);
            Vec3 drop = pos.add(dir.scale(progress * progress));
            Vec3 tail = pos.add(dir.scale(Math.pow(Math.max(0, progress - 0.23), 2)));
            VertexConsumer stream = ctx.add(GWRenderTypes.BEAM);
            ribbon(stream, ctx.m(), tail, drop, 0.28f, 0.87f, 0, 1, argb(p.color(), alpha * 0.2f), argb(p.color2(), alpha));
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), drop, p.a() * 1.65f, 0, argb(p.color(), alpha * 0.75f));
            billboard(ctx.add(GWRenderTypes.FLARE), ctx.m(), drop, p.a(), 0, argb(p.color2(), alpha));
        }

        private void carnival(VfxManager.Ctx ctx, float pt, float alpha) {
            Vec3 facing = normal();
            Vec3 side = UP.cross(facing).normalize();
            Vec3 center = origin(pt).add(0, 4.6, 0).add(side.scale(-2.6));
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            int lime = argb(p.color(), alpha * 0.69f);
            int blue = argb(p.color2(), alpha * 0.55f);
            float time = time(pt);
            for (int i = 0; i < 48; i++) {
                double angle = i * Math.PI / 24 + time * 0.012;
                double next = angle + Math.PI / 24;
                Vec3 a = center.add(side.scale(Math.cos(angle) * 3.9)).add(0, Math.sin(angle) * 3.9, 0);
                Vec3 b = center.add(side.scale(Math.cos(next) * 3.9)).add(0, Math.sin(next) * 3.9, 0);
                ribbon(light, ctx.m(), a, b, 0.10f, 0.10f, 0, 1, lime, lime);
                if (i % 4 == 0) {
                    int bulb = argb(i % 8 == 0 ? 0xFFFFCE76 : 0xFF83DDF8, alpha * 0.86f);
                    ribbon(light, ctx.m(), center, a, 0.055f, 0.055f, 0, 1, blue, lime);
                    ribbon(light, ctx.m(), a.add(0, 0.09, 0), a.add(0, -0.23, 0), 0.25f, 0.25f, 0, 1, bulb, bulb);
                }
            }
            Vec3 first = null;
            for (int i = 0; i <= 24; i++) {
                double s = i / 24.0;
                Vec3 next = center.add(side.scale(1.5 + s * 14)).add(facing.scale(1.2))
                        .add(0, -2.0 + Math.sin(s * Math.PI * 3) * 1.55, 0);
                if (first != null) ribbon(light, ctx.m(), first, next, 0.085f, 0.085f, 0, 1, blue, blue);
                first = next;
            }
        }

        private void moon(VfxManager.Ctx ctx, float pt, float alpha) {
            Vec3 center = origin(pt);
            // c: how many times its usual size the crescent and its oil swirls are drawn, for a moon cast over the sky
            double s = p.c() > 0 ? p.c() : 1;
            VertexConsumer shadow = ctx.alpha(GWRenderTypes.GLOW);
            billboard(shadow, ctx.m(), center, (float) (3.5f * s), 0, withAlpha(0x092024, alpha * 0.82f));
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            Vec3 last = null;
            for (int i = 0; i <= 28; i++) {
                double angle = Math.PI * (0.48 + 1.20 * i / 28);
                Vec3 next = center.add(camRight.scale(Math.cos(angle) * 1.76 * s)).add(camUp.scale(Math.sin(angle) * 1.76 * s));
                if (last != null) {
                    float width = (float) ((0.085 + Math.sin(Math.PI * i / 28) * 0.36) * s);
                    int color = argb(p.color2(), alpha);
                    ribbon(light, ctx.m(), last, next, width, width, 0, 1, color, color);
                }
                last = next;
            }
            for (int layer = 0; layer < 3; layer++) {
                double rotation = time(pt) * 0.092 + layer * Math.PI * 2 / 3;
                last = null;
                for (int i = 0; i <= 25; i++) {
                    double angle = rotation + i * 0.115;
                    double r = (2.2 + i * 0.18) * s;
                    Vec3 next = center.add(camRight.scale(Math.cos(angle) * r)).add(camUp.scale(Math.sin(angle) * r * 0.86))
                            .add(camLook.scale(-0.22 * layer * s));
                    int tint = argb(p.color(), alpha * (1 - i / 29f) * 0.72f);
                    if (last != null) ribbon(light, ctx.m(), last, next, (float) (0.45f * s), (float) (0.43f * s), 0, 1, tint, tint);
                    last = next;
                }
            }
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), center, (float) (3.15f * s), 0, argb(p.color(), alpha * 0.48f));
        }
    }

    // ===================================================================== BEAM
    static final class Beam extends Effect {
        final double len;
        final Vec3 axis;

        Beam(VfxPayload p, ClientLevel l) {
            super(p, l);
            len = Math.max(0.01, dir.length());
            axis = dir.scale(1 / len);
        }

        float grow(float time) {
            return p.b() > 0 ? easeOut(time / p.b()) : 1;
        }

        @Override
        void tick(ClientLevel level) {
            float g = grow(age);
            int n = Mth.clamp((int) (len * g / 3), 1, 30);
            float w = Math.max(0.1f, p.a());
            Vec3 o = origin(1);
            for (int i = 0; i < n; i++) {
                Vec3 at = o.add(axis.scale(rand.nextDouble() * len * g));
                Vec3 out = VfxManager.randomDir(rand).subtract(axis.scale(VfxManager.randomDir(rand).dot(axis))).normalize();
                Vec3 sp = at.add(out.scale(w * 0.6));
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.08f + w * 0.06f, 14), sp, out.scale(0.08 + w * 0.06).add(axis.scale(0.05)));
                if (p.variant() == 1 && rand.nextInt(3) == 0) {
                    VfxManager.spawn(level, GWParticles.SMOKE.get().opt(0xC0200608, w * 1.2f, 30, -0.01f, 0.9f, FxOptions.GROW | FxOptions.NO_COLLIDE | FxOptions.FADE_IN),
                            sp, out.scale(0.12));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float fadeIn = Mth.clamp(time / 3, 0, 1);
            float fade = Mth.clamp((1 - t) / 0.3f, 0, 1);
            float w = p.a() * (0.25f + 0.75f * fadeIn) * (0.55f + 0.45f * fade)
                    * (1 + 0.07f * Mth.sin(time * 1.9f) + 0.04f * Mth.sin(time * 5.3f));
            if (w <= 0.001f || fade <= 0) return;
            Vec3 a = origin(pt);
            double cur = len * grow(time);
            Vec3 b = a.add(axis.scale(cur));
            float vRep = (float) (cur / Math.max(0.2, w * 2.5));
            float scroll = -time * Math.max(0.2f, p.c()) * 0.06f;
            Matrix4f m = ctx.m();
            int col = p.color(), core = p.color2();
            if (p.variant() == 1) {
                VertexConsumer dv = ctx.alpha(GWRenderTypes.BEAM);
                int dark = withAlpha(0x14020A, 0.6f * fade);
                ribbon(dv, m, a, b, w * 1.7f, w * 1.9f, scroll * 0.6f, scroll * 0.6f + vRep * 0.6f, dark, dark);
            }
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            ribbon(vc, m, a, b, w * 2.8f, w * 3.2f, scroll * 0.5f, scroll * 0.5f + vRep * 0.4f, argb(col, 0.28f * fade), argb(col, 0.2f * fade));
            ribbon(vc, m, a, b, w, w * 1.1f, scroll, scroll + vRep, argb(col, fade), argb(col, 0.85f * fade));
            ribbon(vc, m, a, b, w * 0.38f, w * 0.42f, scroll * 1.6f, scroll * 1.6f + vRep, argb(core, fade), argb(core, 0.9f * fade));
            if (p.d() > 0) {
                Vec3[] bs = VfxMath.basis(axis);
                for (int s = 0; s < 2; s++) {
                    Vec3 prev = null;
                    float step = 0.6f;
                    for (float dd = 0; dd <= cur; dd += step) {
                        double ang = s * Math.PI + dd * p.d() * 0.35 - time * 0.45;
                        double rr = w * (0.8 + 0.15 * Math.sin(dd * 0.7 + time));
                        Vec3 q = a.add(axis.scale(dd)).add(bs[0].scale(Math.cos(ang) * rr)).add(bs[1].scale(Math.sin(ang) * rr));
                        if (prev != null) ribbon(vc, m, prev, q, w * 0.16f, w * 0.16f, 0, 1, argb(core, 0.55f * fade), argb(core, 0.55f * fade));
                        prev = q;
                    }
                }
            }
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, a, w * 2.4f * (1 + 0.1f * Mth.sin(time * 0.9f)), time * 0.02f, argb(col, fade));
            billboard(vc, m, b, w * 2.0f, -time * 0.03f, argb(core, fade * 0.9f));
            vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, a, w * 4.5f, 0, argb(col, 0.35f * fade));
        }
    }

    // ===================================================================== SHOCKWAVE
    static final class Shockwave extends Effect {
        Shockwave(VfxPayload p, ClientLevel l) {
            super(p, l);
            if (p.variant() == 1) {
                Vec3 n = normal();
                for (int i = 0; i < 28; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    Vec3 v = d.scale(0.25 + rand.nextDouble() * 0.35).add(n.scale(0.25 + rand.nextDouble() * 0.45));
                    VfxManager.spawn(l, VfxManager.options(Vfx.P_SHARD, 0xFF8A7D70, 0.12f + rand.nextFloat() * 0.12f, 30), pos.add(d.scale(0.5)), v);
                }
                for (int i = 0; i < 18; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    VfxManager.spawn(l, VfxManager.options(Vfx.P_SMOKE, 0xB0A09488, 0.9f + rand.nextFloat(), 40), pos.add(d.scale(p.a() * 0.2)), d.scale(0.2 + rand.nextDouble() * 0.2));
                }
            }
        }

        @Override
        void tick(ClientLevel level) {
            if (p.variant() == 1 && age < life / 2 && age % 2 == 0) {
                Vec3 n = normal();
                float r = p.a() * easeOut(age / (float) life);
                for (int i = 0; i < 4; i++) {
                    Vec3 d = VfxMath.onArc(n, rand.nextFloat() * 360);
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, 0x90A09488, 0.6f + rand.nextFloat() * 0.6f, 26), pos.add(d.scale(r)), d.scale(0.05).add(n.scale(0.03)));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float r = p.a() * easeOut(t) + 0.2f;
            float alpha = (float) Math.pow(1 - t, 1.6);
            if (alpha <= 0.003f) return;
            Vec3 n = normal();
            Vec3[] e = rotated(n, seed % 360);
            Vec3 c = origin(pt).add(n.scale(0.02));
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.SHOCKWAVE);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), alpha));
            quad(vc, m, c.add(n.scale(0.02)), e[0].scale(r * 0.82f), e[1].scale(r * 0.82f), argb(p.color(), alpha * 0.45f));
            if (t < 0.25f) {
                vc = ctx.add(GWRenderTypes.GLOW);
                float k = 1 - t / 0.25f;
                quad(vc, m, c, e[0].scale(r * 0.8f), e[1].scale(r * 0.8f), argb(p.color(), k * 0.6f));
            }
        }
    }

    // ===================================================================== SLASH
    static final class Slash extends Effect {
        Slash(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float sweepT = Math.max(1, life * 0.35f);
            float head = easeOut(time / sweepT);
            float fade = t < 0.35f ? 1 : 1 - easeInOut((t - 0.35f) / 0.65f);
            if (fade <= 0.003f || head <= 0) return;
            Vec3 n = normal();
            Vec3 c = origin(pt);
            float rad = p.a() * (1 + 0.06f * t);
            float thick = p.d() > 0 ? p.d() : p.a() * 0.3f;
            int segs = Math.max(12, (int) (Math.abs(p.b()) / 5));
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.SLASH);
            strip(vc, m, c, n, rad, thick, head, segs, p.color(), fade, 1f);
            strip(vc, m, c, n, rad, thick * 0.38f, head, segs, p.color2(), fade, 1.1f);
            vc = ctx.add(GWRenderTypes.GLOW);
            float hd = p.c() + p.b() * head;
            Vec3 tip = c.add(VfxMath.onArc(n, hd).scale(rad - thick * 0.2f));
            billboard(vc, m, tip, thick * 1.4f, 0, argb(p.color2(), fade * (1 - t)));
        }

        void strip(VertexConsumer vc, Matrix4f m, Vec3 c, Vec3 n, float rad, float thick, float head, int segs, int col, float fade, float bright) {
            for (int i = 0; i < segs; i++) {
                float f0 = head * i / segs, f1 = head * (i + 1) / segs;
                float a0 = p.c() + p.b() * f0, a1 = p.c() + p.b() * f1;
                float th0 = thick * (0.2f + 0.8f * (float) Math.pow(Mth.sin((float) Math.PI * f0), 0.6));
                float th1 = thick * (0.2f + 0.8f * (float) Math.pow(Mth.sin((float) Math.PI * f1), 0.6));
                float tail0 = (float) Math.pow(f0 / head, 0.7), tail1 = (float) Math.pow(f1 / head, 0.7);
                Vec3 d0 = VfxMath.onArc(n, a0), d1 = VfxMath.onArc(n, a1);
                int c0 = argb(col, Math.min(1, fade * tail0 * bright)), c1 = argb(col, Math.min(1, fade * tail1 * bright));
                v(vc, m, c.add(d0.scale(rad)), f0, 0, c0);
                v(vc, m, c.add(d0.scale(rad - th0)), f0, 1, c0);
                v(vc, m, c.add(d1.scale(rad - th1)), f1, 1, c1);
                v(vc, m, c.add(d1.scale(rad)), f1, 0, c1);
            }
        }
    }

    // ===================================================================== DOME
    static final class Dome extends Effect {
        Dome(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 2 == 0) {
                Vec3 d = VfxManager.randomDir(rand);
                if (d.y < 0) d = new Vec3(d.x, -d.y, d.z);
                int col = p.variant() == 1 ? 0xFFFF3050 : p.color();
                VfxManager.spawn(level, VfxManager.options(p.variant() == 1 ? Vfx.P_EMBER : Vfx.P_RUNE, col, 0.15f, 30), origin(1).add(d.scale(p.a())), d.scale(-0.02));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.5f, 8f / life), Math.min(0.5f, 10f / life));
            if (env <= 0.003f) return;
            float r = p.a() * (0.6f + 0.4f * easeOut(Mth.clamp(time / 8f, 0, 1)));
            Vec3 c = origin(pt);
            if (cam.distanceToSqr(c) < r * r) return;
            Matrix4f m = ctx.m();
            if (p.variant() == 1) {
                VertexConsumer vc = ctx.alpha(GWRenderTypes.NOISE);
                sphere(vc, m, c, r * 0.995f, time, 0x4A050A, env * 0.45f, 2, 1, 0.02f, false);
                vc = ctx.add(GWRenderTypes.HEX);
                sphere(vc, m, c, r, time, 0xFF2040, env * 0.7f, 8, 4, 0.01f, true);
            } else {
                VertexConsumer vc = ctx.add(GWRenderTypes.HEX);
                float opacity = ((p.color() >>> 24) & 0xFF) / 255f;
                sphere(vc, m, c, r, time, p.color(), env * opacity, 8, 4, 0.01f, true);
                vc = ctx.add(GWRenderTypes.NOISE);
                sphere(vc, m, c, r * 1.01f, time * 2, p.color2(), env * opacity * 0.25f, 2, 1, -0.02f, true);
            }
        }

        static void sphere(VertexConsumer vc, Matrix4f m, Vec3 c, float r, float time, int col, float alpha, float uRep, float vRep, float scroll, boolean rim) {
            int lat = 14, lon = 32;
            for (int i = 0; i < lat; i++) {
                double t0 = Math.PI * i / lat, t1 = Math.PI * (i + 1) / lat;
                for (int j = 0; j < lon; j++) {
                    double p0 = 2 * Math.PI * j / lon, p1 = 2 * Math.PI * (j + 1) / lon;
                    Vec3 n00 = sph(t0, p0), n01 = sph(t0, p1), n11 = sph(t1, p1), n10 = sph(t1, p0);
                    float u0 = j / (float) lon * uRep + time * scroll, u1 = (j + 1) / (float) lon * uRep + time * scroll;
                    float v0 = i / (float) lat * vRep, v1 = (i + 1) / (float) lat * vRep;
                    sv(vc, m, c, r, n00, u0, v0, col, alpha, rim);
                    sv(vc, m, c, r, n10, u0, v1, col, alpha, rim);
                    sv(vc, m, c, r, n11, u1, v1, col, alpha, rim);
                    sv(vc, m, c, r, n01, u1, v0, col, alpha, rim);
                }
            }
        }

        static Vec3 sph(double th, double ph) {
            return new Vec3(Math.sin(th) * Math.cos(ph), Math.cos(th), Math.sin(th) * Math.sin(ph));
        }

        static void sv(VertexConsumer vc, Matrix4f m, Vec3 c, float r, Vec3 n, float u, float vv, int col, float alpha, boolean rim) {
            Vec3 p = c.add(n.scale(r));
            float a = alpha;
            if (rim) {
                Vec3 toCam = cam.subtract(p).normalize();
                float d = (float) Math.abs(n.dot(toCam));
                a *= 0.12f + 0.88f * (1 - d) * (1 - d);
            }
            v(vc, m, p, u, vv, argb(col | 0xFF000000, a));
        }
    }

    // ===================================================================== PILLAR
    static final class Pillar extends Effect {
        Pillar(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age < life * 0.6f) {
                for (int i = 0; i < 3; i++) {
                    Vec3 d = VfxMath.onArc(UP, rand.nextFloat() * 360).scale(p.a() * (0.4 + rand.nextDouble()));
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.1f + p.a() * 0.05f, 20),
                            origin(1).add(d).add(0, rand.nextDouble() * p.b() * 0.5, 0), new Vec3(0, 0.3 + rand.nextDouble() * 0.4, 0));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float grow = easeOut(time / Math.max(1, life * 0.18f));
            float fade = (float) Math.pow(1 - t, 1.3) * Mth.clamp(time / 2, 0, 1);
            if (fade <= 0.003f) return;
            float h = p.b() * grow;
            float r = p.a() * (1 + 0.3f * t);
            Vec3 base = origin(pt);
            Vec3 axis = new Vec3(0, h, 0);
            float scroll = -time * 0.07f;
            float vr = h / Math.max(0.5f, r * 3);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            cylinder(vc, m, base, axis, r * 1.45f, r * 1.1f, 24, scroll * 0.6f, scroll * 0.6f + vr, argb(p.color(), 0.3f * fade), argb(p.color(), 0), 3);
            cylinder(vc, m, base, axis, r, r * 0.85f, 24, scroll, scroll + vr, argb(p.color(), fade), argb(p.color(), 0), 3);
            cylinder(vc, m, base, axis, r * 0.4f, r * 0.3f, 16, scroll * 1.5f, scroll * 1.5f + vr, argb(p.color2(), fade), argb(p.color2(), 0), 2);
            vc = ctx.add(GWRenderTypes.GLOW);
            quad(vc, m, base.add(0, 0.05, 0), new Vec3(r * 3.2, 0, 0), new Vec3(0, 0, r * 3.2), argb(p.color(), 0.55f * fade));
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, base.add(0, 0.4, 0), r * 3f, time * 0.03f, argb(p.color2(), fade));
        }
    }

    // ===================================================================== LIGHTNING
    static final class Lightning extends Effect {
        List<List<Vec3>> paths = new ArrayList<>();
        float flicker = 1;

        Lightning(VfxPayload p, ClientLevel l) {
            super(p, l);
            regen();
        }

        void regen() {
            Random r = new Random(seed + age / 2);
            paths.clear();
            Vec3 a = pos, b = pos.add(dir);
            double len = dir.length();
            List<Vec3> main = new ArrayList<>();
            main.add(a);
            main.add(b);
            displace(main, r, len * 0.12 * Math.max(0.1, p.b()), 5);
            paths.add(main);
            int branches = Mth.clamp(p.variant(), 0, 8);
            for (int i = 0; i < branches; i++) {
                int idx = 1 + r.nextInt(Math.max(1, main.size() - 2));
                Vec3 from = main.get(idx);
                Vec3 d = dir.normalize();
                Vec3 off = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize();
                Vec3 bd = d.add(off.scale(0.9)).normalize().scale(len * (0.15 + r.nextDouble() * 0.25));
                List<Vec3> br = new ArrayList<>();
                br.add(from);
                br.add(from.add(bd));
                displace(br, r, bd.length() * 0.15 * Math.max(0.1, p.b()), 4);
                paths.add(br);
            }
            flicker = 0.6f + r.nextFloat() * 0.4f;
        }

        static void displace(List<Vec3> pts, Random r, double mag, int depth) {
            for (int d = 0; d < depth; d++) {
                List<Vec3> out = new ArrayList<>();
                for (int i = 0; i < pts.size() - 1; i++) {
                    Vec3 a = pts.get(i), b = pts.get(i + 1);
                    Vec3 mid = a.add(b).scale(0.5).add(new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).scale(mag));
                    out.add(a);
                    out.add(mid);
                }
                out.add(pts.get(pts.size() - 1));
                pts.clear();
                pts.addAll(out);
                mag *= 0.5;
            }
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 2 == 0) regen();
            if (age == 0) {
                Vec3 end = pos.add(dir);
                for (int i = 0; i < 10; i++) {
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.12f, 14), end, VfxManager.randomDir(rand).scale(0.3));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float alpha = flicker * Mth.clamp((1 - t) / 0.5f, 0, 1);
            if (alpha <= 0.003f) return;
            float w = Math.max(0.03f, p.a());
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            for (int pi = 0; pi < paths.size(); pi++) {
                List<Vec3> path = paths.get(pi);
                float bw = pi == 0 ? w : w * 0.5f;
                for (int i = 0; i < path.size() - 1; i++) {
                    Vec3 a = path.get(i), b = path.get(i + 1);
                    ribbon(vc, m, a, b, bw * 5, bw * 5, 0.5f, 0.5f, argb(p.color(), alpha * 0.22f), argb(p.color(), alpha * 0.22f));
                    ribbon(vc, m, a, b, bw, bw, 0.5f, 0.5f, argb(p.color(), alpha), argb(p.color(), alpha));
                    ribbon(vc, m, a, b, bw * 0.35f, bw * 0.35f, 0.5f, 0.5f, argb(0xFFFFFFFF, alpha), argb(0xFFFFFFFF, alpha));
                }
            }
            vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, pos.add(dir), w * 14, 0, argb(p.color(), alpha * 0.6f));
        }
    }

    // ===================================================================== GATHER
    static final class Gather extends Effect {
        Gather(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            Vec3 c = origin(1);
            int n = Math.max(1, (int) (p.b() * 2.5f));
            for (int i = 0; i < n; i++) {
                Vec3 d = VfxManager.randomDir(rand);
                double r = p.a() * (0.7 + rand.nextDouble() * 0.3);
                Vec3 s = c.add(d.scale(r));
                int life = 9 + rand.nextInt(5);
                Vec3 v = c.subtract(s).scale(1.0 / life);
                float size = p.variant() == Vfx.P_WIND ? 0.5f : 0.08f + p.a() * 0.02f;
                FxOptions o = VfxManager.particleType(p.variant()).opt(p.color(), size, life, 0f, 1f,
                        FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.NO_COLLIDE | FxOptions.FADE_IN | FxOptions.SHRINK);
                level.addParticle(o, true, s.x, s.y, s.z, v.x, v.y, v.z);
            }
        }
    }

    // ===================================================================== BURST
    static final class Burst extends Effect {
        Burst(VfxPayload p, ClientLevel l) {
            super(p, l);
            int n = Mth.clamp((int) p.b(), 1, 300);
            int col = p.color();
            for (int i = 0; i < n; i++) {
                Vec3 d = VfxManager.randomDir(rand);
                double sp = p.a() * (0.3 + rand.nextDouble() * 0.7);
                float size = p.c() * (0.7f + rand.nextFloat() * 0.6f);
                int lt = Math.max(4, (int) (life * (0.6f + rand.nextFloat() * 0.6f)));
                VfxManager.spawn(l, VfxManager.options(p.variant(), col, size, lt), pos.add(d.scale(0.1)), d.scale(sp));
            }
        }

        @Override
        void tick(ClientLevel level) {
            age = life;
        }
    }

    // ===================================================================== CHAIN
    static final class Chain extends Effect {
        @Nullable final Entity target;

        Chain(VfxPayload p, ClientLevel l) {
            super(p, l);
            target = p.entity() >= 0 ? l.getEntity(p.entity()) : null;
        }

        @Override
        Vec3 origin(float pt) {
            return pos;
        }

        Vec3 end(float pt) {
            if (target != null && !target.isRemoved()) return target.getPosition(pt).add(0, target.getBbHeight() * 0.55, 0);
            return pos.add(dir);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 3 == 0) {
                Vec3 e = end(1);
                Vec3 q = pos.lerp(e, rand.nextDouble());
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SPARK, p.color(), 0.08f, 12), q, VfxManager.randomDir(rand).scale(0.04));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float ext = easeOut(time / 6f);
            float alpha = Mth.clamp((1 - t) / 0.2f, 0, 1);
            if (alpha <= 0.003f) return;
            Vec3 a = pos, e = end(pt);
            Vec3 full = e.subtract(a);
            double L = full.length() * ext;
            if (L < 0.05) return;
            Vec3 axis = full.normalize();
            Vec3[] bs = VfxMath.basis(axis);
            double link = 0.42;
            int n = (int) (L / link);
            Matrix4f m = ctx.m();
            int col = p.color();
            VertexConsumer vc = ctx.alpha(GWRenderTypes.CHAIN);
            for (int i = 0; i < n; i++) {
                Vec3 c = a.add(axis.scale(i * link + link * 0.5));
                double spin = i % 2 == 0 ? 0 : Math.PI / 2;
                Vec3 side = bs[0].scale(Math.cos(spin)).add(bs[1].scale(Math.sin(spin)));
                quad(vc, m, c, side.scale(0.13), axis.scale(0.27), argb(col | 0xFF000000, alpha));
            }
            vc = ctx.add(GWRenderTypes.BEAM);
            Vec3 b = a.add(axis.scale(L));
            ribbon(vc, m, a, b, 0.45f, 0.45f, 0, (float) L, argb(col, 0.25f * alpha), argb(col, 0.25f * alpha));
            vc = ctx.add(GWRenderTypes.GATE);
            Vec3[] r = rotated(axis, time * 4);
            quad(vc, m, a, r[0].scale(0.75), r[1].scale(0.75), argb(col, alpha));
        }
    }

    // ===================================================================== GROUND_CRACK
    static final class GroundCrack extends Effect {
        final float rot;

        GroundCrack(VfxPayload p, ClientLevel l) {
            super(p, l);
            rot = rand.nextFloat() * 360;
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.4f, 3f / life), 0.35f);
            if (env <= 0.003f) return;
            float r = p.a() * easeOut(Mth.clamp(time / 5f, 0, 1));
            Vec3[] e = rotated(UP, rot);
            Vec3 c = origin(pt).add(0, 0.03, 0);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.alpha(GWRenderTypes.GROUND_CRACK);
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), withAlpha(0x120A08, 0.85f * env));
            vc = ctx.add(GWRenderTypes.GROUND_CRACK);
            float glow = (float) Math.pow(1 - t, 2.2);
            quad(vc, m, c.add(0, 0.01, 0), e[0].scale(r), e[1].scale(r), argb(p.color(), glow * env));
        }
    }

    // ===================================================================== SPIRAL
    static final class Spiral extends Effect {
        Spiral(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            double len = dir.length();
            if (len < 1e-4) return;
            Vec3 axis = dir.scale(1 / len);
            Vec3[] bs = VfxMath.basis(axis);
            Vec3 o = origin(1);
            for (int sub = 0; sub < 3; sub++) {
                float k = (age + sub / 3f) / life;
                for (int s = 0; s < 2; s++) {
                    double ang = 2 * Math.PI * p.b() * k + s * Math.PI;
                    Vec3 q = o.add(axis.scale(len * k)).add(bs[0].scale(Math.cos(ang) * p.a())).add(bs[1].scale(Math.sin(ang) * p.a()));
                    VfxManager.spawn(level, VfxManager.options(p.variant(), p.color(), 0.1f + p.a() * 0.08f, 16), q, axis.scale(0.02));
                }
            }
        }
    }

    // ===================================================================== FLARE
    static final class Flare extends Effect {
        Flare(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, Math.min(0.5f, 3f / life), 0.5f);
            if (env <= 0.003f) return;
            float s = p.a() * (0.85f + 0.15f * Mth.sin(time * 0.8f)) * (0.6f + 0.4f * env);
            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, c, s * 1.9f, 0, argb(p.color(), 0.5f * env));
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, c, s, time * 0.015f, argb(p.color(), env));
            billboard(vc, m, c, s * 0.6f, -time * 0.03f + 0.4f, argb(0xFFFFFFFF, env * 0.8f));
        }
    }

    // ===================================================================== AURA
    static final class Aura extends Effect {
        Aura(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            Entity e = follow;
            Vec3 c = e != null && !e.isRemoved() ? e.position() : pos;
            float h = e != null ? e.getBbHeight() : 1.8f;
            float r = Math.max(0.3f, p.a()) * (e != null ? e.getBbWidth() * 1.2f : 0.7f);
            for (int i = 0; i < 2; i++) {
                double ang = rand.nextDouble() * Math.PI * 2;
                Vec3 q = c.add(Math.cos(ang) * r, rand.nextDouble() * h, Math.sin(ang) * r);
                VfxManager.spawn(level, VfxManager.options(p.variant(), p.color(), 0.12f, 18), q, new Vec3(0, 0.04 + rand.nextDouble() * 0.04, 0));
            }
        }
    }

    @SuppressWarnings("unused")
    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private Effects() {}

    // ===================================================================== SPIKE
    /** A jagged spike of conjured earth: erupts (overshooting), stands, then sinks back into the ground. */
    static final class Spike extends Effect {
        static final Vec3 LIGHT = new Vec3(0.45, 0.82, 0.36).normalize();
        final int sides;
        final float[] j0, j1;
        final float twist, tipX, tipY, rot;

        Spike(VfxPayload p, ClientLevel l) {
            super(p, l);
            sides = 5 + rand.nextInt(2);
            j0 = new float[sides];
            j1 = new float[sides];
            for (int i = 0; i < sides; i++) {
                j0[i] = 0.8f + rand.nextFloat() * 0.38f;
                j1[i] = 0.75f + rand.nextFloat() * 0.5f;
            }
            twist = (rand.nextFloat() - 0.5f) * 50;
            tipX = (rand.nextFloat() - 0.5f) * 0.25f;
            tipY = (rand.nextFloat() - 0.5f) * 0.25f;
            rot = rand.nextFloat() * 360;
        }

        float rise() {
            return Math.max(1, p.c() > 0 ? p.c() : 3);
        }

        @Override
        void tick(ClientLevel level) {
            Vec3 o = origin(1);
            float r = p.a();
            if (age == 0) {
                for (int i = 0; i < 6 + (int) (r * 6); i++) {
                    Vec3 d = VfxMath.onArc(UP, rand.nextFloat() * 360).scale(0.08 + rand.nextDouble() * 0.18 * (1 + r));
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SHARD, p.color(), 0.08f + r * 0.05f, 16 + rand.nextInt(10)), o,
                            d.add(0, 0.25 + rand.nextDouble() * 0.3, 0));
                }
                for (int i = 0; i < 2 + (int) (r * 2); i++) {
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, p.color(), 0.6f + r * 0.6f, 26 + rand.nextInt(14)),
                            o.add((rand.nextDouble() - 0.5) * r, 0.2, (rand.nextDouble() - 0.5) * r),
                            new Vec3((rand.nextDouble() - 0.5) * 0.06, 0.03, (rand.nextDouble() - 0.5) * 0.06));
                }
            }
            int sinkStart = (int) (life * 0.72f);
            if (age >= sinkStart && age % 3 == 0) {
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, p.color(), 0.35f + r * 0.4f, 20),
                        o.add((rand.nextDouble() - 0.5) * r, 0.1, (rand.nextDouble() - 0.5) * r), new Vec3(0, 0.02, 0));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float g = Mth.clamp(time / rise(), 0, 1);
            // erupt with a little overshoot, then settle
            float grow = g < 1 ? 1 - (float) Math.pow(1 - g, 3) * (1 - 2.2f * g * (1 - g)) : 1;
            grow = Math.min(grow * 1.06f, 1.06f) - Math.max(0, grow - 1) * 0.5f;
            float sink = Mth.clamp((t - 0.72f) / 0.28f, 0, 1);
            Vec3 ax = normal();
            float h = p.b() * grow;
            if (h <= 0.01f) return;
            Vec3[] e = rotated(ax, rot);
            Vec3 base = origin(pt).subtract(ax.scale(0.3 + sink * p.b() * 1.05));
            float r = p.a() * (0.55f + 0.45f * Math.min(1, grow));
            Vec3 mid = base.add(ax.scale(h * 0.42));
            Vec3 tip = base.add(ax.scale(h)).add(e[0].scale(tipX * r)).add(e[1].scale(tipY * r));
            Vec3[] r0 = new Vec3[sides], r1 = new Vec3[sides];
            for (int i = 0; i < sides; i++) {
                double a0 = Math.PI * 2 * i / sides;
                double a1 = a0 + Math.toRadians(twist);
                r0[i] = base.add(e[0].scale(Math.cos(a0) * r * j0[i])).add(e[1].scale(Math.sin(a0) * r * j0[i]));
                r1[i] = mid.add(e[0].scale(Math.cos(a1) * r * 0.5 * j1[i])).add(e[1].scale(Math.sin(a1) * r * 0.5 * j1[i]));
            }
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.solid(GWRenderTypes.ROCK);
            for (int i = 0; i < sides; i++) {
                int n = (i + 1) % sides;
                float u0 = (float) i / sides * 2, u1 = (float) (i + 1) / sides * 2;
                face(vc, m, r0[i], r0[n], r1[n], r1[i], u0, u1, 0f, 0.6f);
                face(vc, m, r1[i], r1[n], tip, tip, u0, u1, 0.6f, 1.4f);
            }
            // living veins: bright as it erupts, a slow pulse while it stands
            float pulse = 0.35f + 0.15f * Mth.sin(time * 0.35f);
            float glow = Math.max(pulse, 1 - Mth.clamp(time / 12f, 0, 1)) * (1 - sink);
            if (glow > 0.01f && (p.color2() >>> 24) != 0) {
                vc = ctx.add(GWRenderTypes.VEINS);
                for (int i = 0; i < sides; i++) {
                    int n = (i + 1) % sides;
                    float u0 = (float) i / sides * 2, u1 = (float) (i + 1) / sides * 2;
                    int c = argb(p.color2(), glow);
                    quadRaw(vc, m, r0[i], r0[n], r1[n], r1[i], u0, u1, 0f, 0.6f, c);
                    quadRaw(vc, m, r1[i], r1[n], tip, tip, u0, u1, 0.6f, 1.4f, c);
                }
            }
        }

        private void face(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0, float v1) {
            Vec3 n = b.subtract(a).cross((c.equals(d) ? c : d).subtract(a));
            if (n.lengthSqr() < 1e-9) n = c.subtract(a).cross(b.subtract(a));
            n = n.normalize();
            float lit = 0.42f + 0.58f * (float) Math.max(0, Math.abs(n.dot(LIGHT)));
            int col = p.color();
            int rr = (int) (((col >> 16) & 0xFF) * lit), gg = (int) (((col >> 8) & 0xFF) * lit), bb = (int) ((col & 0xFF) * lit);
            quadRaw(vc, m, a, b, c, d, u0, u1, v0, v1, 0xFF000000 | (rr << 16) | (gg << 8) | bb);
        }

        private static void quadRaw(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float u0, float u1, float v0, float v1, int col) {
            v(vc, m, a, u0, v0, col);
            v(vc, m, b, u1, v0, col);
            v(vc, m, c, u1, v1, col);
            v(vc, m, d, u0, v1, col);
        }
    }

    /** A compact silhouette of light, with different directions for casting, weapons, speed and stealth. */
    static final class CombatSurge extends Effect {
        CombatSurge(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float partial) {
            float progress = t(partial);
            boolean contact = p.variant() == 4;
            float alpha = Mth.clamp(progress * (contact ? 24 : 8), 0, 1) * (1 - progress);
            if (alpha < 0.01f) return;
            float size = p.a();
            float power = p.b();
            Vec3 center = origin(partial);
            Vec3 facing = normal();
            int pattern = p.variant();
            Vec3 axis = pattern == 1 || contact ? facing : UP;
            Vec3[] plane = VfxMath.basis(axis);
            VertexConsumer energy = ctx.add(GWRenderTypes.BEAM);
            Matrix4f matrix = ctx.m();
            float reveal = 1 - (1 - progress) * (1 - progress);
            float radius = size * (0.29f + reveal * (contact ? 0.91f : 0.74f));
            Vec3 halo = center.add(axis.scale(pattern == 1 ? 0.48 : 0));
            int rim = argb(p.color(), alpha * (contact ? 0.68f : 0.51f));
            int core = argb(p.color2(), alpha * 0.50f);
            ring(energy, matrix, halo, plane[0], plane[1], radius * 0.89f, radius, 28,
                    argb(p.color2(), 0.03f), rim);
            if (power >= 0.91f && pattern != 3) {
                float second = radius * 0.68f;
                Vec3 elevated = halo.add(axis.scale(contact ? -0.13 : size * 0.22));
                ring(energy, matrix, elevated, plane[0], plane[1], second * 0.93f, second, 28,
                        argb(p.color(), 0.04f), core);
            }
            int rays = power > 1.6f ? 22 : contact ? 10 : 14;
            Vec3[] tips = new Vec3[rays / 2];
            for (int i = 0; i < rays; i++) {
                float phase = (float) (i * 2.399963 + progress * (pattern == 3 ? -1.1 : 1.7));
                Vec3 outward = plane[0].scale(Mth.cos(phase)).add(plane[1].scale(Mth.sin(phase)));
                Vec3 tangent = axis.cross(outward);
                float stagger = 0.68f + i % 7 * 0.065f;
                float height = size * reveal * (pattern == 2 ? 0.3f : contact ? 0.26f : 0.67f);
                Vec3 head = center.add(outward.scale(radius * stagger)).add(axis.scale(height * (i % 3 + 1) / 3));
                Vec3 tail = head.subtract(outward.scale(size * (0.15f + power * 0.07f)))
                        .subtract(axis.scale(height * 0.24)).subtract(tangent.scale(size * 0.13));
                int line = i % 3 == 0 ? core : rim;
                ribbon(energy, matrix, tail, head, size * 0.027f, size * 0.016f,
                        0, 1, argb(p.color(), 0.03f), line);
                if ((i & 1) == 0) tips[i / 2] = head;
            }
            VertexConsumer lights = ctx.add(GWRenderTypes.GLOW);
            for (int i = 0; i < tips.length; i++) {
                billboard(lights, matrix, tips[i], size * (0.07f + power * 0.02f), i * 0.76f, i % 3 == 0 ? core : rim);
            }
        }
    }

    /** The sea fiend raises a mantle of curved, tapering tentacles out of the summoning circle. */
    static final class SeaFiend extends Effect {
        private static final int SIDES = 7;
        private static final int SEGMENTS = 10;

        SeaFiend(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float partialTick) {
            float time = time(partialTick);
            float rise = Mth.clamp(time / 15, 0, 1) * Mth.clamp((life - time) / 17, 0, 1);
            if (rise <= 0.001f) return;
            Vec3 center = origin(partialTick);
            Vec3 facing = normal();
            double angle = Math.atan2(facing.z, facing.x);
            int count = p.variant() == 0 ? 9 : 5;
            float radius = p.a();
            float height = p.b();
            drawLimbs(ctx.solid(GWRenderTypes.ROCK), ctx.m(), center, angle, count, radius, height, rise, time, false);
            drawLimbs(ctx.add(GWRenderTypes.VEINS), ctx.m(), center, angle, count, radius, height, rise, time, true);
        }

        private void drawLimbs(VertexConsumer vertices, Matrix4f matrix, Vec3 center, double angle,
                               int count, float radius, float height, float rise, float time, boolean veins) {
            for (int limb = 0; limb < count; limb++) {
                double heading = angle + limb * Math.PI * 2 / count;
                Vec3 outward = new Vec3(Math.cos(heading), 0, Math.sin(heading));
                Vec3 sideways = outward.cross(UP);
                Vec3[] previous = null;
                for (int segment = 0; segment <= SEGMENTS; segment++) {
                    float u = segment / (float) SEGMENTS;
                    double bend = Mth.sin(time * 0.20f + limb * 1.26f + u * 5) * u * radius * 0.21;
                    double extension = radius * (0.14 + 0.71 * u * u);
                    double elevation = height * (Math.sin(u * Math.PI * 0.76) + u * 0.13) * rise;
                    Vec3 joint = center.add(outward.scale(extension)).add(sideways.scale(bend)).add(0, elevation, 0);
                    double thickness = radius * 0.19 * Math.pow(1 - u, 0.69) + 0.02;
                    Vec3[] ring = new Vec3[SIDES];
                    Vec3 up = outward.scale(-0.8 * (1 - u)).add(0, 0.27 + u * 0.73, 0).normalize();
                    for (int side = 0; side < SIDES; side++) {
                        double phase = side * Math.PI * 2 / SIDES;
                        ring[side] = joint.add(sideways.scale(Math.cos(phase) * thickness)).add(up.scale(Math.sin(phase) * thickness));
                    }
                    if (previous != null) {
                        for (int side = 0; side < SIDES; side++) {
                            int next = (side + 1) % SIDES;
                            if (veins && side != 1 && side != 4) continue;
                            int color = veins
                                    ? argb(p.color2(), rise * (0.37f + Mth.sin(time * 0.20f + u * 4) * 0.15f))
                                    : side == 1 || side == 2 ? 0xFF5D2D51 : p.color();
                            Spike.quadRaw(vertices, matrix, previous[side], previous[next], ring[next], ring[side],
                                    side / 3f, (side + 1) / 3f, (segment - 1) / 5f, segment / 5f, color);
                        }
                    }
                    previous = ring;
                }
            }
        }
    }

    // ===================================================================== TIME_DILATION
    /** Time dilation effect: slows game time with visual distortion overlay */
    static final class TimeDilation extends Effect {
        TimeDilation(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            // Apply time scale to local effects
            float timeScale = Math.max(0.01f, Math.min(1f, p.b()));
            // The actual time dilation is handled in ScreenFx
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float intensity = p.a() * (1 - t);
            if (intensity <= 0.01f) return;

            // Render vignette overlay
            float vignette = p.d() * intensity;
            if (vignette > 0.01f) {
                int w = Minecraft.getInstance().getWindow().getGuiScaledWidth();
                int h = Minecraft.getInstance().getWindow().getGuiScaledHeight();
                // Vignette is handled in ScreenFx overlay
            }
        }
    }

    // ===================================================================== CHROMATIC_ABERRATION
    /** Chromatic aberration: RGB channel separation post-process */
    static final class ChromaticAberration extends Effect {
        ChromaticAberration(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            // Apply chromatic aberration intensity
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            // Chromatic aberration is applied in ScreenFx render pass
        }
    }

    // ===================================================================== SCREEN_DISTORT
    /** Screen distortion: shockwave/ripple/warp effect */
    static final class ScreenDistort extends Effect {
        ScreenDistort(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            // Screen distortion is applied in ScreenFx render pass
        }
    }

    // ===================================================================== PARTICLE_TRAIL
    /** Particle trail: ribbon trail between two points with velocity inheritance */
    static final class ParticleTrail extends Effect {
        ParticleTrail(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            float g = grow(age);
            if (g <= 0) return;

            Vec3 from = origin(1);
            Vec3 to = from.add(dir);
            double len = dir.length();

            for (int i = 0; i < p.c(); i++) {
                float prog = (i + rand.nextFloat()) / p.c();
                Vec3 pos = from.add(dir.scale(prog * len * g));
                Vec3 perp = VfxMath.basis(dir.normalize())[0].scale((rand.nextFloat() - 0.5f) * p.a());
                VfxManager.spawn(level, VfxManager.options(p.variant(), p.color(), p.a() * 0.5f, 12),
                        pos.add(perp), new Vec3(0, 0.05, 0));
            }
        }

        float grow(float time) {
            return p.b() > 0 ? Mth.clamp(time / p.b(), 0, 1) : 1;
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float g = grow(time);
            float fade = 1 - t;
            if (g <= 0 || fade <= 0.01f) return;

            Vec3 from = origin(pt);
            Vec3 to = from.add(dir);
            double len = dir.length();

            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);

            // Render ribbon trail
            int segments = Math.max(1, (int) p.c());
            for (int i = 0; i < segments; i++) {
                float f0 = i / (float) segments;
                float f1 = (i + 1) / (float) segments;
                Vec3 p0 = from.add(dir.scale(f0 * len * g));
                Vec3 p1 = from.add(dir.scale(f1 * len * g));
                Vec3 basis = VfxMath.basis(dir.normalize())[0];
                float w = p.a() * (1 - f0 * 0.5f);
                ribbon(vc, m,
                        p0.add(basis.scale(-w)), p1.add(basis.scale(-w)),
                        0, 1, 0, 1, argb(p.color(), fade * 0.5f), argb(p.color(), fade * 0.5f));
                ribbon(vc, m,
                        p0.add(basis.scale(w)), p1.add(basis.scale(w)),
                        0, 1, 0, 1, argb(p.color(), fade * 0.5f), argb(p.color(), fade * 0.5f));
            }
        }
    }

    // ===================================================================== THREAD
    /** A thin line drawn taut between two points, or a sheaf of hair that bows and sways as it reaches. */
    static final class Strand extends Effect {
        final float phase;

        Strand(VfxPayload p, ClientLevel l) {
            super(p, l);
            phase = rand.nextFloat() * 10;
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float reach = p.b() > 0 ? easeOut(Mth.clamp(time / p.b(), 0, 1)) : 1;
            float alpha = Mth.clamp((1 - t) / 0.35f, 0, 1);
            double len = dir.length();
            if (alpha <= 0.003f || reach <= 0.01f || len < 0.05) return;
            Vec3 a = origin(pt);
            Vec3[] bs = VfxMath.basis(dir.scale(1 / len));
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);
            boolean hair = p.variant() == 1;
            int strands = hair ? 7 : 1;
            int segs = hair ? 18 : 6;
            float w = Math.max(0.01f, p.a());
            for (int s = 0; s < strands; s++) {
                double ang = s * 2.399 + phase;
                Vec3 side = bs[0].scale(Math.cos(ang)).add(bs[1].scale(Math.sin(ang)));
                Vec3 prev = a;
                float fPrev = 0;
                for (int i = 1; i <= segs; i++) {
                    float f = Math.min(i / (float) segs, reach);
                    double arch = Math.sin(f * Math.PI);
                    double off = hair ? arch * (0.22 + 0.07 * s) + Math.sin(time * 0.5 + s * 1.7 + f * 9) * 0.12 * arch : 0;
                    Vec3 q = a.add(dir.scale(f)).add(side.scale(off));
                    float wa = w * (hair ? 1.3f - fPrev * 0.9f : 1f), wb = w * (hair ? 1.3f - f * 0.9f : 1f);
                    ribbon(vc, m, prev, q, wa * 2.6f, wb * 2.6f, 0, 1, argb(p.color(), 0.4f * alpha), argb(p.color(), 0.4f * alpha));
                    ribbon(vc, m, prev, q, wa, wb, 0, 1, argb(p.color2(), 0.9f * alpha), argb(p.color2(), 0.9f * alpha));
                    prev = q;
                    fPrev = f;
                    if (f >= reach) break;
                }
            }
        }
    }

    // ===================================================================== MAGIC_CIRCLE_3D
    /** 3D Magic circle with rotating rings and animated runes */
    static final class MagicCircle3D extends Effect {
        private final float phase;

        MagicCircle3D(VfxPayload p, ClientLevel l) {
            super(p, l);
            phase = rand.nextFloat() * 360;
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 4 == 0 && p.d() > 0.5f) {
                Vec3 n = normal();
                Vec3 c = origin(1).add(n.scale(0.01));
                for (int ring = 0; ring < p.b(); ring++) {
                    float r = p.a() * (ring + 1) / p.b();
                    for (int i = 0; i < p.d() * 8; i++) {
                        double ang = Math.PI * 2 * i / (p.d() * 8) + age * 0.02 * (ring % 2 == 0 ? 1 : -1);
                        Vec3 pos = c.add(VfxMath.onArc(n, (float) Math.toDegrees(ang)).scale(r));
                        VfxManager.spawn(level, VfxManager.options(Vfx.P_RUNE, p.color2(), 0.1f, 20),
                                pos, n.scale(0.02));
                    }
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float env = envelope(t, 0.1f, 0.3f);
            if (env <= 0.01f) return;

            Vec3 n = normal();
            Vec3 c = origin(pt).add(n.scale(0.01));
            float baseR = p.a();
            float rings = Math.max(1, p.b());
            float rotSpeed = p.c();

            Matrix4f m = ctx.m();

            // Render each ring
            for (int ring = 0; ring < rings; ring++) {
                float r = baseR * (ring + 1) / rings;
                float ringPhase = phase + time * rotSpeed * (ring % 2 == 0 ? 1 : -1) * 5;
                float alpha = env * (1 - ring * 0.15f);
                int tex = Mth.clamp(p.variant(), 0, GWRenderTypes.CIRCLES.length - 1);

                VertexConsumer vc = ctx.add(GWRenderTypes.CIRCLES[tex]);
                Vec3[] e = rotated(n, ringPhase);
                quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), alpha * 0.6f));

                // Inner glow ring
                vc = ctx.add(GWRenderTypes.GLOW);
                quad(vc, m, c, e[0].scale(r * 1.15f), e[1].scale(r * 1.15f), argb(p.color2(), alpha * 0.25f));
            }

            // Central flare
            VertexConsumer vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, c, baseR * 0.3f, time * 0.02f, argb(p.color2(), env));
        }
    }

    // ===================================================================== REALITY_MARBLE
    /** Reality marble boundary expansion with fog and skybox transition */
    static final class RealityMarble extends Effect {
        RealityMarble(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 3 == 0) {
                Vec3 n = normal();
                float prog = easeOut(age / (float) p.b());
                float r = p.a() * prog;

                for (int i = 0; i < 8; i++) {
                    double ang = rand.nextDouble() * Math.PI * 2;
                    Vec3 pos = origin(1).add(Math.cos(ang) * r, rand.nextDouble() * 3, Math.sin(ang) * r);
                    Vec3 vel = new Vec3(Math.cos(ang) * 0.1, 0.05, Math.sin(ang) * 0.1);
                    level.addParticle(VfxManager.options(Vfx.P_SMOKE, p.color2(), 1.5f, 40), true,
                            pos.x, pos.y, pos.z, vel.x, vel.y, vel.z);
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float prog = easeOut(time / p.b());
            float r = p.a() * prog;
            float fogAlpha = p.c() * prog * (1 - t);
            if (fogAlpha <= 0.01f) return;

            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();

            // Expanding dome boundary
            VertexConsumer vc = ctx.add(GWRenderTypes.HEX);
            float alpha = fogAlpha * 0.5f;
            Dome.sphere(vc, m, c, r, time, p.color(), alpha, 8, 4, 0.01f, true);

            // Inner fog
            if (p.c() > 0.1f) {
                vc = ctx.add(GWRenderTypes.NOISE);
                Dome.sphere(vc, m, c, r * 0.98f, time * 0.5f, p.color2(), fogAlpha * 0.3f, 2, 1, -0.02f, true);
            }

            // Ground ring
            vc = ctx.add(GWRenderTypes.GLOW);
            Vec3[] e = rotated(UP, time * 10);
            ring(vc, m, c.add(0, 0.05, 0), e[0], e[1], r * 0.9f, r, 64,
                    argb(p.color2(), 0.4f * prog), argb(p.color(), 0.2f * prog));
        }
    }

    // ===================================================================== NP_CINEMATIC
    /** Noble Phantasm cinematic sequence with phases */
    static final class NPCinematic extends Effect {
        NPCinematic(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            int phase = (int) p.a();
            float t = t(1f);

            // Trigger screen effects based on phase
            if (phase == 0 && age == 0) {
                // Charge phase: time dilation, vignette
                if (p.c() > 0) ScreenFx.add(VfxKind.TIME_DILATION, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, p.a(), 0.3f, p.c(), p.d(), 0, 0, 0, -1, 0, "", 0, 0.3f, p.c(), p.d(), 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
            } else if (phase == 1 && age == 0) {
                // Name card: letterbox, freeze
                if (p.c() > 0) ScreenFx.add(VfxKind.CINEMATIC, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, 0, 0, 0, 0, 0, 0, p.duration(), -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
            } else if (phase == 2 && age == 0) {
                // Release: screen flash, shake
                if (p.d() > 0) ScreenFx.add(VfxKind.FLASH, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, 1.5f, 128, 0, 0, p.color(), 0, 20, -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
            } else if (phase == 3 && age == 0) {
                // Impact: hit pause, screen flash
            } else if (phase == 4 && age == 0) {
                // Aftermath: particles, fade
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            // NP cinematic is primarily screen effects
        }
    }

    // ===================================================================== COMBO_FINISHER
    /** Combo finisher: hit pause, screen flash, combo counter */
    static final class ComboFinisher extends Effect {
        ComboFinisher(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age == 0) {
                // Trigger hit pause
                if (p.d() > 0) {
                    ScreenFx.add(VfxKind.FLASH, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, p.c(), 64, 0, 0, 0xFFFFFF, 0, (int)(p.d() * 20), -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
                }
                if (p.a() >= 3) {
                    ScreenFx.add(VfxKind.SHAKE, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, 0.5f, 48, 0, 0, 0, 0, 10, -1, 0, "", 0, 0.5f, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float fade = 1 - t;
            if (fade <= 0.01f) return;

            // Combo number popup
            Vec3 c = origin(pt).add(0, 2, 0);
            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, c, 1.5f * fade, 0, argb(0xFFFFFF, fade));
        }
    }

    // ===================================================================== COUNTER_CLASH
    /** Counter clash: time stop moment, sparks, shockwave */
    static final class CounterClash extends Effect {
        CounterClash(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age == 0) {
                // Time stop effect
                if (p.c() > 0) {
                    ScreenFx.add(VfxKind.TIME_DILATION, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, 1, 0.05f, 0.8f, 0.5f, 0, 0, (int)(p.c() * 20), -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
                }
                // Screen flash
                if (p.d() > 0) {
                    ScreenFx.add(VfxKind.FLASH, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, p.d(), 128, 0, 0, p.color(), 0, 15, -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
                }
                // Shockwave
                Vfx.shockwave(level, pos, 8, p.color(), 20, true);
                // Sparks burst
                Vfx.burst(level, pos, Vfx.P_SPARK, 30, 2f, 0.2f, p.color(), 15);
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float fade = 1 - t;
            if (fade <= 0.01f) return;

            Vec3 c = origin(pt);
            Matrix4f m = ctx.m();

            // Expanding clash rings
            VertexConsumer vc = ctx.add(GWRenderTypes.SHOCKWAVE);
            Vec3[] e = rotated(UP, age * 5);
            float r = 2 + p.a() * 4 * t;
            quad(vc, m, c, e[0].scale(r), e[1].scale(r), argb(p.color(), fade * 0.8f));
            quad(vc, m, c.add(0, 0.02, 0), e[0].scale(r * 0.8f), e[1].scale(r * 0.8f), argb(p.color2(), fade * 0.4f));
        }
    }

    // ===================================================================== CRITICAL_HIT
    /** Critical hit: golden flash, damage number, screen shake */
    static final class CriticalHit extends Effect {
        CriticalHit(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age == 0) {
                // Golden flash
                if (p.c() > 0) {
                    ScreenFx.add(VfxKind.FLASH, new VfxPayload(0, pos.x, pos.y, pos.z, 0, 0, 0, p.c(), 96, 0, 0, 0xFFFFD700, 0, 20, -1, 0, "", 0, 0, 0, 0, 0, 0, 0.5f, 0.5f, 0, 0, 0, 0, 1f));
                }
                // Screen shake
                Vfx.shake(level, pos, 0.8f, 64, 15);
                // Number popup handled in ScreenFx
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float t = t(pt);
            float fade = (float) Math.pow(1 - t, 2);
            if (fade <= 0.01f) return;

            Vec3 c = origin(pt).add(0, 1.5, 0);
            Matrix4f m = ctx.m();

            // Golden spark burst
            VertexConsumer vc = ctx.add(GWRenderTypes.GLOW);
            billboard(vc, m, c, 2f * fade, 0, argb(0xFFFFD700, fade * 0.8f));
            billboard(vc, m, c, 1f * fade, 0, argb(0xFFFFFFFF, fade));

            // Rising golden particles
            vc = ctx.add(GWRenderTypes.FLARE);
            for (int i = 0; i < 8; i++) {
                float ang = (float) (i * Math.PI * 2 / 8 + age * 0.1);
                Vec3 p = c.add(Math.cos(ang) * 0.5f * fade, 0.5f * fade, Math.sin(ang) * 0.5f * fade);
                billboard(vc, m, p, 0.3f, 0, argb(0xFFFFD700, fade));
            }
        }
    }

    // ===================================================================== VOLUMETRIC_LIGHT
    /** Volumetric light shafts for divine beams */
    static final class VolumetricLight extends Effect {
        VolumetricLight(VfxPayload p, ClientLevel l) {
            super(p, l);
        }

        @Override
        void tick(ClientLevel level) {
            if (age % 2 == 0) {
                Vec3 from = origin(1);
                for (int i = 0; i < 4; i++) {
                    double prog = (i + rand.nextDouble()) / 4;
                    Vec3 pos = from.add(dir.scale(prog));
                    Vec3 perp = VfxMath.basis(dir.normalize())[0].scale((rand.nextDouble() - 0.5) * p.a());
                    VfxManager.spawn(level, VfxManager.options(Vfx.P_FLAME, p.color(), p.a() * 0.8f, 15),
                            pos.add(perp), new Vec3(0, 0.02, 0));
                }
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt), t = t(pt);
            float grow = p.b() > 0 ? Mth.clamp(time / p.b(), 0, 1) : 1;
            float fade = 1 - t;
            if (grow <= 0 || fade <= 0.01f) return;

            Vec3 from = origin(pt);
            Vec3 to = from.add(dir);
            double len = dir.length() * grow;

            Matrix4f m = ctx.m();
            VertexConsumer vc = ctx.add(GWRenderTypes.BEAM);

            // Render light shaft as a series of expanding quads
            int segments = 16;
            Vec3 axis = dir.normalize();
            Vec3[] basis = VfxMath.basis(axis);

            for (int i = 0; i < segments; i++) {
                float f0 = i / (float) segments;
                float f1 = (i + 1) / (float) segments;
                double d0 = len * f0;
                double d1 = len * f1;
                float w0 = p.a() * (1 + f0 * 0.5f);
                float w1 = p.a() * (1 + f1 * 0.5f);

                Vec3 c0 = from.add(axis.scale(d0));
                Vec3 c1 = from.add(axis.scale(d1));

                float alpha = fade * (1 - f0 * 0.3f) * 0.4f;
                int color = argb(p.color(), alpha);
                int color2 = argb(p.color2(), alpha * 0.5f);

                // Four sides of the light shaft
                for (int side = 0; side < 4; side++) {
                    Vec3 b0 = basis[side % 2].scale(side < 2 ? 1 : -1);
                    Vec3 b1 = basis[(side + 1) % 2].scale(side >= 2 ? 1 : -1);
                    Vec3 n = b0.add(b1).normalize();

                    ribbon(vc, m,
                            c0.add(n.scale(w0)).add(b0.scale(w0)).add(b1.scale(w0)),
                            c1.add(n.scale(w1)).add(b0.scale(w1)).add(b1.scale(w1)),
                            0, 1, 0, 1, color, color);
                }
            }

            // End flare
            vc = ctx.add(GWRenderTypes.FLARE);
            billboard(vc, m, to, p.a() * 2f, time * 0.01f, argb(p.color2(), fade));
        }
    }
}
