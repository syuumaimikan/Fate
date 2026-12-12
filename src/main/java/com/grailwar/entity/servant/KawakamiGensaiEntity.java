package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Kawakami Gensai: a single, fast iaijutsu cut. */
public class KawakamiGensaiEntity extends ServantEntity {
    private static final int BLUE = 0xFF62CEFF, WHITE = 0xFFF1FCFF, RED = 0xFFDD4B6D;
    private int combo, sheathedTicks;
    private final ServantAction a1 = attack("attack1", 1);
    private final ServantAction a2 = attack("attack2", -1);
    private final ServantAction a3 = attack("attack3", 1);
    private ServantAction attack(String name, int side) {
        return act(name, 11).rooted().cooldown(2).cooldownKey("melee").onTick((t, target) -> {
            if (t == 1) sound(GWSounds.SHING, 0.9f, 1.35f);
            if (t == 4) swing(3.2, 65, 1.05f, 0.3, new Vec3(side * 0.5, 0, 0.3),
                    new Vec3(0, 0, 1), 155, 0.8f, BLUE, WHITE);
        });
    }
    private final ServantAction manslayer = act("skill1", 18).rooted().cooldown(160).onTick((t, target) -> {
        if (t == 7) { addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 220, 1)); sound(GWSounds.BUFF, 1, 1.3f); }
    });
    private final ServantAction draw = act("skill2", 16).rooted().cooldown(70).onTick((t, target) -> {
        if (t == 5) { sheathedTicks = 100; Vfx.flare(level(), local(0, 1.0, 0.3), 0.5f, BLUE, 10); sound(GWSounds.SHING, 1, 1.5f); }
    });
    private final ServantAction eyes = act("skill3", 18).rooted().cooldown(160).onTick((t, target) -> {
        if (t == 8) { addNp(30); addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 180, 0));
            for (LivingEntity foe : enemiesNear(position(), 9)) foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0)); }
    });
    private final ServantAction np = act("np", 58).rooted().cinematic().needsTarget().onTick(this::npTick);

    public KawakamiGensaiEntity(EntityType<? extends ServantEntity> type, Level level) { super(type, level); }
    @Override public ServantType servantType() { return ServantType.KAWAKAMI_GENSAI; }
    @Override protected ServantAction noblePhantasm(@Nullable LivingEntity target) { return np; }
    @Override protected boolean npNeedsTarget() { return true; }
    @Override protected float npManaCost() { return 100; }
    @Override protected void serverTick() { if (sheathedTicks > 0) sheathedTicks--; }
    @Override protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 9 && sheathedTicks == 0 && ready(draw) && random.nextInt(80) == 0) return draw;
        if (dist < 8 && ready(manslayer) && random.nextInt(120) == 0) return manslayer;
        if (getNp() < 70 && ready(eyes) && random.nextInt(130) == 0) return eyes;
        if (dist < 3.6 && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }
    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) { Vfx.npTitle(level(), position(), "grailwar.np.kawakami_gensai", BLUE, WHITE, 58);
            Vfx.of(VfxKind.GENSAI_MOON_FIELD, position()).dir(forward()).a(12).life(50).range(64).send(level());
            sound(GWSounds.NP_CHARGE, 1.3f, 1.2f); }
        if (target == null || !target.isAlive() || !hasLineOfSight(target)) return;
        if (tick == 17 && distanceToSqr(target) <= 12 * 12) {
            Vec3 approach = target.position().subtract(forward().scale(1.8));
            if (level().noCollision(this, getBoundingBox().move(approach.subtract(position())))) blinkTo(approach);
        }
        if (tick != 24 || distanceToSqr(target) > 3.5 * 3.5) return;
        Vec3 at = target.getBoundingBox().getCenter();
        Vfx.slash(level(), at, dirLocal(0.65, 0.05, 1), 4.0f, 180, 0, BLUE, WHITE, 15);
        Vfx.of(VfxKind.BEAM, at.subtract(forward().scale(3))).dir(forward().scale(6)).a(0.27f).b(2)
                .colors(BLUE, WHITE).life(8).variant(2).send(level());
        Vfx.burst(level(), at, Vfx.P_SHARD, 20, 0.3f, 0.2f, BLUE, 12);
        float strength = attackDamage() * (sheathedTicks > 0 ? 5.2f : 4.0f);
        sheathedTicks = 0;
        strike(target, strength, GWDamage.source(level(), GWDamage.MYSTIC_DEATH, this, this), 0.1, true);
        sound(GWSounds.SHING, 1.8f, 1.3f);
    }
}
