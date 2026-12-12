package com.grailwar.vfx;

import com.grailwar.entity.servant.ServantEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** World-space cues shared by the special battle and ordinary combat. */
public final class SpellVisuals {
    private static final int CLAY = 0xFF41362D;
    private static final int GREEN_GOLD = 0xFFB2C968;
    private static final int GOLD = 0xFFFFBD63;
    private static final int IVORY = 0xFFFFF0C6;

    private SpellVisuals() {}

    public static void enumaRoots(Level level, Vec3 feet, Vec3 facing, int life) {
        Vfx.of(VfxKind.ENKIDU_GARDEN, feet).dir(facing).a(5.7f).life(life).send(level);
        Vec3 side = facing.cross(new Vec3(0, 1, 0)).normalize();
        for (int sign : new int[]{-1, 1}) {
            Vec3 base = feet.add(side.scale(sign * 1.55)).subtract(facing.scale(0.7));
            Vec3 branch = facing.scale(0.46).add(side.scale(sign * 0.21)).add(0, 0.97, 0).normalize();
            root(level, base, branch, 2.5f, 0.22f, life);
            root(level, base.add(branch.scale(1.28)), side.scale(sign * 0.62).add(0, 0.7, 0),
                    1.22f, 0.12f, life);
        }
        Vfx.of(VfxKind.GATHER, feet.add(0, 1.25, 0)).a(2.4f).b(3).colors(GREEN_GOLD, IVORY)
                .variant(Vfx.P_EMBER).life(life).send(level);
        Vfx.of(VfxKind.FLARE, feet.subtract(facing.scale(0.85)).add(0, 1.35, 0)).a(0.95f)
                .color(0x779DC451).life(life).send(level);
    }

    public static void drawEa(ServantEntity caster, int life) {
        Vec3 hand = caster.local(0.62, 1.45, 0.35);
        Vec3 blade = caster.dirLocal(0.12, 0.78, 0.50);
        Vfx.circle(caster.level(), hand.subtract(blade.scale(0.46)), blade, 0.85f, GOLD, 17, Vfx.TEX_GATE, 3);
        Vfx.of(VfxKind.EA_DRAW, hand).dir(blade).colors(0xFFAD171F, GOLD).life(life).follow(caster).send(caster.level());
        Vfx.flare(caster.level(), hand, 0.65f, IVORY, 10);
    }

    public static void enumaLance(Level level, Vec3 start, Vec3 end, float height, int life) {
        Vfx.of(VfxKind.ENKIDU_LANCE, start).dir(end.subtract(start)).a(height).colors(GOLD, IVORY)
                .life(life).range(96).send(level);
    }

    private static void root(Level level, Vec3 base, Vec3 direction, float length, float radius, int life) {
        Vfx.of(VfxKind.SPIKE, base).dir(direction).a(radius).b(length).c(9)
                .colors(CLAY, GREEN_GOLD).life(life).send(level);
    }

    public static void enumaImpact(Level level, Vec3 contact, double groundY) {
        Vfx.of(VfxKind.RUPTURE, contact).a(19).b(13).colors(GOLD, IVORY).life(42).range(128).send(level);
        Vec3 ground = new Vec3(contact.x, groundY + 0.06, contact.z);
        Vfx.shockwave(level, ground, 25, 0xD9C96645, 32, true);
        Vfx.flare(level, contact, 1.4f, IVORY, 11);
    }

    public static void rhoAias(ServantEntity defender, boolean shatter) {
        Vec3 direction = defender.forward();
        Vec3 center = defender.position().add(0, 1.2, 0).add(direction.scale(1.7));
        Vfx.of(VfxKind.PETAL, center).dir(direction).a(1.95f).entity(defender.getId())
                .colors(0xFFF34E9F, 0xFFFFD9F0).life(shatter ? 22 : 34).variant(shatter ? 1 : 0).send(defender.level());
        if (shatter) {
            Vfx.flare(defender.level(), center, 0.95f, 0xFFFFCCD9, 8);
            Vfx.shockwave(defender.level(), defender.position().add(0, 0.08, 0), 4.5f, 0xE9E98767, 18, false);
        }
    }
}
