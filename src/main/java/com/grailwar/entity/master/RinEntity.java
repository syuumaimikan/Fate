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
 * Rin Tohsaka - Master of Archer.
 * Jewel magic, Gandr, reinforcement, German incantations.
 * Genius magus, Tohsaka heiress.
 */
public class RinEntity extends MasterEntity {
    public static final int JEWEL_RED = 0xFFDC143C, JEWEL_BLUE = 0xFF4169E1, GANDR_BLACK = 0xFF1A1A1A, TOUHSAKA_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private int jewels = 5;

    private final MasterAction atk1 = mact("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null && jewels > 0) {
            jewels--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootJewel(d, JEWEL_RED, TOUHSAKA_GOLD, 1.5f);
        }
    });
    private final MasterAction atk2 = mact("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null && jewels > 0) {
            jewels--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootJewel(d2, JEWEL_RED, JEWEL_BLUE, 1.2f);
            }
        }
    });
    private final MasterAction atk3 = mact("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && jewels > 0) {
            jewels--;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootJewel(d, JEWEL_BLUE, TOUHSAKA_GOLD, 2.5f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(JEWEL_BLUE, JEWEL_RED).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootJewel(Vec3 dir, int color1, int color2, float damageMult) {
        // Jewel projectile firing
    }

    /** Gandr: Curse shot that weakens enemies. */
    private final MasterAction gandr = mact("skill1", 18).rooted().cooldown(60).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.rin.gandr");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(GANDR_BLACK).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(GANDR_BLACK, JEWEL_RED).life(8).variant(2).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, attackDamage() * 2.0f, magicSource(), 0.6, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
                }
            }
        }
    });

    /** Jewel Magic: Powerful explosive jewels. */
    private final MasterAction jewelMagic = mact("skill2", 22).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.rin.jewel_magic");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(7f).b(2).d(10).colors(JEWEL_RED, TOUHSAKA_GOLD).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 11 && tg != null) {
            sound(GWSounds.EXPLOSION, 2f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 6; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.5 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.2f).b(3).colors(JEWEL_RED, TOUHSAKA_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.0)) {
                if (strike(e, attackDamage() * 3.0f, magicSource(), 1.2, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(JEWEL_RED, TOUHSAKA_GOLD).life(15).send(level());
            jewels = Math.min(10, jewels + 2);
        }
    });

    /** Reinforcement: Buffs self with enhanced physical abilities. */
    private final MasterAction reinforcement = mact("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.rin.reinforcement");
            sound(GWSounds.BUFF, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(JEWEL_BLUE, TOUHSAKA_GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            // addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 400, 2)); // Doesn't exist
            heal(getMaxHealth() * 0.1f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.25f).b(12).colors(JEWEL_BLUE, TOUHSAKA_GOLD).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    public RinEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Rin Tohsaka";
    }

    public ServantType getPreferredServant() {
        return ServantType.EMIYA;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Jewel regeneration
        if (tickCount % 300 == 0 && jewels < 10) jewels++;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 18 && ready(gandr) && random.nextInt(60) == 0) return gandr;
        if (dist < 20 && ready(jewelMagic) && random.nextInt(80) == 0) return jewelMagic;
        if (dist < 12 && ready(reinforcement) && (getHealth() < getMaxHealth() * 0.7f || random.nextInt(100) == 0)) return reinforcement;
        if (dist <= 15 && cooldowns.getInt("ranged") <= 0 && jewels > 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 35)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 3)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public float attackDamage() {
        return 8.0f + jewels * 0.5f;
    }
}