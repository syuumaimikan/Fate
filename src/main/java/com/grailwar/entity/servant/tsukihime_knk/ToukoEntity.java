package com.grailwar.entity.servant.tsukihime_knk;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Touko Aozaki - Caster / Puppet Master.
 * Doll magecraft, Mystic Eye of Binding, Memory Partition, Soumatou.
 * Master of puppet creation, can transfer consciousness to doll bodies.
 */
public class ToukoEntity extends ServantEntity {
    public static final int PUPPET_RED = 0xFF8B0000, PUPPET_GOLD = 0xFFFFD700, MYSTIC_EYE_BLUE = 0xFF4169E1, SOUL_ORANGE = 0xFFFF8C00, WOOD_BROWN = 0xFF8B4513;

    private int combo;
    private int comboTimer;
    private int dollBodies = 3;
    private boolean soumatouActive = false;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 2 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.6, 0)).normalize();
            // Puppet strings slash
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(0.6, 0, 0.3), dirLocal(0, 0, 1), 100, 2.5f, PUPPET_RED, PUPPET_GOLD, 8).send(level());
            strike(tg, attackDamage() * 1.1f, meleeSource(), 0.4, false);
        }
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.4f);
        if (t == 2 && tg != null) {
            // Doll claw attack
            VfxMath.slash(position().add(0, 1.4, 0), dirLocal(-0.6, 0, 0.3), dirLocal(0, 0.1, 1), 110, 2.8f, WOOD_BROWN, PUPPET_RED, 9).send(level());
            strike(tg, attackDamage() * 1.2f, meleeSource(), 0.5, false);
        }
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4 && tg != null) {
            // Summon doll to attack
            Vec3 c = local(0, 0, 3.5);
            slam(c, 3.0, 1.8f, 1.2, PUPPET_RED, 0.5f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Doll Creation: Summons a puppet familiar to fight alongside. */
    private final ServantAction dollCreation = act("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.touko.doll_creation");
            sound(GWSounds.MAGIC_CAST, 1.4f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.6, 0)).a(6f).b(3).color(PUPPET_GOLD).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10) {
            dollBodies = Math.min(5, dollBodies + 1);
            // Visual: doll assembles from parts
            Vfx.of(VfxKind.BURST, position().add(0, 1.0, 0)).a(0.4f).b(15).colors(WOOD_BROWN, PUPPET_GOLD).life(15).send(level());
            sound(GWSounds.SUMMON, 1.3f, 1.1f);
            speak("grailwar.speech.touko.doll_ready");
        }
    });

    /** Mystic Eye of Binding: Stops movement and seals magical energy. */
    private final ServantAction mysticEyeBinding = act("skill2", 22).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.touko.mystic_eye");
            sound(GWSounds.MAGIC_CAST, 1.6f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.7, 0)).a(8f).b(4).color(MYSTIC_EYE_BLUE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.SEAL, 1.8f, 1.2f);
            Vec3 targetPos = tg.position().add(0, tg.getBbHeight() * 0.5, 0);
            // Mystic eye beam
            Vfx.of(VfxKind.BEAM, position().add(0, 1.7, 0)).dir(targetPos.subtract(position().add(0, 1.7, 0)).normalize().scale(5)).a(0.3f).b(4).colors(MYSTIC_EYE_BLUE, PUPPET_RED).life(10).variant(2).send(level());
            for (LivingEntity e : enemiesNear(targetPos, 5)) {
                if (strike(e, magicPower() * 2.0f, magicSource(null), 0.3, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 5));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 300, 2));
                }
            }
        }
    });

    /** Memory Partition / Soumatou: Parallel thought processing, extreme speed. */
    private final ServantAction soumatou = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.touko.soumatou");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(3).d(15).colors(SOUL_ORANGE, PUPPET_GOLD).life(22).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            this.soumatouActive = true;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.4f).b(20).colors(SOUL_ORANGE, PUPPET_RED).life(20).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
            speak("grailwar.speech.touko.soumatou_active");
        }
    });

    /** Grand Puppet Theater: Army of dolls, consciousness transfer finale. */
    private final ServantAction np = act("np", 140).rooted().cinematic().onTick(this::npTick);

    public ToukoEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.TOUKO_AOZAKI;
    }

    protected float magicPower() {
        return attackDamage() * (soumatouActive ? 2.2f : 1.5f) * (1.0f + dollBodies * 0.08f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Puppet particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(PUPPET_RED, WOOD_BROWN, PUPPET_GOLD).life(20).send(level());
        }
        // Doll body regeneration
        if (tickCount % 240 == 0 && dollBodies < 5) dollBodies++;
        // Soumatou expiry
        if (soumatouActive && !hasEffect(MobEffects.MOVEMENT_SPEED)) soumatouActive = false;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dollBodies < 2 && ready(dollCreation) && random.nextInt(100) == 0) return dollCreation;
        if (dist < 15 && ready(mysticEyeBinding) && random.nextInt(100) == 0) return mysticEyeBinding;
        if (!soumatouActive && dist < 18 && ready(soumatou) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return soumatou;
        if (dist <= 4.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 25;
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
        return 100;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.touko", PUPPET_RED, PUPPET_GOLD, 140);
            speak("grailwar.speech.touko.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(18f).b(4).d(22).colors(PUPPET_RED, PUPPET_GOLD).life(130).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(22f).color(0x408B0000).life(200).follow(this).send(level());
        }
        if (t == 30) speak("grailwar.speech.touko.np2");
        if (t == 35) {
            dollBodies = 5;
            this.soumatouActive = true;
            sound(GWSounds.SUMMON, 2.5f, 1f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(4f).b(70).colors(PUPPET_RED, PUPPET_GOLD).life(100).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(25).b(1).color(SOUL_ORANGE).life(50).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.6, 0), 1.8f, 256, PUPPET_RED, 70);
            Vfx.shake(level(), position(), 2.5f, 256, 70);
            // Grand Puppet Theater - summon all dolls
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 4.5f, npSource(), 2.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.5, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 400, 2));
                }
            }
            // Doll army visual
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI * 2 / 12;
                double r = 5 + random.nextDouble() * 15;
                Vec3 p = position().add(Math.cos(ang) * r, 0.5, Math.sin(ang) * r);
                Vfx.of(VfxKind.PILLAR, p).a(2f).b(10).colors(WOOD_BROWN, PUPPET_RED, PUPPET_GOLD).life(80).send(level());
            }
        }
        if (t >= 45 && t <= 130 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 28)) {
                if (strike(e, magicPower() * 2.8f, npSource(), 1.3, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 2));
                }
            }
        }
    }
}