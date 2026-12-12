package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Caster — Alexandre Dumas. He fights the way he wrote: in lines of light from a great quill, with prisons and masks
 * lifted from his own pages, and when it matters most he writes his four friends into the world beside him.
 */
public class DumasEntity extends ServantEntity {
    public static final int INK = 0xFF3A6AFF, GILT = 0xFFE0B048, CLARET = 0xFF9A2A3A, NIGHT = 0xFF0A1030;


    private final ServantAction inkLash = act("attack1", 14).rooted().cooldown(8).cooldownKey("cast").onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        if (t == 3) sound(GWSounds.SWING, 0.7f, 1.6f);
        if (t == 6) inkBolt(quill(), aimAt(tg), attackDamage() * 1.0f, INK, 0.16f);
    });
    /** Three letters of gold, written in the air and sent on their way. */
    private final ServantAction flourish = act("attack2", 20).rooted().cooldown(16).cooldownKey("cast").onTick((t, tg) -> {
        if (tg != null) faceToward(tg.position());
        Vec3 page = local(0, 1.8, 1.2);
        if (t == 3) {
            sound(GWSounds.RUNE, 1f, 1.3f);
            Vfx.of(VfxKind.CIRCLE, page).dir(forward()).a(0.9f).b(6).d(3).colors(GILT, INK).life(16).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t >= 4 && t <= 12 && t % 2 == 0) {
            FxUtil.particle(level(), GWParticles.RUNE.get().opt(GILT, 0.3f, 14), page.x, page.y, page.z, 2, 0.4, 0.4, 0.4, 0.01);
        }
        if (t == 14) {
            Vec3 at = aimAt(tg);
            for (int i = -1; i <= 1; i++) {
                Vec3 from = page.add(dirLocal(i * 0.6, i == 0 ? 0.3 : 0, 0));
                inkBolt(from, at.add(dirLocal(i * 0.4, 0, 0)), attackDamage() * 0.65f, GILT, 0.12f);
            }
        }
    });
    /** The pen is mightier: a quick thrust with the quill like a rapier, to make room. */
    private final ServantAction penThrust = act("attack3", 12).rooted().cooldown(26).cooldownKey("pen").onTick((t, tg) -> {
        if (t == 2) sound(GWSounds.THRUST, 0.8f, 1.4f);
        if (t == 4) {
            Vec3 tip = local(-0.2, 1.4, 2.0);
            Vfx.of(VfxKind.BEAM, local(-0.2, 1.4, 0.6)).dir(forward().scale(2.4)).a(0.2f).b(2).colors(INK, 0xFFFFFFFF).life(5).variant(0).send(level());
            Vfx.flare(level(), tip, 1.2f, INK, 4);
            for (LivingEntity e : enemiesInArc(3.0, 30, 2.2)) {
                if (strike(e, attackDamage() * 0.8f, meleeSource(), 1.8, false)) hitSpark(e, INK);
            }
        }
    });
    /** The Château d'If: walls of stone rise around the foe, and for a moment there is no way out. */
    private final ServantAction chateau = act("skill1", 28).rooted().cooldown(280).onTick((t, tg) -> {
        if (tg != null && t < 12) faceToward(tg.position());
        if (t == 4) {
            sound(GWSounds.MAGIC_CAST, 1.2f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, local(0, 1.6, 1.0)).dir(forward()).a(1.1f).b(5).d(4).colors(GILT, NIGHT).life(20).variant(Vfx.TEX_RUNE).send(level());
        }
        if (t == 12 && tg != null) {
            Vec3 c = tg.position();
            sound(GWSounds.EARTH, 1.6f, 0.8f);
            sound(GWSounds.CHAIN, 1.2f, 0.7f);
            for (int i = 0; i < 7; i++) {
                double a = i * Math.PI * 2 / 7;
                Vec3 p = groundAt(c.x + Math.cos(a) * 1.7, c.z + Math.sin(a) * 1.7, c.y);
                Vfx.of(VfxKind.SPIKE, p).dir(new Vec3(0, 1, 0)).a(0.32f).b(2.3f).c(4).colors(0xFF8A8478, GILT).life(56).send(level());
            }
            Vfx.of(VfxKind.CIRCLE, c.add(0, 0.05, 0)).a(2.2f).b(3).d(5).colors(GILT, NIGHT).life(56).variant(Vfx.TEX_RUNE).send(level());
            tg.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 56, 6));
            tg.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
            if (strike(tg, attackDamage() * 1.2f, npSource(), 0, true)) hitSpark(tg, GILT);
        }
    });
    /** The Grand Dictionary of Cuisine: a feast out of thin air, and everyone feels better for it. */
    private final ServantAction feast = act("skill2", 36).rooted().cooldown(600).onTick((t, tg) -> {
        if (t == 4) {
            sound(GWSounds.LUTE, 1f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(3.2f).b(3).d(6).colors(GILT, CLARET).life(30).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t >= 6 && t <= 32 && t % 4 == 0) {
            heal(getMaxHealth() * 0.035f);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.HEART, getX(), getY() + 2.4, getZ(), 1, 0.6, 0.2, 0.6, 0);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1, getZ(), 4, 1.2, 0.5, 1.2, 0);
            }
            FxUtil.particle(level(), GWParticles.GLOW.get().opt(GILT, 0.3f, 20), getX(), getY() + 1.2, getZ(), 3, 1.0, 0.6, 1.0, 0.02);
            ServerPlayer owner = getOwnerPlayer();
            if (owner != null && owner.distanceToSqr(this) < 14 * 14) {
                owner.getFoodData().eat(2, 0.6f);
                owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 0));
            }
        }
    });
    /** The Iron Mask: the foe's face is locked away behind iron. */
    private final ServantAction ironMask = act("skill3", 20).rooted().cooldown(320).onTick((t, tg) -> {
        if (tg != null && t < 10) faceToward(tg.position());
        if (t == 4) sound(GWSounds.MAGIC_CAST, 1f, 0.9f);
        if (t == 10 && tg != null) {
            Vec3 head = tg.getEyePosition();
            sound(GWSounds.CLANG, 1.4f, 0.5f);
            sound(GWSounds.CHAIN, 1f, 1.2f);
            Vfx.of(VfxKind.CIRCLE, head).dir(tg.position().subtract(position()).multiply(1, 0, 1)).a(0.6f).b(8).d(2).colors(0xFF9AA0AA, NIGHT).life(80).variant(Vfx.TEX_RUNE).follow(tg).send(level());
            Vfx.flare(level(), head, 1.4f, 0xFFB8C0CC, 6);
            Vfx.burst(level(), head, Vfx.P_SHARD, 10, 0.25f, 0.12f, 0xFF9AA0AA, 12);
            tg.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
            tg.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1));
            tg.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
        }
    });
    private final ServantAction musketeers = act("np", 64).rooted().cinematic().onTick(this::writeHero);

    public DumasEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.DUMAS;
    }

    private Vec3 quill() {
        return local(0.4, 1.6, 0.8);
    }

    private Vec3 aimAt(@Nullable LivingEntity tg) {
        return tg != null ? tg.position().add(0, tg.getBbHeight() * 0.6, 0) : quill().add(forward().scale(16));
    }

    private void inkBolt(Vec3 from, Vec3 to, float dmg, int color, float width) {
        Vec3 d = to.subtract(from);
        if (d.lengthSqr() < 1e-4) return;
        Vec3 end = from.add(d.normalize().scale(Math.max(d.length() + 4, 20)));
        LivingEntity hit = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity e : enemiesInCapsule(from, end, 0.9)) {
            double dd = e.distanceToSqr(from);
            if (dd < best) {
                best = dd;
                hit = e;
            }
        }
        if (hit != null) end = hit.position().add(0, hit.getBbHeight() * 0.6, 0);
        sound(GWSounds.MAGIC_BOLT, 0.8f, 1.3f + random.nextFloat() * 0.2f);
        Vfx.of(VfxKind.BEAM, from).dir(end.subtract(from)).a(width).b(4).c(3).colors(color, 0xFFFFFFFF).life(7).variant(0).range(90).send(level());
        Vfx.of(VfxKind.SPIRAL, from).dir(end.subtract(from)).a(0.25f).b(3).color(color).life(8).variant(Vfx.P_RUNE).range(80).send(level());
        Vfx.flare(level(), from, 0.9f, color, 4);
        if (hit != null && strike(hit, dmg, meleeSource(), 0.3, false)) {
            hit.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
            Vfx.burst(level(), end, Vfx.P_RUNE, 6, 0.3f, 0.1f, color, 12);
            Vfx.flare(level(), end, 1.2f, color, 5);
        }
    }

    @Nullable
    private ServerPlayer patron() {
        ServerPlayer owner = getOwnerPlayer();
        return owner != null && owner.isAlive() && owner.distanceToSqr(this) <= 14 * 14 ? owner : null;
    }

    private void writeHero(int tick, @Nullable LivingEntity ignored) {
        ServerPlayer recipient = patron();
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.dumas", GILT, INK, 61);
            sound(GWSounds.LUTE, 1.6f, 1.05f);
        }
        if (tick == 4) {
            Vfx.of(VfxKind.CIRCLE, quill()).dir(forward()).a(0.9f).b(4).d(5)
                    .colors(GILT, INK).life(36).variant(Vfx.TEX_RUNE).send(level());
        }
        if (recipient == null) return;
        faceToward(recipient.position());
        Vec3 mark = recipient.position().add(0, 0.1, 0);
        if (tick == 12) {
            Vfx.of(VfxKind.CIRCLE, mark).a(1.8f).b(3).d(5).colors(GILT, INK)
                    .life(42).variant(Vfx.TEX_RUNE).follow(recipient).send(level());
        }
        if (tick == 26) {
            recipient.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
            recipient.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 0));
            recipient.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
            Vfx.of(VfxKind.SPIRAL, mark).dir(new Vec3(0, 3.4, 0)).a(1.1f).b(3)
                    .colors(GILT, INK).life(21).variant(Vfx.P_RUNE).send(level());
            Vfx.burst(level(), mark.add(0, 1.5, 0), Vfx.P_RUNE, 30, 0.38f, 0.21f, GILT, 26);
            sound(GWSounds.NP_RELEASE, 1.6f, 1.4f);
        }
    }

    @Override
    public double preferredRange() {
        return 10;
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist < 3 && ready(penThrust)) return penThrust;
        if (getHealth() < getMaxHealth() * 0.5f && ready(feast) && random.nextInt(6) == 0) return feast;
        if (dist < 18 && ready(chateau) && random.nextInt(14) == 0) return chateau;
        if (dist < 16 && ready(ironMask) && random.nextInt(16) == 0) return ironMask;
        if (dist < 26 && cooldowns.getInt("cast") <= 0) return random.nextInt(3) == 0 ? flourish : inkLash;
        return null;
    }

    @Override
    protected ServantAction noblePhantasm(@Nullable LivingEntity target) {
        return patron() != null ? musketeers : null;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource src, float amount) {
        return amount;
    }
}
