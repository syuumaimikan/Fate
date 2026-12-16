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
import java.util.*;
import java.util.stream.Collectors;

/**
 * Saber — the King of Knights. Wind-veiled sword, Mana Burst dashes, Gale Release, the protective
 * sheath of the fairy realm, and the holy sword of light.
 */
public class ArthurEntity extends ServantEntity {
    public static final int GOLD = 0xFFFFD86A, BLUE = 0xFF6FA8FF, WIND = 0xFFCFE8FF, WHITE = 0xFFFFFFFF;
    private static final Vec3 UP = new Vec3(0, 1, 0);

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
    private ServantAction burst = act("skill1", 16).cooldown(90).onTick((t, tg) -> {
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
    private ServantAction gale = act("skill2", 28).rooted().cooldown(260).onTick((t, tg) -> {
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
    private final ServantAction excalibur = act("np", 100).rooted().cinematic().clash(58, 48, 0xFFFFDB71)
            .onTick(this::excaliburTick).onEnd(() -> setFlag(F_REVEALED, false));

    private ServantAction avalon = act("skill3", 30).rooted().cooldown(2400).cinematic().onTick((t, tg) -> {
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

    /** Airgetlam: The Holy Sword of Light - fires a concentrated beam of holy light. */
    private ServantAction airgetlam = act("skill4", 24).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arthur.airgetlam");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.8f);
            Vfx.of(VfxKind.GATHER, local(0.2, 1.8, 0.8)).a(4f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.BEAM_ROAR, 2f, 1f);
            sound(GWSounds.HOLY_CHOIR, 1.5f, 1.1f);
            Vec3 from = local(0.2, 1.8, 1.0);
            Vec3 to = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            Vec3 dir = to.subtract(position().add(from)).normalize();

            // Holy beam
            Vfx.of(VfxKind.BEAM, position().add(from)).dir(dir.scale(30)).a(2.5f).b(5).c(4f).colors(GOLD, WHITE).life(25).variant(0).range(96).send(level());
            Vfx.of(VfxKind.BEAM, position().add(from)).dir(dir.scale(25)).a(1.5f).b(3).c(2f).colors(0xFFFFF3C8, GOLD).life(18).variant(0).range(96).send(level());

            // Volumetric light shaft
            Vfx.of(VfxKind.VOLUMETRIC_LIGHT, position().add(from).add(dir.scale(2))).dir(dir).a(2f).b(30).color(GOLD).life(22).send(level());

            // Particle trail
            Vfx.of(VfxKind.PARTICLE_TRAIL, position().add(from)).dir(dir.scale(30)).a(0.5f).b(20).c(8).color(GOLD).variant(Vfx.P_FEATHER).send(level());

            // Damage along beam
            for (LivingEntity e : enemiesInCapsule(position().add(from), to, 2.0)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 1.2, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 100, 1));
                }
            }
            Vfx.shake(level(), position().add(from), 0.8f, 40, 15);
            Vfx.flash(level(), position().add(from), 1.2f, 64, 0xFFFFF3C8, 20);
        }
    });

    /** Fairy Protection: Summons protective fairy shields that absorb damage. */
    private ServantAction fairyProtection = act("skill5", 20).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arthur.fairy_protection");
            sound(GWSounds.BARRIER, 1.3f, 1.1f);
            sound(GWSounds.HOLY_CHOIR, 0.8f, 1.2f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(3f).color(0x80CFE8FF).life(120).follow(this).send(level());
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(4f).b(4).d(8).colors(0x80CFE8FF, WHITE).life(120).variant(Vfx.TEX_SUMMON).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3, false, false));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 2, false, false));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 4, false, false));

            // Extend to nearby allies
            for (LivingEntity e : alliesNear(position(), 12)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1, false, false));
                e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2, false, false));
                Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SPARK, 8, 0.2f, 0.2f, 0x80CFE8FF, 20);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.3f).b(20).colors(0x80CFE8FF, WHITE).life(25).send(level());
            sound(GWSounds.HEAL, 1.5f, 1.1f);
        }
    });

    /** Mana Burst (Air): Enhanced aerial dash with wind blades. */
    private ServantAction manaBurstAir = act("skill6", 18).cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.arthur.burst_air");
            sound(GWSounds.WIND_BURST, 1.2f, 0.7f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(5).b(1).color(BLUE).life(14).send(level());
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_FLAME, 35, 0.3f, 0.4f, BLUE, 16);
            setNoGravity(true);
        }
        if (t >= 2 && t <= 12) {
            Vec3 to = aim().subtract(position());
            if (to.horizontalDistance() > 2.5) dashTo(aim(), 2.0);
            else setDeltaMovement(getDeltaMovement().multiply(0.2, 1.2, 0.2));

            // Wind blades trail
            if (t % 2 == 0) {
                FxUtil.particle(level(), GWParticles.WIND.get().opt(WIND, 0.6f, 10, 0, 0.85f, FxOptions.GLOWY | FxOptions.SPIN),
                        getX(), getY() + 1, getZ(), 8, 0.5, 0.5, 0.5, 0.05);
                FxUtil.particle(level(), GWParticles.SLASH.get().opt(0x80CFE8FF, 0.5f, 14, -0.02f, 0.9f, FxOptions.GLOWY | FxOptions.ANIMATED),
                        getX(), getY() + 1.2, getZ(), 3, 0.3, 0.4, 0.3, 0.03);
            }
            // Slash projectiles while dashing
            if (t % 3 == 0 && tg != null) {
                Vec3 slashFrom = local(0, 1.3, 1.0);
                Vec3 slashDir = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(slashFrom)).normalize();
                Vfx.of(VfxKind.SLASH, position().add(slashFrom)).dir(slashDir).a(1.5f).b(60).c(45).colors(WIND, WHITE).life(10).send(level());
                for (LivingEntity e : enemiesInCapsule(position().add(slashFrom), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                    if (strike(e, attackDamage() * 0.8f, meleeSource(), 0.6, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 0.4, 0));
                    }
                }
            }
        }
        if (t == 14) {
            setNoGravity(false);
            setDeltaMovement(getDeltaMovement().multiply(0.2, 1, 0.2));
            sound(GWSounds.SWING_HEAVY, 1f, 1.3f);
            swing(4.5, 100, 1.5f, 1.0, new Vec3(1, 0.5, 0.3), new Vec3(0, 0, 1), 200, 1.5f, BLUE, WHITE);
            Vfx.of(VfxKind.SHOCKWAVE, local(0, 1.2, 1.8)).dir(forward()).a(4f).b(1).color(BLUE).life(12).send(level());
        }
    });

    public ArthurEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ARTHUR;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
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
        // Long range: Airgetlam (beam)
        if (dist > 8 && dist < 25 && ready(airgetlam) && random.nextInt(80) == 0) return airgetlam;
        // Medium range: Mana Burst Air (aerial dash with wind blades)
        if (dist > 5 && dist < 20 && ready(manaBurstAir) && random.nextInt(100) == 0) return manaBurstAir;
        // Medium range: Fairy Protection (defensive buff for self + allies)
        if (dist < 15 && ready(fairyProtection) && (getHealth() < getMaxHealth() * 0.5f || alliesNear(position(), 10).size() >= 2 || random.nextInt(150) == 0)) return fairyProtection;
        // Medium range: Burst (original)
        if (dist > 5 && dist < 18 && ready(burst)) return burst;
        // Close range: Gale Release (AoE wind hammer)
        if (dist < 11 && ready(gale) && (enemiesNear(position(), 6).size() >= 3 || random.nextInt(60) == 0)) return gale;
        // Melee combo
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
            // Phase 0: Charge - Wind veil shatters, golden light gathers
            Vfx.npTitle(level(), position(), "grailwar.np.arthur", GOLD, 0xFF3F6FD8, 100);
            speak("grailwar.speech.arthur.np1");
            sound(GWSounds.WIND_BURST, 1.5f, 0.7f);
            sound(GWSounds.NP_CHARGE, 2f, 1f);
            setFlag(F_REVEALED, true);

            // Cinematic charge: time dilation, vignette
            Vfx.timeDilation(level(), position(), 1f, 50, 0.4f, 0.6f, 0.4f);
            Vfx.chromaticAberration(level(), position(), 0.4f, 40, 0.2f, 0.1f);

            // Wind veil shatters
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1, 0)).a(10).b(1).color(WIND).life(20).send(level());
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_WIND, 60, 0.8f, 1.2f, WIND, 18);
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_FEATHER, 30, 0.5f, 0.3f, WHITE, 25);

            // Golden magic circle forming
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2f).d(12).colors(GOLD, WHITE).life(96).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.magicCircle3D(level(), position().add(0, 0.05, 0), UP, 6f, 4, 1.5f, 0.6f, Vfx.TEX_SUMMON, this);
        }
        if (t == 8) {
            sound(GWSounds.HOLY_CHOIR, 2.5f, 1f);
            Vfx.of(VfxKind.FLARE, position().add(0, 2, 0)).a(1.3f).color(GOLD).life(35).follow(this).send(level());
        }
        if (t >= 4 && t < 56) {
            if (t % 2 == 0) {
                Vfx.of(VfxKind.GATHER, swordTip).a(6f + t * 0.05f).b(2).color(t % 4 == 0 ? GOLD : WHITE).life(10).variant(Vfx.P_GLOW).send(level());
                // Divine light particles
                FxUtil.particle(level(), GWParticles.FLAME.get().opt(GOLD, 0.3f, 20, -0.01f, 0.97f, FxOptions.GLOWY | FxOptions.ANIMATED | FxOptions.FADE_IN),
                        swordTip.x, swordTip.y, swordTip.z, 1, 0, 0.1, 0, 0.02);
            }
            if (t % 3 == 0) {
                Vec3 p = position().add((random.nextDouble() - 0.5) * 14, 0.1, (random.nextDouble() - 0.5) * 14);
                FxUtil.particleVel(level(), GWParticles.SPARK.get().opt(GOLD, 0.25f, 40, -0.03f, 0.98f, FxOptions.GLOWY), p, new Vec3(0, 0.12, 0));
                FxUtil.particle(level(), GWParticles.GLOW.get().opt(GOLD, 0.2f, 15, 0, 0.99f, FxOptions.ADDITIVE | FxOptions.EMISSIVE | FxOptions.SPIN | FxOptions.FADE_IN),
                        p.x, p.y, p.z, 1, 0, 0.08, 0, 0.01);
            }
            if (t % 12 == 0) {
                Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.12, 0)).a(8).b(1).color(GOLD).life(25).send(level());
                Vfx.chromaticAberration(level(), position(), 0.2f, 10, 0.1f, 0.05f);
            }
        }
        if (t == 6) {
            Vfx.of(VfxKind.EXCALIBUR_CHARGE, local(0.15, 1.35, 0.35)).dir(forward())
                    .life(52).follow(this).range(128).send(level());
        }
        if (t == 10) {
            Vfx.of(VfxKind.FLARE, swordTip).a(1.2f).color(GOLD).life(40).follow(this).send(level());
        }
        if (t == 20) {
            Vfx.of(VfxKind.GROUND_CRACK, position().add(0, 0.05, 0)).a(6).color(GOLD).life(100).send(level());
            Vfx.shake(level(), position(), 0.3f, 50, 40);
            Vfx.screenDistort(level(), position(), 0.8f, 20, 0.4f, 0.5f, 0.5f, 0);
        }
        if (t == 30) {
            sound(GWSounds.HOLY_CHOIR, 2f, 0.9f);
            Vfx.timeDilation(level(), position(), 0.8f, 15, 0.5f, 0.7f, 0.5f);
        }
        if (t == 40) {
            Vfx.shake(level(), position(), 0.6f, 60, 25);
            Vfx.flash(level(), position().add(0, 2, 0), 1f, 80, 0xFFFFF3C8, 15);
        }
        if (t == 56) {
            speak("grailwar.speech.arthur.np2");
            // Phase 1: Name card
            Vfx.npCinematic(level(), position(), 1, 20, true, true, ServantType.ARTHUR.ordinal(), this);
        }
        if (t == 58) {
            // Phase 2: Release - Excalibur!
            Vec3 o = position().add(0, 1.3, 0).add(forward().scale(1.2));
            Vec3 d = aimDir();
            if (Math.abs(d.y) > 0.6) d = new Vec3(d.x, Math.signum(d.y) * 0.6, d.z).normalize();
            Vec3 end = o.add(d.scale(100));
            actionOrigin = o;
            actionAim = end;

            sound(GWSounds.NP_RELEASE, 3.5f, 0.9f);
            sound(GWSounds.BEAM_ROAR, 3.5f, 1f);
            sound(GWSounds.HOLY_CHOIR, 3f, 1.1f);

            // Holy beam with divine light
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(4f).b(6).c(5f).colors(GOLD, WHITE).life(40).variant(0).range(256).send(level());
            Vfx.of(VfxKind.BEAM, o).dir(end.subtract(o)).a(2f).b(4).c(3f).colors(0xFFFFF3C8, GOLD).life(30).variant(0).range(256).send(level());

            // Volumetric light shaft
            Vfx.of(VfxKind.VOLUMETRIC_LIGHT, o.add(d.scale(2))).dir(d).a(3f).b(80).color(GOLD).life(35).send(level());
            // The golden river of light, with crimson trails racing alongside it.
            Vfx.of(VfxKind.TORRENT, o).dir(end.subtract(o)).a(4.6f).colors(0xFFFFD27A, 0xFFFF3A4A).life(36).range(256).send(level());
            Vfx.of(VfxKind.MACH_RINGS, o).dir(d.scale(40)).a(6.5f).b(8).colors(GOLD, WHITE).life(26).range(200).send(level());

            // Screen effects
            Vfx.flash(level(), o, 1.5f, 128, 0xFFFFF3C8, 30);
            Vfx.shake(level(), o, 1.8f, 100, 40);
            Vfx.screenDistort(level(), o, 1.5f, 25, 0.8f, 0.5f, 0.5f, 0);
            Vfx.counterClash(level(), o, 2.5f, 20, 0.15f, 1f, ServantType.ARTHUR.ordinal());

            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(GOLD).life(30).variant(1).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, o.add(d.scale(3))).dir(d).a(10).b(1).color(WHITE).life(20).send(level());

            // Holy particle burst
            Vfx.burst(level(), o, Vfx.P_FEATHER, 50, 0.8f, 0.5f, WHITE, 30);
            Vfx.burst(level(), o, Vfx.P_FLAME, 30, 1f, 0.4f, GOLD, 25);
            Vfx.burst(level(), o, Vfx.P_GLOW, 40, 1.2f, 0.5f, GOLD, 28);
        }
        if (t >= 58 && t <= 90) {
            Vec3 o = actionOrigin;
            Vec3 end = actionAim;
            Vec3 d = end.subtract(o).normalize();
            if (t % 3 == 1) {
                for (LivingEntity e : enemiesInCapsule(o, end, 3.5)) {
                    if (strike(e, attackDamage() * 2.0f, npSource(), 0.5, true)) {
                        e.igniteForSeconds(6);
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                    }
                }
            }
            if (t % 4 == 2) {
                double along = 8 + random.nextDouble() * 80;
                Vec3 p = o.add(d.scale(along));
                Vfx.of(VfxKind.SHOCKWAVE, p).dir(d).a(5 + random.nextFloat() * 4).b(1).color(GOLD).life(15).send(level());
                Vfx.burst(level(), p, Vfx.P_SPARK, 20, 0.6f, 0.4f, GOLD, 20);
                Vfx.burst(level(), p, Vfx.P_FEATHER, 10, 0.4f, 0.3f, WHITE, 15);
            }
            if (t % 2 == 0) {
                for (int i = 0; i < 4; i++) carve(o.add(d.scale(5 + (t - 58) * 2.5 + i * 0.8)), 3, 50);
            }
        }
        if (t >= 62 && t <= 82 && t % 5 == 2) {
            // The canyon the river carves stays scorched behind it.
            Vec3 o = actionOrigin;
            Vec3 d = actionAim.subtract(o).normalize();
            Vec3 scar = o.add(d.scale(8 + (t - 62) * 3.4)).add(0, -1.25, 0);
            Vfx.of(VfxKind.MOLTEN_FIELD, scar).a(6.5f).colors(0xFFFF9A3A, 0xFFFFE6A8).life(70).variant(1).range(160).send(level());
        }
        if (t == 86) {
            // Finale: a cross of light stands where the river ends.
            Vec3 o = actionOrigin;
            Vec3 d = actionAim.subtract(o).normalize();
            Vfx.of(VfxKind.CELESTIAL_CROSS, o.add(d.scale(48)).add(0, -1.3, 0)).dir(d).a(16).colors(GOLD, WHITE).life(26).range(200).send(level());
            Vfx.impactFrame(level(), o.add(d.scale(48)), Vfx.INK_GOLD, 6);
        }
        if (t == 80) {
            // Phase 3: Impact
            Vfx.npCinematic(level(), position(), 3, 15, true, false, ServantType.ARTHUR.ordinal(), this);
        }
        if (t == 92) {
            // Phase 4: Aftermath - fading light
            Vfx.npCinematic(level(), position(), 4, 30, false, false, ServantType.ARTHUR.ordinal(), this);
            Vec3 o = actionOrigin;
            Vec3 d = actionAim.subtract(o).normalize();
            for (int i = 0; i < 16; i++) {
                Vec3 p = o.add(d.scale(6 + i * 6));
                FxUtil.particle(level(), GWParticles.SMOKE.get().opt(0xFF6A6050, 2.5f, 60, -0.01f, 0.92f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                        p.x, p.y, p.z, 6, 1.5, 0.8, 1.5, 0.04);
                FxUtil.particle(level(), GWParticles.EMBER.get().opt(GOLD, 0.15f, 50, -0.01f, 0.97f, FxOptions.GLOWY),
                        p.x, p.y, p.z, 8, 2, 1, 2, 0.05);
                FxUtil.particle(level(), GWParticles.FEATHER.get().opt(WHITE, 0.3f, 25, 0.02f, 0.96f, FxOptions.SPIN | FxOptions.FADE_IN | FxOptions.NO_COLLIDE | FxOptions.GLOWY),
                        p.x, p.y, p.z, 1, 0, 0.05, 0, 0.01);
            }
        }
        if (t == 99) setFlag(F_REVEALED, false);
    }

    @Override
    protected SkillTree createSkillTree() {
        SkillTree tree = new SkillTree();

        // Base skills (tier 1)
        SkillNode skill1 = SkillNode.builder("skill1", "Mana Burst", SkillBranch.OFFENSE)
                .tier(1).cost(0).description("Jet of prana propels forward for a devastating strike")
                .build();
        SkillNode skill2 = SkillNode.builder("skill2", "Gale Release", SkillBranch.OFFENSE)
                .tier(1).cost(0).description("Unleash the wind sheath as a hammer of air")
                .build();
        SkillNode skill3 = SkillNode.builder("skill3", "Avalon", SkillBranch.DEFENSE)
                .tier(1).cost(0).description("The Everdistant Utopia - absolute defense and regeneration")
                .build();
        SkillNode skill4 = SkillNode.builder("skill4", "Airgetlam", SkillBranch.OFFENSE)
                .tier(1).cost(0).description("Holy sword of light - concentrated beam of holy light")
                .build();
        SkillNode skill5 = SkillNode.builder("skill5", "Fairy Protection", SkillBranch.SUPPORT)
                .tier(1).cost(0).description("Summons protective fairy shields for self and allies")
                .build();
        SkillNode skill6 = SkillNode.builder("skill6", "Mana Burst (Air)", SkillBranch.UTILITY)
                .tier(1).cost(0).description("Enhanced aerial dash with wind blades")
                .build();

        // Tier 2 upgrades - branching paths
        // Mana Burst -> Mana Burst: Overdrive (more damage) OR Mana Burst: Chain (multi-target)
        SkillNode skill1a = SkillNode.builder("skill1_overdrive", "Mana Burst: Overdrive", SkillBranch.OFFENSE)
                .tier(2).cost(2).parent(skill1)
                .description("Increased dash distance and damage, leaves explosive wake")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.burst = a.act("skill1", 16).cooldown(80).onTick((t, tg) -> {
                            if (t == 0) {
                                a.sound(GWSounds.WIND_BURST, 1f, 0.7f);
                                Vfx.of(VfxKind.SHOCKWAVE, a.position().add(0, 0.2, 0)).a(5).b(1).color(BLUE).life(14).send(a.level());
                                Vfx.burst(a.level(), a.position().add(0, 1, 0), Vfx.P_FLAME, 40, 0.3f, 0.4f, BLUE, 16);
                            }
                            if (t >= 2 && t <= 10) {
                                Vec3 to = a.aim().subtract(a.position());
                                if (to.horizontalDistance() > 2.5) a.dashTo(a.aim(), 1.8);
                                else a.setDeltaMovement(a.getDeltaMovement().multiply(0.2, 1, 0.2));
                                if (t % 3 == 0) Vfx.of(VfxKind.SHOCKWAVE, a.position()).a(2).b(1).color(BLUE).life(8).send(a.level());
                            }
                            if (t == 12) {
                                a.sound(GWSounds.SWING_HEAVY, 1.1f, 1.3f);
                                a.swing(4.5, 100, 1.6f, 1.1f, new Vec3(1, 0.4, 0.3), new Vec3(0, 0, 1), 200, 1.3f, BLUE, WHITE);
                                Vfx.of(VfxKind.BURST, a.local(0, 1.2, 2.0)).dir(a.forward()).a(4f).b(2).color(BLUE).life(12).send(a.level());
                            }
                        });
                    }
                })
                .build();

        SkillNode skill1b = SkillNode.builder("skill1_chain", "Mana Burst: Chain", SkillBranch.OFFENSE)
                .tier(2).cost(2).parent(skill1)
                .description("Shorter cooldown, strikes up to 3 enemies in a line")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.burst = a.act("skill1", 14).cooldown(60).onTick((t, tg) -> {
                            if (t == 0) {
                                a.sound(GWSounds.WIND_BURST, 1f, 0.8f);
                                Vfx.of(VfxKind.SHOCKWAVE, a.position().add(0, 0.2, 0)).a(3).b(1).color(BLUE).life(10).send(a.level());
                            }
                            if (t >= 2 && t <= 8) {
                                Vec3 to = a.aim().subtract(a.position());
                                if (to.horizontalDistance() > 2.0) a.dashTo(a.aim(), 1.3);
                                else a.setDeltaMovement(a.getDeltaMovement().multiply(0.3, 1, 0.3));
                            }
                            if (t == 8) {
                                a.setDeltaMovement(a.getDeltaMovement().multiply(0.2, 1, 0.2));
                                a.sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
                                for (int i = 0; i < 3; i++) {
                                    a.swing(3.5, 70, 1.0f, 0.7f, new Vec3(1, 0.2, 0.2), new Vec3(0, 0, 1), 150, 1.0f, BLUE, WHITE);
                                    if (tg != null && i < 2) a.dashTo(a.aim(), 0.8);
                                }
                            }
                        });
                    }
                })
                .build();

        skill1.children = new SkillNode[]{skill1a, skill1b};

        // Gale Release -> Gale Release: Storm (wider AoE) OR Gale Release: Vacuum (pulls enemies)
        SkillNode skill2a = SkillNode.builder("skill2_storm", "Gale Release: Storm", SkillBranch.OFFENSE)
                .tier(2).cost(3).parent(skill2)
                .description("Massive AoE windstorm, hits all enemies in 16 block radius")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.gale = a.act("skill2", 32).rooted().cooldown(240).onTick((t, tg) -> {
                            if (t == 0) {
                                a.sound(GWSounds.WIND_BURST, 0.8f, 0.5f);
                                Vfx.of(VfxKind.GATHER, a.local(0.2, 1.6, 0.6)).a(4f).b(4).color(WIND).life(20).variant(Vfx.P_WIND).send(a.level());
                            }
                            if (t < 18 && t % 2 == 0) {
                                Vfx.of(VfxKind.SPIRAL, a.position().add(0, 0.2, 0)).dir(new Vec3(0, 3, 0)).a(1.5f).b(3).color(WIND).life(12).variant(Vfx.P_WIND).send(a.level());
                            }
                            if (t == 20) {
                                Vec3 o = a.position().add(0, 1.2, 0);
                                a.sound(GWSounds.WIND_BURST, 2f, 1.1f);
                                a.sound(GWSounds.BIG_IMPACT, 0.8f, 1.8f);
                                for (LivingEntity en : a.enemiesNear(o, 16)) {
                                    if (a.strike(en, a.attackDamage() * 1.2f, a.meleeSource(), 2.0, true)) {
                                        en.setDeltaMovement(en.getDeltaMovement().add(0, 0.8, 0));
                                        en.hurtMarked = true;
                                    }
                                }
                                Vfx.of(VfxKind.SHOCKWAVE, o).a(8f).b(2).color(WIND).life(16).send(a.level());
                                Vfx.burst(a.level(), o, Vfx.P_WIND, 50, 0.8f, 1.2f, WIND, 20);
                            }
                        });
                    }
                })
                .build();

        SkillNode skill2b = SkillNode.builder("skill2_vacuum", "Gale Release: Vacuum", SkillBranch.OFFENSE)
                .tier(2).cost(3).parent(skill2)
                .description("Pulls enemies toward center before unleashing wind hammer")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.gale = a.act("skill2", 30).rooted().cooldown(280).onTick((t, tg) -> {
                            if (t == 0) {
                                a.sound(GWSounds.WIND_BURST, 0.6f, 0.6f);
                                Vfx.of(VfxKind.GATHER, a.local(0.2, 1.6, 0.6)).a(3f).b(3).color(WIND).life(16).variant(Vfx.P_WIND).send(a.level());
                            }
                            if (t < 15 && t % 3 == 0) {
                                Vfx.of(VfxKind.SPIRAL, a.position().add(0, 0.2, 0)).dir(new Vec3(0, 2.5, 0)).a(1.2f).b(2).color(WIND).life(10).variant(Vfx.P_WIND).send(a.level());
                            }
                            if (t >= 5 && t <= 14) {
                                // Pull enemies
                                for (LivingEntity en : a.enemiesNear(a.position(), 12)) {
                                    Vec3 toCenter = a.position().subtract(en.position());
                                    double dist = toCenter.horizontalDistance();
                                    if (dist > 1.5) en.setDeltaMovement(en.getDeltaMovement().add(toCenter.normalize().scale(0.4)));
                                }
                            }
                            if (t == 16) {
                                Vec3 o = a.position().add(0, 1.2, 0);
                                Vec3 d = a.aimDir();
                                a.sound(GWSounds.WIND_BURST, 1.6f, 1f);
                                a.sound(GWSounds.BIG_IMPACT, 0.6f, 1.6f);
                                Vfx.of(VfxKind.SPIRAL, o).dir(d.scale(13)).a(1.6f).b(5).color(WIND).life(14).variant(Vfx.P_WIND).send(a.level());
                                for (LivingEntity en : a.enemiesInCapsule(o, o.add(d.scale(13)), 2.8)) {
                                    if (a.strike(en, a.attackDamage() * 1.6f, a.meleeSource(), 3.0, true)) {
                                        en.setDeltaMovement(en.getDeltaMovement().add(d.x * 0.8, 0.6, d.z * 0.8));
                                        en.hurtMarked = true;
                                    }
                                }
                            }
                        });
                    }
                })
                .build();

        skill2.children = new SkillNode[]{skill2a, skill2b};

        // Avalon -> Avalon: Everdistant (longer duration, full heal) OR Avalon: Sanctuary (protects allies)
        SkillNode skill3a = SkillNode.builder("skill3_everdistant", "Avalon: Everdistant", SkillBranch.DEFENSE)
                .tier(2).cost(4).parent(skill3)
                .description("Extends duration to 30s, full heal, grants temporary immortality")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.avalon = a.act("skill3", 40).rooted().cooldown(2000).cinematic().onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.avalon");
                                a.sound(GWSounds.BARRIER, 1.5f, 1.2f);
                                a.sound(GWSounds.HOLY_CHOIR, 1f, 1.4f);
                                Vfx.of(VfxKind.DOME, a.position().add(0, 0.1, 0)).a(3.5f).color(GOLD).life(120).follow(a).send(a.level());
                                Vfx.of(VfxKind.CIRCLE, a.position().add(0, 0.05, 0)).a(4f).b(4).d(8).colors(GOLD, WHITE).life(120).variant(Vfx.TEX_SUMMON).follow(a).send(a.level());
                                a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 5, false, false));
                                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 5, false, false));
                                a.heal(a.getMaxHealth());
                            }
                            if (t % 3 == 0) Vfx.burst(a.level(), a.position().add(0, 1, 0), Vfx.P_SPARK, 8, 0.15f, 0.2f, GOLD, 25);
                        });
                    }
                })
                .build();

        SkillNode skill3b = SkillNode.builder("skill3_sanctuary", "Avalon: Sanctuary", SkillBranch.SUPPORT)
                .tier(2).cost(3).parent(skill3)
                .description("Creates a sanctuary zone protecting all allies within 20 blocks")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.avalon = a.act("skill3", 35).rooted().cooldown(1800).cinematic().onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.avalon");
                                a.sound(GWSounds.BARRIER, 1.3f, 1.1f);
                                a.sound(GWSounds.HOLY_CHOIR, 0.8f, 1.3f);
                                Vec3 center = a.position();
                                Vfx.of(VfxKind.DOME, center.add(0, 0.1, 0)).a(6f).color(0xA0CFE8FF).life(200).send(a.level());
                                Vfx.of(VfxKind.CIRCLE, center.add(0, 0.05, 0)).a(7f).b(5).d(20).colors(0xA0CFE8FF, WHITE).life(200).variant(Vfx.TEX_SUMMON).send(a.level());
                                for (LivingEntity ally : a.alliesNear(center, 20)) {
                                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 3, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 2, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 5, false, false));
                                    ally.heal(ally.getMaxHealth() * 0.3f);
                                    Vfx.burst(a.level(), ally.position().add(0, 1, 0), Vfx.P_SPARK, 6, 0.2f, 0.2f, 0xA0CFE8FF, 20);
                                }
                                Vfx.of(VfxKind.BURST, center.add(0, 1.5, 0)).a(0.5f).b(30).colors(0xA0CFE8FF, WHITE).life(30).send(a.level());
                                a.sound(GWSounds.HEAL, 2f, 1.2f);
                            }
                        });
                    }
                })
                .build();

        skill3.children = new SkillNode[]{skill3a, skill3b};

        // Airgetlam -> Airgetlam: Radiant (wider beam, more damage) OR Airgetlam: Judgment (homing beams)
        SkillNode skill4a = SkillNode.builder("skill4_radiant", "Airgetlam: Radiant", SkillBranch.OFFENSE)
                .tier(2).cost(3).parent(skill4)
                .description("Wider beam, applies holy fire, ignores armor")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.airgetlam = a.act("skill4", 28).rooted().cooldown(160).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.airgetlam");
                                a.sound(GWSounds.NP_CHARGE, 1.8f, 0.7f);
                                Vfx.of(VfxKind.GATHER, a.local(0.2, 1.8, 0.8)).a(5f).b(5).color(GOLD).life(24).variant(Vfx.P_GLOW).send(a.level());
                            }
                            if (t == 14 && tg != null) {
                                a.sound(GWSounds.BEAM_ROAR, 2.5f, 1.1f);
                                a.sound(GWSounds.HOLY_CHOIR, 2f, 1.2f);
                                Vec3 from = a.local(0.2, 1.8, 1.0);
                                Vec3 to = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
                                Vec3 dir = to.subtract(a.position().add(from)).normalize();

                                Vfx.of(VfxKind.BEAM, a.position().add(from)).dir(dir.scale(35)).a(3.5f).b(6).c(5f).colors(GOLD, WHITE).life(30).variant(0).range(96).send(a.level());
                                Vfx.of(VfxKind.VOLUMETRIC_LIGHT, a.position().add(from).add(dir.scale(2))).dir(dir).a(3f).b(40).color(GOLD).life(25).send(a.level());

                                for (LivingEntity en : a.enemiesInCapsule(a.position().add(from), to, 3.0)) {
                                    if (a.strike(en, a.magicPower() * 3.0f, a.magicSource(null), 1.5, true)) {
                                        en.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                                        en.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100, 1));
                                        en.igniteForSeconds(5);
                                    }
                                }
                                Vfx.shake(a.level(), a.position().add(from), 1.0f, 50, 20);
                            }
                        });
                    }
                })
                .build();

        SkillNode skill4b = SkillNode.builder("skill4_judgment", "Airgetlam: Judgment", SkillBranch.OFFENSE)
                .tier(2).cost(3).parent(skill4)
                .description("Fires 3 homing beams that track enemies")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.airgetlam = a.act("skill4", 30).rooted().cooldown(200).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.airgetlam");
                                a.sound(GWSounds.NP_CHARGE, 1.5f, 0.8f);
                                Vfx.of(VfxKind.GATHER, a.local(0.2, 1.8, 0.8)).a(4f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(a.level());
                            }
                            if (t == 12 && tg != null) {
                                a.sound(GWSounds.BEAM_ROAR, 2f, 1f);
                                a.sound(GWSounds.HOLY_CHOIR, 1.5f, 1.1f);
                                Vec3 from = a.local(0.2, 1.8, 1.0);
                                List<LivingEntity> targets = new ArrayList<>(a.enemiesNear(a.position(), 30));
                                targets.sort(Comparator.comparingDouble(ent -> ent.distanceToSqr(tg)));
                                for (int i = 0; i < Math.min(3, targets.size()); i++) {
                                    LivingEntity target = targets.get(i);
                                    Vec3 to = target.position().add(0, target.getBbHeight() * 0.5, 0);
                                    Vec3 dir = to.subtract(a.position().add(from)).normalize();
                                    Vfx.of(VfxKind.BEAM, a.position().add(from)).dir(dir.scale(25)).a(2f).b(4).c(3f).colors(GOLD, WHITE).life(20).variant(0).range(96).send(a.level());
                                    for (LivingEntity en : a.enemiesInCapsule(a.position().add(from), to, 1.5)) {
                                        if (a.strike(en, a.magicPower() * 2.0f, a.magicSource(null), 1.0, true)) {
                                            en.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
                                        }
                                    }
                                }
                                Vfx.shake(a.level(), a.position().add(from), 0.8f, 40, 15);
                            }
                        });
                    }
                })
                .build();

        skill4.children = new SkillNode[]{skill4a, skill4b};

        // Fairy Protection -> Fairy Protection: Blessing (stronger buffs) OR Fairy Protection: Ward (reflects damage)
        SkillNode skill5a = SkillNode.builder("skill5_blessing", "Fairy Blessing", SkillBranch.SUPPORT)
                .tier(2).cost(2).parent(skill5)
                .description("Stronger buffs, adds magic resistance and speed boost to allies")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.fairyProtection = a.act("skill5", 22).rooted().cooldown(280).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.fairy_protection");
                                a.sound(GWSounds.BARRIER, 1.5f, 1.2f);
                                a.sound(GWSounds.HOLY_CHOIR, 1f, 1.3f);
                                Vfx.of(VfxKind.DOME, a.position().add(0, 0.1, 0)).a(3.5f).color(0xA0CFE8FF).life(160).follow(a).send(a.level());
                            }
                            if (t == 12) {
                                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 4, false, false));
                                a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 3, false, false));
                                a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 1, false, false));
                                for (LivingEntity ally : a.alliesNear(a.position(), 15)) {
                                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 1, false, false));
                                    Vfx.burst(a.level(), ally.position().add(0, 1, 0), Vfx.P_SPARK, 10, 0.2f, 0.2f, 0xA0CFE8FF, 25);
                                }
                                Vfx.of(VfxKind.BURST, a.position().add(0, 1.5, 0)).a(0.4f).b(25).colors(0xA0CFE8FF, WHITE).life(30).send(a.level());
                                a.sound(GWSounds.HEAL, 1.8f, 1.2f);
                            }
                        });
                    }
                })
                .build();

        SkillNode skill5b = SkillNode.builder("skill5_ward", "Fairy Ward", SkillBranch.DEFENSE)
                .tier(2).cost(3).parent(skill5)
                .description("Reflects 50% of damage back to attackers, grants thorns effect")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.fairyProtection = a.act("skill5", 20).rooted().cooldown(320).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.fairy_protection");
                                a.sound(GWSounds.BARRIER, 1.3f, 1.1f);
                                a.sound(GWSounds.HOLY_CHOIR, 0.8f, 1.2f);
                                Vfx.of(VfxKind.DOME, a.position().add(0, 0.1, 0)).a(3f).color(0x80FFD700).life(120).follow(a).send(a.level());
                            }
                            if (t == 10) {
                                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3, false, false));
                                a.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3, false, false));
                                a.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2, false, false));
                                for (LivingEntity ally : a.alliesNear(a.position(), 12)) {
                                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
                                    ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 3, false, false));
                                    Vfx.burst(a.level(), ally.position().add(0, 1, 0), Vfx.P_SPARK, 8, 0.2f, 0.2f, 0x80FFD700, 20);
                                }
                                Vfx.of(VfxKind.BURST, a.position().add(0, 1.5, 0)).a(0.3f).b(20).colors(0x80FFD700, WHITE).life(25).send(a.level());
                                a.sound(GWSounds.HEAL, 1.5f, 1.1f);
                            }
                        });
                    }
                })
                .build();

        skill5.children = new SkillNode[]{skill5a, skill5b};

        // Mana Burst Air -> Mana Burst: Skyward (vertical mobility) OR Mana Burst: Tempest (AoE wind slash)
        SkillNode skill6a = SkillNode.builder("skill6_skyward", "Mana Burst: Skyward", SkillBranch.UTILITY)
                .tier(2).cost(2).parent(skill6)
                .description("Launches high into air, enables aerial combat, ground slam on landing")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.manaBurstAir = a.act("skill6", 25).cooldown(180).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.burst_air");
                                a.sound(GWSounds.WIND_BURST, 1.4f, 0.6f);
                                Vfx.of(VfxKind.SHOCKWAVE, a.position().add(0, 0.2, 0)).a(6).b(1).color(BLUE).life(16).send(a.level());
                                a.setDeltaMovement(0, 1.5, 0);
                                a.setNoGravity(true);
                            }
                            if (t >= 2 && t <= 15) {
                                a.setNoGravity(true);
                                if (t % 2 == 0) {
                                    Vfx.burst(a.level(), a.position().add(0, 1, 0), Vfx.P_FLAME, 20, 0.3f, 0.4f, BLUE, 14);
                                }
                                if (tg != null && t % 4 == 0) {
                                    Vec3 slashFrom = a.local(0, 1.3, 1.0);
                                    Vec3 slashDir = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(a.position().add(slashFrom)).normalize();
                                    Vfx.of(VfxKind.SLASH, a.position().add(slashFrom)).dir(slashDir).a(1.5f).b(80).c(60).colors(WIND, WHITE).life(12).send(a.level());
                                }
                            }
                            if (t == 20) {
                                a.setNoGravity(false);
                                a.sound(GWSounds.SLAM, 1.5f, 1.2f);
                                Vfx.of(VfxKind.SHOCKWAVE, a.position().add(0, 0.1, 0)).a(8f).b(2).color(BLUE).life(16).send(a.level());
                                for (LivingEntity en : a.enemiesNear(a.position(), 6)) {
                                    a.strike(en, a.attackDamage() * 2.0f, a.meleeSource(), 2.5, true);
                                    en.setDeltaMovement(en.getDeltaMovement().add(0, 0.8, 0));
                                }
                            }
                        });
                    }
                })
                .build();

        SkillNode skill6b = SkillNode.builder("skill6_tempest", "Mana Burst: Tempest", SkillBranch.OFFENSE)
                .tier(2).cost(3).parent(skill6)
                .description("Creates a swirling tempest of wind blades around the knight")
                .onUnlock(e -> {
                    if (e instanceof ArthurEntity a) {
                        a.manaBurstAir = a.act("skill6", 30).cooldown(200).onTick((t, tg) -> {
                            if (t == 0) {
                                a.speak("grailwar.speech.arthur.burst_air");
                                a.sound(GWSounds.WIND_BURST, 1.2f, 0.7f);
                                Vfx.of(VfxKind.SHOCKWAVE, a.position().add(0, 0.2, 0)).a(5).b(1).color(BLUE).life(14).send(a.level());
                            }
                            if (t >= 2 && t <= 20) {
                                // Spinning wind blades
                                double angle = (t - 2) * Math.PI / 4;
                                for (int i = 0; i < 4; i++) {
                                    double a2 = angle + i * Math.PI / 2;
                                    Vec3 dir = new Vec3(Math.cos(a2), 0, Math.sin(a2));
                                    Vec3 pos = a.position().add(dir.scale(3)).add(0, 1.5, 0);
                                    Vfx.of(VfxKind.SLASH, pos).dir(dir).a(2f).b(40).c(30).colors(WIND, WHITE).life(10).send(a.level());
                                }
                                // Damage enemies in radius
                                if (t % 3 == 0) {
                                    for (LivingEntity en : a.enemiesNear(a.position(), 5)) {
                                        a.strike(en, a.attackDamage() * 0.8f, a.meleeSource(), 0.5, true);
                                    }
                                }
                            }
                            if (t == 22) {
                                a.sound(GWSounds.SWING_HEAVY, 1f, 1.3f);
                                a.swing(4.5, 100, 1.5f, 1.0, new Vec3(1, 0.5, 0.3), new Vec3(0, 0, 1), 200, 1.5f, BLUE, WHITE);
                                Vfx.of(VfxKind.SHOCKWAVE, a.local(0, 1.2, 1.8)).dir(a.forward()).a(4f).b(1).color(BLUE).life(12).send(a.level());
                            }
                        });
                    }
                })
                .build();

        skill6.children = new SkillNode[]{skill6a, skill6b};

        // Add all nodes to tree
        tree.addNode(skill1).addNode(skill2).addNode(skill3).addNode(skill4).addNode(skill5).addNode(skill6);
        tree.addNode(skill1a).addNode(skill1b);
        tree.addNode(skill2a).addNode(skill2b);
        tree.addNode(skill3a).addNode(skill3b);
        tree.addNode(skill4a).addNode(skill4b);
        tree.addNode(skill5a).addNode(skill5b);
        tree.addNode(skill6a).addNode(skill6b);

        return tree;
    }
}
