package com.grailwar.entity.master;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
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
 * Waver Velvet - Master of Rider (Iskandar) in Fate/Zero.
 * Strategic genius, tactical support, magical theory.
 * Grows from insecure student to Lord El-Melloi II.
 */
public class WaverEntity extends MasterEntity {
    public static final int GRAY = 0xFF8A8A8A, BLUE = 0xFF4682B4, TACTICAL_WHITE = 0xFFFFFFFF, COMMAND_GOLD = 0xFFFFD700;

    private int combo;
    private int comboTimer;
    private int tacticalPoints = 0;
    private int analyzedEnemies = 0;

    private final MasterAction atk1 = mact("attack1", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootSpell(d, BLUE, TACTICAL_WHITE, 1.0f);
        }
    });
    private final MasterAction atk2 = mact("attack2", 14).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.2, 0, 0.2}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootSpell(d2, BLUE, GRAY, 0.8f);
            }
        }
    });
    private final MasterAction atk3 = mact("attack3", 18).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && tacticalPoints >= 3) {
            tacticalPoints -= 3;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootSpell(d, COMMAND_GOLD, BLUE, 2.5f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(COMMAND_GOLD, BLUE).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootSpell(Vec3 dir, int color1, int color2, float damageMult) {
        // Spell firing
    }

    /** Analysis: Marks enemy, reveals weaknesses. */
    private final MasterAction analysis = mact("skill1", 16).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.waver.analysis");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(BLUE).life(16).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 8 && tg != null) {
            analyzedEnemies++;
            tacticalPoints = Math.min(10, tacticalPoints + 2);
            tg.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            tg.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.25f).b(12).colors(BLUE, TACTICAL_WHITE).life(12).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.2f);
            // Grant vision of target to allies
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            }
        }
    });

    /** Tactical Command: Buffs servant with strategic orders. */
    private final MasterAction tacticalCommand = mact("skill2", 18).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.waver.tactical");
            sound(GWSounds.HOLY_CHOIR, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(COMMAND_GOLD, BLUE).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            tacticalPoints = Math.min(10, tacticalPoints + 3);
            ServantEntity servant = getServant();
            if (servant != null) {
                servant.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
                servant.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                servant.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
                servant.heal(servant.getMaxHealth() * 0.15f);
                Vfx.of(VfxKind.PILLAR, servant.position()).a(2f).b(20).colors(COMMAND_GOLD, BLUE).life(30).range(256).send(level());
            }
            for (LivingEntity e : alliesNear(position(), 15)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                e.heal(10.0f);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(COMMAND_GOLD, BLUE).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Strategy Formation: Sets up magical bounded field for support. */
    private final MasterAction strategyFormation = mact("skill3", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.waver.formation");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x404682B4).life(80).follow(this).send(level());
        }
        if (t == 11) {
            tacticalPoints = 10;
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 1));
            // Create formation field
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.heal(e.getMaxHealth() * 0.1f);
            }
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(BLUE).life(25).send(level());
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.35f).b(20).colors(COMMAND_GOLD, BLUE).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    public WaverEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Waver Velvet";
    }

    public ServantType getPreferredServant() {
        return ServantType.ISKANDAR;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Tactical point regeneration
        if (tickCount % 100 == 0 && tacticalPoints < 10) tacticalPoints++;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 18 && ready(analysis) && random.nextInt(60) == 0) return analysis;
        if (dist < 16 && ready(tacticalCommand) && hasServant() && random.nextInt(80) == 0) return tacticalCommand;
        if (dist < 20 && ready(strategyFormation) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(120) == 0)) return strategyFormation;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public float attackDamage() {
        return 5.0f + tacticalPoints * 0.3f;
    }
}