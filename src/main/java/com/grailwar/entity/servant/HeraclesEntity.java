package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.registry.GWSounds;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.Set;

/**
 * Heracles - Berserker.
 * God Hand, Nine Lives, Bravery, Eye of the Mind (False).
 * Twelve Labors, resurrection, overwhelming strength.
 */
public class HeraclesEntity extends ServantEntity {
    public static final int BERSERKER_RED = 0xFF2A2420, BERSERKER_ORANGE = 0xFFFF3B2F, GOD_HAND_GOLD = 0xFFFFD700, STRENGTH_RED = 0xFF8B0000;

    private int combo;
    private int comboTimer;
    private int godHandLives = 11;
    private final Set<String> godHandResistedAttacks = new HashSet<>();
    private boolean nineLivesActive = false;

    private final ServantAction atk1 = act("attack1", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1f);
        if (t == 4) swing(4.0, 90, 1.3f, 0.6, new Vec3(0.8, 0, 0.4), new Vec3(0, 0, 1), 130, 1.2f, BERSERKER_RED, BERSERKER_ORANGE);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 1.1f);
        if (t == 4) swing(4.0, 90, 1.3f, 0.6, new Vec3(-0.8, 0, 0.4), new Vec3(0, 0.1, 1), 120, 1.1f, BERSERKER_RED, BERSERKER_ORANGE);
    });
    private final ServantAction atk3 = act("attack3", 18).rooted().cooldown(8).cooldownKey("melee").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SWING_HEAVY, 1f, 0.9f);
        if (t == 7) {
            Vec3 c = local(0, 0, 4.5);
            VfxMath.slash(position().add(0, 2.0, 0), dirLocal(0, 0.5, 0.5), dirLocal(0, 0, 1), 180, 4.0f, BERSERKER_RED, GOD_HAND_GOLD, 15).send(level());
            slam(c, 4.0, 2.2f, 1.5, BERSERKER_RED, 0.6f);
            sound(GWSounds.SLAM, 0.8f, 1.1f);
        }
    });

    /** God Hand: Twelve Labors - resurrects 11 times with immunity to killing blow. */
    private final ServantAction godHand = act("skill1", 20).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.heracles.god_hand");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.7f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(8f).color(0x40FFD700).life(60).follow(this).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 2));
            heal(getMaxHealth() * 0.3f);
            Vfx.of(VfxKind.BURST, position().add(0, 2.0, 0)).a(0.35f).b(20).colors(GOD_HAND_GOLD, BERSERKER_ORANGE).life(20).send(level());
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 0.2, 0)).a(12).b(1).color(GOD_HAND_GOLD).life(25).send(level());
            sound(GWSounds.BUFF, 1.5f, 1f);
            speak("grailwar.speech.heracles.god_hand_active");
        }
    });

    /** Bravery: Negates mental interference, boosts melee. */
    private final ServantAction bravery = act("skill2", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.heracles.bravery");
            sound(GWSounds.ROAR, 1.8f, 0.9f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(BERSERKER_ORANGE, BERSERKER_RED).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            // Remove mental effects
            removeEffect(MobEffects.CONFUSION);
            removeEffect(MobEffects.LEVITATION);
            Vfx.of(VfxKind.BURST, position().add(0, 2.0, 0)).a(0.3f).b(15).colors(BERSERKER_ORANGE, STRENGTH_RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.4f, 1.1f);
        }
    });

    /** Nine Lives: The nine killing blows that slew the Hydra. */
    private final ServantAction nineLives = act("skill3", 30).rooted().cooldown(180).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.heracles.nine_lives");
            sound(GWSounds.NP_CHARGE, 2f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 2.0, 0)).a(10f).b(4).color(STRENGTH_RED).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 15) {
            nineLivesActive = true;
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 2));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
            Vfx.of(VfxKind.PILLAR, position()).a(2f).b(30).colors(STRENGTH_RED, BERSERKER_ORANGE).life(40).range(256).send(level());
            sound(GWSounds.ROAR, 2f, 0.8f);
        }
        if (t >= 15 && t <= 28 && tg != null && (t - 15) % 2 == 0) {
            // Nine consecutive strikes
            Vec3 d = tg.position().add(0, tg.getBbHeight() * 0.5, 0).subtract(position().add(0, 2.0, 0)).normalize();
            for (int i = 0; i < 5; i++) {
                Vec3 p = position().add(0, 2.0, 0).add(d.scale(i * 1.5));
                Vfx.of(VfxKind.SLASH, p).dir(d).a(0.2f).b(2).colors(STRENGTH_RED, BERSERKER_ORANGE).life(8).send(level());
            }
            for (LivingEntity e : enemiesInCapsule(position().add(0, 2.0, 0), tg.position().add(0, tg.getBbHeight() * 0.5, 0), 2.5)) {
                if (strike(e, attackDamage() * 1.5f, physicalSource(), 0.8, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5, 0));
                }
            }
            sound(GWSounds.SLAM, 1f, 1.2f);
        }
    });

    /** Nine Lives Blade Works: The ultimate nine strikes. */
    private final ServantAction np = act("np", 62).rooted().cinematic().clash(21, 5.5f, STRENGTH_RED).clash(28, 6, 0xFFE25941).onTick(this::npTick);

    public HeraclesEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.HERACLES;
    }

    /** Remember the particular attack that exhausted a life, rather than its general damage category. */
    @Nullable
    private String attackIdentity(DamageSource source) {
        Entity direct = source.getDirectEntity();
        Entity attacker = source.getEntity();
        if (direct instanceof GateWeaponEntity weapon) {
            // Each gate projectile represents a separately drawn treasure, even when its model is reused.
            return "treasure:" + weapon.getUUID();
        }
        if (attacker instanceof ServantEntity servant) {
            ServantAction action = servant.currentAction();
            return "servant:" + servant.getUUID() + ":" + source.getMsgId() + ":" + (action == null ? "basic" : action.name);
        }
        if (attacker instanceof net.minecraft.world.entity.player.Player player) {
            return "player:" + player.getUUID() + ":" + source.getMsgId() + ":"
                    + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(player.getMainHandItem().getItem());
        }
        return null;
    }

    @Override
    protected float modifyIncomingDamage(DamageSource source, float amount) {
        String identity = attackIdentity(source);
        return identity != null && godHandResistedAttacks.contains(identity) ? 0 : amount;
    }

    @Override
    protected boolean preventDeath(DamageSource source) {
        if (godHandLives <= 0) return false;
        godHandLives--;
        String identity = attackIdentity(source);
        if (identity != null) godHandResistedAttacks.add(identity);
        setHealth(getMaxHealth());
        setDeltaMovement(Vec3.ZERO);
        hurtMarked = true;
        sound(GWSounds.HEARTBEAT, 1.5f, 0.6f);
        sound(GWSounds.ROAR, 1.3f, 0.75f);
        Vfx.of(VfxKind.GOD_HAND_REVIVE, position()).dir(forward()).a(getBbHeight()).follow(this).life(32).range(64).send(level());
        Vfx.burst(level(), position().add(0, getBbHeight() * 0.5, 0), Vfx.P_SMOKE, 24, 0.15f, 0.35f, 0xFF66615D, 22);
        Vfx.burst(level(), position().add(0, getBbHeight() * 0.6, 0), Vfx.P_SHARD, 20, 0.22f, 0.18f, 0xFFB7B1A8, 18);
        Vfx.flare(level(), position().add(0, getBbHeight() * 0.82, 0), 0.75f, 0xFFD52B26, 7);
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GodHandLives", godHandLives);
        ListTag resisted = new ListTag();
        godHandResistedAttacks.forEach(key -> resisted.add(StringTag.valueOf(key)));
        tag.put("GodHandResistedAttacks", resisted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GodHandLives", Tag.TAG_INT)) godHandLives = net.minecraft.util.Mth.clamp(tag.getInt("GodHandLives"), 0, 11);
        godHandResistedAttacks.clear();
        ListTag resisted = tag.getList("GodHandResistedAttacks", Tag.TAG_STRING);
        for (int i = 0; i < resisted.size(); i++) godHandResistedAttacks.add(resisted.getString(i));
    }

    protected float magicPower() {
        return attackDamage() * (nineLivesActive ? 2.0f : 1.3f);
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (nineLivesActive && tickCount % 20 == 0) nineLivesActive = false;
        // Berserker particles
        if (tickCount % 20 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 3, 2 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 3))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.2, 0.2, (random.nextDouble() - 0.5) * 0.2))
                    .a(0.1f).b(1).colors(BERSERKER_RED, BERSERKER_ORANGE).life(15).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (godHandLives < 5 && ready(godHand) && random.nextInt(200) == 0) return godHand;
        if (dist < 12 && ready(bravery) && random.nextInt(100) == 0) return bravery;
        if (dist < 14 && ready(nineLives) && random.nextInt(120) == 0) return nineLives;
        if (dist <= 4.5 && cooldowns.getInt("melee") <= 0) {
            comboTimer = 35;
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

    private void npTick(int tick, @Nullable LivingEntity target) {
        if (tick == 0) {
            Vfx.npTitle(level(), position(), "grailwar.np.heracles", STRENGTH_RED, GOD_HAND_GOLD, 63);
            sound(GWSounds.ROAR, 1.9f, 0.61f);
        }
        if (tick < 21 || tick > 45 || (tick - 21) % 3 != 0) return;
        int hit = (tick - 21) / 3;
        double tilt = Math.sin(hit * 2.39);
        Vec3 center = local(0, 1.55, 2.4);
        Vfx.slash(level(), center, dirLocal(tilt, 0.55, 0.2), 5.3f - hit * 0.095f, 152,
                hit * 132, hit < 8 ? STRENGTH_RED : BERSERKER_ORANGE, GOD_HAND_GOLD, 7);
        sound(GWSounds.SWING_HEAVY, 1.1f, 0.67f + hit * 0.042f);
        for (LivingEntity foe : enemiesInArc(5.5, 78, 3.0)) {
            foe.invulnerableTime = 0;
            if (strike(foe, attackDamage() * (hit == 8 ? 1.6f : 0.64f), npSource(), hit == 8 ? 1.0 : 0, true)) {
                hitSpark(foe, GOD_HAND_GOLD);
            }
        }
        if (hit == 8) {
            Vfx.shockwave(level(), center.add(0, -1.4, 0), 5.5f, BERSERKER_ORANGE, 17, true);
            Vfx.shake(level(), center, 0.71f, 34, 11);
        }
    }
}
