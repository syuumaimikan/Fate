package com.grailwar.client.vfx;

import com.grailwar.client.render.GWRenderTypes;
import com.grailwar.net.VfxPayload;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxMath;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import static com.grailwar.client.render.Draw.*;

final class FateScenes {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private FateScenes() {}

    /** Brief starry sky and pale flower field during Earthlight Starbow. */
    static final class AokoStarField extends Effects.Effect {
        AokoStarField(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float alpha = envelope(t(pt), 0.16f, 0.2f);
            if (alpha < 0.02f) return;
            double radius = p.a();
            if (cam.subtract(pos).horizontalDistance() < radius && cam.y < pos.y + radius * 0.8) {
                VertexConsumer sky = ctx.solid(GWRenderTypes.GLOW);
                int[] colors = {0xFF24456E, 0xFF172C56, 0xFF101C3E, 0xFF0C1532, 0xFF0B142E};
                for (int band = 0; band < 4; band++) for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                    double lo = band * Math.PI / 8, hi = (band + 1) * Math.PI / 8;
                    v(sky, ctx.m(), shell(radius, a, lo), 0.5f, 0.5f, colors[band]);
                    v(sky, ctx.m(), shell(radius, b, lo), 0.5f, 0.5f, colors[band]);
                    v(sky, ctx.m(), shell(radius, b, hi), 0.5f, 0.5f, colors[band + 1]);
                    v(sky, ctx.m(), shell(radius, a, hi), 0.5f, 0.5f, colors[band + 1]);
                }
                VertexConsumer stars = ctx.add(GWRenderTypes.GLOW);
                for (int i = 0; i < 140; i++) {
                    double angle = i * 2.399963;
                    double elevation = 0.06 + ((i * 37) % 97) / 97.0 * 1.43;
                    float size = 0.035f + (i % 5) * 0.012f;
                    float twinkle = 0.55f + 0.25f * Mth.sin(time * 0.12f + i);
                    billboard(stars, ctx.m(), shell(radius - 0.5, angle, elevation), size, 0,
                            argb(i % 7 == 0 ? 0xFF8EDBFF : 0xFFFFFFFF, alpha * twinkle));
                }
            }
            VertexConsumer flowers = ctx.add(GWRenderTypes.GLOW);
            for (int i = 0; i < 220; i++) {
                double angle = i * 2.399963;
                double distance = 1.5 + Math.sqrt((i + 0.5) / 220) * (Math.min(radius, 26) - 2);
                Vec3 flower = pos.add(Math.cos(angle) * distance, 0.07, Math.sin(angle) * distance);
                float width = 0.10f + (i % 3) * 0.025f;
                int white = argb(0xFFEAF8FF, alpha * 0.85f);
                fixedQuad(flowers, ctx.m(), flower.add(-width, 0, -width / 3), flower.add(width, 0, -width / 3),
                        flower.add(width, 0, width / 3), flower.add(-width, 0, width / 3), white);
                fixedQuad(flowers, ctx.m(), flower.add(-width / 3, 0.003, -width), flower.add(width / 3, 0.003, -width),
                        flower.add(width / 3, 0.003, width), flower.add(-width / 3, 0.003, width), white);
            }
        }

        private Vec3 shell(double radius, double angle, double elevation) {
            return pos.add(radius * Math.cos(elevation) * Math.cos(angle), radius * Math.sin(elevation),
                    radius * Math.cos(elevation) * Math.sin(angle));
        }
    }

    static final class Projection extends Effects.Effect {
        Projection(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float alpha = envelope(t(pt), 0.21f, 0.35f);
            if (alpha < 0.01f) return;
            Vec3 axis = normal();
            Vec3[] plane = VfxMath.basis(axis);
            Vec3 center = origin(pt);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            float time = time(pt);
            for (int i = 0; i < 12; i++) {
                double angle = i * Math.PI / 6 + time * 0.022;
                Vec3 radial = plane[0].scale(Math.cos(angle)).add(plane[1].scale(Math.sin(angle)));
                Vec3 side = axis.cross(radial);
                double length = p.a() * (0.65 + (i % 4) * 0.13);
                Vec3 first = center.add(radial.scale(0.22)).add(axis.scale(0.36));
                Vec3 last = center.add(radial.scale(length)).add(axis.scale(-length * 0.28));
                int line = argb(0xFF3EF590, alpha * 0.85f);
                ribbon(light, ctx.m(), first, last, 0.12f, 0.017f, 0, 1, line, argb(line, 0.12f));
                Vec3 previous = first;
                for (int j = 1; j <= 9; j++) {
                    float step = j / 9f;
                    double jitter = Math.sin(j * 8.9 + i * 2.2 + time * 0.66) * (0.15 + step * 0.22);
                    Vec3 next = first.lerp(last, step).add(side.scale(jitter)).add(UP.scale(jitter * 0.18));
                    int glow = argb(i % 3 == 0 ? 0xFFE5F8D7 : 0xFF7DF5DE, alpha * (1 - step * 0.7f));
                    ribbon(light, ctx.m(), previous, next, 0.038f, 0.026f, 0, 1, glow, glow);
                    previous = next;
                }
            }
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), center, 0.72f, 0, argb(0xFF82FFC4, alpha * 0.42f));
        }
    }

    /** The King's Army gathers beneath a blue sky on pale desert sand. */
    static final class IonioiField extends Effects.Effect {
        IonioiField(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float radius = p.a() * Math.min(easeOut(time / 18), Mth.clamp((life - time) / 18, 0, 1));
            if (radius < 1) return;
            boolean inside = cam.subtract(pos).horizontalDistance() < radius && cam.y < pos.y + 16;
            Matrix4f matrix = ctx.m();
            if (inside) {
                VertexConsumer sky = ctx.solid(GWRenderTypes.GLOW);
                int[] colors = {0xFFB8DCE8, 0xFF8EC6E4, 0xFF63A9DC, 0xFF428CCB, 0xFF2871B2};
                float shell = p.a() + 12;
                for (int band = 0; band < colors.length - 1; band++) {
                    for (int step = 0; step < 48; step++) {
                        double a = step * Math.PI / 24, b = (step + 1) * Math.PI / 24;
                        double e0 = -0.12 + band * 1.69 / 4, e1 = -0.12 + (band + 1) * 1.69 / 4;
                        v(sky, matrix, skyPoint(shell, a, e0), 0.5f, 0.5f, colors[band]);
                        v(sky, matrix, skyPoint(shell, b, e0), 0.5f, 0.5f, colors[band]);
                        v(sky, matrix, skyPoint(shell, b, e1), 0.5f, 0.5f, colors[band + 1]);
                        v(sky, matrix, skyPoint(shell, a, e1), 0.5f, 0.5f, colors[band + 1]);
                    }
                }
                for (int i = 0; i < 48; i++) {
                    double a = i * Math.PI / 24, b = (i + 1) * Math.PI / 24;
                    double height0 = 2.5 + Math.sin(a * 3) * 0.8 + Math.cos(a * 5) * 0.45;
                    double height1 = 2.5 + Math.sin(b * 3) * 0.8 + Math.cos(b * 5) * 0.45;
                    Vec3 p0 = pos.add(Math.cos(a) * shell * 0.92, -1, Math.sin(a) * shell * 0.92);
                    Vec3 p1 = pos.add(Math.cos(b) * shell * 0.92, -1, Math.sin(b) * shell * 0.92);
                    fixedQuad(sky, matrix, p0, p1, p1.add(0, height1, 0), p0.add(0, height0, 0), 0xFFE9C88E);
                }
            }
            VertexConsumer sand = ctx.solid(GWRenderTypes.GLOW);
            float fieldEdge = inside ? radius + 12 * Math.min(1, radius / p.a()) : radius;
            int tiles = (int) Math.ceil(fieldEdge / 2.2);
            for (int x = -tiles; x < tiles; x++) for (int z = -tiles; z < tiles; z++) {
                if (Math.hypot(x * 2.2 + 1.1, z * 2.2 + 1.1) > fieldEdge) continue;
                int shade = Mth.positiveModulo(x * 17 + z * 31, 9);
                int color = 0xFF000000 | ((222 + shade) << 16) | ((188 + shade) << 8) | (132 + shade);
                Vec3 tile = pos.add(x * 2.2, 0.04, z * 2.2);
                fixedQuad(sand, matrix, tile, tile.add(2.2, 0, 0), tile.add(2.2, 0, 2.2), tile.add(0, 0, 2.2), color);
            }
        }

        private Vec3 skyPoint(float radius, double angle, double elevation) {
            return pos.add(radius * Math.cos(elevation) * Math.cos(angle), radius * Math.sin(elevation),
                    radius * Math.cos(elevation) * Math.sin(angle));
        }
    }

    static final class SwordField extends Effects.Effect {
        private static final int SKY_SEGMENTS = 96, SKY_BANDS = 24;
        private final float radius;
        private final Blade[] blades = new Blade[216];
        private final int[][] skyColors = new int[SKY_BANDS + 1][SKY_SEGMENTS + 1];

        SwordField(VfxPayload payload, ClientLevel level) {
            super(payload, level);
            radius = p.a();
            for (int band = 0; band <= SKY_BANDS; band++) {
                for (int step = 0; step <= SKY_SEGMENTS; step++) {
                    skyColors[band][step] = skyColor(step % SKY_SEGMENTS, band);
                }
            }
            for (int i = 0; i < blades.length; i++) {
                double angle = i * 2.399963;
                double distance = 2.3 + Math.sqrt((i + 0.65) / blades.length) * (radius - 2.4);
                Vec3 feet = pos.add(Math.cos(angle) * distance, 0.055, Math.sin(angle) * distance);
                blades[i] = new Blade(feet, (float) angle, 1.0f + rand.nextFloat() * 1.05f, (rand.nextFloat() - 0.5f) * 0.55f);
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float open = easeOut(time / 11);
            float close = Mth.clamp((life - time) / 10, 0, 1);
            float limit = radius * Math.min(open, close);
            if (limit < 1) return;
            boolean inside = cam.subtract(pos).horizontalDistance() < limit && cam.y < pos.y + 14;
            if (inside && close > 0.12f) background(ctx, time);
            VertexConsumer earth = ctx.solid(GWRenderTypes.ROCK);
            int strips = inside ? 15 : 11;
            float fieldEdge = inside ? limit + 8 * open : limit;
            for (int i = -strips; i < strips; i++) {
                for (int j = -strips; j < strips; j++) {
                    double x = i * 2.2, z = j * 2.2;
                    if (Math.hypot(x + 1.1, z + 1.1) > fieldEdge) continue;
                    int shade = Mth.positiveModulo(i * 61 + j * 27, 24);
                    int color = 0xFF000000 | ((104 + shade) << 16) | ((58 + shade) << 8) | (37 + shade);
                    Vec3 a = pos.add(x, 0.035, z);
                    plate(earth, ctx.m(), a, a.add(2.2, 0, 0), a.add(2.2, 0, 2.2), a.add(0, 0, 2.2), color);
                }
            }
            VertexConsumer steel = ctx.solid(GWRenderTypes.GLOW);
            for (Blade blade : blades) {
                if (blade.feet.distanceToSqr(pos) > limit * limit) break;
                blade.draw(steel, ctx.m());
            }
            VertexConsumer edge = ctx.add(GWRenderTypes.BEAM);
            ring(edge, ctx.m(), pos.add(0, 0.13, 0), new Vec3(1, 0, 0), new Vec3(0, 0, 1),
                    limit - 0.27f, limit, 64, 0x09FF7E36, 0xA8F99552);
        }

        private void background(VfxManager.Ctx ctx, float time) {
            VertexConsumer sky = ctx.solid(GWRenderTypes.GLOW);
            float dome = radius + 9;
            for (int band = 0; band < SKY_BANDS; band++) {
                for (int step = 0; step < SKY_SEGMENTS; step++) {
                    double a = step * Math.PI * 2 / SKY_SEGMENTS;
                    double b = (step + 1) * Math.PI * 2 / SKY_SEGMENTS;
                    v(sky, ctx.m(), shell(dome, band, a), 0.5f, 0.5f, skyColors[band][step]);
                    v(sky, ctx.m(), shell(dome, band, b), 0.5f, 0.5f, skyColors[band][step + 1]);
                    v(sky, ctx.m(), shell(dome, band + 1, b), 0.5f, 0.5f, skyColors[band + 1][step + 1]);
                    v(sky, ctx.m(), shell(dome, band + 1, a), 0.5f, 0.5f, skyColors[band + 1][step]);
                }
            }
            for (int i = 0; i < 10; i++) {
                double angle = 0.27 + i * Math.PI * 2 / 10;
                Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = UP.cross(direction);
                Vec3 c = pos.add(direction.scale(radius - 1)).add(0, 3.2 + i % 3 * 0.65, 0);
                gear(sky, ctx.m(), c, side, time * (i % 2 == 0 ? 0.012 : -0.012), 7.0 + i % 3 * 1.15);
            }
        }

        private static int skyColor(int step, int band) {
            double u = step / (double) SKY_SEGMENTS;
            double v = band / (double) SKY_BANDS;
            double cloud = noise(u, v, 7, 5) * 0.55 + noise(u, v, 14, 11) * 0.30
                    + noise(u, v, 28, 19) * 0.15;
            double glow = Mth.clamp((cloud - 0.24) * 2.5, 0, 1);
            int r = Mth.clamp((int) (82 - 15 * v + glow * 160), 0, 255);
            int g = Mth.clamp((int) (43 - 10 * v + glow * 128), 0, 255);
            int b = Mth.clamp((int) (33 - 2 * v + glow * 81), 0, 255);
            return 0xFF000000 | r << 16 | g << 8 | b;
        }

        private static double noise(double u, double v, int columns, int rows) {
            double x = u * columns, y = v * rows;
            int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
            double fx = x - ix, fy = y - iy;
            fx = fx * fx * (3 - 2 * fx);
            fy = fy * fy * (3 - 2 * fy);
            double a = Mth.lerp(fx, noisePoint(ix % columns, iy), noisePoint((ix + 1) % columns, iy));
            double b = Mth.lerp(fx, noisePoint(ix % columns, iy + 1), noisePoint((ix + 1) % columns, iy + 1));
            return Mth.lerp(fy, a, b);
        }

        private static double noisePoint(int x, int y) {
            int hash = x * 374761393 + y * 668265263;
            hash = (hash ^ (hash >>> 13)) * 1274126177;
            return ((hash ^ (hash >>> 16)) & 65535) / 65535.0;
        }

        private Vec3 shell(float radius, int band, double angle) {
            double elevation = -0.26 + band * (Math.PI / 2 + 0.26) / SKY_BANDS;
            return pos.add(radius * Math.cos(elevation) * Math.cos(angle), radius * Math.sin(elevation),
                    radius * Math.cos(elevation) * Math.sin(angle));
        }

        private static void gear(VertexConsumer out, Matrix4f matrix, Vec3 c, Vec3 side, double rotation, double size) {
            int steel = 0xFF302B35;
            for (int i = 0; i < 48; i++) {
                double a = rotation + i * Math.PI / 24;
                double b = a + Math.PI / 24;
                Vec3 ra = side.scale(Math.cos(a)).add(UP.scale(Math.sin(a)));
                Vec3 rb = side.scale(Math.cos(b)).add(UP.scale(Math.sin(b)));
                double tooth = size * (i % 4 < 2 ? 1.06 : 0.86);
                fixedQuad(out, matrix, c.add(ra.scale(size * 0.69)), c.add(rb.scale(size * 0.69)),
                        c.add(rb.scale(tooth)), c.add(ra.scale(tooth)), steel);
                if (i % 8 == 0) {
                    fixedQuad(out, matrix, c.add(ra.scale(0.1)), c.add(rb.scale(0.1)),
                            c.add(rb.scale(size * 0.72)), c.add(ra.scale(size * 0.72)), steel);
                }
            }
        }

        private record Blade(Vec3 feet, float angle, float height, float tilt) {
            void draw(VertexConsumer out, Matrix4f m) {
                Vec3 right = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 back = new Vec3(-right.z, 0, right.x);
                Vec3 guard = feet.add(right.scale(tilt)).add(0, height * 0.81, 0);
                Vec3 mid = feet.lerp(guard, 0.45);
                fixedQuad(out, m, feet, mid.subtract(right.scale(0.10)), guard.subtract(right.scale(0.13)), guard, 0xFFB8A49C);
                fixedQuad(out, m, feet, guard, guard.add(right.scale(0.13)), mid.add(right.scale(0.10)), 0xFF796F75);
                quad(out, m, guard, right.scale(0.24), UP.scale(0.041), 0xFF594132, 0.5f, 0.5f, 0.5f, 0.5f);
                Vec3 hilt = guard.add(right.scale(tilt * 0.24)).add(0, 0.14, 0);
                quad(out, m, hilt, right.scale(0.042), UP.scale(0.13), 0xFF392C32, 0.5f, 0.5f, 0.5f, 0.5f);
                quad(out, m, hilt, back.scale(0.048), UP.scale(0.13), 0xFF473936, 0.5f, 0.5f, 0.5f, 0.5f);
            }
        }
    }

    /** A curved curtain and ceiling of portals behind the individually simulated weapons. */
    static final class VaultCanopy extends Effects.Effect {
        VaultCanopy(VfxPayload payload, ClientLevel level) { super(payload, level); }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            Vec3 axis = normal();
            Vec3 side = axis.cross(UP).normalize();
            if (side.lengthSqr() < 0.001) side = new Vec3(1, 0, 0);
            Vec3 center = origin(pt);
            VertexConsumer light = ctx.alpha(GWRenderTypes.GATE);
            Vec3 focus = center.add(axis.scale(18)).add(0, 1.5, 0);
            for (int row = 0; row < 8; row++) {
                for (int col = 0; col < 27; col++) {
                    double angle = -Math.PI * 0.5 + (col + 0.5 * (row % 2)) * Math.PI / 27;
                    double r = 14.0 + row * 0.22;
                    Vec3 gate = center.subtract(axis.scale(Math.cos(angle) * r))
                            .add(side.scale(Math.sin(angle) * r)).add(0, 2.6 + row * 1.7, 0);
                    portal(light, ctx.m(), gate, focus, time, row * 0.45f + (float) Math.abs(angle), 0.72f);
                }
            }
            for (int band = 1; band <= 4; band++) {
                for (int i = 0; i < 24; i++) {
                    double angle = i * Math.PI * 2 / 24 + band * 0.13;
                    double r = band * 2.9;
                    Vec3 gate = center.add(side.scale(Math.cos(angle) * r))
                            .add(axis.scale(Math.sin(angle) * r)).add(0, 15.2 + band * 0.32, 0);
                    portal(light, ctx.m(), gate, focus, time, band * 0.65f, 0.68f);
                }
            }
        }

        private void portal(VertexConsumer light, Matrix4f matrix, Vec3 gate, Vec3 focus,
                            float time, float delay, float size) {
            float open = easeOut((time - delay) / 6);
            float fade = Mth.clamp((life - time) / 8, 0, 1) * open;
            if (fade <= 0.01f) return;
            Vec3[] basis = VfxMath.basis(focus.subtract(gate).normalize());
            quad(light, matrix, gate, basis[0].scale(size * open), basis[1].scale(size * open),
                    argb(0xFFFFB72D, fade * 0.88f));
        }
    }

    static final class VaultStorm extends Effects.Effect {
        private final int count;
        private final double[][] offsets;

        VaultStorm(VfxPayload payload, ClientLevel level) {
            super(payload, level);
            count = Mth.clamp((int) p.b(), 6, 120);
            offsets = new double[count][4];
            for (double[] offset : offsets) {
                offset[0] = rand.nextDouble() * 2 - 1;
                offset[1] = rand.nextDouble() * 2 - 1;
                offset[2] = rand.nextDouble();
                offset[3] = rand.nextDouble();
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            Vec3 axis = normal();
            Vec3 side = axis.cross(UP).normalize();
            Vec3 vertical = side.cross(axis);
            float age = time(pt);
            VertexConsumer rays = ctx.add(GWRenderTypes.BEAM);
            for (double[] offset : offsets) {
                double local = age - offset[3] * (life - 13);
                if (local < 0 || local > 13) continue;
                Vec3 gate = pos.add(side.scale(offset[0] * p.a()))
                        .add(vertical.scale(offset[1] * p.a() * 0.68)).add(axis.scale(offset[2] * -6));
                Vec3 line = dir.add(side.scale(-offset[0] * p.a() * 0.37))
                        .add(vertical.scale(-offset[1] * p.a() * 0.68));
                float ratio = (float) (local / 13);
                float glow = envelope(ratio, 0.12f, 0.22f);
                Vec3 leading = gate.add(line.scale(ratio));
                Vec3 tail = gate.add(line.scale(Math.max(0, ratio - 0.18)));
                int lead = argb(p.color2(), glow);
                ribbon(rays, ctx.m(), tail, leading, 0.04f, 0.15f, 0, 1, argb(p.color(), glow * 0.15f), lead);
                Vec3 tip = leading.add(axis.scale(0.50));
                ribbon(rays, ctx.m(), leading, tip, 0.17f, 0.035f, 0, 1, lead, lead);
                Vec3 guard = leading.subtract(axis.scale(0.18));
                ribbon(rays, ctx.m(), guard.subtract(side.scale(0.23)), guard.add(side.scale(0.23)),
                        0.045f, 0.045f, 0, 1, lead, lead);
            }
        }
    }

    static final class PloyFlock extends Effects.Effect {
        PloyFlock(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float sweep = easeOut(t(pt));
            Vec3 center = origin(pt);
            VertexConsumer birds = ctx.solid(GWRenderTypes.GLOW);
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12 + time * (i % 2 == 0 ? 0.048 : -0.026);
                Vec3 direction = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 forward = UP.cross(direction);
                double radius = (p.a() * sweep + 0.6) * (0.68 + i % 3 * 0.15);
                Vec3 body = center.add(direction.scale(radius)).add(0, 1.1 + (i % 5) * 0.36 + sweep, 0);
                Vec3 head = body.add(forward.scale(0.23));
                Vec3 tail = body.subtract(forward.scale(0.27));
                double flap = Math.sin(time * 0.97 + i) * 0.22;
                for (int sign : new int[] {-1, 1}) {
                    Vec3 wing = body.add(direction.scale(sign * 0.44)).add(0, flap, 0);
                    fixedQuad(birds, ctx.m(), head, body.add(direction.scale(sign * 0.23)), wing, tail, p.color());
                }
            }
        }
    }

    static final class PloyEgg extends Effects.Effect {
        PloyEgg(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            VertexConsumer egg = ctx.solid(GWRenderTypes.GLOW);
            Vec3 c = origin(pt);
            float radius = p.a();
            final int sides = 14;
            for (int band = 0; band < 10; band++) {
                int color = band == 3 || band == 6 ? p.color() : p.color2();
                for (int i = 0; i < sides; i++) {
                    double angle = i * Math.PI * 2 / sides;
                    double next = angle + Math.PI * 2 / sides;
                    fixedQuad(egg, ctx.m(), surface(c, radius, band, angle), surface(c, radius, band, next),
                            surface(c, radius, band + 1, next), surface(c, radius, band + 1, angle), color);
                }
            }
            billboard(ctx.add(GWRenderTypes.GLOW), ctx.m(), c, 1.1f, 0, 0x23FFE2A5);
        }

        private static Vec3 surface(Vec3 center, float radius, int band, double angle) {
            double lift = (band - 5) * Math.PI / 10;
            double width = radius * Math.cos(lift) * (0.75 - 0.18 * Math.sin(lift));
            return center.add(Math.cos(angle) * width, radius * Math.sin(lift), Math.sin(angle) * width);
        }
    }

    static final class RoseHound extends Effects.Effect {
        RoseHound(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void tick(ClientLevel level) {
            if (age < 4 || age > life - 10 || age % 4 != 0) return;
            double s = scale();
            int puffs = (int) Math.round(8 * Math.min(5, s * s));
            for (int i = 0; i < puffs; i++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                double distance = Math.sqrt(rand.nextDouble()) * p.a() * 0.92;
                Vec3 puff = pos.add(Math.cos(angle) * distance, 0.5 + rand.nextDouble() * 2.4 * s,
                        Math.sin(angle) * distance);
                VfxManager.spawn(level, VfxManager.options(Vfx.P_SMOKE, 0x7AC8BFCB, (float) (1.45f * Math.min(3, s)), 36),
                        puff, new Vec3(Math.cos(angle) * 0.055, 0.019, Math.sin(angle) * 0.055));
            }
        }

        /** c: how many times the hound's own size it stands, so the Wandersnatch can loom out of a city's worth of fog. */
        private double scale() {
            return p.c() > 0 ? p.c() : 1;
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float fade = envelope(t(pt), 0.17f, 0.24f);
            Vec3 c = origin(pt);
            double s = scale();
            if (time >= 12 && time <= life - 12) {
                Vec3 sideways = UP.cross(normal()).normalize();
                Vec3 front = normal().scale(-0.13 * s);
                double rise = easeOut((time - 12) / 26) * Math.min(1, (life - time - 12) / 13);
                Vec3 foot = c.add(0, 1 * s, 0);
                Vec3 neck = c.add(0, (6.8 * rise + 0.8) * s, 0);
                VertexConsumer shadow = ctx.solid(GWRenderTypes.GLOW);
                Vec3 center = foot.lerp(neck, 0.46);
                quad(shadow, ctx.m(), center, sideways.scale(1.65 * s), UP.scale(neck.y - center.y),
                        p.color(), 0.5f, 0.5f, 0.5f, 0.5f);
                quad(shadow, ctx.m(), center, front.scale(8.3), UP.scale(neck.y - center.y),
                        0xFF231F2A, 0.5f, 0.5f, 0.5f, 0.5f);
                for (int sign : new int[] {-1, 1}) {
                    Vec3 side = sideways.scale(sign * s);
                    Vec3 shoulder = neck.add(side.scale(2.15)).add(0, -1.5 * s, 0);
                    Vec3 ridge = neck.add(side.scale(5.2 * rise)).add(front.scale(3.1)).add(0, -2.25 * s, 0);
                    Vec3 end = foot.add(side.scale(6.2)).add(front.scale(4.2));
                    fixedQuad(shadow, ctx.m(), foot, neck.add(side.scale(0.72)), shoulder, end, p.color());
                    fixedQuad(shadow, ctx.m(), foot.add(side.scale(2.3)), shoulder, ridge, end, 0xFF27222D);
                    fixedQuad(shadow, ctx.m(), foot.add(side.scale(1.2)).subtract(front.scale(5)), shoulder,
                            ridge.subtract(front.scale(8.8)), end.subtract(front.scale(8.1)), 0xFF1F1C25);
                    fixedQuad(shadow, ctx.m(), neck, neck.add(side.scale(1.35)).add(0, 0.9 * s, 0),
                            neck.add(side.scale(1.7)).add(0, 2.2 * rise * s, 0), neck.add(side.scale(0.65)).add(0, 1.61 * rise * s, 0), p.color());
                }
                quad(shadow, ctx.m(), neck.add(0, 0.36 * s, 0), sideways.scale(1.3 * s), UP.scale(0.57 * s),
                        p.color(), 0.5f, 0.5f, 0.5f, 0.5f);
                VertexConsumer eyes = ctx.add(GWRenderTypes.GLOW);
                for (int sign : new int[] {-1, 1}) {
                    Vec3 eye = neck.add(sideways.scale(sign * 0.57 * s)).add(front).add(0, 0.59 * s, 0);
                    billboard(eyes, ctx.m(), eye, (float) (0.36f * s), 0, argb(p.color2(), fade));
                }
            }
            VertexConsumer mist = ctx.add(GWRenderTypes.GLOW);
            for (int i = 0; i < 23; i++) {
                double angle = i * 2.399963 + time * 0.023 * (i % 2 == 0 ? 1 : -1);
                double spread = p.a() * (0.29 + (i % 7) * 0.12);
                Vec3 puff = c.add(Math.cos(angle) * spread, 0.5 + (i % 4) * 0.83 * s, Math.sin(angle) * spread);
                billboard(mist, ctx.m(), puff, (float) ((1.8f + i % 3 * 0.71f) * s), i * 0.41f, argb(0xFFC2BBC8, fade * 0.19f));
                if (i % 3 == 0 && time > 38) {
                    billboard(mist, ctx.m(), puff.add(0, 1.0 * s, 0), (float) (0.33f * s), time * 0.13f, argb(p.color2(), fade * 0.85f));
                }
            }
        }
    }

    static final class GrandIllusion extends Effects.Effect {
        private static final int[] CONFETTI = {0xFFFF88BF, 0xFFEFCA82, 0xFF8AE1CB, 0xFFC29DF8};

        GrandIllusion(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void tick(ClientLevel level) {
            if (age < 14 || age > 64 || age % 3 != 0) return;
            for (int i = 0; i < 8; i++) {
                double angle = rand.nextDouble() * Math.PI * 2;
                double range = p.a() * Math.sqrt(rand.nextDouble()) * 0.88;
                Vec3 high = pos.add(Math.cos(angle) * range, 7 + rand.nextDouble() * 5, Math.sin(angle) * range);
                VfxManager.spawn(level, VfxManager.options(Vfx.P_PETAL, CONFETTI[i % CONFETTI.length], 0.25f, 34),
                        high, new Vec3(0.025, -0.19 - rand.nextDouble() * 0.12, 0.028));
            }
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float emergence = easeOut((time - 8) / 22);
            float alpha = envelope(t(pt), 0.2f, 0.33f) * emergence;
            if (alpha < 0.015f) return;
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            for (int i = 0; i < 8; i++) {
                double angle = i * Math.PI / 4 + time * 0.016;
                Vec3 axis = new Vec3(Math.cos(angle), 0, Math.sin(angle));
                Vec3 side = UP.cross(axis);
                double distance = p.a() * (0.64 + (i % 3) * 0.07);
                Vec3 base = pos.add(axis.scale(distance)).add(0, (i % 2 == 0 ? 3.5 : 7.1) * emergence, 0);
                double height = (5.6 + (i % 3) * 2.5) * emergence * (i % 2 == 0 ? 1 : -1);
                Vec3 top = base.add(0, height, 0).add(side.scale(Math.sin(time * 0.058 + i) * 3.2));
                Vec3 near = side.scale(2.0 + i % 3);
                Vec3 far = axis.scale(1.3);
                Vec3 a = base.add(near), b = base.subtract(near),
                        c = top.subtract(near.scale(0.84)), d = top.add(near.scale(0.84));
                int face = argb(CONFETTI[i % CONFETTI.length], alpha * 0.18f);
                fixedQuad(light, ctx.m(), a, b, c, d, face);
                fixedQuad(light, ctx.m(), b, b.add(far), c.add(far), c, argb(p.color2(), alpha * 0.22f));
                int edge = argb(p.color2(), alpha * 0.85f);
                Vec3 spire = top.add(0, height * 0.35, 0);
                ribbon(light, ctx.m(), a, d, 0.12f, 0.10f, 0, 1, edge, edge);
                ribbon(light, ctx.m(), b, c, 0.12f, 0.10f, 0, 1, edge, edge);
                ribbon(light, ctx.m(), c, spire, 0.10f, 0.05f, 0, 1, edge, edge);
                ribbon(light, ctx.m(), d, spire, 0.10f, 0.05f, 0, 1, edge, edge);
                for (int row = 1; row < 4; row++) {
                    double fraction = row / 4.0;
                    Vec3 left = b.lerp(c, fraction), right = a.lerp(d, fraction);
                    ribbon(light, ctx.m(), left, right, 0.09f, 0.09f, 0, 1, edge, edge);
                }
            }
        }
    }

    private static void fixedQuad(VertexConsumer out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        v(out, matrix, a, 0.5f, 0.5f, color);
        v(out, matrix, b, 0.5f, 0.5f, color);
        v(out, matrix, c, 0.5f, 0.5f, color);
        v(out, matrix, d, 0.5f, 0.5f, color);
    }

    /** A floating terraced citadel rises above the field and casts a shadow beneath it. */
    static final class HangingGardens extends Effects.Effect {
        HangingGardens(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float pt) {
            float time = time(pt);
            float ascend = easeOut(time / 29) * Mth.clamp((life - time) / 17, 0, 1);
            if (ascend < 0.04f) return;
            double width = p.a() * (0.77 + 0.23 * ascend);
            Vec3 garden = origin(pt).add(0, p.b() * ascend + Mth.sin(time * 0.05f) * 0.24, 0);
            Vec3 forward = normal();
            Vec3 side = UP.cross(forward).normalize();
            Matrix4f m = ctx.m();
            VertexConsumer wall = ctx.solid(GWRenderTypes.ROCK);
            platform(wall, m, garden, side, forward, width * 0.53, width * 0.13, -width * 0.67,
                    0xFF595044, 0xFF29263B);
            platform(wall, m, garden.subtract(0, width * 0.67, 0), side, forward, width * 0.13, width * 0.024,
                    -width * 0.55, 0xFF87704B, 0xFF454047);
            for (int tier = 0; tier < 4; tier++) {
                double span = width * (0.67 - tier * 0.12);
                Vec3 court = garden.add(0, tier * width * 0.11, 0);
                platform(wall, m, court, side, forward, span, span * 0.93, width * 0.11, 0xFF76664F, 0xFF615749);
                platform(wall, m, court.add(0, width * 0.11, 0), side, forward, span * 0.95, span * 0.89,
                        width * 0.024, 0xFF708052, 0xFF36523A);
            }
            for (int sign : new int[] {-1, 1}) {
                for (int rib = 0; rib < 4; rib++) {
                    double spread = width * (0.48 + rib * 0.25);
                    Vec3 spine = garden.add(side.scale(sign * spread)).subtract(forward.scale(rib * width * 0.105));
                    Vec3 top = spine.add(side.scale(sign * width * (0.19 + rib * 0.105))).add(0, width * (0.54 + rib * 0.15), 0);
                    Vec3 inner = spine.subtract(side.scale(sign * width * 0.16)).add(0, width * 0.14, 0);
                    Vec3 point = spine.subtract(side.scale(sign * width * 0.045)).subtract(0, width * (0.57 + rib * 0.055), 0);
                    Vec3 depth = forward.scale(width * 0.15);
                    plate(wall, m, point.add(depth), inner.add(depth), top.add(depth), spine.add(depth), 0xFFD1AC6C);
                    plate(wall, m, top, inner, point, spine, 0xFF736145);
                    plate(wall, m, top.add(depth), top, spine, spine.add(depth), 0xFFB3975F);
                    plate(wall, m, spine.add(depth), spine, point, point.add(depth), 0xFF80664B);
                }
                Vec3 pennant = garden.add(side.scale(sign * width * 1.06)).add(forward.scale(width * 0.21)).add(0, width * 0.42, 0);
                Vec3 edge = side.scale(width * 0.18);
                Vec3 split = pennant.subtract(0, width * 0.86, 0);
                plate(wall, m, pennant.subtract(edge), pennant.add(edge), split.add(edge), split.subtract(edge), 0xFF58344F);
                plate(wall, m, split.subtract(edge), split.add(edge), split.subtract(0, width * 0.19, 0),
                        split.subtract(0, width * 0.19, 0), 0xFF382940);
                Vec3 emblem = pennant.subtract(0, width * 0.34, 0).add(forward.scale(0.032));
                Vec3 arms = side.scale(width * 0.085);
                plate(wall, m, emblem.add(0, width * 0.23, 0), emblem.add(arms), emblem.subtract(0, width * 0.23, 0),
                        emblem.subtract(arms), 0xFFA070B1);
            }
            for (int chunk = 0; chunk < 8; chunk++) {
                double a = chunk * Math.PI * 0.25 + time * 0.021;
                Vec3 debris = garden.add(side.scale(Math.cos(a) * width * (0.39 + chunk % 3 * 0.15)))
                        .add(forward.scale(Math.sin(a) * width * 0.55))
                        .subtract(0, width * (1.06 + chunk % 4 * 0.11), 0);
                float bit = 0.13f + chunk % 4 * 0.11f;
                platform(wall, m, debris, side, forward, bit, bit * 0.66, bit * 1.14, 0xFF494158, 0xFF7B696C);
            }
            // Eleven black coffin-shaped artillery platforms circle the citadel.
            for (int i = 0; i < 11; i++) {
                double angle = i * Math.PI * 2 / 11;
                Vec3 radial = side.scale(Math.cos(angle)).add(forward.scale(Math.sin(angle)));
                Vec3 tangent = UP.cross(radial);
                Vec3 mid = garden.add(radial.scale(width * 0.73)).subtract(0, 2.2 * ascend, 0);
                Vec3 top = mid.add(0, 1.25 * ascend, 0);
                Vec3 bottom = mid.subtract(0, 1.25 * ascend, 0);
                Vec3 edge = tangent.scale(0.55 * ascend);
                plate(wall, m, top.subtract(edge), top.add(edge), bottom.add(edge), bottom.subtract(edge), 0xFF211827);
                Vec3 stripe = tangent.scale(0.06 * ascend);
                plate(wall, m, top.subtract(stripe).add(radial.scale(0.02)), top.add(stripe).add(radial.scale(0.02)),
                        bottom.add(stripe).add(radial.scale(0.02)), bottom.subtract(stripe).add(radial.scale(0.02)), 0xFF916AA7);
            }
            VertexConsumer ward = ctx.add(GWRenderTypes.BEAM);
            float charge = Mth.clamp((time - 31) / 17, 0, 1) * Mth.clamp((74 - time) / 9, 0, 1);
            Vec3 focus = garden.subtract(0, width * 0.84, 0);
            ring(ward, m, focus, side, forward, (float) width * 0.41f, (float) width * 0.67f, 38,
                    argb(0xFF6750E4, 0.12f * charge), argb(0xFF9F72FF, charge * 0.89f));
            for (int i = -1; i <= 1; i++) {
                Vec3 at = garden.subtract(0, width * 0.49, 0).add(side.scale(i * width * 0.42));
                ribbon(ward, m, at, focus, 0.16f, 0.045f,
                        0, 1, argb(0xFFE097F5, charge * 0.64f), argb(0xFF9F7CF7, charge * 0.83f));
            }
            billboard(ctx.add(GWRenderTypes.FLARE), m, focus, (float) width * 0.71f, time * 0.18f,
                    argb(0xFFE0C5FF, charge * 0.81f));
        }

        private static void platform(VertexConsumer out, Matrix4f m, Vec3 center, Vec3 side, Vec3 front,
                                     double low, double high, double height, int wall, int floor) {
            Vec3[] lower = new Vec3[4];
            Vec3[] upper = new Vec3[4];
            for (int i = 0; i < 4; i++) {
                Vec3 corner = side.scale(i < 2 ? -1 : 1).add(front.scale(i == 0 || i == 3 ? -1 : 1));
                lower[i] = center.add(corner.scale(low));
                upper[i] = center.add(corner.scale(high)).add(0, height, 0);
            }
            for (int i = 0; i < 4; i++) {
                int next = (i + 1) % 4;
                plate(out, m, lower[i], lower[next], upper[next], upper[i], wall);
            }
            plate(out, m, upper[3], upper[2], upper[1], upper[0], floor);
        }
    }

    /** White walls and towers rise in front of the shield, with a luminous gate at their center. */
    static final class CamelotGate extends Effects.Effect {
        CamelotGate(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float partialTick) {
            float time = time(partialTick);
            float rise = easeOut(time / 14) * Mth.clamp((life - time) / 14, 0, 1);
            if (rise <= 0.01f) return;
            Vec3 face = normal();
            Vec3 right = UP.cross(face).normalize();
            Vec3 base = origin(partialTick).subtract(0, (1 - rise) * 8, 0);
            VertexConsumer stone = ctx.solid(GWRenderTypes.ROCK);
            Matrix4f matrix = ctx.m();
            for (int side : new int[] {-1, 1}) {
                Vec3 wing = base.add(right.scale(side * 4.2));
                block(stone, matrix, wing, right, face, 2.0, 0.85, 4.5, 0xFFE1E3DF);
                Vec3 tower = base.add(right.scale(side * 7.0));
                block(stone, matrix, tower, right, face, 0.95, 1.05, 7.0, 0xFFF1EFE2);
                for (int crown = -1; crown <= 1; crown++) {
                    Vec3 battlement = tower.add(right.scale(crown * 0.68)).add(0, 7, 0);
                    block(stone, matrix, battlement, right, face, 0.23, 1.05, 0.65, 0xFFF3ECD9);
                }
            }
            Vec3 arch = base.add(0, 4.5, 0);
            block(stone, matrix, arch, right, face, 2.3, 0.85, 0.85, 0xFFEAE6D8);
            VertexConsumer light = ctx.add(GWRenderTypes.BEAM);
            Vec3 center = base.add(0, 2.2, 0).add(face.scale(0.92));
            ring(light, matrix, center, right, UP, 1.65f, 1.83f, 36, 0x28F2E0A3, 0xB8FFF5D0);
            ribbon(light, matrix, center.subtract(UP.scale(2)), center.add(UP.scale(2)), 0.04f, 0.04f,
                    0, 1, 0x80C6E4FF, 0xC8FFF5DC);
        }

        private static void block(VertexConsumer out, Matrix4f matrix, Vec3 c, Vec3 right, Vec3 face,
                                  double w, double depth, double height, int color) {
            Vec3 a = c.subtract(right.scale(w)).subtract(face.scale(depth));
            Vec3 b = c.add(right.scale(w)).subtract(face.scale(depth));
            Vec3 d = c.subtract(right.scale(w)).add(face.scale(depth));
            Vec3 e = c.add(right.scale(w)).add(face.scale(depth));
            Vec3 up = UP.scale(height);
            plate(out, matrix, a, b, b.add(up), a.add(up), color);
            plate(out, matrix, e, d, d.add(up), e.add(up), color);
            plate(out, matrix, d, a, a.add(up), d.add(up), color);
            plate(out, matrix, b, e, e.add(up), b.add(up), color);
            plate(out, matrix, a.add(up), b.add(up), e.add(up), d.add(up), color);
        }
    }

    static final class GoldenTheater extends Effects.Effect {
        GoldenTheater(VfxPayload payload, ClientLevel level) {
            super(payload, level);
        }

        @Override
        void render(VfxManager.Ctx ctx, float partialTick) {
            float time = time(partialTick);
            float open = easeOut(time / 18) * Mth.clamp((life - time) / 18, 0, 1);
            if (open < 0.01f) return;
            Vec3 center = origin(partialTick);
            VertexConsumer stone = ctx.solid(GWRenderTypes.ROCK);
            Matrix4f matrix = ctx.m();
            float radius = p.a() * open;
            for (int segment = 0; segment < 36; segment++) {
                double a = segment * Math.PI * 2 / 36;
                double b = (segment + 1) * Math.PI * 2 / 36;
                Vec3 va = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 vb = new Vec3(Math.cos(b), 0, Math.sin(b));
                Vec3 middle = center.add(0, 0.035, 0);
                plate(stone, matrix, middle, center.add(va.scale(radius * 0.70)).add(0, 0.035, 0),
                        center.add(vb.scale(radius * 0.70)).add(0, 0.035, 0), middle,
                        segment % 2 == 0 ? 0xFF8C2924 : 0xFF9E3228);
                for (int tier = 0; tier < 3; tier++) {
                    double inner = radius * (0.70 + tier * 0.10);
                    double outer = inner + radius * 0.10;
                    double y = 0.06 + tier * 0.32;
                    plate(stone, matrix, center.add(va.scale(inner)).add(0,y,0),
                            center.add(vb.scale(inner)).add(0,y,0), center.add(vb.scale(outer)).add(0,y,0),
                            center.add(va.scale(outer)).add(0,y,0), tier % 2 == 0 ? 0xFFAC804B : 0xFFDAAD63);
                }
                if (segment % 3 != 0) continue;
                Vec3 column = center.add(va.scale(radius * 0.95));
                Vec3 side = new Vec3(-va.z, 0, va.x);
                CamelotGate.block(stone, matrix, column, side, va, 0.27, 0.27, 4.6 * open, 0xFFF1DAAB);
                CamelotGate.block(stone, matrix, column.add(0, 4.6 * open, 0), side, va, 0.47, 0.43, 0.26, 0xFFE6B451);
                double nextAngle = (segment + 3) * Math.PI * 2 / 36;
                Vec3 next = center.add(Math.cos(nextAngle) * radius * 0.95, 0, Math.sin(nextAngle) * radius * 0.95);
                Vec3 lintel = column.lerp(next, 0.5).add(0, 4.78 * open, 0);
                Vec3 along = next.subtract(column).normalize();
                CamelotGate.block(stone, matrix, lintel, along, va, column.distanceTo(next) * 0.5, 0.15 * open, 0.24 * open, 0xFFDDAC52);
                Vec3 banner = column.lerp(next, 0.5).add(0, 4.7 * open, 0);
                Vec3 across = next.subtract(column).normalize().scale(0.48 * open);
                Vec3 bottom = banner.subtract(0, 1.5 * open, 0);
                plate(stone, matrix, banner.subtract(across), banner.add(across), bottom.add(across), bottom.subtract(across), 0xFF8B1822);
                Vec3 trim = across.scale(0.16);
                plate(stone, matrix, banner.subtract(trim), banner.add(trim), bottom.add(trim), bottom.subtract(trim), 0xFFDEAD4B);
            }
            VertexConsumer glow = ctx.add(GWRenderTypes.BEAM);
            ring(glow, matrix, center.add(0, 0.09, 0), new Vec3(1,0,0), new Vec3(0,0,1),
                    radius * 0.68f, radius * 0.71f, 48, 0x20FFD36A, 0xB0FFE6A8);
        }
    }

    private static void plate(VertexConsumer out, Matrix4f matrix, Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        v(out, matrix, a, 0, 0, color);
        v(out, matrix, b, 1, 0, color);
        v(out, matrix, c, 1, 1, color);
        v(out, matrix, d, 0, 1, color);
    }
}
