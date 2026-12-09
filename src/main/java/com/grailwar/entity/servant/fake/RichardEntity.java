package com.grailwar.entity.servant.fake;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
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
 * Richard I (Saber) - Lionheart.
 * Excalibur Galatine (different from Gawain), Royal Armament, Charisma.
 * King of England, crusader, lion heart.
 */
public class RichardEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int LION_GOLD = 0xFFB01820, LION_YELLOW = 0xFFFFC23A, ROYAL_BLUE = 0xFF4169E1, EXCALIBUR_SILVER = 0xFFC0C0C0;

    private int combo;
    private int comboTimer;
    private boolean lionHeart = false;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(0.7, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, LION_GOLD, LION_YELLOW);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 3) swing(3.5, 80, 1.1f, 0.55, new Vec3(-0.7, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, LION_GOLD, LION_YELLOW);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.8);
            VfxMath.slash(position().add(0, 1.5, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 170, 3.5f, LION_GOLD, EXCALIBUR_SILVER, 12).send(level());
            slam(c, 3.5, 1.8f, 1.3, LION_GOLD, 0.55f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Charisma: King's presence buffs allies. */
    private final ServantAction charisma = act("skill1", 18).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.richard.charisma");
            sound(GWSounds.HOLY_CHOIR, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(LION_GOLD, LION_YELLOW).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 1));
                e.heal(15.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.5, 0)).a(0.25f).b(12).colors(LION_GOLD, LION_YELLOW).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
        }
    });

    /** Royal Armament: Summons legendary weapons. */
    private final ServantAction royalArmament = act("skill2", 25).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.richard.royal_armament");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.7, 0)).a(8f).b(4).color(ROYAL_BLUE).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 12 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.7, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.7, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(ROYAL_BLUE, EXCALIBUR_SILVER).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.7, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, magicPower() * 2.5f, magicSource(null), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
                }
            }
        }
    });

    /** Lionheart: The heart of a lion, fearless courage. */
    private final ServantAction lionheart = act("skill3", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.richard.lionheart");
            sound(GWSounds.ROAR, 1.8f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(LION_GOLD, LION_YELLOW).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11) {
            lionHeart = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 1));
            heal(getMaxHealth() * 0.3f);
            // Fear effect on enemies
            for (LivingEntity e : enemiesNear(position(), 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
            }
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(LION_GOLD, LION_YELLOW).life(40).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(LION_GOLD).life(25).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.2f, 128, LION_GOLD, 40);
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
            speak("grailwar.speech.richard.lionheart_active");
        }
    });

    /** Excalibur Galatine: The Resurrected Sword of Victory (Richard's version). */
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public RichardEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.RICHARD;
    }

    protected float magicPower() {
        return attackDamage() * (lionHeart ? 1.8f : 1.4f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Royal particles
        if (tickCount % 30 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.5 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(LION_GOLD, LION_YELLOW).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(charisma) && random.nextInt(100) == 0) return charisma;
        if (dist < 18 && ready(royalArmament) && random.nextInt(80) == 0) return royalArmament;
        if (!lionHeart && dist < 12 && ready(lionheart) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return lionheart;
        if (dist <= 3.8 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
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
            Vfx.npTitle(level(), position(), "grailwar.np.richard", LION_GOLD, ROYAL_BLUE, 110);
            speak("grailwar.speech.richard.np1");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(14f).b(3).d(16).colors(LION_GOLD, LION_YELLOW).life(100).variant(Vfx.TEX_SUMMON).send(level());
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(18f).color(0x30B01820).life(200).follow(this).send(level());
        }
        if (t == 22) speak("grailwar.speech.richard.np2");
        if (t == 25) {
            sound(GWSounds.LASER, 2.5f, 0.9f);
            sound(GWSounds.EXPLOSION, 2f, 0.8f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(LION_GOLD, EXCALIBUR_SILVER).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(LION_GOLD).life(35).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.5f, 128, LION_GOLD, 50);
            Vfx.shake(level(), position(), 2.2f, 128, 50);
            // Excalibur Galatine
            if (tg != null) {
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
                for (int i = 0; i < 30; i++) {
                    Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 2.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(6)).a(0.3f).b(4).colors(LION_GOLD, EXCALIBUR_SILVER).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0).add(d.scale(60)), 3.0)) {
                    if (strike(e, magicPower() * 4.0f, npSource(), 2.2, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 1.2, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 2));
                    }
                }
            }
        }
        if (t >= 35 && t <= 100 && t % 5 == 0) {
            for (LivingEntity e : enemiesNear(position(), 22)) {
                if (strike(e, magicPower() * 2.0f, npSource(), 0.8, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
                }
            }
        }
    }
}