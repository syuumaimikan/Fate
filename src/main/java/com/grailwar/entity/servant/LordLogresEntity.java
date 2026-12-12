package com.grailwar.entity.servant;

import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import javax.annotation.Nullable;

/** Lord Logres: a holy sword and the king's support for her allies. */
public class LordLogresEntity extends ServantEntity {
    private static final int GOLD = 0xFFFFD86A, WHITE = 0xFFFFF8D6, BLUE = 0xFF8BD8FF;
    private int combo, chargeTicks;
    private final ServantAction a1 = attack("attack1", 1);
    private final ServantAction a2 = attack("attack2", -1);
    private final ServantAction a3 = attack("attack3", 1);

    private ServantAction attack(String name, int side) {
        return act(name, 13).rooted().cooldown(3).cooldownKey("melee").onTick((t, target) -> {
            if (t == 2) sound(GWSounds.SWING, 1, 1.2f);
            if (t == 5) swing(3.5, 80, 1.15f, 0.5, new Vec3(side * 0.5, 0, 0.4),
                    new Vec3(0, 0, 1), 145, 1.0f, GOLD, WHITE);
        });
    }
    private final ServantAction finis = act("skill1", 20).rooted().cooldown(180).onTick((t, target) -> {
        if (t == 0) { chargeTicks = 200; sound(GWSounds.MAGIC_CAST, 1.2f, 1f); }
        if (t == 5) Vfx.circle(level(), position().add(0, 0.1, 0), new Vec3(0, 1, 0), 2.5f, GOLD, 20, Vfx.TEX_RUNE, 2);
    });
    private final ServantAction mirror = act("skill2", 20).rooted().cooldown(160).onTick((t, target) -> {
        if (t != 8) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
        for (LivingEntity ally : alliesNear(position(), 12)) ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 1));
        Vfx.shockwave(level(), position(), 8, GOLD, 18, false);
        sound(GWSounds.BUFF, 1.4f, 1.2f);
    });
    private final ServantAction avalon = act("skill3", 24).rooted().cooldown(240).onTick((t, target) -> {
        if (t != 10) return;
        addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 3));
        for (LivingEntity ally : alliesNear(position(), 12)) if (ally instanceof ServantEntity s) s.recoverSkillCooldowns(40);
        Vfx.of(VfxKind.DOME, position()).a(3.0f).colors(0x80A8DCFF, GOLD).life(22).send(level());
        sound(GWSounds.SHIELD, 1.3f, 1.1f);
    });
    private final ServantAction np = act("np", 92).rooted().cinematic().clash(46, 52, GOLD).onTick(this::npTick);

    public LordLogresEntity(EntityType<? extends ServantEntity> type, Level level) { super(type, level); }
    @Override public ServantType servantType() { return ServantType.LORD_LOGRES; }
    @Override protected ServantAction noblePhantasm(@Nullable LivingEntity target) { return np; }
    @Override protected float npManaCost() { return 100; }
    @Override protected void serverTick() {
        if (chargeTicks > 0) { chargeTicks--; if (chargeTicks % 20 == 0) addNp(3); }
    }
    @Override protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 12 && ready(mirror) && random.nextInt(100) == 0) return mirror;
        if (dist < 10 && ready(avalon) && getHealth() < getMaxHealth() * 0.5f) return avalon;
        if (getNp() < 70 && ready(finis) && random.nextInt(120) == 0) return finis;
        if (dist < 4 && cooldowns.getInt("melee") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }
    private void npTick(int tick, @Nullable LivingEntity target) {
        Vec3 hand = local(0.25, 1.45, 0.8);
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.lord_logres", GOLD, WHITE, 92);
            sound(GWSounds.NP_CHARGE, 2f, 0.8f);
            Vfx.of(VfxKind.GATHER, hand).a(3.8f).b(4).colors(GOLD, WHITE).life(42).variant(Vfx.P_GLOW).send(level());
        }
        if (tick == 22) {
            Vfx.circle(level(), hand.add(aimDir().scale(1.5)), aimDir(), 3.0f, GOLD, 28, Vfx.TEX_RUNE, 2);
            Vfx.of(VfxKind.SPIRAL, hand).dir(new Vec3(0, 4.5, 0)).a(1.8f).b(3).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (tick != 46) return;
        Vec3 end = level().clip(new ClipContext(hand, hand.add(aimDir().scale(52)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        Vfx.of(VfxKind.BEAM, hand).dir(end.subtract(hand)).a(2.6f).b(3).colors(GOLD, WHITE).life(23).variant(2).range(96).send(level());
        Vfx.of(VfxKind.SPIRAL, hand).dir(end.subtract(hand)).a(3.2f).b(4).color(GOLD).life(18).variant(Vfx.P_GLOW).range(96).send(level());
        Vfx.shake(level(), hand, 0.7f, 60, 14);
        sound(GWSounds.NP_RELEASE, 2.4f, 0.8f);
        for (LivingEntity foe : enemiesInCapsule(hand, end, 3)) strike(foe, attackDamage() * 5.2f, npSource(), 1.0, true);
        heal(getMaxHealth() * 0.12f);
        for (LivingEntity ally : alliesNear(position(), 16)) {
            ally.heal(ally.getMaxHealth() * 0.12f);
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            if (ally instanceof ServantEntity s) s.addNp(20);
        }
    }
}
