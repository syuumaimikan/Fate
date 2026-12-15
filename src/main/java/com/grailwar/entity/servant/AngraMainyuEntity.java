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
    private final ServantAction np = act("np", 70).rooted().cinematic().onTick(this::npTick);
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

    /**
     * Verg Avesta: the wounds written on him are copied onto the one who gave them. His tattoos burn red, the
     * Grail's black mud spreads under him, rings of curse script turn round his body and blood-red threads tie him to
     * his target; then every wound he carries opens on them at once.
     */
    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            reflectedDamage = 0;
            Vfx.npTitle(level(), position(), "grailwar.np.angra_mainyu", EVIL_RED, VOID_BLACK, 69);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.07, 0)).a(2.6f).b(2).d(8)
                    .colors(EVIL_RED, CURSE_PURPLE).life(43).variant(Vfx.TEX_RUNE).follow(this).send(level());
            sound(GWSounds.HEARTBEAT, 1.75f, 0.68f);
            Vfx.of(VfxKind.AURA, position()).a(1.3f).color(0xFF3A0008).life(66).follow(this).variant(Vfx.P_SMOKE).send(level());
        }
        if (tick == 4) {
            // the black mud of the Grail spreading out underfoot
            Vfx.circle(level(), position().add(0, 0.05, 0), new Vec3(0, 1, 0), 7.5f, 0xE0200008, 62, Vfx.TEX_BLOOD, 0.3f);
            Vfx.burst(level(), position().add(0, 0.2, 0), Vfx.P_SMOKE, 30, 0.3f, 1.0f, 0xCC14040A, 40);
            sound(GWSounds.CURSE, 1.4f, 0.55f);
        }
        if (tick == 6 || tick == 18 || tick == 30) {
            // rings of curse script, the record of every wound, turning round him
            Vec3 axis = new Vec3(Math.cos(tick * 0.4), 0.3, Math.sin(tick * 0.4)).normalize();
            Vfx.circle(level(), position().add(0, 1.1, 0), axis, 1.5f + tick * 0.02f, 0xD0C01020, 34, Vfx.TEX_BLOOD, 2.2f);
        }
        if (target == null || !target.isAlive() || distanceToSqr(target) > 16 * 16) return;
        if (tick == 8 || tick == 20 || tick == 32 || tick == 44) {
            Vec3 self = getBoundingBox().getCenter();
            Vec3 mark = target.getBoundingBox().getCenter();
            Vfx.of(VfxKind.SPIRAL, self).dir(mark.subtract(self)).a(0.24f).b(4)
                    .color(EVIL_RED).life(14).variant(Vfx.P_RUNE).send(level());
            Vfx.of(VfxKind.BEAM, self).dir(mark.subtract(self)).a(0.07f).b(1).colors(0xFF600010, 0xFFFF4050)
                    .life(12).variant(2).send(level());
            Vfx.flare(level(), mark, 0.8f, EVIL_RED, 8);
            sound(GWSounds.HEARTBEAT, 1.2f, 0.7f + tick / 80f);
        }
        if (tick == 49) {
            // whatever he carries, taken in this phantasm or long before, opens on the target
            float carried = Math.max(reflectedDamage, (getMaxHealth() - getHealth()) * 0.45f);
            float damage = carried * 1.45f + magicPower() * 1.4f;
            Vec3 mark = target.getBoundingBox().getCenter();
            Vfx.impactFrame(level(), mark, Vfx.INK_BLOOD, 5);
            for (int sign : new int[]{-1, 1}) {
                Vfx.slash(level(), mark, dirLocal(sign, 0.8, 0.4), 1.8f, 120, sign * 40, EVIL_RED, 0xFFFF6070, 12);
            }
            Vfx.of(VfxKind.PILLAR, target.position()).a(1.6f).b(9).colors(0xFF300008, EVIL_RED).life(20).range(96).send(level());
            Vfx.burst(level(), mark, Vfx.P_SHARD, 36, 0.55f, 0.3f, EVIL_RED, 22);
            Vfx.burst(level(), target.position().add(0, 0.3, 0), Vfx.P_SMOKE, 24, 0.35f, 1.1f, 0xCC14040A, 36);
            Vfx.flare(level(), mark, 2.6f, CURSE_PURPLE, 10);
            Vfx.shake(level(), mark, 0.8f, 36, 12);
            sound(GWSounds.RUPTURE, 1.6f, 0.75f);
            sound(GWSounds.CURSE, 1.6f, 0.5f);
            target.invulnerableTime = 0;
            strike(target, damage, npSource(), 0.4, true);
        }
    }
}
