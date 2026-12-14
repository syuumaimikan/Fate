package com.grailwar.entity.servant;

import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Beat-by-beat staging after the game's Noble Phantasm animations for the heroes whose own code does not already
 * stage them (Karna, EMIYA, Gilgamesh, Arthur and Richard follow the FatePhantasms look in their own classes, and a
 * few blade and beam phantasms get their release from {@link CombatSurges}). Ticks line up with each hero's own
 * {@code np} action so the beats land on its charge, release and hit. Heroes who never appeared in that game
 * (Tsukihime, Mahoyo, Kara no Kyoukai, Strange Fake, Samurai Remnant) are staged in the same grammar from their
 * own works' signature moves.
 */
final class NpChoreography {
    private NpChoreography() {}

    private static final int WHITE = 0xFFFFFFFF;

    static void tick(ServantEntity a, ServantAction action, int t) {
        if (!action.name.equals("np")) return;
        Level l = a.level();
        switch (a.servantType()) {
            case MEDEA -> {
                // a ring of magic circles opens above the foe and rains violet light before the dagger strikes
                if (t == 4) for (int i = 0; i < 3; i++) {
                    Vec3 c = feet(a).add(Math.cos(i * 2.094) * 2.4, 7.5, Math.sin(i * 2.094) * 2.4);
                    Vfx.of(VfxKind.CIRCLE, c).dir(new Vec3(0, -1, 0)).a(2.1f).b(4).d(4).colors(0xFFBD36BC, 0xFFFFC0F0)
                            .life(24).variant(Vfx.TEX_CASTER).range(96).send(l);
                }
                if (t == 13 || t == 16 || t == 19) {
                    int i = (t - 13) / 3;
                    skyBeam(l, feet(a).add(Math.cos(i * 2.094) * 0.8, 0, Math.sin(i * 2.094) * 0.8), 0.42f, 9, 0xFFBD36BC, 0xFFFFD8F8, 10);
                }
                if (t == 24) {
                    Vfx.screenSlash(l, a.position(), 1, -28, 0xFFBD36BC, 9);
                    Vfx.lensStreak(l, center(a), 9, 0xFFFF7CB7, WHITE, 9);
                }
            }
            case KOJIRO -> {
                // the moon behind him, a breath, then three cuts that arrive at once
                if (t == 12) Vfx.lensStreak(l, a.getEyePosition().add(a.forward().scale(0.9)), 8, 0xFFBAC8F3, WHITE, 8);
                if (t == 18) {
                    Vfx.screenSlash(l, a.position(), 3, -35, 0xFFBAC8F3, 12);
                    Vec3 c = center(a);
                    Vfx.slash(l, c, new Vec3(0.2, 1, 0.1), 2.6f, 200, 20, 0xFFBAC8F3, WHITE, 10);
                    Vfx.slash(l, c, new Vec3(1, 0.3, 0.2), 2.6f, 200, -40, 0xFFBAC8F3, WHITE, 10);
                    Vfx.slash(l, c, new Vec3(-0.6, 0.6, 0.5), 2.6f, 200, 70, 0xFFBAC8F3, WHITE, 10);
                }
            }
            case HASSAN -> {
                // the cursed arm unfurls; a false heart beats three times in the dark before it is crushed
                if (t == 9 || t == 20 || t == 31) Vfx.of(VfxKind.FLARE, center(a)).a(0.9f + t * 0.03f).color(0xFFE02040).life(8).range(80).send(l);
                if (t == 40) {
                    Vfx.of(VfxKind.MACH_RINGS, center(a).add(0, -0.8, 0)).dir(new Vec3(0, 2.4, 0)).a(2.6f).b(3).colors(0xFF702040, 0xFFFF6A80)
                            .life(14).range(80).send(l);
                    Vfx.fovPunch(l, a.position(), -0.22f, 14);
                }
            }
            case HERACLES -> {
                // nine blows so fast they read as one: a cut on every hit, the last one shaking the ground
                if (t >= 21 && t <= 45 && (t - 21) % 3 == 0) {
                    int hit = (t - 21) / 3;
                    Vfx.screenSlash(l, a.position(), hit == 8 ? 3 : 1, hit % 2 == 0 ? -30 : 34, 0xFFE25941, hit == 8 ? 12 : 6);
                    if (hit == 8) {
                        Vec3 f = feet(a);
                        Vfx.of(VfxKind.MACH_RINGS, f).dir(new Vec3(0, 3, 0)).a(5).b(4).colors(0xFFBF5237, 0xFFFFD0A0).life(18).range(96).send(l);
                        debris(l, f, 7, 26, 0xFF2A1A14, 0xFFE25941, 40);
                        Vfx.impactFrame(l, f, Vfx.INK_MONO, 6);
                        Vfx.fovPunch(l, f, 0.18f, 14);
                    }
                }
            }
            case ANGRA_MAINYU -> {
                // each self-inflicted wound marks the foe, and the curse returns all at once
                if (t == 8 || t == 20 || t == 32 || t == 44) Vfx.of(VfxKind.FLARE, center(a)).a(1.1f).color(0xFFCA3850).life(9).range(80).send(l);
                if (t == 49) {
                    skyBeam(l, feet(a), 0.9f, 22, 0xFF5A0A14, 0xFFFF4060, 16);
                    field(l, feet(a), 5, 0xFF8A1020, 0xFFFF5060, 1, 60);
                    debris(l, feet(a), 5, 18, 0xFF0A0405, 0xFFCA3850, 40);
                }
            }
            case ALCIDES -> {
                // the arrow shot into the sky, the venom that falls back as rain, the hydra's last bite
                if (t == 44) Vfx.lensStreak(l, a.position().add(0, 14, 0).add(a.forward().scale(4)), 14, 0xFFB8D45B, WHITE, 12);
                if (t >= 52 && t <= 68 && (t - 52) % 4 == 0) {
                    double ang = t * 1.7;
                    skyBeam(l, feet(a).add(Math.cos(ang) * 2.2, 0, Math.sin(ang) * 2.2), 0.3f, 26, 0xFF8BA03C, 0xFFE8FFB0, 8);
                }
                if (t == 74) {
                    judgement(l, feet(a), 2.2f, 90, 0xFF6A8A2A, 0xFFE8FFB0, 30);
                    field(l, feet(a), 8, 0xFF5A7A20, 0xFFD8F080, 1, 70);
                    debris(l, feet(a), 7, 24, 0xFF14180C, 0xFFB8D45B, 44);
                }
            }
            case HIPPOLYTA -> {
                if (t == 28) Vfx.speedlines(l, a.getEyePosition(), 0.8f, 0xFFFFE6B0, 10);
                if (t == 34) {
                    Vfx.screenSlash(l, a.position(), 2, -18, 0xFFC9BDF4, 10);
                    rings(l, a.getEyePosition().add(0, -0.4, 0), a.forward().scale(5.4), 2.4f, 4, 0xFFFFC46B, WHITE, 14);
                }
            }
            case DUMAS -> {
                // the pen writes a hero into legend: pages whirl and a column of gilt light falls on the subject
                if (t == 12) Vfx.lensStreak(l, center(a), 8, 0xFFEBCB81, WHITE, 10);
                if (t == 26) {
                    skyBeam(l, feet(a), 0.7f, 18, 0xFFEBCB81, 0xFFFFF6D8, 18);
                    Vfx.burst(l, center(a), Vfx.P_FEATHER, 30, 0.45f, 0.4f, 0xFFF4ECD8, 28);
                }
            }
            case ASSASSIN_ALAMUT -> {
                if (t >= 14 && t <= 54 && (t - 14) % 10 == 0) Vfx.screenSlash(l, a.position(), 1, (t % 20 == 4) ? -40 : 38, 0xFFE2D8D0, 6);
                if (t == 58) Vfx.lensStreak(l, a.getEyePosition(), 12, 0xFFFFD27A, WHITE, 10);
                if (t == 66) Vfx.speedlines(l, a.getEyePosition(), 1.0f, WHITE, 8);
                if (t == 72) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 3, 0)).a(6).b(4).colors(0xFFA18EA6, 0xFFFFE8B0).life(16).range(96).send(l);
                    debris(l, a.position(), 6, 22, 0xFF201C1C, 0xFFFFD27A, 36);
                    Vfx.impactFrame(l, a.position(), Vfx.INK_MONO, 6);
                    Vfx.fovPunch(l, a.position(), 0.18f, 14);
                }
            }
            case JACK -> {
                // the fog of night London rolls in; inside it, the dismantling happens in flashes
                if (t == 12) for (int i = 0; i < 8; i++) {
                    double ang = i * Math.PI / 4;
                    Vfx.of(VfxKind.CLOUD, a.position().add(Math.cos(ang) * 5, 0.6, Math.sin(ang) * 5)).a(3.2f)
                            .colors(0xFF6A6268, 0xFF2A2428).life(72).range(80).send(l);
                }
                if (t == 32) Vfx.speedlines(l, a.getEyePosition(), 0.9f, 0xFFE8E0E4, 10);
                if (t == 42 || t == 55) Vfx.screenSlash(l, a.position(), 3, t == 42 ? -32 : 40, 0xFFE04457, 10);
                if (t == 55) field(l, feet(a), 3.5f, 0xFF8A0A1A, 0xFFFF4A5A, 1, 60);
            }
            case PALE_RIDER -> {
                if (t == 16) field(l, ground(a), 11, 0xFF5A6A48, 0xFFD5E7BA, 1, 100);
                if (t == 41 || t == 66 || t == 91) Vfx.of(VfxKind.MACH_RINGS, ground(a)).dir(new Vec3(0, 2, 0)).a(11).b(3)
                        .colors(0xFF819477, 0xFFE8F4D0).life(18).range(96).send(l);
            }
            case PRELATI -> {
                if (t == 30) {
                    Vfx.lensStreak(l, a.getEyePosition(), 12, 0xFFECA8D4, WHITE, 12);
                    Vfx.impactFrame(l, a.position(), Vfx.INK_VIOLET, 6);
                    Vfx.fovPunch(l, a.position(), -0.16f, 16);
                }
            }
            case HASSAN_TRUE -> {
                if (t == 30) Vfx.lensStreak(l, center(a), 8, 0xFFB98AE8, WHITE, 8);
                if (t == 36) {
                    Vfx.screenSlash(l, a.position(), 1, -24, 0xFFB98AE8, 9);
                    Vfx.of(VfxKind.MACH_RINGS, feet(a)).dir(new Vec3(0, 2.6, 0)).a(3).b(3).colors(0xFF544063, 0xFFE0C0FF).life(14).range(80).send(l);
                }
            }
            case HUMBABA -> {
                // the forest guardian's roar lifts the earth before the great wave
                if (t == 40) debris(l, a.position(), 24, 60, 0xFF1E2A16, 0xFF7AC060, 60);
                if (t == 50) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 2, 0)).a(30).b(3).colors(0xFF4A7A40, 0xFFC6D59B).life(24).range(140).send(l);
                    Vfx.fovPunch(l, a.position(), 0.26f, 20);
                    Vfx.speedlines(l, a.getEyePosition(), 1.0f, 0xFFE8F4D0, 14);
                }
            }
            case WATCHER -> {
                if (t == 24) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 3, 0)).a(7).b(4).colors(0xFF9A9BA3, 0xFFEBDDB2).life(18).range(96).send(l);
                    Vfx.lensStreak(l, a.getEyePosition(), 10, 0xFFEBDDB2, WHITE, 10);
                }
            }
            case LANCELOT_BERSERKER -> {
                // the black knight's overload: a rush, then cut after cut, the last one tearing the ground
                if (t == 16) Vfx.speedlines(l, a.getEyePosition(), 1.0f, 0xFFE0C8F0, 10);
                if (t == 25 || t == 33 || t == 42 || t == 53) {
                    boolean last = t == 53;
                    Vfx.screenSlash(l, a.position(), last ? 3 : 1, t % 2 == 0 ? 30 : -36, 0xFFC792CF, last ? 12 : 7);
                    if (last) {
                        Vfx.of(VfxKind.MACH_RINGS, feet(a)).dir(new Vec3(0, 3, 0)).a(5).b(4).colors(0xFF61485F, 0xFFE8C0F0).life(18).range(96).send(l);
                        debris(l, feet(a), 6, 22, 0xFF140C14, 0xFFC792CF, 40);
                        Vfx.impactFrame(l, feet(a), Vfx.INK_VIOLET, 6);
                    }
                }
            }
            case ISKANDAR -> {
                // the army of the King charges out of the desert wind
                if (t == 25) {
                    rings(l, a.position().add(0, 1, 0), a.forward().scale(40), 6, 7, 0xFFE9B968, 0xFFFFF4D8, 26);
                    debris(l, a.position().add(a.forward().scale(6)), 12, 40, 0xFF8A6A40, 0xFFF0D8A0, 60);
                    Vfx.speedlines(l, a.getEyePosition(), 1.0f, 0xFFFFF0D0, 16);
                    Vfx.lensStreak(l, a.getEyePosition().add(0, 2, 0), 14, 0xFFF0D8A0, WHITE, 14);
                }
            }
            case GILLES -> {
                // a pool of the abyss opens and the horrors climb out of it
                if (t == 22) {
                    field(l, a.actionAim, 7, 0xFF4A1A4A, 0xFFC070A0, 1, 96);
                    debris(l, a.actionAim, 6, 24, 0xFF140A14, 0xFF7AA070, 80);
                }
                if (t == 39 || t == 62 || t == 85) {
                    Vfx.of(VfxKind.MACH_RINGS, a.actionAim).dir(new Vec3(0, 3, 0)).a(4).b(3).colors(0xFF5C2E62, 0xFFC66887).life(14).range(96).send(l);
                    Vfx.fovPunch(l, a.actionAim, 0.1f, 10);
                }
            }
            case KIREI_ASSASSIN -> {
                if (t == 14) Vfx.lensStreak(l, a.getEyePosition(), 8, 0xFFE8C776, WHITE, 8);
                if (t == 21) Vfx.screenSlash(l, a.position(), 3, -20, 0xFFE8DFCC, 9);
            }
            case EMIYA_ASSASSIN -> {
                // time alter: every acceleration is a muzzle flash and a streak of blurred time
                if (t == 16 || t == 30 || t == 44) {
                    Vfx.speedlines(l, a.getEyePosition(), 0.7f, 0xFFFFE0C0, 8);
                    Vfx.fovPunch(l, a.position(), -0.12f, 8);
                }
                if (t == 19 || t == 34 || t == 48) Vfx.lensStreak(l, a.getEyePosition().add(a.aimDir().scale(1.3)), 9, 0xFFFFCB91, WHITE, 6);
                if (t == 55) Vfx.screenSlash(l, a.position(), 2, -42, 0xFFFFCB91, 10);
            }
            case SAKURA_ALTER -> {
                // the shadow tide spreads and swallows the ground
                if (t == 30) {
                    field(l, a.position(), 20, 0xFF6A0A30, 0xFFFF4A7A, 0, 100);
                    debris(l, a.position(), 16, 44, 0xFF0A040A, 0xFF9C5478, 90);
                }
            }
            case TAIGA -> {
                if (t == 10) Vfx.speedlines(l, a.getEyePosition(), 0.8f, 0xFFFFE0A0, 8);
                if (t == 14 || t == 23 || t == 31) Vfx.screenSlash(l, a.position(), t == 31 ? 2 : 1, t == 23 ? 30 : -27, 0xFFF5A040, 7);
                if (t == 31) Vfx.fovPunch(l, a.position(), 0.16f, 12);
            }
            case ZOUKEN -> {
                if (t == 25) {
                    field(l, a.position(), 22, 0xFF2A3A20, 0xFF8AA060, 1, 90);
                    debris(l, a.position(), 14, 40, 0xFF141A10, 0xFF8A7AA0, 80);
                }
            }
            case SHINJI -> {
                if (t == 22) {
                    Vfx.lensStreak(l, a.getEyePosition(), 12, 0xFFB088E0, WHITE, 12);
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 4, 0)).a(8).b(4).colors(0xFFE8C060, 0xFFFFF0D0).life(20).range(120).send(l);
                }
            }
            case NERO -> {
                // the golden theatre fills with roses; three flourishes, the last one the finale
                if (t == 20) Vfx.burst(l, a.position().add(0, 3, 0), Vfx.P_PETAL, 60, 0.6f, 0.45f, 0xFFD74852, 50);
                if (t == 45 || t == 56 || t == 67) {
                    boolean finale = t == 67;
                    Vfx.screenSlash(l, a.position(), finale ? 3 : 1, t == 56 ? 32 : -30, 0xFFD74852, finale ? 12 : 8);
                    Vfx.burst(l, center(a), Vfx.P_PETAL, finale ? 50 : 20, 0.7f, 0.4f, 0xFFD74852, 30);
                    if (finale) Vfx.impactFrame(l, center(a), Vfx.INK_CRIMSON, 6);
                }
            }
            case TAMAMO -> {
                // a vermilion torii rises behind her, and the sun's blessing falls through it
                if (t == 2) Vfx.of(VfxKind.TORII, a.position().subtract(a.forward().scale(4.5))).dir(a.forward()).a(7.5f)
                        .colors(0xFFD8402A, 0xFFFFD878).life(108).range(128).send(l);
                if (t == 55) Vfx.lensStreak(l, a.getEyePosition().add(0, 2, 0), 14, 0xFFFFD878, WHITE, 14);
                if (t == 66) {
                    judgement(l, a.position(), 3.2f, 90, 0xFFFFA9BB, 0xFFFFF4D0, 30);
                    field(l, a.position(), 10, 0xFFFF8AA0, 0xFFFFE8B0, 1, 60);
                }
            }
            case ALTERA -> {
                // the three-coloured blade spins up, then she becomes the beam
                if (t == 8 || t == 16) Vfx.lensStreak(l, a.getEyePosition().add(a.forward().scale(0.8)), 10, t == 8 ? 0xFF79E5FF : 0xFFFFAF9A, WHITE, 8);
                if (t == 22) {
                    rings(l, a.getEyePosition().add(0, -0.5, 0), a.aimDir().scale(30), 3.2f, 8, 0xFF79E5FF, 0xFFFFAF9A, 20);
                    debris(l, a.position(), 5, 18, 0xFF1A1A24, 0xFF79E5FF, 40);
                }
            }
            case ROBIN_HOOD -> {
                if (t == 24) Vfx.lensStreak(l, a.getEyePosition().add(a.forward().scale(0.8)), 8, 0xFF68B652, WHITE, 8);
                if (t == 27) field(l, feet(a), 4.5f, 0xFF3A7A2A, 0xFFB8F080, 1, 70);
            }
            case VLAD_APOCRYPHA -> {
                // a forest of stakes, then a second, larger one
                if (t == 15) debris(l, feet(a), 6, 20, 0xFF1A0A0C, 0xFFD16B70, 40);
                if (t == 42) {
                    debris(l, feet(a), 9, 32, 0xFF1A0A0C, 0xFFD16B70, 50);
                    field(l, feet(a), 8, 0xFF8A1A2A, 0xFFFF6A70, 1, 70);
                }
                if (t == 51) {
                    Vfx.impactFrame(l, feet(a), Vfx.INK_BLOOD, 6);
                    Vfx.fovPunch(l, feet(a), 0.18f, 14);
                }
            }
            case ACHILLES -> {
                // the divine horses break into a charge that leaves shock rings behind it
                if (t == 38) {
                    rings(l, a.position().add(0, 1.2, 0), a.forward().scale(30), 4, 7, 0xFF67CDB8, 0xFFFFD67F, 24);
                    debris(l, a.position(), 6, 24, 0xFF6A5A40, 0xFFFFD67F, 50);
                    Vfx.speedlines(l, a.getEyePosition(), 1.1f, WHITE, 14);
                }
                if (t == 68) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 3, 0)).a(6).b(3).colors(0xFF67CDB8, WHITE).life(16).range(96).send(l);
                    Vfx.fovPunch(l, a.position(), 0.18f, 14);
                }
            }
            case ASTOLFO -> {
                if (t == 20) {
                    rings(l, a.getEyePosition(), a.forward().scale(13), 4.5f, 6, 0xFFFFB4CC, 0xFFBBE8FA, 18);
                    Vfx.speedlines(l, a.getEyePosition(), 0.9f, 0xFFFFD8E8, 12);
                    Vfx.fovPunch(l, a.position(), 0.16f, 12);
                }
            }
            case FRAN -> {
                // the blasted tree: lightning climbs out of her into a branching column
                if (t == 25) {
                    Vfx.of(VfxKind.SKY_PILLAR, a.position()).a(0.8f).b(18).colors(0xFF8AE060, 0xFFF0FFE0).life(16).variant(1).range(120).send(l);
                    field(l, a.position(), 8, 0xFF5AA040, 0xFFE7FFBD, 1, 60);
                    Vfx.fovPunch(l, a.position(), 0.2f, 14);
                }
            }
            case SEMIRAMIS -> {
                if (t == 48) Vfx.lensStreak(l, a.position().add(0, 9, 0), 16, 0xFF975CC5, WHITE, 12);
                if (t == 57) {
                    field(l, feet(a), 6, 0xFF6A3A90, 0xFFE0B8FF, 1, 70);
                    debris(l, feet(a), 6, 20, 0xFF140A1A, 0xFF975CC5, 40);
                }
            }
            case MASH -> {
                // the white castle stands behind the shield
                if (t == 25) {
                    judgement(l, a.position(), 2.2f, 70, 0xFFB8CCF4, WHITE, 40);
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 4, 0)).a(6).b(4).colors(0xFFB8CCF4, WHITE).life(20).range(96).send(l);
                }
            }
            case ORION -> {
                if (t == 25) Vfx.lensStreak(l, a.position().add(0, 8, 0), 14, 0xFFFFB0D0, WHITE, 14);
                if (t == 58) {
                    rings(l, a.getEyePosition(), a.aimDir().scale(24), 2.6f, 7, 0xFFFFB0D0, 0xFFB4F4FF, 18);
                    skyBeam(l, feet(a), 0.6f, 40, 0xFFFFB0D0, WHITE, 14);
                }
            }
            case ARCUEID -> {
                // the crimson moon's light falls on the foe
                if (t == 70) Vfx.lensStreak(l, a.position().add(0, 10, 0), 18, 0xFFE02040, WHITE, 14);
                if (t == 82) {
                    judgement(l, feet(a), 3, 130, 0xFFB02030, 0xFFFFE0E0, 34);
                    field(l, feet(a), 9, 0xFFB02030, 0xFFFFB874, 1, 80);
                    debris(l, feet(a), 8, 30, 0xFF1A0A0E, 0xFFE02040, 50);
                }
            }
            case SHIKI_TOHNO -> {
                if (t == 24) Vfx.screenSlash(l, a.position(), 4, -38, 0xFF7794D3, 12);
            }
            case SHIKI_RYOUGI -> {
                if (t == 16) Vfx.speedlines(l, a.getEyePosition(), 0.9f, 0xFFE0E8FF, 8);
                if (t == 24) Vfx.screenSlash(l, a.position(), 5, 36, 0xFF9DB5DD, 13);
            }
            case AOKO -> {
                // Magic Blue: a column of blue light driven down from the stars
                if (t == 28) Vfx.lensStreak(l, a.getEyePosition().add(0, 1.5, 0), 14, 0xFF349FF3, WHITE, 12);
                if (t == 32) {
                    judgement(l, feet(a), 2.6f, 150, 0xFF349FF3, 0xFFC0F4FF, 26);
                    field(l, feet(a), 7, 0xFF2A6AE0, 0xFFC0F4FF, 1, 60);
                }
            }
            case CIEL -> {
                if (t == 58) {
                    skyBeam(l, feet(a), 0.8f, 30, 0xFFEAE4C9, 0xFF9EC8E9, 14);
                    rings(l, a.getEyePosition(), a.aimDir().scale(18), 2.2f, 6, 0xFF9EC8E9, WHITE, 16);
                }
            }
            case ALICE_KUONJI -> {
                if (t == 47) Vfx.lensStreak(l, a.position().add(0, 7, 0), 12, 0xFF34C986, WHITE, 12);
                if (t == 59) field(l, feet(a), 6, 0xFF2A8A5A, 0xFFE7D695, 1, 60);
            }
            case TOUKO_AOZAKI -> {
                if (t == 31) {
                    Vfx.lensStreak(l, a.getEyePosition(), 10, 0xFFD0794E, WHITE, 10);
                    field(l, feet(a), 5, 0xFFD0794E, 0xFFF4C774, 1, 60);
                    debris(l, feet(a), 5, 18, 0xFF1A100A, 0xFFF4C774, 40);
                }
            }
            case SOUJUUROU -> {
                if (t == 16) Vfx.speedlines(l, a.getEyePosition(), 0.9f, WHITE, 8);
                if (t == 24) {
                    Vfx.screenSlash(l, a.position(), 1, -12, 0xFFE7D8AF, 8);
                    rings(l, a.getEyePosition().add(0, -0.4, 0), a.forward().scale(6), 1.8f, 4, 0xFF8E9DA9, WHITE, 12);
                    Vfx.fovPunch(l, a.position(), 0.2f, 12);
                }
            }
            case ARAYA_SOUREN -> {
                if (t == 35) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 5, 0)).a(10).b(5).colors(0xFFB7B3A3, 0xFFD5AE6E).life(24).range(140).send(l);
                    Vfx.lensStreak(l, a.getEyePosition().add(0, 3, 0), 14, 0xFFD5AE6E, WHITE, 14);
                }
            }
            case TSUBAKI -> {
                if (t == 21) {
                    field(l, a.position(), 9, 0xFF8A6AA0, 0xFFF0C8D5, 1, 90);
                    Vfx.burst(l, a.position().add(0, 2, 0), Vfx.P_PETAL, 40, 0.4f, 0.35f, 0xFFF0C8D5, 60);
                }
            }
            case ZELRETCH -> {
                // the kaleidoscope turns behind him before every world is folded into one blow
                if (t == 0) Vfx.of(VfxKind.SUN_WHEEL, a.position().add(0, 3, 0).subtract(a.forward().scale(1.6))).dir(a.forward()).a(3.6f)
                        .colors(0xFFC986DD, 0xFFB4F1EE).life(150).follow(a).range(140).send(l);
                if (t == 40) {
                    Vfx.of(VfxKind.MACH_RINGS, a.position()).dir(new Vec3(0, 8, 0)).a(14).b(6).colors(0xFFC986DD, 0xFFB4F1EE).life(30).range(160).send(l);
                    Vfx.lensStreak(l, a.getEyePosition().add(0, 2, 0), 18, 0xFFB4F1EE, WHITE, 16);
                    Vfx.fovPunch(l, a.position(), 0.22f, 18);
                }
            }
            case KAWAKAMI_GENSAI -> {
                if (t == 17) Vfx.speedlines(l, a.getEyePosition(), 0.9f, 0xFFE0F4FF, 8);
                if (t == 24) Vfx.screenSlash(l, a.position(), 1, -8, 0xFF62CEFF, 9);
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ helpers
    /** The foe's centre, or the point the hero is aiming at. */
    private static Vec3 center(ServantEntity a) {
        LivingEntity t = a.actionTarget();
        return t != null && t.isAlive() ? t.getBoundingBox().getCenter() : a.aim();
    }

    /** The foe's feet, or the ground under the aim point. */
    private static Vec3 feet(ServantEntity a) {
        LivingEntity t = a.actionTarget();
        if (t != null && t.isAlive()) return t.position();
        Vec3 aim = a.aim();
        return new Vec3(aim.x, a.getY(), aim.z);
    }

    private static Vec3 ground(ServantEntity a) {
        LivingEntity t = a.actionTarget();
        return t != null && t.isAlive() ? t.position() : a.position();
    }

    private static void skyBeam(Level l, Vec3 at, float radius, float height, int color, int core, int life) {
        Vfx.of(VfxKind.SKY_PILLAR, at).a(radius).b(height).colors(color, core).life(life).variant(1).range(140).send(l);
    }

    private static void judgement(Level l, Vec3 at, float radius, float height, int color, int core, int life) {
        Vfx.of(VfxKind.SKY_PILLAR, at).a(radius).b(height).colors(color, core).life(life).range(200).send(l);
    }

    private static void field(Level l, Vec3 at, float radius, int color, int core, int variant, int life) {
        Vfx.of(VfxKind.MOLTEN_FIELD, at).a(radius).colors(color, core).variant(variant).life(life).range(120).send(l);
    }

    private static void debris(Level l, Vec3 at, float radius, int count, int rock, int glow, int life) {
        Vfx.of(VfxKind.DEBRIS_LIFT, at).a(radius).b(count).colors(rock, glow).life(life).range(120).send(l);
    }

    private static void rings(Level l, Vec3 from, Vec3 path, float radius, int count, int color, int core, int life) {
        Vfx.of(VfxKind.MACH_RINGS, from).dir(path).a(radius).b(count).colors(color, core).life(life).range(140).send(l);
    }
}
