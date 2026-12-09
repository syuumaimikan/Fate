package com.grailwar.entity.servant.fate_sn_extra;

import com.grailwar.entity.servant.ServantEntity;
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
 * Shinji Matou - The failed Master turned Servant.
 * Rider-class (Book of False Attendant), uses command spells and borrowed power.
 * Cowardly tactics, relies on minions and dirty tricks.
 */
public class ShinjiEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int MATOU_PURPLE = 0xFF4A004A, MATOU_DARK = 0xFF1A0A1A, GOLD = 0xFFFFD700, BLOOD_RED = 0xFF8B0000;

    private int commandSpells = 3;
    private int minionCount = 0;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.3f);
        if (t == 4) swing(2.5, 60, 0.9f, 0.4, new Vec3(0.4, 0, 0.3), new Vec3(0, 0, 1), 110, 0.9f, MATOU_PURPLE, GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.4f);
        if (t == 4) swing(2.5, 60, 0.9f, 0.4, new Vec3(-0.4, 0, 0.3), new Vec3(0, 0.1, 1), 100, 0.9f, MATOU_PURPLE, GOLD);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
        if (t == 6 && tg != null) {
            // Command Spell blast
            if (commandSpells > 0) {
                commandSpells--;
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.2, 0)).normalize();
                for (int i = 0; i < 5; i++) {
                    Vec3 p = position().add(0, 1.2, 0).add(d.scale(i * 1.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(GOLD, MATOU_PURPLE).life(6).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.2, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                    strike(e, magicPower() * 1.8f, magicSource(null), 0.6, true);
                }
                sound(GWSounds.LASER, 1.5f, 1.2f);
                Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.2f).b(8).colors(GOLD, MATOU_PURPLE).life(10).send(level());
            } else {
                // Fallback to normal attack
                swing(3.0, 80, 1.1f, 0.5, new Vec3(0, 0.2, 0.3), new Vec3(0, 0, 1), 130, 1.0f, MATOU_PURPLE, BLOOD_RED);
                sound(GWSounds.SWING_HEAVY, 1f, 1f);
            }
        }
    });

    /** Book of False Attendant: Summons fake servants/minions to fight for him. */
    private final ServantAction falseAttendant = act("skill1", 25).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shinji.false_attendant");
            sound(GWSounds.SUMMON_BURST, 1.4f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(7f).b(2).d(12).colors(MATOU_PURPLE, GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 12 && minionCount < 4) {
            for (int i = 0; i < 2; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 3 + random.nextDouble() * 3;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                // Summon phantom "fake" servants
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.KNIGHT, spawnPos, forward(), 0.9, 400, attackDamage() * 0.7f, MATOU_PURPLE);
                ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.false_servant"));
                level().addFreshEntity(ph);
                minionCount++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.2f).b(4).colors(MATOU_PURPLE, GOLD).life(18).send(level());
            }
            sound(GWSounds.SUMMON, 1.3f, 1.1f);
        }
    });

    /** Command Spell: Absolute Order - forces obedience or empowers self. */
    private final ServantAction commandSpell = act("skill2", 20).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            if (commandSpells > 0) {
                speak("grailwar.speech.shinji.command_spell");
                sound(GWSounds.NP_CHARGE, 2f, 1f);
                Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(5f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
            } else {
                speak("grailwar.speech.shinji.no_spells");
                sound(GWSounds.DENY, 1.5f, 1.2f);
            }
        }
        if (t == 10 && commandSpells > 0) {
            commandSpells--;
            if (tg != null && random.nextBoolean()) {
                // Use on enemy: stun and debuff
                sound(GWSounds.LASER, 2f, 1.3f);
                Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
                for (int i = 0; i < 8; i++) {
                    Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.0));
                    Vfx.of(VfxKind.BEAM, p).dir(d.scale(4)).a(0.12f).b(3).colors(GOLD, MATOU_PURPLE).life(8).variant(1).send(level());
                }
                for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 400, 3));
                    strike(e, magicPower() * 2.0f, magicSource(null), 0.8, true);
                }
            } else {
                // Use on self: massive buff
                sound(GWSounds.BUFF, 2f, 0.8f);
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 2));
                addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
                addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                heal(getMaxHealth() * 0.4f);
                Vfx.of(VfxKind.BURST, position().add(0, 1.2, 0)).a(0.3f).b(20).colors(GOLD, MATOU_PURPLE).life(20).send(level());
            }
        }
    });

    /** Coward's Escape: Teleports away and leaves a decoy. */
    private final ServantAction cowardsEscape = act("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.shinji.escape");
            sound(GWSounds.TELEPORT, 1.8f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(MATOU_DARK, MATOU_PURPLE).life(15).send(level());
        }
        if (t == 9) {
            // Create decoy
            com.grailwar.entity.misc.PhantomEntity decoy = com.grailwar.entity.misc.PhantomEntity.summon(this,
                    com.grailwar.entity.misc.PhantomEntity.KNIGHT, position(), forward(), 1.0, 200, 0, MATOU_PURPLE);
            decoy.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.shinji_decoy"));
            level().addFreshEntity(decoy);
            Vfx.of(VfxKind.BURST, position()).a(0.2f).b(10).colors(MATOU_PURPLE, GOLD).life(12).send(level());
            // Teleport away
            if (tg != null) {
                Vec3 away = position().subtract(tg.position().subtract(position()).normalize().scale(15)).add(0, 2, 0);
                teleportTo(away.x, Math.max(away.y, position().y), away.z);
                Vfx.of(VfxKind.PILLAR, position()).a(1.5f).b(5).colors(MATOU_DARK, MATOU_PURPLE).life(15).send(level());
                sound(GWSounds.TELEPORT, 1.5f, 1.2f);
                addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0));
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 2));
            }
        }
    });

    /** Book of False Attendant - True Form: All command spells unleashed. */
    private final ServantAction np = act("np", 100).rooted().cinematic().onTick(this::npTick);

    public ShinjiEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.SHINJI;
    }

    protected float magicPower() {
        return attackDamage() * 1.2f;
    }

    @Override
    protected void serverTick() {
        // Command spells regenerate very slowly
        if (tickCount % 600 == 0 && commandSpells < 3) commandSpells++;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(falseAttendant) && minionCount < 3 && random.nextInt(80) == 0) return falseAttendant;
        if (dist < 12 && ready(commandSpell) && commandSpells > 0 && random.nextInt(100) == 0) return commandSpell;
        if (dist < 8 && getHealth() < getMaxHealth() * 0.5f && ready(cowardsEscape) && random.nextInt(80) == 0) return cowardsEscape;
        if (dist <= 3.0 && cooldowns.getInt("melee") <= 0) {
            int c = random.nextInt(3);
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
            Vfx.npTitle(level(), position(), "grailwar.np.shinji", GOLD, MATOU_PURPLE, 100);
            speak("grailwar.speech.shinji.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.6f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(15).colors(GOLD, MATOU_PURPLE).life(90).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 18) speak("grailwar.speech.shinji.np2");
        if (t == 22) {
            // Use all remaining command spells at once
            int spells = commandSpells;
            commandSpells = 0;
            sound(GWSounds.LASER, 3f, 0.8f);
            sound(GWSounds.RUPTURE, 2f, 0.7f);
            Vfx.of(VfxKind.PILLAR, position()).a(3f).b(50).colors(GOLD, MATOU_PURPLE).life(60).range(256).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(20).b(1).color(GOLD).life(30).variant(1).send(level());
            Vfx.flash(level(), position().add(0, 1.5, 0), 1.3f, 128, GOLD, 40);
            Vfx.shake(level(), position(), 2.0f, 128, 50);
            // Massive command spell barrage
            for (LivingEntity e : enemiesNear(position(), 20)) {
                if (strike(e, magicPower() * 3.0f * (1 + spells * 0.3f), npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 600, 3));
                }
            }
            // Summon false servants equal to spells used
            for (int i = 0; i < 5 + spells * 2; i++) {
                double ang = random.nextDouble() * Math.PI * 2;
                double r = 5 + random.nextDouble() * 15;
                Vec3 spawnPos = position().add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
                com.grailwar.entity.misc.PhantomEntity ph = com.grailwar.entity.misc.PhantomEntity.summon(this,
                        com.grailwar.entity.misc.PhantomEntity.KNIGHT, spawnPos, forward(), 1.0, 500, attackDamage() * 0.9f, MATOU_PURPLE);
                ph.setCustomName(net.minecraft.network.chat.Component.translatable("grailwar.false_servant"));
                level().addFreshEntity(ph);
                minionCount++;
                Vfx.of(VfxKind.PILLAR, spawnPos).a(1.5f).b(5).colors(MATOU_PURPLE, GOLD).life(24).send(level());
            }
        }
        if (t >= 30 && t <= 90 && t % 5 == 0 && tg != null) {
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.5, 0)).normalize();
            for (int i = 0; i < 6; i++) {
                Vec3 p = position().add(0, 1.5, 0).add(d.scale(i * 1.2));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(3)).a(0.15f).b(2).colors(GOLD, MATOU_PURPLE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.5, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 1.5)) {
                strike(e, magicPower() * 1.5f, npSource(), 0.5, true);
            }
        }
    }
}