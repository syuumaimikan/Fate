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
 * Illyasviel von Einzbern - Master of Berserker (Heracles).
 * Alchemy, homunculus, Dress of Heaven, infinite mana.
 * The Grail vessel, Einzbern homunculus.
 */
public class IllyaEntity extends MasterEntity {
    public static final int WHITE = 0xFFFFFFFF, GOLD = 0xFFFFD700, RED = 0xFFDC143C, EINZBERN_BLUE = 0xFF4682B4;

    private int combo;
    private int comboTimer;
    private int homunculusPower = 0;

    private final MasterAction atk1 = mact("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.2f);
        if (t == 3 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootWire(d, WHITE, GOLD, 1.0f);
        }
    });
    private final MasterAction atk2 = mact("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.1f, 1.3f);
        if (t == 4 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (double offset : new double[]{-0.3, 0, 0.3}) {
                Vec3 d2 = new Vec3(d.x + offset * d.z, d.y, d.z - offset * d.x).normalize();
                shootWire(d2, WHITE, GOLD, 0.8f);
            }
        }
    });
    private final MasterAction atk3 = mact("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null && homunculusPower >= 5) {
            homunculusPower -= 5;
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            shootWire(d, RED, GOLD, 3.0f);
            Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(d.scale(4)).a(0.2f).b(3).colors(RED, GOLD).life(8).variant(2).send(level());
            sound(GWSounds.LASER, 1.5f, 1.2f);
        }
    });

    private void shootWire(Vec3 dir, int color1, int color2, float damageMult) {
        // Wire projectile
    }

    /** Alchemy: Creates familiars and tools. */
    private final MasterAction alchemy = mact("skill1", 20).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.illya.alchemy");
            sound(GWSounds.SUMMON_BURST, 1.3f, 1.1f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(GOLD).life(18).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 10 && homunculusPower < 10) {
            homunculusPower = Math.min(10, homunculusPower + 3);
            // Summon homunculus familiars
            ServantEntity servant = getServant();
            for (int i = 0; i < 2; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 2 + random.nextDouble() * 3;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity fam;
                if (servant != null) {
                    fam = com.grailwar.entity.misc.PhantomEntity.summon(servant,
                            com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 0.6, 300, attackDamage() * 0.7f, WHITE);
                } else {
                    fam = com.grailwar.entity.misc.PhantomEntity.summon(this,
                            com.grailwar.entity.misc.PhantomEntity.WRAITH, spawnPos, forward(), 0.6, 300, attackDamage() * 0.7f, WHITE);
                }
                fam.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.homunculus_familiar"));
                level().addFreshEntity(fam);
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1f).b(4).colors(WHITE, GOLD).life(18).send(level());
            }
            sound(GWSounds.SUMMON_BURST, 1.2f, 1.1f);
        }
    });

    /** Dress of Heaven: Infinite mana, ultimate magic. */
    private final MasterAction dressOfHeaven = mact("skill2", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.illya.dress_of_heaven");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40FFFFFF).life(100).follow(this).send(level());
        }
        if (t == 12) {
            homunculusPower = 10;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 500, 2));
            // Mana burst visual
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(40).colors(WHITE, GOLD).life(50).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(15).b(1).color(WHITE).life(25).send(level());
            Vfx.flash(level(), position().add(0, 1.2, 0), 1.5f, 128, WHITE, 50);
            sound(GWSounds.EXPLOSION, 1.5f, 0.9f);
        }
    });

    /** Berserker's Command: Empowers Heracles with command seals. */
    private final MasterAction berserkerCommand = mact("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.illya.berserker_command");
            sound(GWSounds.COMMAND_SEAL, 1.5f, 1.0f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(7f).b(2).d(10).colors(RED, GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            ServantEntity servant = getServant();
            if (servant != null) {
                servant.empower(600);
                servant.heal(servant.getMaxHealth() * 0.3f);
                Vfx.of(VfxKind.PILLAR, servant.position()).a(3f).b(40).colors(RED, GOLD).life(50).range(256).send(level());
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.4f).b(20).colors(RED, GOLD).life(20).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.1f);
        }
    });

    public IllyaEntity(EntityType<? extends MasterEntity> type, Level level) {
        super(type, level);
    }

    public String getMasterName() {
        return "Illyasviel von Einzbern";
    }

    public ServantType getPreferredServant() {
        return ServantType.HERACLES;
    }

    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Infinite mana regen
        if (tickCount % 60 == 0) addMana(5);
    }

    @Nullable
    protected MasterAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(alchemy) && homunculusPower < 7 && random.nextInt(80) == 0) return alchemy;
        if (dist < 16 && ready(dressOfHeaven) && homunculusPower < 5 && random.nextInt(150) == 0) return dressOfHeaven;
        if (hasServant() && dist < 14 && ready(berserkerCommand) && random.nextInt(100) == 0) return berserkerCommand;
        if (dist <= 15 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 25;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    public static AttributeSupplier.Builder createMasterAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.ATTACK_DAMAGE, 8)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    public float attackDamage() {
        return 8.0f + homunculusPower * 0.5f;
    }
}