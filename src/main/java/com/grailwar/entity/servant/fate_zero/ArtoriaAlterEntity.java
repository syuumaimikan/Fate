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
 * Saber Alter — Artoria Pendragon Alter. The king dyed black by the mud of the Grail.
 * Excalibur Morgan, Mana Burst (Black), Self-Modification, Riding.
 */
public class ArtoriaAlterEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int BLACK_GOLD = 0xFF3B1A4A, CRIMSON = 0xFF8B0000, DARK = 0xFF1A0A1A, VOID = 0xFF2A0A2A;

    private int combo;
    private int comboTimer;

    private final ServantAction atk1 = act("attack1", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.0f);
        if (t == 5) {
            swing(3.8, 85, 1.0f, 0.5, new Vec3(1, 0.1, 0.3), new Vec3(0, 0, 1), 170, 1.2f, CRIMSON, BLACK_GOLD);
            voidPuff(local(0, 1.2, 1.2), 6);
        }
    });
    private final ServantAction atk2 = act("attack2", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.15f);
        if (t == 5) {
            swing(3.8, 85, 1.0f, 0.5, new Vec3(-1, -0.4, 0.3), new Vec3(0, 0.2, 1), 160, 1.15f, CRIMSON, BLACK_GOLD);
            voidPuff(local(0, 1.2, 1.2), 6);
        }
    });
    private final ServantAction atk3 = act("attack3", 24).rooted().cooldown(12).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 2) {
            sound(GWSounds.SWING_HEAVY, 1f, 0.95f);
            Vec3 d = aim().subtract(position());
            double len = Math.min(d.horizontalDistance(), 4) * 0.25;
            Vec3 h = new Vec3(d.x, 0, d.z).normalize().scale(len);
            setDeltaMovement(h.x, 0.45, h.z);
        }
        if (t == 11) {
            Vec3 c = local(0, 0, 2.4);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 1, 0.2), dirLocal(0, 0, 1), 160, 3.8f, CRIMSON, BLACK_GOLD, 11).send(level());
            slam(c, 3.8, 1.8f, 1.3, CRIMSON, 0.5f);
            voidPuff(c.add(0, 0.5, 0), 20);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
            sound(GWSounds.NP_CHARGE, 0.7f, 1.3f);
        }
    });

    /** Mana Burst (Black): a jet of cursed prana propels the black knight forward. */
    private final ServantAction blackBurst = act("skill1", 18).cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.NP_CHARGE, 1f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(4).b(1).color(CRIMSON).life(12).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FLAME, 30, 0.25f, 0.35f, CRIMSON, 14);
        }
        if (t >= 2 && t <= 11) {
            Vec3 to = aim().subtract(position());
            if (to.horizontalDistance() > 2.2) dashTo(aim(), 1.7);
            else setDeltaMovement(getDeltaMovement().multiply(0.3, 1, 0.3));
            FxUtil.particle(level(), GWParticles.FLAME.get().opt(CRIMSON, 0.5f, 12, -0.02f, 0.85f, FxOptions.GLOWY | FxOptions.ANIMATED),
                    getX(), getY() + 1, getZ(), 6, 0.3, 0.5, 0.3, 0.05);
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(VOID, 0.6f, 8, 0, 0.8f, FxOptions.GLOWY | FxOptions.SPIN),
                    getX(), getY() + 1, getZ(), 2, 0.4, 0.4, 0.4, 0.02);
        }
        if (t == 12) {
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            sound(GWSounds.SWING_HEAVY, 1f, 1.15f);
            swing(4.2, 95, 1.5f, 1.1, new Vec3(1, 0.3, 0.2), new Vec3(0, 0, 1), 190, 1.3f, CRIMSON, BLACK_GOLD);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.1, 1.5)).dir(forward()).a(4f).b(1).color(CRIMSON).life(10).send(level());
        }
    });

    /** Self-Modification: the black king reshapes her body, gaining speed and power. */
    private final ServantAction selfMod = act("skill2", 30).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.artoria_alter.selfmod");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.6f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(4f).b(4).color(CRIMSON).life(20).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(3f).color(CRIMSON).life(120).follow(this).send(level());
        }
        if (t < 15 && t % 3 == 0) {
            Vfx.of(VfxKind.SPIRAL, position().add(0, 0.2, 0)).dir(new Vec3(0, 3, 0)).a(1.5f).b(2).color(CRIMSON).life(10).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0, false, false));
            heal(getMaxHealth() * 0.15f);
            sound(GWSounds.BARRIER, 1.2f, 1.3f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(5).b(1).color(CRIMSON).life(14).send(level());
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_SPARK, 30, 0.4f, 0.6f, BLACK_GOLD, 16);
        }
    });

    /** Excalibur Morgan: the sword of promised victory, dyed black by the mud. */
    private final ServantAction excaliburMorgan = act("np", 110).rooted().cinematic().clash(64, 48, 0xFFB81B68)
            .onTick(this::excaliburMorganTick).onEnd(() -> setFlag(F_REVEALED, false));

    private final ServantAction instinct = act("skill3", 20).cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.artoria_alter.instinct");
            sound(GWSounds.BARRIER, 1f, 1.4f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(CRIMSON).life(400).follow(this).variant(Vfx.P_GLOW).send(level());
        }
        if (t % 4 == 0) Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SPARK, 4, 0.1f, 0.15f, CRIMSON, 18);
    });

    /** Mana Burst (Black) - Surge: The void erupts, consuming all. */
    private final ServantAction blackBurstSurge = act("skill4", 20).cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.artoria_alter.burst_surge");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.6f);
            sound(GWSounds.WIND_BURST, 1.2f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(6).b(1).color(CRIMSON).life(14).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FLAME, 40, 0.3f, 0.45f, CRIMSON, 16);
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SMOKE, 20, 0.4f, 0.6f, VOID, 14);
        }
        if (t >= 2 && t <= 14) {
            Vec3 to = aim().subtract(position());
            if (to.horizontalDistance() > 2.5) dashTo(aim(), 2.2);
            else setDeltaMovement(getDeltaMovement().multiply(0.25, 1.1, 0.25));
            FxUtil.particle(level(), GWParticles.FLAME.get().opt(CRIMSON, 0.55f, 14, -0.02f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED),
                    getX(), getY() + 1, getZ(), 8, 0.4, 0.6, 0.4, 0.05);
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(VOID, 0.7f, 10, 0, 0.85f, FxOptions.GLOWY | FxOptions.SPIN),
                    getX(), getY() + 1, getZ(), 4, 0.5, 0.5, 0.5, 0.03);
            if (t % 3 == 0) {
                for (LivingEntity e : enemiesNear(position().add(0, 1, 0), 3.5)) {
                    if (strike(e, attackDamage() * 1.0f, meleeSource(), 1.2, true)) {
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
                    }
                }
            }
        }
        if (t == 16) {
            setDeltaMovement(getDeltaMovement().multiply(0.15, 1, 0.15));
            sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
            swing(4.5, 100, 1.6f, 1.2, new Vec3(1, 0.4, 0.3), new Vec3(0, 0, 1), 200, 1.4f, CRIMSON, BLACK_GOLD);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.2, 1.8)).dir(forward()).a(5f).b(1).color(CRIMSON).life(12).send(level());
        }
    });

    /** Self-Modification (Ultimate): The black king transcends limits. */
    private final ServantAction selfModUltimate = act("skill5", 35).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.artoria_alter.selfmod_ultimate");
            sound(GWSounds.NP_CHARGE, 2f, 0.5f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(5).color(CRIMSON).life(25).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(5f).color(CRIMSON).life(180).follow(this).send(level());
        }
        if (t < 20 && t % 2 == 0) {
            Vfx.of(VfxKind.SPIRAL, position().add(0, 0.2, 0)).dir(new Vec3(0, 4, 0)).a(2f).b(3).color(CRIMSON).life(12).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 20) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 1, false, false));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 800, 3, false, false));
            heal(getMaxHealth() * 0.25f);
            sound(GWSounds.BARRIER, 1.5f, 1.2f);
            sound(GWSounds.BUFF, 1.8f, 1.1f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(8).b(1).color(CRIMSON).life(18).send(level());
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_SPARK, 40, 0.5f, 0.7f, BLACK_GOLD, 20);
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_SMOKE, 30, 0.6f, 0.8f, VOID, 18);
            Vfx.flash(level(), position(), 1.2f, 80, 0xFFB81B68, 15);
        }
    });

    /** Excalibur Morgan - Vortigern: The black sword's true name, severing fate itself. */
    private final ServantAction excaliburVortigern = act("skill6", 50).rooted().cinematic().cooldown(350).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.artoria_alter.vortigern");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.GATHER, local(0.15, 3.4, 0.35)).a(8f).b(4).colors(CRIMSON, BLACK_GOLD).life(30).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 25 && tg != null) {
            sound(GWSounds.NP_RELEASE, 3f, 0.8f);
            sound(GWSounds.BEAM_ROAR, 3.5f, 0.9f);
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(60));
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(4f).b(6).c(5f).colors(CRIMSON, BLACK_GOLD).life(40).variant(0).range(192).send(level());
            Vfx.of(VfxKind.TORRENT, o).dir(end.subtract(o)).a(4f).colors(CRIMSON, VOID).life(38).variant(1).range(192).send(level());
            Vfx.of(VfxKind.MACH_RINGS, o).dir(d.scale(30)).a(6f).b(8).colors(CRIMSON, BLACK_GOLD).life(28).range(160).send(level());
            Vfx.of(VfxKind.SCREEN_DISTORT, o).a(2f).c(1.5f).d(0.8f).life(35).variant(0).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 18, CRIMSON, 28, true);
            Vfx.flash(level(), o, 1.5f, 100, 0xFFB81B68, 20);
            Vfx.shake(level(), o, 1.5f, 80, 35);
            for (LivingEntity e : enemiesInCapsule(o, end, 3.2)) {
                if (strike(e, attackDamage() * 2.5f, npSource(), 1.0, true)) {
                    e.igniteForSeconds(6);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                }
            }
            Vfx.burst(level(), end, Vfx.P_SMOKE, 30, 0.8f, 0.6f, VOID, 22);
            Vfx.burst(level(), end, Vfx.P_EMBER, 25, 1f, 0.5f, CRIMSON, 20);
        }
    });

    public ArtoriaAlterEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ARTORIA_ALTER;
    }

    private void voidPuff(Vec3 p, int n) {
        FxUtil.particle(level(), GWParticles.SMOKE.get().opt(VOID, 0.7f, 10, 0, 0.82f, FxOptions.GLOWY | FxOptions.SPIN), p.x, p.y, p.z, n, 0.6, 0.4, 0.6, 0.12);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (tickCount % 4 == 0 && current == null && (getTarget() != null)) {
            Vec3 p = local(0.45, 1.0, 0.5);
            FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0x662A0A2A, 0.4f, 8, 0, 0.8f, FxOptions.GLOWY | FxOptions.SPIN), p.x, p.y, p.z, 1, 0.1, 0.3, 0.1, 0.03);
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 8 && dist < 22 && ready(blackBurstSurge) && random.nextInt(120) == 0) return blackBurstSurge;
        if (dist < 15 && ready(selfModUltimate) && (getHealth() < getMaxHealth() * 0.4f || random.nextInt(180) == 0)) return selfModUltimate;
        if (dist > 5 && dist < 18 && ready(blackBurst)) return blackBurst;
        if (dist < 12 && ready(selfMod) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(80) == 0)) return selfMod;
        if (dist <= 3.4 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 40;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return excaliburMorgan;
    }

    @Override
    protected float npManaCost() {
        return 85;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        // Self-Modification passive: reduced damage when empowered
        if (hasEffect(MobEffects.DAMAGE_RESISTANCE) && getEffect(MobEffects.DAMAGE_RESISTANCE).getAmplifier() >= 1) {
            return amount * 0.7f;
        }
        return amount;
    }

    private void excaliburMorganTick(int t, @Nullable LivingEntity tg) {
        Vec3 swordTip = local(0.15, 3.4, 0.35);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.artoria_alter", CRIMSON, BLACK_GOLD, 110);
            speak("grailwar.speech.artoria_alter.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            sound(GWSounds.WIND_BURST, 1.5f, 0.6f);
            setFlag(F_REVEALED, true);
            // the dark wind veil is torn away
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(8).b(1).color(CRIMSON).life(16).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SMOKE, 40, 0.6f, 0.9f, VOID, 14);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4.2f).b(1.5f).d(10).colors(CRIMSON, BLACK_GOLD).life(96).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8) sound(GWSounds.HOLY_CHOIR, 2f, 0.8f);
        if (t >= 4 && t < 62) {
            if (t % 2 == 0) Vfx.of(VfxKind.GATHER, swordTip).a(6f + t * 0.05f).b(2).color(t % 4 == 0 ? CRIMSON : BLACK_GOLD).life(10).variant(Vfx.P_GLOW).send(level());
            if (t % 3 == 0) {
                Vec3 p = position().add((random.nextDouble() - 0.5) * 14, 0.1, (random.nextDouble() - 0.5) * 14);
                FxUtil.particleVel(level(), GWParticles.SPARK.get().opt(CRIMSON, 0.25f, 40, -0.03f, 0.98f, FxOptions.GLOWY), p, new Vec3(0, 0.12, 0));
            }
            if (t % 12 == 0) Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.12, 0)).a(7).b(1).color(CRIMSON).life(20).send(level());
        }
        if (t == 6) Vfx.of(VfxKind.PILLAR, swordTip.subtract(0, 0.5, 0)).a(0.7f).b(40).colors(CRIMSON, BLACK_GOLD).life(52).range(192).send(level());
        if (t == 10) Vfx.of(VfxKind.FLARE, swordTip).a(4f).color(CRIMSON).life(48).follow(this).send(level());
        if (t == 20) {
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.05, 0)).a(5).color(CRIMSON).life(80).send(level());
            Vfx.shake(level(), position(), 0.3f, 40, 36);
        }
        if (t == 40) Vfx.shake(level(), position(), 0.5f, 48, 18);
        if (t == 62) {
            speak("grailwar.speech.artoria_alter.np2");
        }
        if (t == 64) {
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(72));
            actionOrigin = o;
            actionAim = end;
            sound(GWSounds.NP_RELEASE, 3f, 0.85f);
            sound(GWSounds.BEAM_ROAR, 3f, 0.9f);
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(3.2f).b(5).c(4f).colors(CRIMSON, BLACK_GOLD).life(34).variant(0).range(192).send(level());
            Vfx.flash(level(), o, 0.9f, 64, 0xFF4A0000, 22);
            Vfx.shake(level(), o, 1.3f, 64, 30);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(14).b(1).color(CRIMSON).life(24).variant(1).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, o.add(d.scale(2))).dir(d).a(7).b(1).color(BLACK_GOLD).life(14).send(level());
        }
        if (t >= 64 && t <= 96) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 3 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 2.8)) {
                    strike(e, attackDamage() * 1.4f, npSource(), 0.2, true);
                    e.igniteForSeconds(5);
                }
            }
            if (t % 4 == 2) {
                double along = 6 + random.nextDouble() * 60;
                Vec3 p = o.add(d.scale(along));
                Vfx.of(VfxKind.SHOCKWAVE, p).dir(d).a(4 + random.nextFloat() * 3).b(1).color(CRIMSON).life(12).send(level());
                Vfx.burst(level(), p, Vfx.P_SPARK, 16, 0.5f, 0.3f, CRIMSON, 18);
            }
            if (t % 2 == 0) {
                for (int i = 0; i < 4; i++) carve(o.add(d.scale(3 + (t - 64) * 2.1 + i * 0.6)), 2.4, 40);
            }
        }
        if (t == 98) {
            Vec3 o = actionOrigin;
            Vec3 d = actionAim.subtract(o).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = o.add(d.scale(4 + i * 5));
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF301020, 2.2f, 50, -0.01f, 0.92f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                        p.x, p.y, p.z, 4, 1.2, 0.6, 1.2, 0.03);
                FxUtil.particle(level(), GWParticles.EMBER.get().opt(CRIMSON, 0.12f, 40, -0.01f, 0.97f, FxOptions.GLOWY),
                        p.x, p.y, p.z, 6, 1.5, 0.8, 1.5, 0.04);
            }
        }
        if (t == 105) setFlag(F_REVEALED, false);
    }
}
