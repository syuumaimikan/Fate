package com.grailwar.entity.servant.fate_apocrypha;

import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Karna - Lancer/Archer of Red.
 * Vasavi Shakti, Kavacha and Kundala, Brahmastra.
 * Son of Surya, armor of the sun, spear of light.
 */
public class KarnaEntity extends com.grailwar.entity.servant.ServantEntity {
    public static final int SUN_GOLD = 0xFFFFD700, SUN_ORANGE = 0xFFFF8C00, KAVACHA_GOLD = 0xFFDAA520, DIVINE_RED = 0xFFDC143C;

    private int combo;
    private int comboTimer;
    public boolean armorActive() { return !hasFlag(F_KARNA_ARMOR_LOST); }

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.1f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(0.7, 0, 0.4), new Vec3(0, 0, 1), 130, 1.1f, SUN_GOLD, KAVACHA_GOLD);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING, 0.9f, 1.2f);
        if (t == 4) swing(3.8, 85, 1.2f, 0.6, new Vec3(-0.7, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.0f, SUN_GOLD, KAVACHA_GOLD);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.0);
            VfxMath.slash(position().add(0, 1.6, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 3.8f, SUN_GOLD, DIVINE_RED, 14).send(level());
            slam(c, 3.8, 2.0f, 1.4, SUN_GOLD, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.2f);
        }
    });

    /** Kavacha and Kundala: Invincible armor that reduces all damage. */
    private final ServantAction kavachaKundala = act("skill1", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (!armorActive()) { endAction(); return; }
        if (t == 0) {
            speak("grailwar.speech.karna.kavacha");
            sound(GWSounds.SHIELD, 1.5f, 0.9f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x40DAA520).life(60).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(18).colors(KAVACHA_GOLD, SUN_GOLD).life(18).send(level());
            sound(GWSounds.BUFF, 1.4f, 1f);
        }
    });

    /** Brahmastra: Divine bow that fires sun arrows. */
    private final ServantAction brahmastra = act("skill2", 28).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.brahmastra");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(7f).b(4).color(SUN_GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 14 && tg != null) {
            sound(GWSounds.SHOOT, 2f, 1.2f);
            sound(GWSounds.LASER, 1.8f, 1f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            for (int i = 0; i < 10; i++) {
                Vec3 p = position().add(0, 1.8, 0).add(d.scale(i * 2.0));
                Vfx.of(VfxKind.BEAM, p).dir(d.scale(5)).a(0.25f).b(3).colors(SUN_GOLD, SUN_ORANGE).life(8).variant(1).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                if (strike(e, magicPower() * 3.0f, magicSource(null), 1.5, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 1.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 1));
                }
            }
            Vfx.of(VfxKind.BURST, tg.position().add(0, tg.getBbHeight() * 0.5, 0)).a(0.3f).b(15).colors(SUN_GOLD, DIVINE_RED).life(15).send(level());
            Vfx.shake(level(), position(), 1.2f, 80, 25);
        }
    });

    /** Discernment of the Poor: Sees through all deceptions. */
    private final ServantAction discernment = act("skill3", 18).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.discernment");
            sound(GWSounds.MAGIC_CAST, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(8f).b(2).d(12).colors(SUN_GOLD, SUN_ORANGE).life(20).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0)); // True sight
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            // Reveal all invisible enemies
            for (LivingEntity e : enemiesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                e.removeEffect(MobEffects.INVISIBILITY);
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(15).colors(SUN_GOLD, KAVACHA_GOLD).life(15).send(level());
            sound(GWSounds.BUFF, 1.3f, 1.1f);
        }
    });

    /** Brahmastra Kundala: The ultimate divine bow, sun incarnate. */
    private final ServantAction brahmastraKundala = act("skill4", 45).rooted().cinematic().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.brahmastra_kundala");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(10f).b(5).color(SUN_GOLD).life(30).variant(Vfx.P_GLOW).send(level());
            Vfx.of(VfxKind.SUN_WHEEL, position().add(0, 2.5, 0)).dir(forward()).a(5f).colors(SUN_GOLD, SUN_ORANGE).life(40).follow(this).range(120).send(level());
        }
        if (t == 22 && tg != null) {
            sound(GWSounds.LASER, 3f, 0.8f);
            sound(GWSounds.NP_RELEASE, 3f, 0.9f);
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 1.8, 0)).normalize();
            Vfx.of(VfxKind.BEAM, position().add(0, 1.8, 0)).dir(d.scale(100)).a(4f).b(6).c(8f)
                    .colors(SUN_GOLD, DIVINE_RED).life(40).variant(1).range(256).send(level());
            Vfx.of(VfxKind.TORRENT, position().add(0, 1.8, 0)).dir(d.scale(80)).a(5f).colors(SUN_GOLD, SUN_ORANGE).life(45).variant(1).range(200).send(level());
            Vfx.of(VfxKind.MACH_RINGS, position().add(0, 1.8, 0)).dir(d.scale(50)).a(7f).b(10).colors(SUN_ORANGE, 0xFFFFF0D0).life(35).range(200).send(level());
            Vfx.of(VfxKind.SCREEN_DISTORT, position().add(0, 1.8, 0)).a(2f).c(1.5f).d(0.8f).life(35).variant(0).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 25, SUN_ORANGE, 35, true);
            Vfx.flash(level(), position().add(0, 1.8, 0), 2f, 128, 0xFFFF7238, 15);
            Vfx.shake(level(), position(), 1.8f, 100, 40);
            for (LivingEntity e : enemiesInCapsule(position().add(0, 1.8, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 4.0)) {
                if (strike(e, magicPower() * 4.5f, magicSource(null), 3.0, true)) {
                    e.igniteForSeconds(8);
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
                }
            }
            Vfx.burst(level(), tg.position().add(0, tg.getBbHeight() * 0.5, 0), Vfx.P_EMBER, 40, 0.8f, 0.6f, SUN_GOLD, 30);
            Vfx.burst(level(), tg.position().add(0, tg.getBbHeight() * 0.5, 0), Vfx.P_SHARD, 30, 1.2f, 0.5f, DIVINE_RED, 25);
        }
    });

    /** Surya's Blessing: The sun god's grace restores armor and empowers. */
    private final ServantAction suryaBlessing = act("skill5", 25).rooted().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.karna.surya");
            sound(GWSounds.HOLY_CHOIR, 2f, 1f);
            sound(GWSounds.BARRIER, 1.8f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(16).colors(SUN_GOLD, KAVACHA_GOLD).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 15) {
            // Restore armor
            setFlag(F_KARNA_ARMOR_LOST, false);
            // Massive self-buff
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 800, 4));
            addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 800, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 800, 2));
            addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 800, 5));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 800, 0));
            heal(getMaxHealth() * 0.3f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(6f).color(0x60DAA520).life(800).follow(this).send(level());
            Vfx.of(VfxKind.SUN_WHEEL, position().add(0, 2.5, 0)).dir(forward()).a(6f).colors(SUN_GOLD, KAVACHA_GOLD).life(800).follow(this).range(140).send(level());
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.5f).b(25).colors(SUN_GOLD, KAVACHA_GOLD).life(25).send(level());
            Vfx.flash(level(), position(), 1.5f, 100, 0xFFFFD700, 20);
            sound(GWSounds.BUFF, 2.5f, 1.1f);
            sound(GWSounds.HEAL, 2f, 1f);
            // Empower nearby allies
            for (LivingEntity e : alliesNear(position(), 20)) {
                e.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
                e.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                e.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0));
                Vfx.burst(level(), e.position().add(0, 1, 0), Vfx.P_SPARK, 10, 0.2f, 0.2f, SUN_GOLD, 18);
            }
        }
    });

    /** Vasavi Shakti - Proto: The spear of Indra, unleashed without losing armor. */
    private final ServantAction vasaviProto = act("skill6", 40).rooted().cinematic().cooldown(350).onTick((t, tg) -> {
        if (!armorActive() && random.nextInt(2) == 0) { endAction(); return; } // Only use if armor is active (or 50% chance)
        if (t == 0) {
            speak("grailwar.speech.karna.vasavi_proto");
            sound(GWSounds.NP_CHARGE, 2.2f, 0.7f);
            Vfx.of(VfxKind.GATHER, local(0.22, 1.15, 0.52)).a(8f).b(5).colors(SUN_GOLD, DIVINE_RED).life(28).variant(Vfx.P_EMBER).follow(this).send(level());
        }
        if (t == 20 && tg != null) {
            sound(GWSounds.NP_RELEASE, 3f, 0.8f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            Vec3 from = local(0.21, 1.55, 0.65);
            Vec3 d = aimDir();
            double reach = tg == null ? 45 : Math.min(52, Math.max(6, from.distanceTo(tg.getBoundingBox().getCenter()) + 2.0));
            Vec3 end = from.add(d.scale(reach));
            Vfx.of(VfxKind.SOLAR_SPEAR, from).dir(end.subtract(from)).a(2f).b(6).colors(SUN_GOLD, DIVINE_RED).life(35).variant(1).send(level());
            Vfx.of(VfxKind.MACH_RINGS, from).dir(end.subtract(from)).a(4f).b(10).colors(SUN_ORANGE, 0xFFFFF0D0).life(30).range(180).send(level());
            Vfx.of(VfxKind.SKY_PILLAR, end).a(3f).b(120).colors(SUN_ORANGE, 0xFFFFF4D8).life(45).range(200).send(level());
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 20, SUN_ORANGE, 30, true);
            Vfx.flash(level(), from, 1.8f, 120, 0xFFFF7238, 15);
            Vfx.shake(level(), from, 1.5f, 80, 30);
            for (LivingEntity e : enemiesInCapsule(from, end, 3.5)) {
                if (strike(e, magicPower() * 4.0f, npSource(), 2.5, true)) {
                    e.igniteForSeconds(6);
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 200, 2));
                }
            }
            Vfx.burst(level(), end, Vfx.P_EMBER, 35, 0.7f, 0.6f, SUN_GOLD, 28);
            Vfx.burst(level(), end, Vfx.P_SHARD, 25, 1f, 0.5f, DIVINE_RED, 22);
        }
    });

    /** Vasavi Shakti: The spear of Indra, anti-divine one-shot. */
    private final ServantAction np = act("np", 96).rooted().cinematic().clash(35, 60, 0xFFFF7238).onTick(this::npTick);

    public KarnaEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.KARNA;
    }

    protected float magicPower() {
        return attackDamage() * (armorActive() ? 1.3f : 1.6f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        // Sun particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.2, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(SUN_GOLD, SUN_ORANGE).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 10 && dist < 30 && ready(brahmastraKundala) && random.nextInt(200) == 0) return brahmastraKundala;
        if (armorActive() && getHealth() < getMaxHealth() * 0.4f && ready(suryaBlessing) && random.nextInt(200) == 0) return suryaBlessing;
        if (armorActive() && getHealth() < getMaxHealth() * 0.7f && ready(kavachaKundala) && random.nextInt(120) == 0) return kavachaKundala;
        if (dist > 8 && dist < 25 && ready(vasaviProto) && armorActive() && random.nextInt(180) == 0) return vasaviProto;
        if (dist < 20 && ready(brahmastra) && random.nextInt(80) == 0) return brahmastra;
        if (dist < 15 && ready(discernment) && random.nextInt(150) == 0) return discernment;
        if (dist <= 4.2 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
            int c = combo++ % 3;
            return c == 0 ? atk1 : c == 1 ? atk2 : atk3;
        }
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return armorActive() ? np : null;
    }

    @Override
    protected boolean canCounterWith(ServantAction action) {
        return action != np || armorActive();
    }

    @Override
    public boolean ready(ServantAction action) {
        return (action != kavachaKundala || armorActive()) && super.ready(action);
    }

    @Override
    public int cooldownLeft(ServantAction action) {
        return action == kavachaKundala && !armorActive() ? Math.max(1, action.cooldown()) : super.cooldownLeft(action);
    }

    @Override
    protected float modifyIncomingDamage(DamageSource source, float amount) {
        if (armorActive() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount *= 0.1f;
        return super.modifyIncomingDamage(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("KarnaArmorLost", !armorActive());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFlag(F_KARNA_ARMOR_LOST, tag.getBoolean("KarnaArmorLost"));
    }

    @Override
    protected float npManaCost() {
        return 100;
    }

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            if (!armorActive()) { endAction(); return; }
            Vfx.npTitle(level(), position(), "grailwar.np.karna", SUN_GOLD, DIVINE_RED, 94);
            Vfx.of(VfxKind.SOLAR_SPEAR, local(0.22, 1.15, 0.52)).dir(new Vec3(0, 1, 0)).a(1.2f).b(4.2f)
                    .colors(SUN_GOLD, DIVINE_RED).life(34).variant(0).follow(this).send(level());
            // The ornate sun wheel that rises behind him for the whole phantasm.
            Vfx.of(VfxKind.SUN_WHEEL, position().add(0, 2.9, 0).subtract(forward().scale(1.6))).dir(forward())
                    .a(3.9f).colors(SUN_GOLD, SUN_ORANGE).life(92).follow(this).range(140).send(level());
            sound(GWSounds.NP_CHARGE, 1.85f, 0.73f);
        }
        if (tick == 12) {
            setFlag(F_KARNA_ARMOR_LOST, true);
            cooldowns.put("skill1", Math.max(cooldowns.getInt("skill1"), 210));
            removeEffect(MobEffects.DAMAGE_RESISTANCE);
            removeEffect(MobEffects.FIRE_RESISTANCE);
            sound(GWSounds.SHATTER, 1.6f, 1.34f);
            Vfx.burst(level(), position().add(0, 1.2, 0), Vfx.P_SHARD, 46, 0.45f, 0.45f, SUN_GOLD, 24);
            Vfx.of(VfxKind.KARNA_SOLAR_GROUND, position()).a(11).life(42).range(80).send(level());
            Vfx.shockwave(level(), position().add(0, 0.08, 0), 11, 0xCFFF9A35, 20, true);
            // The ground turns molten, black rock lifts around him and crimson pillars stand on the horizon.
            Vfx.of(VfxKind.MOLTEN_FIELD, position()).a(15).colors(0xFFFF4A1E, 0xFFFFC46A).life(84).range(140).send(level());
            Vfx.of(VfxKind.DEBRIS_LIFT, position()).a(13).b(44).colors(0xFF201614, 0xFFFF6A2A).life(80).range(120).send(level());
            for (int i = 0; i < 5; i++) {
                double angle = Math.atan2(forward().z, forward().x) + Math.PI + (i - 2) * 0.55;
                Vec3 far = position().add(Math.cos(angle) * (34 + i % 2 * 9), -1, Math.sin(angle) * (34 + i % 2 * 9));
                Vfx.of(VfxKind.SKY_PILLAR, far).a(0.9f + i % 2 * 0.4f).b(90).colors(DIVINE_RED, 0xFFFFB0A0)
                        .life(78).variant(1).range(160).send(level());
            }
            Vfx.fovPunch(level(), position(), 0.1f, 18);
        }
        if (tick == 26) {
            // The star at the raised spear's tip before it is thrown.
            Vfx.lensStreak(level(), local(0.22, 3.1, 0.52), 11, DIVINE_RED, 0xFFFFF4D8, 12);
            Vfx.of(VfxKind.FLARE, local(0.22, 3.1, 0.52)).a(1.8f).life(10).follow(this).send(level());
        }
        if (tick >= 14 && tick <= 32 && tick % 6 == 2) {
            Vec3 focus = local(0.22, 2.4, 0.52);
            for (int i = 0; i < 3; i++) {
                double angle = (tick * 0.11 + i * Math.PI * 2 / 3);
                Vec3 end = focus.add(Math.cos(angle) * 3.6, 1.6 + i * 0.5, Math.sin(angle) * 3.6);
                Vfx.of(VfxKind.LIGHTNING, focus).dir(end.subtract(focus)).a(0.11f).b(7)
                        .colors(0xFFB7F9FF, SUN_GOLD).life(7).range(80).send(level());
            }
            Vfx.burst(level(), position().add(0, 0.25, 0), Vfx.P_EMBER, 16, 0.28f, 0.22f, SUN_ORANGE, 18);
        }
        if (tick == 35) {
            Vec3 from = local(0.21, 1.55, 0.65);
            Vec3 d = aimDir();
            double reach = target == null ? 52 : Math.min(59, Math.max(6, from.distanceTo(target.getBoundingBox().getCenter()) + 2.2));
            Vec3 end = from.add(d.scale(reach));
            var block = level().clip(new net.minecraft.world.level.ClipContext(from, end,
                    net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, this));
            if (block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) end = block.getLocation();
            actionOrigin = from;
            solarImpact = end;
            solarImpactTick = tick + Math.max(4, (int) Math.ceil(from.distanceTo(end) / 4.0));
            Vfx.of(VfxKind.SOLAR_SPEAR, from).dir(end.subtract(from)).a(1.65f).b(5.8f)
                    .colors(SUN_GOLD, DIVINE_RED).life(solarImpactTick - tick + 4).variant(1).send(level());
            Vfx.of(VfxKind.MACH_RINGS, from).dir(end.subtract(from)).a(3.4f).b(8).colors(SUN_ORANGE, 0xFFFFF0D0)
                    .life(solarImpactTick - tick + 12).range(140).send(level());
            sound(GWSounds.NP_RELEASE, 2.4f, 0.83f);
        }
        if (tick != solarImpactTick) return;
        Vfx.of(VfxKind.KARNA_SOLAR_IMPACT, solarImpact).a(4.5f).life(36).range(128).send(level());
        // The solar pillar crashing down from the sky, and the caldera it leaves.
        Vfx.of(VfxKind.SKY_PILLAR, solarImpact).a(4.2f).b(145).colors(SUN_ORANGE, 0xFFFFF4D8).life(48).range(200).send(level());
        Vfx.of(VfxKind.MOLTEN_FIELD, solarImpact).a(18).colors(0xFFFF4A1E, 0xFFFFD27A).life(110).range(160).send(level());
        Vfx.impactFrame(level(), solarImpact, Vfx.INK_GOLD, 7);
        Vfx.fovPunch(level(), solarImpact, 0.2f, 16);
        Vfx.of(VfxKind.RUPTURE, solarImpact).dir(solarImpact.subtract(actionOrigin)).a(6.4f).b(7)
                .colors(0xFFFFDFC0, DIVINE_RED).life(32).send(level());
        Vfx.shockwave(level(), solarImpact, 12, SUN_ORANGE, 32, true);
        Vfx.burst(level(), solarImpact, Vfx.P_EMBER, 54, 0.56f, 0.7f, SUN_GOLD, 35);
        sound(GWSounds.EXPLOSION, 2.6f, 0.67f);
        for (LivingEntity enemy : enemiesInCapsule(actionOrigin, solarImpact, 2.05)) {
            if (strike(enemy, magicPower() * 5.3f, npSource(), 1.6, true)) enemy.igniteForSeconds(6);
        }
    }

    private Vec3 solarImpact = Vec3.ZERO;
    private int solarImpactTick = -1;
}
