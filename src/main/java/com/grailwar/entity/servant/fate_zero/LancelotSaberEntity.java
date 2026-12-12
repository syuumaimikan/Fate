package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Saber — Lancelot, the Knight of the Lake (Saber class). Arondight, Knight of Owner, Eternal Arms Mastership.
 * The perfect knight, untainted by madness.
 */
public class LancelotSaberEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SILVER = 0xFFE8D8C0, BLUE = 0xFF2E4D9E, GOLD = 0xFFF0E0A0, WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private int arondightActive = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 5) swing(3.8, 80, 1.0f, 0.5, new Vec3(1, 0.1, 0.3), new Vec3(0, 0, 1), 160, 1.1f, SILVER, BLUE);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 5) swing(3.8, 80, 1.0f, 0.5, new Vec3(-1, -0.4, 0.3), new Vec3(0, 0.2, 1), 150, 1.05f, SILVER, BLUE);
    });
    private final ServantAction atk3 = act("attack3", 20).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.SWING_HEAVY, 1f, 1f);
            Vec3 d = aim().subtract(position());
            double len = Math.min(d.horizontalDistance(), 4) * 0.22;
            Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(len);
            setDeltaMovement(h.x, 0.42, h.z);
        }
        if (t == 10) {
            Vec3 c = local(0, 0, 2.2);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 1, 0.2), dirLocal(0, 0, 1), 160, 3.6f, SILVER, GOLD, 10).send(level());
            slam(c, 3.6, 1.6f, 1.2, SILVER, 0.45f);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
        }
    });

    /** Arondight: the Unfading Light of the Lake. Holy sword that rivals Excalibur. */
    private final ServantAction arondight = act("skill1", 28).rooted().cooldown(280).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_saber.arondight");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.7f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(4f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
            arondightActive = 600; // 30 seconds
        }
        if (t == 16) {
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(48));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 2.5f, 1.1f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(2.8f).b(4).c(4f).colors(GOLD, SILVER).life(28).variant(0).range(160).send(level());
            Vfx.flash(level(), o, 0.7f, 56, 0xFFFFF0C0, 18);
            Vfx.shake(level(), o, 1.0f, 56, 24);
            for (LivingEntity e : enemiesInCapsule(o, end, 2.4)) {
                strike(e, attackDamage() * 2.5f, npSource(), 1.2, true);
                e.igniteForSeconds(4);
            }
            Vfx.of(VfxKind.SHOCKWAVE, end).dir(d).a(6).b(1).color(GOLD).life(14).send(level());
        }
    });

    /** Knight of Owner: turns any weapon into a Noble Phantasm. */
    private final ServantAction knightOfOwner = act("skill2", 20).cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_saber.knight_of_owner");
            sound(GWSounds.GATE_OPEN, 1.2f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, local(0, 1.5, -0.5)).dir(forward()).a(1.5f).b(4).d(5).colors(SILVER, GOLD).life(16).variant(Vfx.TEX_GATE).send(level());
        }
        if (t >= 2 && t <= 12) {
            FxUtil.particle(level(), GWParticles.SPARK.get().opt(SILVER, 0.3f, 10), getX(), getY() + 1.5, getZ(), 2, 0.2, 0.3, 0.2, 0.02);
        }
    });

    /** Eternal Arms Mastership: perfect combat mastery. */
    private final ServantAction mastery = act("skill3", 24).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.lancelot_saber.mastery");
            sound(GWSounds.BARRIER, 1.3f, 1.2f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(SILVER).life(600).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    /** Arondight Overload: the full power of the Lake's light. */
    private final ServantAction np = act("np", 100).rooted().cinematic().clash(52, 42, 0xFF6A9DFF)
            .onTick(this::npTick).onEnd(() -> setFlag(F_REVEALED, false));

    public LancelotSaberEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.LANCELOT_SABER;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (arondightActive > 0) arondightActive--;
    }

    @Override
    public float attackDamage() {
        float base = super.attackDamage();
        if (arondightActive > 0) base *= 1.3f;
        return base;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(arondight) && arondightActive == 0 && random.nextInt(80) == 0) return arondight;
        if (dist > 5 && dist < 20 && ready(knightOfOwner) && random.nextInt(50) == 0) return knightOfOwner;
        if (dist < 10 && ready(mastery) && getHealth() < getMaxHealth() * 0.4f && random.nextInt(80) == 0) return mastery;
        if (dist <= 3.8 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 40;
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.lancelot_saber", GOLD, SILVER, 100);
            speak("grailwar.speech.lancelot_saber.np1");
            sound(GWSounds.GATE_OPEN, 2f, 0.8f);
            sound(GWSounds.NP_CHARGE, 2f, 0.7f);
            setFlag(F_REVEALED, true);
            arondightActive = 1200; // Extended duration after NP
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(SILVER, GOLD).life(90).variant(Vfx.TEX_GATE).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_FEATHER, 40, 0.5f, 0.7f, GOLD, 18);
        }
        if (t >= 4 && t < 52) {
            if (t % 2 == 0) {
                Vfx.of(VfxKind.GATHER, local(0.2, 1.5, 0.5)).a(5f + t * 0.04f).b(2).color(t % 4 == 0 ? GOLD : SILVER).life(10).variant(Vfx.P_GLOW).send(level());
            }
        }
        if (t == 52) {
            speak("grailwar.speech.lancelot_saber.np2");
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(60));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.85f);
            sound(GWSounds.BEAM_ROAR, 3f, 1f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(3.5f).b(5).c(5f).colors(GOLD, SILVER).life(30).variant(0).range(192).send(level());
            Vfx.flash(level(), o, 1.0f, 72, 0xFFFFF0C0, 24);
            Vfx.shake(level(), o, 1.5f, 72, 32);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(14).b(1).color(GOLD).life(24).variant(1).send(level());
        }
        if (t >= 52 && t <= 88) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 3 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 2.6)) {
                    strike(e, attackDamage() * 1.5f, npSource(), 0.3, true);
                }
            }
        }
        if (t == 95) setFlag(F_REVEALED, false);
    }
}
