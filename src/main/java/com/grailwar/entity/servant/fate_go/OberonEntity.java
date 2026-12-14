package com.grailwar.entity.servant.fate_go;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantAction;
import com.grailwar.entity.servant.ServantEntity;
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

/**
 * Oberon, Pretender: the king of the fairies from the summer night's dream, all smiles and moth-wing dust. Under
 * the smile is Vortigern, the hollow that eats the island. He helps his side to the end of the dream, and his
 * phantasm opens the dark under the foe: everything that falls into it falls forever, asleep.
 */
public class OberonEntity extends GrandOrderServant {
    private static final int PALE = 0xFFCFE6FF, NAVY = 0xFF1B1E38, VIOLET = 0xFF6A5ACD, DUST = 0xFFE6E2FF, BLACK = 0xFF04040A;
    private int sleepAt = -1;

    private final ServantAction a1 = bolt("attack1", 1, 1.0f, PALE, DUST);
    private final ServantAction a2 = bolt("attack2", 3, 1.3f, VIOLET, PALE);
    private final ServantAction a3 = act("attack3", 15).rooted().cooldown(5).cooldownKey("ranged").onTick((t, target) -> {
        // a swarm of moths comes off his wings and settles on the foe
        if (t == 4) sound(GWSounds.WINGS, 1.0f, 1.4f);
        if (t == 7 && target != null && target.isAlive() && target.distanceToSqr(this) < 18 * 18) {
            Vec3 from = position().add(0, 1.6, 0);
            Vfx.of(VfxKind.TORRENT, from).dir(target.getBoundingBox().getCenter().subtract(from)).a(0.7f).colors(VIOLET, DUST)
                    .life(12).send(level());
            Vfx.burst(level(), target.getEyePosition(), Vfx.P_FEATHER, 14, 0.25f, 0.18f, DUST, 24);
            target.invulnerableTime = 0;
            strike(target, attackDamage() * 1.1f, magicSource(target), 0.1, false);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
        }
    });

    /** Curtain of Night: the night falls round one of his side, and their gauge fills. */
    private final ServantAction curtain = act("skill1", 16).rooted().cooldown(240).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.oberon.night");
        if (t == 8) {
            ServantEntity ally = neediestAlly(20);
            ally.addNp(ally == this ? 30 : 50);
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            Vfx.of(VfxKind.DOME, ally.position()).a(1.8f).color(0x8C1B1E38).variant(1).life(30).send(level());
            Vfx.burst(level(), ally.position().add(0, 2.2, 0), Vfx.P_STAR_FRAGMENT, 18, 0.3f, 0.25f, PALE, 40);
            sound(GWSounds.CHIME_ECHO, 0.9f, 0.9f);
        }
    });
    /** Lark of the Morning: his whole side's gauges climb at dawn. */
    private final ServantAction lark = act("skill2", 16).rooted().cooldown(260).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.oberon.morning");
        if (t == 8) {
            addNp(20);
            for (LivingEntity ally : alliesNear(position(), 20)) {
                if (ally instanceof ServantEntity s) s.addNp(20);
                Vfx.burst(level(), ally.position().add(0, 2, 0), Vfx.P_FEATHER, 8, 0.2f, 0.2f, 0xFFFFF0C8, 30);
            }
            Vfx.flare(level(), position().add(0, 3, 0), 2.6f, 0xFFFFF0C8, 20);
            sound(GWSounds.HEAL, 1.0f, 1.4f);
        }
    });
    /** End of the Dream: the strongest buff he has, given to one ally; when the dream is over, they sleep. */
    private final ServantAction dreamsEnd = act("skill3", 18).rooted().cooldown(320).onTick((t, target) -> {
        if (t == 0) speak("grailwar.speech.oberon.dream");
        if (t == 9) {
            ServantEntity ally = strongestAlly();
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 140, 3));
            ally.addNp(20);
            Vfx.of(VfxKind.AURA, ally.position()).a(1.5f).color(VIOLET).variant(Vfx.P_STAR_FRAGMENT).life(140).follow(ally).send(level());
            sound(GWSounds.BUFF, 1.4f, 0.7f);
            if (ally != this) pendingSleeper = ally;
            sleepAt = tickCount + 140;
        }
    });
    @Nullable private LivingEntity pendingSleeper;
    private final ServantAction np = act("np", 110).rooted().cinematic().onTick(this::npTick);

    public OberonEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.OBERON;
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
    public boolean isRanged() {
        return true;
    }

    @Override
    public double preferredRange() {
        return 10;
    }

    private ServantEntity strongestAlly() {
        ServantEntity best = this;
        float bestPower = attackDamage();
        for (LivingEntity e : alliesNear(position(), 20)) {
            if (e instanceof ServantEntity s && s.attackDamage() > bestPower) {
                best = s;
                bestPower = s.attackDamage();
            }
        }
        return best;
    }

    @Override
    protected void serverTick() {
        // A Midsummer Night's Dream: fairy dust trails off his wings
        if (tickCount % 6 == 0 && random.nextInt(2) == 0) {
            Vfx.burst(level(), position().add(0, 1.5, 0).subtract(forward().scale(0.4)), Vfx.P_GLOW, 2, 0.05f, 0.08f, DUST, 26);
        }
        if (sleepAt > 0 && tickCount >= sleepAt) {
            sleepAt = -1;
            LivingEntity sleeper = pendingSleeper != null && pendingSleeper.isAlive() ? pendingSleeper : this;
            sleeper.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 4));
            sleeper.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 1));
            Vfx.burst(level(), sleeper.getEyePosition().add(0, 0.5, 0), Vfx.P_GLOW, 10, 0.1f, 0.2f, DUST, 40);
            pendingSleeper = null;
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (getNp() < 60 && ready(curtain) && random.nextInt(110) == 0) return curtain;
        if (ready(lark) && random.nextInt(150) == 0) return lark;
        if (dist < 16 && ready(dreamsEnd) && random.nextInt(200) == 0) return dreamsEnd;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) return switch (combo++ % 3) { case 0 -> a1; case 1 -> a2; default -> a3; };
        return null;
    }

    private void npTick(int t, @Nullable LivingEntity target) {
        Vec3 pit = groundAt(target, 20, 9);
        if (t == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.oberon", PALE, NAVY, 108);
            speak("grailwar.speech.oberon.np1");
            sound(GWSounds.NP_CHARGE, 1.4f, 0.8f);
        }
        // the wings open and the dust comes off them like a snowfall
        if (t >= 4 && t <= 30 && t % 3 == 1) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 wing = local(side * 1.4, 2.0, -0.5);
                Vfx.burst(level(), wing, Vfx.P_GLOW, 6, 0.35f, 0.12f, DUST, 50);
            }
            if (t == 7) sound(GWSounds.WINGS, 1.8f, 0.7f);
        }
        // the summer night ends: the light goes, and the sky becomes the inside of a hollow
        if (t == 24) {
            Vfx.flash(level(), position(), 0.5f, 80, BLACK, 18);
            speak("grailwar.speech.oberon.np2");
            sound(GWSounds.CURSE, 2.0f, 0.5f);
        }
        if (t == 30) {
            Vfx.of(VfxKind.VORTIGERN_ABYSS, pit.add(0, 0.05, 0)).a(9f).colors(VIOLET, DUST).life(80).range(192).send(level());
            Vfx.shake(level(), pit, 1.0f, 64, 60);
            sound(GWSounds.EARTH, 2.2f, 0.45f);
        }
        // everything over the hole is pulled toward its middle
        if (t >= 34 && t <= 92) {
            for (LivingEntity e : enemiesNear(pit, 12)) {
                Vec3 pull = pit.subtract(e.position());
                double d = Math.max(1, pull.horizontalDistance());
                e.setDeltaMovement(e.getDeltaMovement().scale(0.6).add(pull.x / d * 0.12, -0.04, pull.z / d * 0.12));
                e.hurtMarked = true;
            }
            if (t % 10 == 4) sound(GWSounds.WIND_BURST, 1.2f, 0.4f);
        }
        if (t == 48) Vfx.chromaticAberration(level(), pit, 0.4f, 40, 0.2f, 0.06f);
        // and the fall: down past the dream, asleep, forever
        if (t == 64) {
            Vfx.impactFrame(level(), pit.add(0, 1, 0), Vfx.INK_MONO, 6);
            Vfx.of(VfxKind.SKY_PILLAR, pit).a(4.5f).b(40).colors(BLACK, VIOLET).life(30).range(160).send(level());
            Vfx.shockwave(level(), pit.add(0, 0.1, 0), 14f, VIOLET, 22, true);
            sound(GWSounds.BIG_IMPACT, 2.0f, 0.5f);
            for (LivingEntity e : enemiesNear(pit, 12)) {
                // what he lends his friends he takes from his foes
                for (var effect : e.getActiveEffects().stream().filter(x -> x.getEffect().value().isBeneficial()).toList()) {
                    e.removeEffect(effect.getEffect());
                }
                e.invulnerableTime = 0;
                strike(e, attackDamage() * 5.2f, npSource(), 0.0, true);
                sleep(e, 70);
                if (e instanceof ServantEntity s) s.setNp(Math.max(0, s.getNp() - 30));
                Vfx.burst(level(), e.getEyePosition(), Vfx.P_FEATHER, 16, 0.2f, 0.25f, DUST, 40);
            }
        }
        if (t >= 66 && t <= 100 && t % 6 == 0) {
            Vfx.burst(level(), pit.add(0, 2, 0), Vfx.P_VOID_PARTICLE, 14, 0.4f, 0.4f, VIOLET, 30);
        }
    }
}
