package com.grailwar.entity.servant.fate_zero;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWEffects;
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
 * Assassin — Kirei Kotomine (Pseudo-Assassin). Bajiquan master, Black Keys, Command Spells.
 * Spiritual Healing, Protection from Arrows, Expert of Many Specializations.
 */
public class KireiAssassinEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int BLACK = 0xFF1A1A1A, CRIMSON = 0xFF8B0000, GOLD = 0xFFF0C040, WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private int blackKeys = 0;

    private final ServantAction bajiquan1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 4) {
            swing(3.0, 70, 1.2f, 0.8, new Vec3(0.5, 0.2, 0.5), new Vec3(0, 0, 1), 140, 1.0f, CRIMSON, BLACK);
            // Bajiquan: close range explosive power
            if (tg != null && tg.distanceToSqr(this) < 4) {
                strike(tg, attackDamage() * 1.3f, meleeSource(), 1.2, true);
            }
        }
    });
    private final ServantAction bajiquan2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.4f);
        if (t == 4) {
            swing(3.0, 70, 1.2f, 0.8, new Vec3(-0.5, -0.3, 0.5), new Vec3(0, 0.1, 1), 130, 1.0f, CRIMSON, BLACK);
            if (tg != null && tg.distanceToSqr(this) < 4) {
                strike(tg, attackDamage() * 1.3f, meleeSource(), 1.2, true);
            }
        }
    });
    private final ServantAction bajiquan3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.2f);
        if (t == 6) {
            Vec3 c = local(0, 0, 1.8);
            VfxMath.slash(position().add(0, 1.1, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 120, 3.2f, CRIMSON, GOLD, 8).send(level());
            slam(c, 3.2, 1.8f, 1.4, CRIMSON, 0.5f);
            sound(GWSounds.SLAM, 0.8f, 1.4f);
        }
    });

    /** Black Keys: throwing swords that pin shadows. */
    private final ServantAction blackKeyThrow = act("skill1", 18).cooldown(30).onTick((t, tg) -> {
        if (t == 0) {
            sound(GWSounds.SWING, 1f, 1.2f);
            blackKeys = 3;
        }
        if (t >= 3 && t <= 11 && t % 4 == 3 && tg != null && blackKeys > 0) {
            blackKeys--;
            sound(GWSounds.SWING, 1.1f, 1.4f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 2; i++) {
                com.grailwar.entity.proj.ThrownSpearEntity key = new com.grailwar.entity.proj.ThrownSpearEntity(level(), this, attackDamage() * 0.9f);
                key.setHoming(tg);
                key.setPos(position().add(0, 1.5, 0).add(d.scale(i * 0.8)));
                key.setDeltaMovement(d.scale(2.0).add((random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3, (random.nextDouble() - 0.5) * 0.3));
                level().addFreshEntity(key);
            }
            if (blackKeys == 0) {
                // Pin shadows: root target
                tg.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 4, false, false));
                Vfx.of(VfxKind.CHAIN, tg.position().add(0, 1, 0)).entity(tg.getId()).color(BLACK).life(100).send(level());
            }
        }
    });

    /** Spiritual Healing: self-heal and cleanse. */
    private final ServantAction healing = act("skill2", 24).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kirei_assassin.healing");
            sound(GWSounds.BARRIER, 1.3f, 1.3f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(2.5f).color(GOLD).life(80).follow(this).send(level());
        }
        if (t == 10) {
            heal(getMaxHealth() * 0.3f);
            removeAllEffects();
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1, false, false));
            Vfx.burst(level(), position().add(0, 1.5, 0), Vfx.P_SPARK, 30, 0.4f, 0.5f, GOLD, 20);
            sound(GWSounds.HOLY_CHOIR, 1f, 1.5f);
        }
    });

    /** Protection from Arrows: deflect projectiles. */
    private final ServantAction protection = act("skill3", 20).cooldown(200).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kirei_assassin.protection");
            sound(GWSounds.BARRIER, 1.2f, 1.2f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2, false, false));
            Vfx.of(VfxKind.AURA, position()).a(1.5f).color(WHITE).life(400).follow(this).variant(Vfx.P_GLOW).send(level());
        }
    });

    /** Baptism Rite / Command Spell: the Executor's authority. */
    private final ServantAction np = act("np", 60).rooted().cinematic().onTick(this::npTick);

    public KireiAssassinEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.KIREI_ASSASSIN;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 5 && dist < 16 && ready(blackKeyThrow) && random.nextInt(40) == 0) return blackKeyThrow;
        if (dist < 12 && ready(healing) && getHealth() < getMaxHealth() * 0.4f && random.nextInt(80) == 0) return healing;
        if (ready(protection) && random.nextInt(150) == 0) return protection;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 3;
            return c == 0 ? bajiquan1 : c == 1 ? bajiquan2 : bajiquan3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return np;
    }

    @Override
    protected float npManaCost() {
        return 60;
    }

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.kirei_assassin", CRIMSON, BLACK, 60);
            speak("grailwar.speech.kirei_assassin.np1");
            sound(GWSounds.NP_CHARGE, 2f, 0.9f);
            setFlag(F_REVEALED, true);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(3f).b(4).d(6).colors(CRIMSON, BLACK).life(50).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 12) {
            speak("grailwar.speech.kirei_assassin.np2");
            sound(GWSounds.SEAL, 2f, 1.2f);
            sound(GWSounds.BIG_IMPACT, 1.5f, 1.3f);
            // Baptism Rite: massive damage to evil/undead, heal self
            Vec3 o = position().add(0, 1.2, 0);
            Vfx.of(VfxKind.PILLAR, o).a(2f).b(20).colors(CRIMSON, GOLD).life(30).range(96).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, o).a(12).b(1).color(CRIMSON).life(18).send(level());
            Vfx.flash(level(), o, 0.7f, 48, 0xFF8B0000, 16);
            Vfx.shake(level(), o, 0.8f, 48, 14);
            for (LivingEntity e : enemiesNear(o, 12)) {
                boolean evil = e instanceof com.grailwar.entity.servant.ServantEntity s && s.servantType().id.contains("alter") ||
                        e instanceof net.minecraft.world.entity.monster.Monster;
                float mult = evil ? 4.0f : 2.0f;
                if (strike(e, attackDamage() * mult, npSource(), 1.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.8, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
            heal(getMaxHealth() * 0.5f);
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2, false, false));
        }
        if (t == 50) setFlag(F_REVEALED, false);
    }
}