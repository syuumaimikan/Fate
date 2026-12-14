package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Morgan, Berserker: the queen of the fairy Britain, the witch who ruled it alone for two thousand years and whose
 * fairy eyes see through every lie. She fights with a spear and with sorcery. Her phantasm raises Camelot, the white
 * castle no one can reach any more, and lets the twelve holy spears of its throne fall on her enemies.
 */
public class MorganEntity extends GrandOrderServant {
    private static final int ICE = 0xFF8AA8E8, NIGHT = 0xFF121024, SILVER = 0xFFDFE2F2, GLOW = 0xFFC9D6FF, CURSE = 0xFF3A2A6A;
    private static final int SPEARS = 12;
    private int gutsCooldown;
    private Vec3 castle = Vec3.ZERO, facing = new Vec3(0, 0, 1);
    private List<LivingEntity> marked = List.of();

    private final ServantAction a1 = blade("attack1", 1, 1.05f, ICE, SILVER);
    private final ServantAction a2 = act("attack2", 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, target) -> {
        if (t == 3) sound(GWSounds.THRUST, 1.0f, 0.9f);
        if (t == 6) {
            Vec3 from = local(0, 1.2, 0.6), to = local(0, 1.2, 5.0);
            Vfx.of(VfxKind.BEAM, from).dir(to.subtract(from)).a(0.4f).b(2).colors(ICE, SILVER).life(6).send(level());
            for (LivingEntity e : enemiesInCapsule(from, to, 1.0)) strike(e, attackDamage() * 1.2f, meleeSource(), 0.7, false);
        }
    });
    private final ServantAction a3 = act("attack3", 16).rooted().cooldown(6).cooldownKey("melee").onTick((t, target) -> {
        // three spears of ice drawn from the air
        if (t == 4) Vfx.circle(level(), local(0, 2.4, 0.3), forward(), 1.2f, ICE, 14, Vfx.TEX_RUNE, 4);
        if (t == 8) {
            Vec3 d = aimAt(target);
            for (int i = -1; i <= 1; i++) magicBolt(d.yRot(i * 0.14f), ICE, SILVER, 0.6f);
            sound(GWSounds.MAGIC_BOLT, 1.0f, 0.8f);
        }
    });

    /** Charisma of Longing: her side's strength rises, her gauge climbs, and her foes lose heart. */
    private final ServantAction charisma = act("skill1", 18).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.morgan.charisma");
        if (t != 9) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 1));
        addNp(25);
        for (LivingEntity ally : alliesNear(position(), 20)) ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 0));
        for (LivingEntity foe : enemiesNear(position(), 14)) foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 0));
        Vfx.circle(level(), position().add(0, 0.08, 0), new Vec3(0, 1, 0), 5f, ICE, 30, Vfx.TEX_RUNE, -2);
        sound(GWSounds.CURSE, 1.0f, 1.2f);
    });
    /** Blessing of the Lake: the lake fills her gauge. */
    private final ServantAction lake = act("skill2", 16).rooted().cooldown(220).onTick((t, target) -> {
        if (t == 8) {
            addNp(30);
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0));
            Vfx.of(VfxKind.SPIRAL, position()).dir(new Vec3(0, 3, 0)).a(1.2f).b(2).color(ICE).life(20).variant(Vfx.P_GLOW).send(level());
            sound(GWSounds.FLOOD, 0.5f, 1.4f);
        }
    });
    /** From the Furthest Ends: a frost falls on every foe near; she will not fall the first time. */
    private final ServantAction farthest = act("skill3", 18).rooted().cooldown(300).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.morgan.farthest");
        if (t == 9) {
            gutsCooldown = 0;
            for (LivingEntity foe : enemiesNear(position(), 16)) {
                foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 240, 1));
                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
                Vfx.burst(level(), foe.getEyePosition(), Vfx.P_SHARD, 10, 0.3f, 0.18f, ICE, 20);
            }
            Vfx.of(VfxKind.CLOUD, position().add(0, 0.4, 0)).a(6f).colors(GLOW, ICE).life(40).range(128).send(level());
            Vfx.shockwave(level(), position().add(0, 0.1, 0), 16f, ICE, 20, false);
            sound(GWSounds.SHATTER, 1.4f, 0.8f);
        }
    });
    private final ServantAction np = act("np", 120).rooted().cinematic().onTick(this::npTick);

    public MorganEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.MORGAN;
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
    protected void serverTick() {
        if (gutsCooldown > 0) gutsCooldown--;
    }

    @Override
    protected boolean preventDeath(DamageSource src) {
        if (gutsCooldown > 0) return false;
        gutsCooldown = 20 * 150;
        setHealth(getMaxHealth() * 0.25f);
        Vfx.of(VfxKind.SKY_PILLAR, position()).a(1.6f).b(28).colors(ICE, SILVER).life(20).range(96).send(level());
        Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_SHARD, 24, 0.5f, 0.2f, ICE, 26);
        sound(GWSounds.SHATTER, 1.6f, 0.7f);
        speak("grailwar.speech.morgan.guts");
        return true;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 14 && ready(charisma) && random.nextInt(120) == 0) return charisma;
        if (getNp() < 70 && ready(lake) && random.nextInt(140) == 0) return lake;
        if (dist < 12 && ready(farthest) && random.nextInt(170) == 0) return farthest;
        if (dist < 4.5 && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        if (dist >= 4.5 && dist < 14 && cooldowns.getInt("melee") <= 0 && random.nextInt(18) == 0) return a3;
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.morgan", ICE, NIGHT, 118);
            speak("grailwar.speech.morgan.np1");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.75f);
            facing = forward();
            castle = position().subtract(facing.scale(32)).add(0, 7, 0);
            marked = foesByDistance(position(), 26);
        }
        if (t >= 2 && t <= 30 && t % 4 == 2) {
            Vfx.burst(level(), position().add(0, 0.3, 0), Vfx.P_SHARD, 8, 0.4f, 0.15f, ICE, 24);
        }
        // the white castle rises far behind her, out of the mist
        if (t == 14) {
            Vfx.of(VfxKind.LORDLESS_CAMELOT, castle).dir(facing).a(19f).colors(SILVER, GLOW).life(104).range(256).send(level());
            Vfx.shake(level(), castle, 0.8f, 96, 50);
            sound(GWSounds.EARTH, 2.4f, 0.5f);
        }
        if (t == 36) {
            speak("grailwar.speech.morgan.np2");
            sound(GWSounds.HOLY_CHOIR, 1.6f, 0.6f);
            Vfx.lensStreak(level(), castle.add(0, 16, 0), 26, GLOW, SILVER, 18);
        }
        // the twelve spears of the throne leave the castle one after another
        int first = 44, gap = 4;
        int n = t - first;
        if (n >= 0 && n % gap == 0 && n / gap < SPEARS) {
            int i = n / gap;
            LivingEntity foe = marked.isEmpty() ? null : marked.get(i % marked.size());
            Vec3 hit = foe != null && foe.isAlive() ? foe.position()
                    : position().add(facing.scale(8 + (i % 4) * 2)).add(facing.yRot((float) Math.PI / 2).scale((i % 3 - 1) * 4));
            Vec3 from = castle.add(0, 13 + (i % 3) * 3, 0).add(facing.yRot((float) Math.PI / 2).scale((i - SPEARS / 2.0) * 1.4));
            Vfx.of(VfxKind.LORDLESS_CAMELOT, from).dir(hit.subtract(from)).a(4.5f).colors(SILVER, GLOW).variant(1).life(26).range(256).send(level());
            if (i % 3 == 0) sound(GWSounds.WHOOSH, 1.6f, 0.6f);
        }
        // and land, eight ticks after they leave
        int m = t - first - 8;
        if (m >= 0 && m % gap == 0 && m / gap < SPEARS) {
            int i = m / gap;
            LivingEntity foe = marked.isEmpty() ? null : marked.get(i % marked.size());
            Vec3 hit = foe != null && foe.isAlive() ? foe.position()
                    : position().add(facing.scale(8 + (i % 4) * 2)).add(facing.yRot((float) Math.PI / 2).scale((i % 3 - 1) * 4));
            Vfx.shockwave(level(), hit.add(0, 0.1, 0), 5f, ICE, 16, true);
            Vfx.burst(level(), hit.add(0, 0.6, 0), Vfx.P_SHARD, 18, 0.6f, 0.2f, GLOW, 22);
            Vfx.of(VfxKind.CLOUD, hit.add(0, 0.6, 0)).a(2.2f).colors(CURSE, NIGHT).life(26).send(level());
            if (i == 0) Vfx.impactFrame(level(), hit.add(0, 1, 0), Vfx.INK_CYAN, 5);
            sound(GWSounds.EXPLOSION, 1.4f, 0.8f + (i % 4) * 0.06f);
            for (LivingEntity e : enemiesNear(hit, 3.2)) {
                float mul = ofTheRoundTable(e) ? 1.3f : 1f;
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 0.75f * mul, npSource(), 0.4, true);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 0));
            }
        }
        // the last: the throne itself answers
        if (t == first + gap * SPEARS + 10) {
            Vec3 centre = marked.isEmpty() || !marked.get(0).isAlive() ? position().add(facing.scale(9)) : marked.get(0).position();
            Vfx.of(VfxKind.SKY_PILLAR, centre).a(4f).b(60).colors(ICE, SILVER).life(28).range(192).send(level());
            Vfx.shockwave(level(), centre.add(0, 0.1, 0), 18f, ICE, 24, true);
            Vfx.of(VfxKind.CLOUD, centre.add(0, 0.6, 0)).a(7f).colors(GLOW, CURSE).life(50).range(160).send(level());
            Vfx.flash(level(), centre, 0.9f, 96, GLOW, 12);
            Vfx.shake(level(), centre, 1.8f, 80, 20);
            sound(GWSounds.BIG_IMPACT, 2.2f, 0.6f);
            for (LivingEntity e : enemiesNear(centre, 10)) {
                float mul = ofTheRoundTable(e) ? 1.3f : 1f;
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 1.6f * mul, npSource(), 1.2, true);
                e.addEffect(new MobEffectInstance(MobEffects.WITHER, 100, 1));
            }
        }
    }
}
