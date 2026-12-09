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
 * Kirei Kotomine - Master of Assassin (Hassan) in Fate/Zero, later Gilgamesh.
 * Bajiquan, Black Keys, Command Spells, spiritual surgery.
 * Executor, priest, seeker of happiness through suffering.
 */
public class KireiEntity extends MasterEntity {
    public static final int BLACK = 0xFF1A1A1A, RED = 0xFFDC143C, GOLD = 0xFFFFD700, HOLY_WHITE = 0xFFFFFFFF;

    private int combo;
    private int comboTimer;
    private int commandSealsUsed = 0;

    private final MasterAction atk1 = mact("attack1", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.4f);
        if (t == 2) swing(2.5f, 60, 1.2f, 0.4f, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 100, 1.0f, BLACK, RED);
    });
    private final MasterAction atk2 = mact("attack2", 8).rooted().cooldown(1).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1.3f, 1.5f);
        if (t == 2) swing(2.5f, 60, 1.2f, 0.4f, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 90, 1.0f, BLACK, RED);
    });
    private final MasterAction atk3 = mact("attack3", 12).rooted().cooldown(4).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1.2f, 1.2f);
        if (t == 3) {
            Vec3 c = local(0, 0, 3.0);
            VfxMath.slash(position().add(0, 1.2, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 140, 2.5f, BLACK, RED, 10).send(level());
            slam(c, 2.5f, 1.4f, 1.0f, BLACK, 0.45f);
            sound(GWSounds.SLAM, 0.9f, 1.3f);
        }
    });

    /** Bajiquan: Martial arts mastery, explosive close combat. */
    private final MasterAction bajiquan = mact("skill1", 16).rooted().cooldown(60).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kirei.bajiquan");
            sound(GWSounds.BUFF, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(5f).b(2).d(8).colors(BLACK, RED).life(16).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 8) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 2));
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(15).colors(BLACK, RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
        }
    });

    /** Black Keys: Throwing swords that pin shadows. */
    private final MasterAction blackKeys = mact("skill2", 18).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kirei.black_keys");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(6f).b(4).color(RED).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 9 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.3f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 8; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0 + random.nextDouble() * 0.5));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(RED, BLACK).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.8)) {
                if (strike(e, attackDamage() * 2.5f, physicalSource(), 1.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
        }
    });

    /** Command Spell Mastery: Uses Command Seals for various effects. */
    private final MasterAction commandSpellMastery = mact("skill3", 20).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.kirei.command_spell");
            sound(GWSounds.COMMAND_SEAL, 1.5f, 1.0f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(GOLD, RED).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10 && useCommandSeal()) {
            commandSealsUsed++;
            // Multiple effects based on situation
            if (getHealth() < getMaxHealth() * 0.5f) {
                heal(getMaxHealth() * 0.4f);
                addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 2));
                speak("grailwar.speech.kirei.command_heal");
            } else if (hasServant()) {
                ServantEntity servant = getServant();
                servant.empower(600);
                Vfx.of(VfxKind.PILLAR, servant.position()).a(3f).b(40).colors(GOLD, RED).life(50).range(256).send(level());
                speak("grailwar.speech.kirei.command_empower");
            } else {
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 3));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                speak("grailwar.speech.kirei.command_self");
            }
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(GOLD, RED).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(GOLD).life(25).send(level());
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
        }
    });

    public KireiEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Kirei Kotomine";
    }

    public ServantType getPreferredServant() {
        return ServantType.HASSAN;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(bajiquan) && random.nextInt(60) == 0) return bajiquan;
        if (dist < 18 && ready(blackKeys) && random.nextInt(80) == 0) return blackKeys;
        if (getCommandSeals() > 0 && ready(commandSpellMastery) && random.nextInt(100) == 0) return commandSpellMastery;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 20;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ATTACK_DAMAGE, 9)
                .add(Attributes.ARMOR, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public float attackDamage() {
        return 9.0f;
    }
}