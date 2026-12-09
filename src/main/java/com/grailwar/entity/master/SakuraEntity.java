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
 * Sakura Matou - Master of Rider (Medusa) in Fate/stay night.
 * Imaginary Numbers, shadow manipulation, Matou magecraft.
 * Gentle but with hidden darkness.
 */
public class SakuraEntity extends MasterEntity {
    public static final int PURPLE = 0xFF4A004A, PINK = 0xFFFFB6C1, SHADOW = 0xFF1A0A1A, MATOU_RED = 0xFF8B0000;

    private int combo;
    private int comboTimer;
    private int shadows = 0;

    private final MasterAction atk1 = mact("attack1", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootShadow(d, PURPLE, PINK, 1.0f);
        }
    });
    private final MasterAction atk2 = mact("attack2", 14).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.2, 0, 0.2}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootShadow(d2, PURPLE, PINK, 0.8f);
            }
        }
    });
    private final MasterAction atk3 = mact("attack3", 18).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && shadows >= 3) {
            shadows -= 3;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootShadow(d, MATOU_RED, PURPLE, 2.5f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(MATOU_RED, PURPLE).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootShadow(Vec3 dir, int color1, int color2, float damageMult) {
        // Shadow projectile
    }

    /** Shadow Tendrils: Binds and weakens enemies. */
    private final MasterAction shadowTendrils = mact("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura.shadow_tendrils");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(PURPLE).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.RUPTURE, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(PURPLE, SHADOW).life(8).variant(3).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, attackDamage() * 1.8f, magicSource(), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
            shadows = Math.min(10, shadows + 2);
        }
    });

    /** Imaginary Numbers: Shadow magic that ignores defenses. */
    private final MasterAction imaginaryNumbers = mact("skill2", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura.imaginary");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(7f).b(2).d(10).colors(PURPLE, MATOU_RED).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.RUPTURE, 2f, 1.1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.18f).b(2).colors(PURPLE, SHADOW).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, attackDamage() * 2.5f, magicSource(), 0.8, true)) {
                    e.removeEffect(MobEffects.DAMAGE_RESISTANCE);
                    e.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
                }
            }
        }
    });

    /** Matou Protection: Shadow barrier that absorbs damage. */
    private final MasterAction matouProtection = mact("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.sakura.protection");
            sound(GWSounds.SHIELD, 1.3f, 1.1f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x404A004A).life(50).follow(this).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
            shadows = Math.min(10, shadows + 3);
            heal(getMaxHealth() * 0.1f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(PURPLE, PINK).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    public SakuraEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Sakura Matou";
    }

    public ServantType getPreferredServant() {
        return ServantType.MEDUSA;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (tickCount % 100 == 0 && shadows < 10) shadows++;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(shadowTendrils) && random.nextInt(60) == 0) return shadowTendrils;
        if (dist < 18 && ready(imaginaryNumbers) && random.nextInt(80) == 0) return imaginaryNumbers;
        if (dist < 12 && ready(matouProtection) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(100) == 0)) return matouProtection;
        if (dist <= 15 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 35)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 36);
    }

    public float attackDamage() {
        return 6.0f + shadows * 0.4f;
    }
}