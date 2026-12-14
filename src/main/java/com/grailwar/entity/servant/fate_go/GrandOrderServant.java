package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.proj.MagicBoltEntity;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/** Moves the Grand Order heroes share: a three-beat melee string, a coloured magic bolt, charm and sleep. */
abstract class GrandOrderServant extends ServantEntity {
    protected int combo;
    /** Hits still to be slipped by an evasion skill. */
    protected int evades;

    protected GrandOrderServant(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    /** One beat of a melee string: a crescent of the hero's colours from the given side. */
    protected ServantAction blade(String name, int side, float mul, int color, int core) {
        return act(name, 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, target) -> {
            if (t == 2) sound(GWSounds.SWING, 1, 1.05f + side * 0.08f);
            if (t == 5) swing(3.6, 80, mul, 0.5, new Vec3(side * 0.5, 0, 0.4), new Vec3(0, 0, 1), 150, 1.0f, color, core);
        });
    }

    /** A cast that throws {@code count} bolts of coloured magic at the foe. */
    protected ServantAction bolt(String name, int count, float mul, int color, int core) {
        return act(name, 14).rooted().cooldown(6).cooldownKey("ranged").onTick((t, target) -> {
            if (t == 3) Vfx.flare(level(), local(0.3, 1.5, 0.7), 0.6f, color, 8);
            if (t != 7) return;
            Vec3 d = aimAt(target);
            for (int i = 0; i < count; i++) {
                double spread = (i - (count - 1) / 2.0) * 0.16;
                magicBolt(d.yRot((float) spread), color, core, mul / count * (count > 1 ? 1.4f : 1f));
            }
            sound(GWSounds.MAGIC_BOLT, 0.9f, 1.1f + random.nextFloat() * 0.2f);
        });
    }

    protected Vec3 aimAt(@Nullable LivingEntity target) {
        if (target == null || !target.isAlive()) return aimDir();
        Vec3 d = target.getBoundingBox().getCenter().subtract(getEyePosition());
        return d.lengthSqr() < 1e-4 ? aimDir() : d.normalize();
    }

    protected void magicBolt(Vec3 dir, int c1, int c2, float mul) {
        if (level().isClientSide) return;
        MagicBoltEntity bolt = new MagicBoltEntity(level(), this, MagicBoltEntity.COLORED_MAGIC, attackDamage() * mul);
        bolt.setArrowColors(c1, c2);
        bolt.setPos(position().add(0, 1.5, 0).add(dir.scale(0.6)));
        bolt.shoot(dir, 1.7f);
        level().addFreshEntity(bolt);
    }

    /** Charm: the foe stands entranced, slowed to a crawl and too weak to strike back. */
    protected void charm(LivingEntity e, int ticks, int color) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 5));
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2));
        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
        Vfx.burst(level(), e.getEyePosition().add(0, 0.4, 0), Vfx.P_BLOOD_ROSE, 10, 0.12f, 0.22f, color, 30);
    }

    /** Sleep: the foe sinks into a dream, blind and unable to move. */
    protected void sleep(LivingEntity e, int ticks) {
        e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6));
        e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0));
        e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, ticks, 0, false, false));
        e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 3));
    }

    /** The ally servant (or this hero) whose gauge is lowest: who a gift of NP helps most. */
    protected ServantEntity neediestAlly(double r) {
        ServantEntity best = this;
        for (LivingEntity e : alliesNear(position(), r)) {
            if (e instanceof ServantEntity s && s.getNp() < best.getNp()) best = s;
        }
        return best;
    }

    /** Enemies nearest first. */
    protected List<LivingEntity> foesByDistance(Vec3 c, double r) {
        List<LivingEntity> list = new java.util.ArrayList<>(enemiesNear(c, r));
        list.sort(Comparator.comparingDouble(e -> e.distanceToSqr(c)));
        return list;
    }

    /** Where the phantasm lands: the foe's feet if it is in reach, else a point ahead. */
    protected Vec3 groundAt(@Nullable LivingEntity target, double reach, double fallback) {
        if (target != null && target.isAlive() && target.distanceToSqr(this) < reach * reach) return target.position();
        return position().add(forward().scale(fallback));
    }

    protected static boolean ofTheRoundTable(LivingEntity e) {
        if (!(e instanceof ServantEntity s)) return false;
        ServantType t = s.servantType();
        return switch (t) {
            case ARTHUR, ARTORIA_ALTER, LANCELOT_SABER, LANCELOT_BERSERKER, GAWAIN, MORDRED, LORD_LOGRES, MASH,
                 CASTORIA, OBERON -> true;
            default -> false;
        };
    }

    @Override
    protected float modifyIncomingDamage(net.minecraft.world.damagesource.DamageSource src, float amount) {
        if (evades > 0 && src.getEntity() != null && src.getEntity() != this) {
            evades--;
            Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 14, 0.3f, 0.18f, servantType().color, 14);
            sound(GWSounds.WHOOSH, 0.9f, 1.4f);
            return 0;
        }
        return super.modifyIncomingDamage(src, amount);
    }
}
