package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Berserker — Lancelot, the Knight of the Lake. Knight of Owner turns anything into a Noble Phantasm,
 * Arondight the Unfading Light of the Lake, Eternal Arms Mastership, Mad Enhancement.
 */
public class LancelotBerserkerEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SILVER = 0xFFC0C0D0, BLACK = 0xFF1A1A2E, RED = 0xFFE03030, GOLD = 0xFFF0E0A0;

    private int combo;
    private int comboTimer;
    private int knightOfOwnerTimer = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 4) swing(3.6, 80, 1.0f, 0.5, new Vec3(1, 0.1, 0.3), new Vec3(0, 0, 1), 160, 1.1f, SILVER, RED);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 4) swing(3.6, 80, 1.0f, 0.5, new Vec3(-1, -0.4, 0.3), new Vec3(0, 0.2, 1), 150, 1.05f, SILVER, RED);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 2.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 1, 0.2), dirLocal(0, 0, 1), 150, 3.4f, SILVER, RED, 9).send(level());
            slam(c, 3.4, 1.6f, 1.1, SILVER, 0.4f);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
        }
    });

    /**
     * Knight of Owner: whatever he seizes becomes his Noble Phantasm. Black veins of red light crawl over the weapon he
     * takes up, here a rotary cannon of the modern age, and he hoses the target with a stream of tracers.
     */
    private final ServantAction knightOfOwner = act("skill1", 32).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.CHAIN, 1.1f, 0.8f);
            Vfx.burst(level(), local(0.35, 1.3, 0.3), Vfx.P_SMOKE, 16, 0.14f, 0.45f, BLACK, 18);
            knightOfOwnerTimer = 300; // 15 seconds
        }
        if (t == 3) {
            // the veins spread over the stolen weapon
            Vec3 grip = local(0.35, 1.25, 0.7);
            Vfx.of(VfxKind.GATHER, grip).a(1.6f).b(3).colors(RED, BLACK).variant(Vfx.P_EMBER).life(10).send(level());
            for (int i = 0; i < 5; i++) {
                Vec3 d = dirLocal((random.nextDouble() - 0.5) * 0.8, (random.nextDouble() - 0.5) * 0.5, 1).normalize();
                Vfx.of(VfxKind.LIGHTNING, grip).dir(d.scale(1.4)).a(0.05f).b(0.3f).colors(RED, 0xFFFF8080).life(8).send(level());
            }
            sound(GWSounds.CURSE, 0.9f, 1.3f);
        }
        if (t >= 8 && t <= 28 && t % 2 == 0) {
            Vec3 muzzle = local(0.35, 1.25, 1.3);
            Vec3 goal = tg != null ? tg.getBoundingBox().getCenter() : muzzle.add(aimDir().scale(18));
            for (int round = 0; round < 2; round++) {
                Vec3 spread = new Vec3((random.nextDouble() - 0.5) * 0.9, (random.nextDouble() - 0.5) * 0.6, (random.nextDouble() - 0.5) * 0.9);
                Vec3 end = goal.add(spread);
                Vfx.of(VfxKind.BEAM, muzzle).dir(end.subtract(muzzle)).a(0.05f).b(4).c(2).colors(RED, 0xFFFFD0A0).life(3).send(level());
                Vfx.burst(level(), end, Vfx.P_SPARK, 4, 0.25f, 0.1f, 0xFFFFB070, 8);
                for (LivingEntity hit : enemiesInCapsule(muzzle, end, 0.5)) {
                    hit.invulnerableTime = 0;
                    if (hasLineOfSight(hit)) strike(hit, attackDamage() * 0.18f, npSource(), 0.04, false);
                }
            }
            Vfx.flare(level(), muzzle, 0.8f, 0xFFFFC080, 3);
            sound(GWSounds.GUNSHOT, 0.9f, 1.25f + random.nextFloat() * 0.2f);
        }
    });

    /** Arondight: the Unfading Light of the Lake. A holy sword that rivals Excalibur. */
    private final ServantAction arondight = act("skill2", 28).rooted().cooldown(280).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_berserker.arondight");
            knightOfOwnerTimer = 0;
            setFlag(F_REVEALED, true);
            sound(GWSounds.SHEATH, 1.2f, 0.9f);
            Vfx.flare(level(), local(0.4, 1.4, 0.5), 0.7f, 0xFFBDE9FF, 10);
        }
        if (t == 16) {
            arondightCut(1.8f, true);
        }
    }).onEnd(() -> setFlag(F_REVEALED, false));

    /** Eternal Arms Mastership: perfect combat mastery even under Mad Enhancement. */
    private final ServantAction mastery = act("skill3", 24).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_berserker.mastery");
            sound(GWSounds.BARRIER, 1.3f, 1.2f);
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED, 600, 1, false, false));
            addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, 600, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(SILVER).life(600).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    /** The revealed lake sword, followed by close-range swordplay. */
    private final ServantAction np = act("np", 72).rooted().cinematic().onTick(this::npTick)
            .onEnd(() -> setFlag(F_REVEALED, false));

    public LancelotBerserkerEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.LANCELOT_BERSERKER;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (knightOfOwnerTimer > 0) knightOfOwnerTimer--;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 20 && ready(knightOfOwner) && random.nextInt(40) == 0) return knightOfOwner;
        if (dist < 4.5 && ready(arondight) && random.nextInt(100) == 0) return arondight;
        if (dist < 10 && ready(mastery) && getHealth() < getMaxHealth() * 0.4f && random.nextInt(80) == 0) return mastery;
        if (dist <= 3.6 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 80;
    }

    @Override
    public float attackDamage() {
        float base = super.attackDamage();
        // Knight of Owner active: increased damage
        if (knightOfOwnerTimer > 0) base *= 1.5f;
        return base;
    }

    /**
     * Arondight, the Unfading Light of the Lake. The black mist that hid him is torn away, the red eyes burn, and the
     * lake sword comes out shining through the corruption; then, mad but still the perfect knight, he cuts eight times
     * without pause and ends with an overhead blow that sends the lake's light racing along the ground.
     */
    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            knightOfOwnerTimer = 0;
            Vfx.npTitle(level(), position(), "grailwar.np.lancelot_berserker", SILVER, 0xFF849EC5, 72);
            speak("grailwar.speech.lancelot_berserker.np1");
            sound(GWSounds.ROAR, 1.6f, 0.75f);
            // For Someone's Glory is torn away: the black mist blasts outwards
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SMOKE, 46, 0.42f, 0.9f, 0xEE0E0A14, 30);
            Vfx.shockwave(level(), position().add(0, 0.06, 0), 6, 0xB04A2A5A, 16, true);
            for (int side : new int[]{-1, 1}) Vfx.flare(level(), local(side * 0.1, 1.72, 0.25), 0.5f, RED, 26);
        }
        if (t == 9) {
            setFlag(F_REVEALED, true);
            speak("grailwar.speech.lancelot_berserker.np2");
            sound(GWSounds.SHEATH, 1.6f, 0.92f);
            Vec3 blade = local(0.35, 1.45, 0.55);
            Vfx.flare(level(), blade, 2.2f, 0xFFD3F0FF, 12);
            Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.2f).b(24).colors(0xFF6A7AB0, 0xFFD3F0FF).life(18).range(128).send(level());
            Vfx.of(VfxKind.AURA, position()).a(1.4f).color(0xFF3A2A5A).life(60).follow(this).variant(Vfx.P_SMOKE).send(level());
        }
        if (t >= 14 && t <= 22 && tg != null && tg.isAlive()) {
            Vec3 toward = tg.position().subtract(position()).multiply(1, 0, 1);
            if (toward.lengthSqr() > 2.4 * 2.4 && hasLineOfSight(tg)) {
                move(net.minecraft.world.entity.MoverType.SELF, toward.normalize().scale(Math.min(0.9, toward.length() - 2.4)));
                if (t % 2 == 0) Vfx.burst(level(), position().add(0, 0.4, 0), Vfx.P_SMOKE, 6, 0.12f, 0.5f, 0xCC1A1424, 14);
            }
        }
        // eight cuts in an unbroken frenzy, every one of them textbook
        if (t >= 24 && t <= 45 && (t - 24) % 3 == 0) arondightCut(0.45f, false, (t - 24) / 3, false);
        if (t == 50) {
            Vfx.of(VfxKind.GATHER, local(0.35, 2.2, 0.4)).a(2.4f).b(3).colors(0xFFD3F0FF, 0xFF6A7AB0).variant(Vfx.P_GLOW).life(8).send(level());
            sound(GWSounds.NP_CHARGE, 1.1f, 1.3f);
        }
        if (t == 56) arondightCut(1.8f, true, 8, true);
    }

    private void arondightCut(float multiplier, boolean heavy) {
        arondightCut(multiplier, heavy, 0, false);
    }

    private void arondightCut(float multiplier, boolean heavy, int beat, boolean overload) {
        Vec3 origin = position().add(0, 1.2, 0);
        double tilt = heavy ? 0.8 : ((beat % 2 == 0 ? 1 : -1) * (0.3 + 0.12 * (beat % 3)));
        VfxMath.slash(origin, dirLocal(heavy ? 0.1 : (beat % 2 == 0 ? -0.4 : 0.4), heavy ? 1 : tilt, 0.6),
                forward(), heavy ? 200 : 140, heavy ? 4.4f : 3.2f, 0xFF9CC8E7, SILVER, heavy ? 12 : 7).send(level());
        sound(heavy ? GWSounds.SWING_HEAVY : GWSounds.SWING, 1.15f, heavy ? 0.8f : 1.1f + beat * 0.03f);
        if (!overload) {
            Vfx.burst(level(), local(0, 1.2, 1.6), Vfx.P_SPARK, heavy ? 14 : 6, 0.3f, 0.1f, 0xFFBFE4FF, 8);
        } else {
            // the lake's light races along the ground ahead of the blow
            Vec3 start = local(0, 0.1, 1.2);
            Vfx.of(VfxKind.TORRENT, start).dir(forward().scale(14)).a(2.2f).colors(0xFF9CC8E7, 0xFFFFFFFF).life(20).range(128).send(level());
            Vfx.of(VfxKind.MACH_RINGS, start.add(0, 1, 0)).dir(forward().scale(10)).a(2.2f).b(5).colors(0xFF9CC8E7, 0xFFFFFFFF).life(16).range(128).send(level());
            Vfx.impactFrame(level(), local(0, 1.2, 3), Vfx.INK_CYAN, 5);
            Vfx.shake(level(), position(), 0.9f, 40, 14);
            sound(GWSounds.BIG_IMPACT, 1.6f, 0.9f);
            if (level() instanceof net.minecraft.server.level.ServerLevel sl) {
                com.grailwar.world.Terrain.trench(sl, this, com.grailwar.world.Terrain.surface(sl, local(0, 0, 1.8)),
                        forward(), 12, 1.8, com.grailwar.world.Terrain.Theme.RUBBLE);
            }
            for (LivingEntity enemy : enemiesInCapsule(local(0, 1, 1), local(0, 1, 15), 2.0)) {
                enemy.invulnerableTime = 0;
                if (strike(enemy, attackDamage() * multiplier, npSource(), 0.9, true)) hitSpark(enemy, 0xFFBFE4FF);
            }
            return;
        }
        for (LivingEntity enemy : enemiesInArc(3.8, 65, 2.5)) {
            enemy.invulnerableTime = 0;
            if (hasLineOfSight(enemy) && strike(enemy, attackDamage() * multiplier, npSource(), heavy ? 0.7 : 0.12, true)) {
                hitSpark(enemy, 0xFFBFE4FF);
            }
        }
    }
}
