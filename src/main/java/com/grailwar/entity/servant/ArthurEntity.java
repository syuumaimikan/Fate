package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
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
 * Saber — the King of Knights. Wind-veiled sword, Mana Burst dashes, Gale Release, the protective
 * sheath of the fairy realm, and the holy sword of light.
 */
public class ArthurEntity extends ServantEntity {
    public static final int GOLD = 0xFFFFD86A, BLUE = 0xFF6FA8FF, WIND = 0xFFCFE8FF, WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 5) {
            swing(3.7, 80, 1.0f, 0.45, new Vec3(1, 0.1, 0.3), new Vec3(0, 0, 1), 170, 1.15f, WIND, WHITE);
            windPuff(local(0, 1.2, 1.2), 6);
        }
    });
    private final ServantAction atk2 = act("attack2", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.25f);
        if (t == 5) {
            swing(3.7, 80, 1.0f, 0.45, new Vec3(-1, -0.4, 0.3), new Vec3(0, 0.2, 1), 160, 1.1f, WIND, WHITE);
            windPuff(local(0, 1.2, 1.2), 6);
        }
    });
    private final ServantAction atk3 = act("attack3", 22).rooted().cooldown(10).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.SWING_HEAVY, 1f, 1f);
            Vec3 d = aim().subtract(position());
            double len = Math.min(d.horizontalDistance(), 4) * 0.22;
            Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(len);
            setDeltaMovement(h.x, 0.42, h.z);
        }
        if (t == 10) {
            Vec3 c = local(0, 0, 2.2);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 1, 0.2), dirLocal(0, 0, 1), 150, 3.4f, WIND, WHITE, 10).send(level());
            slam(c, 3.4, 1.6f, 1.1, WIND, 0.45f);
            windPuff(c.add(0, 0.5, 0), 18);
            sound(GWSounds.SLAM, 0.8f, 1.3f);
            sound(GWSounds.WIND_BURST, 0.7f, 1.2f);
        }
    });

    /** Mana Burst: a jet of blue prana propels the knight forward. */
    private final ServantAction burst = act("skill1", 16).cooldown(90).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.WIND_BURST, 1f, 0.8f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4).b(1).color(BLUE).life(12).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FLAME, 30, 0.25f, 0.35f, BLUE, 14);
        }
        if (t >= 2 && t <= 9) {
            Vec3 to = aim().subtract(position());
            if (to.horizontalDistance() > 2.2) dashTo(aim(), 1.55);
            else setDeltaMovement(getDeltaMovement().multiply(0.3, 1, 0.3));
            FxUtil.particle(level(), GWParticles.FLAME.get().opt(BLUE, 0.45f, 12, -0.02f, 0.85f, FxOptions.GLOWY | FxOptions.ANIMATED),
                    getX(), getY() + 1, getZ(), 6, 0.3, 0.5, 0.3, 0.05);
            FxUtil.particle(level(), GWParticles.WIND.get().opt(WIND, 0.8f, 8, 0, 0.8f, FxOptions.GLOWY | FxOptions.SPIN),
                    getX(), getY() + 1, getZ(), 2, 0.4, 0.4, 0.4, 0.02);
        }
        if (t == 10) {
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
            swing(4.0, 90, 1.35f, 0.9, new Vec3(1, 0.3, 0.2), new Vec3(0, 0, 1), 180, 1.2f, BLUE, WHITE);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.1, 1.5)).dir(forward()).a(3.5f).b(1).color(BLUE).life(10).send(level());
        }
    });

    /** Gale Release: the wind sheath is unleashed as a hammer of air. */
    private final ServantAction gale = act("skill2", 28).rooted().cooldown(260).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.WIND_BURST, 0.6f, 0.6f);
            Vfx.of(VfxKind.GATHER, local(0.2, 1.6, 0.6)).a(3f).b(3).color(WIND).life(16).variant(Vfx.P_WIND).send(level());
        }
        if (t < 15 && t % 3 == 0) {
            Vfx.of(VfxKind.SPIRAL, position().add(0, 0.2, 0)).dir(new Vec3(0, 2.5, 0)).a(1.2f).b(2).color(WIND).life(10).variant(Vfx.P_WIND).send(level());
        }
        if (t == 16) {
            Vec3 o = position().add(0, 1.2, 0);
            Vec3 d = aimDir();
            Vec3 end = o.add(d.scale(13));
            sound(GWSounds.WIND_BURST, 1.6f, 1f);
            sound(GWSounds.BIG_IMPACT, 0.6f, 1.6f);
            Vfx.of(VfxKind.SPIRAL, o).dir(d.scale(13)).a(1.6f).b(5).color(WIND).life(14).variant(Vfx.P_WIND).send(level());
            Vfx.of(VfxKind.BEAM, o).dir(d.scale(13)).a(1.8f).b(2).c(3f).colors(0x66CFE8FF, 0x33FFFFFF).life(10).variant(2).send(level());
            for (int i = 1; i <= 3; i++) {
                Vfx.of(VfxKind.SHOCKWAVE, o.add(d.scale(i * 3.5))).dir(d).a(2.5f + i).b(1).color(WIND).life(10 + i * 2).send(level());
            }
            Vfx.shake(level(), o, 0.5f, 24, 10);
            for (LivingEntity e : enemiesInCapsule(o, end, 2.4)) {
                if (strike(e, attackDamage() * 1.4f, meleeSource(), 2.6, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(d.x * 0.6, 0.5, d.z * 0.6));
                    e.hurtMarked = true;
                }
            }
        }
    });

    /** Excalibur: the sword of promised victory, a torrent of light. */
    private final ServantAction excalibur = act("np", 100).rooted().cinematic().onTick(this::excaliburTick);

    private final ServantAction avalon = act("skill3", 30).rooted().cooldown(2400).cinematic().onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arthur.avalon");
            sound(GWSounds.BARRIER, 1.2f, 1.1f);
            sound(GWSounds.HOLY_CHOIR, 0.7f, 1.3f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(2.6f).color(GOLD).life(80).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(3f).b(3).d(6).colors(GOLD, WHITE).life(80).variant(Vfx.TEX_SUMMON).follow(this).send(level());
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 4, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
            removeAllEffects();
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 4, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 4, false, false));
            heal(getMaxHealth() * 0.25f);
        }
        if (t % 4 == 0) Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SPARK, 6, 0.1f, 0.15f, GOLD, 20);
    });

    public ArthurEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ARTHUR;
    }

    private void windPuff(Vec3 p, int n) {
        FxUtil.particle(level(), GWParticles.WIND.get().opt(WIND, 0.7f, 10, 0, 0.82f, FxOptions.GLOWY | FxOptions.SPIN), p.x, p.y, p.z, n, 0.6, 0.4, 0.6, 0.12);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // ambient wind around the veiled blade
        if (tickCount % 4 == 0 && current == null && (getTarget() != null)) {
            Vec3 p = local(0.45, 1.0, 0.5);
            FxUtil.particle(level(), GWParticles.WIND.get().opt(0xAACFE8FF, 0.4f, 8, 0, 0.8f, FxOptions.GLOWY | FxOptions.SPIN), p.x, p.y, p.z, 1, 0.1, 0.3, 0.1, 0.03);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 18 && ready(burst)) return burst;
        if (dist < 11 && ready(gale) && (enemiesNear(position(), 6).size() >= 3 || random.nextInt(60) == 0)) return gale;
        if (dist <= 3.4 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 40;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return excalibur;
    }

    @Override
    protected float npManaCost() {
        return 80;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        if (getHealth() - amount < getMaxHealth() * 0.3f && cooldowns.getInt("skill3") <= 0 && current == null) {
            startAction(avalon, getTarget());
            return amount * 0.2f;
        }
        return amount;
    }

    private void excaliburTick(int t, @Nullable LivingEntity tg) {
        Vec3 swordTip = local(0.15, 3.4, 0.35);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.arthur", GOLD, 0xFF3F6FD8, 100);
            speak("grailwar.speech.arthur.np1");
            sound(GWSounds.WIND_BURST, 1.5f, 0.7f);
            sound(GWSounds.NP_CHARGE, 2f, 1f);
            setFlag(F_REVEALED, true);
            // the wind veil is torn away
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(8).b(1).color(WIND).life(16).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_WIND, 40, 0.6f, 0.9f, WIND, 14);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4.2f).b(1.5f).d(10).colors(GOLD, WHITE).life(96).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8) sound(GWSounds.HOLY_CHOIR, 2f, 1f);
        if (t >= 4 && t < 56) {
            if (t % 2 == 0) Vfx.of(VfxKind.GATHER, swordTip).a(6f + t * 0.05f).b(2).color(t % 4 == 0 ? GOLD : WHITE).life(10).variant(Vfx.P_GLOW).send(level());
            if (t % 3 == 0) {
                Vec3 p = position().add((random.nextDouble() - 0.5) * 14, 0.1, (random.nextDouble() - 0.5) * 14);
                FxUtil.particleVel(level(), GWParticles.SPARK.get().opt(GOLD, 0.25f, 40, -0.03f, 0.98f, FxOptions.GLOWY), p, new Vec3(0, 0.12, 0));
            }
            if (t % 12 == 0) Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.12, 0)).a(7).b(1).color(GOLD).life(20).send(level());
        }
        if (t == 6) Vfx.of(VfxKind.PILLAR, swordTip.subtract(0, 0.5, 0)).a(0.7f).b(40).colors(GOLD, WHITE).life(52).range(192).send(level());
        if (t == 10) Vfx.of(VfxKind.FLARE, swordTip).a(4f).color(GOLD).life(48).follow(this).send(level());
        if (t == 20) {
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.05, 0)).a(5).color(GOLD).life(80).send(level());
            Vfx.shake(level(), position(), 0.25f, 40, 36);
        }
        if (t == 40) Vfx.shake(level(), position(), 0.45f, 48, 18);
        if (t == 56) {
            speak("grailwar.speech.arthur.np2");
        }
        if (t == 58) {
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(72));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 3f, 1f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(3.0f).b(5).c(4f).colors(GOLD, WHITE).life(34).variant(0).range(192).send(level());
            Vfx.flash(level(), o, 0.85f, 64, 0xFFFFF3C8, 20);
            Vfx.shake(level(), o, 1.2f, 64, 30);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(14).b(1).color(GOLD).life(24).variant(1).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, o.add(d.scale(2))).dir(d).a(7).b(1).color(WHITE).life(14).send(level());
        }
        if (t >= 58 && t <= 90) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 3 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 2.6)) {
                    strike(e, attackDamage() * 1.3f, npSource(), 0.2, true);
                    e.igniteForSeconds(4);
                }
            }
            if (t % 4 == 2) {
                double along = 6 + random.nextDouble() * 60;
                Vec3 p = o.add(d.scale(along));
                Vfx.of(VfxKind.SHOCKWAVE, p).dir(d).a(4 + random.nextFloat() * 3).b(1).color(GOLD).life(12).send(level());
                Vfx.burst(level(), p, Vfx.P_SPARK, 16, 0.5f, 0.3f, GOLD, 18);
            }
            if (t % 2 == 0) {
                for (int i = 0; i < 4; i++) carve(o.add(d.scale(3 + (t - 58) * 2.1 + i * 0.6)), 2.2, 40);
            }
        }
        if (t == 92) {
            Vec3 o = actionOrigin;
            Vec3 d = actionAim.subtract(o).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = o.add(d.scale(4 + i * 5));
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF6A6050, 2.2f, 50, -0.01f, 0.92f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                        p.x, p.y, p.z, 4, 1.2, 0.6, 1.2, 0.03);
                FxUtil.particle(level(), GWParticles.EMBER.get().opt(GOLD, 0.12f, 40, -0.01f, 0.97f, FxOptions.GLOWY),
                        p.x, p.y, p.z, 6, 1.5, 0.8, 1.5, 0.04);
            }
        }
        if (t == 99) setFlag(F_REVEALED, false);
    }
}
