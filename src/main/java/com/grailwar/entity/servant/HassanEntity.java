package com.grailwar.entity.servant;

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
 * Hassan-i-Sabbah (True Assassin) - The Old Man of the Mountain.
 * Zabaniya: Delusional Heartbeat, Zabaniya: Delusion Illusion.
 * Hundred Faces, presence concealment, instant death.
 */
public class HassanEntity extends ServantEntity {
    public static final int SHADOW_BLUE = 0xFF3A4050, SHADOW_WHITE = 0xFFE8E8F0, HEART_RED = 0xFFDC143C, ZABANIYA_PURPLE = 0xFF4A004A;

    private int combo;
    private int comboTimer;
    private int facesActive = 0;

    private final ServantAction atk1 = act("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.3f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 100, 1.0f, SHADOW_BLUE, SHADOW_WHITE);
    });
    private final ServantAction atk2 = act("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.2f, 1.4f);
        if (t == 2) swing(2.5, 60, 1.0f, 0.4, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 90, 1.0f, SHADOW_BLUE, SHADOW_WHITE);
    });
    private final ServantAction atk3 = act("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.1f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.5f, SHADOW_BLUE, HEART_RED, 10).send(level());
            slam(c, 2.5, 1.4f, 1.0, SHADOW_BLUE, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Hundred Faces: Splits into multiple bodies. */
    private final ServantAction hundredFaces = act("skill1", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan.hundred_faces");
            sound(GWSounds.SUMMON_BURST, 1.4f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(SHADOW_BLUE, ZABANIYA_PURPLE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11 && facesActive < 4) {
            for (int i = 0; i < 2; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 3;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity face = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.KNIGHT, spawnPos, forward(), 0.9, 400, attackDamage() * 0.8f, SHADOW_BLUE);
                face.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.hassan_face"));
                level().addFreshEntity(face);
                facesActive++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(4).colors(SHADOW_BLUE, ZABANIYA_PURPLE).life(18).send(level());
            }
            sound(GWSounds.SUMMON, 1.3f, 1.1f);
        }
    });

    /** Zabaniya: Delusional Heartbeat - Crushes the heart from within. */
    private final ServantAction zabaniyaHeart = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan.zabaniya_heart");
            sound(GWSounds.MAGIC_CAST, 1.8f, 1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(HEART_RED).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1.3f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(HEART_RED, SHADOW_BLUE).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, magicPower() * 3.5f, magicSource(null), 1.5, true)) {
                    // Direct heart damage - bypasses armor
                    e.hurt(level().damageSources().magic(), e.getHealth() * 0.4f);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
        }
    });

    /** Presence Concealment: Perfect stealth. */
    private final ServantAction presenceConcealment = act("skill3", 15).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.hassan.concealment");
            sound(GWSounds.STEALTH, 1.5f, 1f);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(SHADOW_BLUE, SHADOW_WHITE).life(15).send(level());
        }
        if (t == 7) {
            addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.2f).b(10).colors(SHADOW_BLUE, SHADOW_WHITE).life(10).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.3f);
        }
    });

    /** Zabaniya: Delusion Illusion - The ultimate assassination technique. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public HassanEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HASSAN;
    }

    protected float magicPower() {
        return attackDamage() * 1.5f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Shadow particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SHADOW_BLUE, ZABANIYA_PURPLE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (facesActive < 3 && ready(hundredFaces) && random.nextInt(120) == 0) return hundredFaces;
        if (dist < 14 && ready(zabaniyaHeart) && random.nextInt(80) == 0) return zabaniyaHeart;
        if (dist < 10 && ready(presenceConcealment) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(100) == 0)) return presenceConcealment;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 20;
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
            Vfx.npTitle(level(), position(), "grailwar.np.hassan", ZABANIYA_PURPLE, HEART_RED, 100);
            speak("grailwar.speech.hassan.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(ZABANIYA_PURPLE, SHADOW_BLUE).life(90).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 18) speak("grailwar.speech.hassan.np2");
        if (t == 20) {
            sound(GWSounds.RUPTURE, 3f, 1f);
            sound(GWSounds.LASER, 2f, 1.2f);
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(ZABANIYA_PURPLE, HEART_RED).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(18).b(1).color(ZABANIYA_PURPLE).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.2, 0), 1.3f, 128, ZABANIYA_PURPLE, 40);
            Vfx.shake(level(), position(), 2.0f, 128, 40);
            // Zabaniya: Delusion Illusion - creates false reality
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
                for (int i = 0; i < 15; i++) {
                    Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.5));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.2f).b(3).colors(ZABANIYA_PURPLE, HEART_RED).life(8).variant(2).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                    if (strike(e, magicPower() * 5.0f, npSource(), 3.0, true)) {
                        // Delusion - target attacks allies
                        e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 600, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 600, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                    }
                }
            }
        }
        if (t >= 30 && t <= 90 && t % 4 == 0) {
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 2.5f, npSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 1));
                }
            }
        }
    }
}