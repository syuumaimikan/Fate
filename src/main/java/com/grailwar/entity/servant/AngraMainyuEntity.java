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
 * Angra Mainyu - Avenger.
 * Verg Avesta, All the World's Evil, Self-Modification.
 * The embodiment of all evils, wish granter of the Grail.
 */
public class AngraMainyuEntity extends ServantEntity {
    public static final int VOID_BLACK = 0xFF1A1A1A, EVIL_RED = 0xFF8B0000, CURSE_PURPLE = 0xFF4A004A, GRAIL_MUD = 0xFF2A0A1A;

    private int combo;
    private int comboTimer;
    private int curseStacks = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.1f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(0.5, 0, 0.3), new Vec3(0, 0, 1), 120, 1.0f, VOID_BLACK, EVIL_RED);
    });
    private final ServantAction atk2 = act("attack2", 10).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 1f, 1.2f);
        if (t == 3) swing(3.0, 70, 1.0f, 0.5, new Vec3(-0.5, 0, 0.3), new Vec3(0, 0.1, 1), 110, 1.0f, VOID_BLACK, EVIL_RED);
    });
    private final ServantAction atk3 = act("attack3", 14).rooted().cooldown(6).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 5) {
            Vec3 c = local(0, 0, 3.5);
            VfxMath.slash(position().add(0, 1.3, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 150, 3.0f, VOID_BLACK, CURSE_PURPLE, 12).send(level());
            slam(c, 3.0, 1.5f, 1.1, VOID_BLACK, 0.5f);
            sound(GWSounds.SLAM, 0.9f, 1.2f);
        }
    });

    /** Verg Avesta: Reflects damage taken back to attacker. */
    private final ServantAction vergAvest = act("skill1", 18).rooted().cooldown(100).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.angra.verg_avesta");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(VOID_BLACK, EVIL_RED).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 180, 1));
            curseStacks = Math.min(10, curseStacks + 2);
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.25f).b(12).colors(EVIL_RED, CURSE_PURPLE).life(12).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.2f);
            speak("grailwar.speech.angra.verg_active");
        }
    });

    /** Self-Modification: Alters own body for combat. */
    private final ServantAction selfModification = act("skill2", 22).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.angra.self_mod");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.5, 0)).a(7f).b(4).color(CURSE_PURPLE).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 11) {
            int mod = random.nextInt(3);
            switch (mod) {
                case 0 -> { // Claws
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 3));
                    speak("grailwar.speech.angra.claws");
                }
                case 1 -> { // Wings
                    addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 3));
                    // addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 500, 2)); // Doesn't exist
                    speak("grailwar.speech.angra.wings");
                }
                case 2 -> { // Armor
                    addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 500, 3));
                    // addEffect(new MobEffectInstance(MobEffects.KNOCKBACK_RESISTANCE, 500, 2)); // Doesn't exist
                    speak("grailwar.speech.angra.armor");
                }
            }
            heal(getMaxHealth() * 0.2f);
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.3f).b(15).colors(CURSE_PURPLE, VOID_BLACK).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.1f);
        }
    });

    /** All the World's Evil: Absorbs curses, becomes stronger. */
    private final ServantAction allEvils = act("skill3", 25).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.angra.all_evil");
            sound(GWSounds.HOLY_CHOIR, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x402A0A1A).life(80).follow(this).send(level());
        }
        if (t == 12) {
            curseStacks = Math.min(20, curseStacks + 5);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 240, 1));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180, 1));
            heal(getMaxHealth() * 0.4f);
            // Curse nearby enemies
            for (LivingEntity e : enemiesNear(position(), 12)) {
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.3, 0)).a(0.35f).b(20).colors(GRAIL_MUD, EVIL_RED).life(20).send(level());
            sound(GWSounds.HEAL, 2f, 0.9f);
        }
    });

    /** Verg Avesta returns the actual wounds inflicted by the marked enemy. */
    private final ServantAction np = act("np", 70).rooted().onTick(this::npTick);
    private float reflectedDamage;

    @Override
    protected boolean npNeedsTarget() {
        return true;
    }

    public AngraMainyuEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.ANGRA_MAINYU;
    }

    protected float magicPower() {
        return attackDamage() * (1.2f + curseStacks * 0.1f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Curse particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.3 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(VOID_BLACK, EVIL_RED).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(vergAvest) && random.nextInt(80) == 0) return vergAvest;
        if (dist < 14 && ready(selfModification) && random.nextInt(120) == 0) return selfModification;
        if (dist < 16 && ready(allEvils) && (getHealth() < getMaxHealth() * 0.6f || random.nextInt(150) == 0)) return allEvils;
        if (dist <= 3.5 && cooldowns.getInt("melee") <= 0) {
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

    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float damage) {
        float before = getHealth();
        boolean marked = current == np && source.getEntity() == actionTarget();
        boolean hit = super.hurt(source, damage);
        if (hit && marked && current == np) reflectedDamage += Math.max(0, before - getHealth());
        return hit;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            reflectedDamage = 0;
            Vfx.npTitle(level(), position(), "grailwar.np.angra_mainyu", EVIL_RED, VOID_BLACK, 69);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.07, 0)).a(2.6f).b(2).d(8)
                    .colors(EVIL_RED, CURSE_PURPLE).life(43).variant(Vfx.TEX_RUNE).follow(this).send(level());
            sound(GWSounds.HEARTBEAT, 1.75f, 0.68f);
        }
        if (target == null || !target.isAlive() || distanceToSqr(target) > 16 * 16) return;
        if (tick == 8 || tick == 20 || tick == 32 || tick == 44) {
            Vec3 self = getBoundingBox().getCenter();
            Vec3 mark = target.getBoundingBox().getCenter();
            Vfx.of(VfxKind.SPIRAL, self).dir(mark.subtract(self)).a(0.24f).b(4)
                    .color(EVIL_RED).life(14).variant(Vfx.P_RUNE).send(level());
        }
        if (tick == 49 && reflectedDamage > 0) {
            Vec3 mark = target.getBoundingBox().getCenter();
            Vfx.burst(level(), mark, Vfx.P_SHARD, 24, 0.5f, 0.31f, EVIL_RED, 18);
            Vfx.flare(level(), mark, 2.1f, CURSE_PURPLE, 10);
            sound(GWSounds.RUPTURE, 1.45f, 0.8f);
            strike(target, reflectedDamage * 1.45f, npSource(), 0.4, true);
        }
    }
}
