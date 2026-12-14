package com.grailwar.entity.master;

import com.grailwar.core.ServantType;
import net.minecraft.world.entity.Mob;
import com.grailwar.dialogue.ServantDialogueSystem;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Kiritsugu Emiya - Master of Saber (Artoria) in Fate/Zero.
 * Origin Bullet, Time Alter, Thompson Contender, Calico M950.
 * Magus Killer, ruthless pragmatist.
 */
public class KiritsuguEntity extends MasterEntity {
    public static final int BLACK = 0xFF1A1A1A, SILVER = 0xFFC0C0C0, RED = 0xFFDC143C, TIME_BLUE = 0xFF4169E1;

    private int combo;
    private int comboTimer;
    private int timeAlterLevel = 0;
    private int originBullets = 2;

    private final MasterAction atk1 = mact("attack1", 8).rooted().cooldown(1).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.GUNSHOT, 1.4f, 1.05f);
        if (t == 2 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootBullet(d, SILVER, RED, 1.0f);
        }
    });
    private final MasterAction atk2 = mact("attack2", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.GUNSHOT, 1.4f, 1.15f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            // Burst fire
            for (int i = 0; i < 3; i++) {
                Vec3 d2 = new Vec3(d.x + (random.nextDouble() - 0.5) * 0.2, d.y + (random.nextDouble() - 0.5) * 0.1, d.z + (random.nextDouble() - 0.5) * 0.2).normalize();
                shootBullet(d2, SILVER, RED, 0.8f);
            }
        }
    });
    private final MasterAction atk3 = mact("attack3", 14).rooted().cooldown(6).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.GUNSHOT, 1.8f, 0.8f);
        if (t == 5 && tg != null && originBullets > 0) {
            originBullets--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootBullet(d, RED, BLACK, 4.0f); // Origin Bullet - massive damage
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(5)).a(0.3f).b(4).colors(RED, BLACK).life(10).variant(3).send(level());
            sound(GWSounds.LASER, 2f, 1.3f);
        }
    });

    private void shootBullet(Vec3 dir, int color1, int color2, float damageMult) {
        // Bullet firing
    }

    /** Time Alter: Double Accel - Speeds up internal time. */
    private final MasterAction timeAlterAccel = mact("skill1", 20).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kiritsugu.time_alter_accel");
            sound(GWSounds.CLOCK_ACCEL, 1.5f, 1.0f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(TIME_BLUE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10) {
            timeAlterLevel = 2;
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(TIME_BLUE, SILVER).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Time Alter: Stagnate - Slows down internal time for defense. */
    private final MasterAction timeAlterStagnate = mact("skill2", 18).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kiritsugu.time_alter_stagnate");
            sound(GWSounds.CLOCK_ACCEL, 1.5f, 0.6f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(5f).color(0x404169E1).life(60).follow(this).send(level());
        }
        if (t == 9) {
            timeAlterLevel = -1;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 4));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, -2)); // Slower but tankier
            heal(getMaxHealth() * 0.2f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(TIME_BLUE, BLACK).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Origin Bullet: Anti-magic bullet that destroys magical circuits. */
    private final MasterAction originBullet = mact("skill3", 16).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kiritsugu.origin_bullet");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(RED, BLACK).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8 && tg != null && originBullets > 0) {
            originBullets--;
            sound(GWSounds.GUNSHOT, 2.4f, 0.7f);
            sound(GWSounds.LASER, 2f, 1.3f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 12; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.25f).b(3).colors(RED, BLACK).life(8).variant(3).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, attackDamage() * 5.0f, magicSource(), 1.5, true)) {
                    // Origin effect - destroys magic circuits
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.removeEffect(MobEffects.REGENERATION);
                    // e.removeEffect(MobEffects.MAGIC_RESISTANCE); // Doesn't exist
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.4f).b(20).colors(RED, BLACK).life(20).send(level());
        }
    });

    public KiritsuguEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Kiritsugu Emiya";
    }

    public ServantType getPreferredServant() {
        return ServantType.ARTHUR;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (timeAlterLevel > 0 && tickCount % 20 == 0) timeAlterLevel = 0;
        if (timeAlterLevel < 0 && tickCount % 20 == 0) timeAlterLevel = 0;
        // Origin bullet regeneration
        if (tickCount % 600 == 0 && originBullets < 2) originBullets++;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 18 && ready(timeAlterAccel) && timeAlterLevel <= 0 && random.nextInt(100) == 0) return timeAlterAccel;
        if (dist < 14 && ready(timeAlterStagnate) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(120) == 0)) return timeAlterStagnate;
        if (originBullets > 0 && dist < 20 && ready(originBullet) && random.nextInt(80) == 0) return originBullet;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 20;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 45)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 48);
    }

    public float attackDamage() {
        float base = 7.0f;
        if (timeAlterLevel == 2) base *= 1.5f;
        return base;
    }
}