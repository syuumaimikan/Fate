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
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Shirou Emiya - Master of Saber.
 * Projection magic, Unlimited Blade Works (incomplete), reinforcement.
 * Evolves from ordinary human to Counter Guardian candidate.
 */
public class ShirouEntity extends MasterEntity {
    public static final int RED = 0xFFB01E1E, WHITE = 0xFFFFFFFF, BLUE = 0xFF2E4D9E, PROJECTION_GOLD = 0xFFE0B030;

    private int combo;
    private int comboTimer;
    private int projectionsUsed = 0;

    private final MasterAction atk1 = mact("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.2f);
        if (t == 4) swing(2.5f, 60, 1.0f, 0.4f, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 110, 1.0f, RED, WHITE);
    });
    private final MasterAction atk2 = mact("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.1f, 1.3f);
        if (t == 4) swing(2.5f, 60, 1.0f, 0.4f, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 100, 1.0f, RED, WHITE);
    });
    private final MasterAction atk3 = mact("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 6) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.5f, RED, BLUE, 8).send(level());
            slam(c, 2.5f, 1.4f, 1.0f, RED, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Projection: Creates a weapon from nothing. */
    private final MasterAction projection = mact("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shirou.projection");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(RED).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && tg != null) {
            sound(GWSounds.LASER, 1.5f, 1.2f);
            projectionsUsed++;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(RED, PROJECTION_GOLD).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                if (strike(e, attackDamage() * 1.5f, physicalSource(), 0.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                }
            }
        }
    });

    /** Reinforcement: Strengthens self and equipment. */
    private final MasterAction reinforcement = mact("skill2", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shirou.reinforcement");
            sound(GWSounds.BUFF, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(RED, BLUE).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            heal(getMaxHealth() * 0.15f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.25f).b(12).colors(RED, BLUE).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Unlimited Blade Works (Incomplete): Manifests inner world temporarily. */
    private final MasterAction ubwIncomplete = mact("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shirou.ubw_incomplete");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(BLUE, RED).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 2));
            projectionsUsed = 10;
            // Create sword field visual
            for (int i = 0; i < 12; i++) {
                double ang = i * Math.PI * 2 / 12;
                double r = 5;
                Vec3 p = position().add(Math.cos(ang) * r, 1, Math.sin(ang) * r);
                Vfx.of(VfxKind.SLASH, p).dir(new Vec3(Math.cos(ang), -0.5, Math.sin(ang)).normalize())
                        .a(0.2f).b(1).colors(BLUE, RED).life(30).send(level());
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(BLUE, RED).life(15).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
        }
    });

    public ShirouEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Shirou Emiya";
    }

    public ServantType getPreferredServant() {
        return ServantType.ARTHUR;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Passive: gradual projection recovery
        if (tickCount % 200 == 0 && projectionsUsed < 10) projectionsUsed++;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(projection) && random.nextInt(80) == 0) return projection;
        if (dist < 12 && ready(reinforcement) && (getHealth() < getMaxHealth() * 0.7f || random.nextInt(100) == 0)) return reinforcement;
        if (dist < 16 && ready(ubwIncomplete) && (getHealth() < getMaxHealth() * 0.5f || random.nextInt(150) == 0)) return ubwIncomplete;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 30;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    public float attackDamage() {
        return 6.0f + projectionsUsed * 0.5f;
    }
}