package com.grailwar.entity.servant;

import com.grailwar.entity.servant.ServantAction;
import com.grailwar.core.ServantType;
import com.grailwar.entity.proj.GateWeaponEntity;
import com.grailwar.vfx.SpellVisuals;
import com.grailwar.registry.GWSounds;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import com.grailwar.vfx.VfxMath;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Gilgamesh - Archer/King of Heroes.
 * Gate of Babylon, Enuma Elish, Sha Naqba Imuru.
 * Owner of all treasures, the original hero.
 */
public class GilgameshEntity extends ServantEntity {
    /** Whatever is thrown at the King is answered from the Gate before it lands. */
    @Override
    public int interceptStyle() {
        return 0;
    }

    public static final int GOLD = 0xFFE8B92E, RED = 0xFFB01E1E, TREASURE_GOLD = 0xFFFFD700, ENUMA_GOLD = 0xFFFFA500;
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private int combo;
    private int comboTimer;
    private int gateCooldown = 0;

    private final ServantAction atk1 = act("attack1", 10).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.2f);
        if (t == 3) fireVolley(5, 1, 0.45f);
    });
    private final ServantAction atk2 = act("attack2", 12).rooted().cooldown(2).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.1f, 1.3f);
        if (t == 4) fireVolley(7, 1, 0.42f);
    });
    private final ServantAction atk3 = act("attack3", 16).rooted().cooldown(8).cooldownKey("ranged").onTick((t, tg) -> {
        if (t == 1) sound(GWSounds.SHOOT, 1.2f, 1.1f);
        if (t == 6) fireVolley(7, 2, 0.40f);
    });

    private void fireVolley(int columns, int rows, float damageMultiplier) {
        Vec3 targetCenter = aim();
        Vec3 flatAim = targetCenter.subtract(position()).multiply(1, 0, 1);
        Vec3 direction = flatAim.lengthSqr() > 1.0E-4 ? flatAim.normalize() : forward();
        Vec3 side = new Vec3(direction.z, 0, -direction.x).normalize();
        for (int row = 0; row < rows; row++) {
            for (int i = 0; i < columns; i++) {
                double slot = i - (columns - 1) * 0.5 + (row % 2) * 0.5;
                Vec3 origin = position().add(0, 1.95 + row * 1.18 + Math.abs(slot) * 0.11, 0)
                        .subtract(direction.scale(0.62 + row * 0.28)).add(side.scale(slot * 1.03));
                BlockPos gate = BlockPos.containing(origin);
                if (!level().getBlockState(gate).getCollisionShape(level(), gate).isEmpty()) {
                    continue;
                }
                Vec3 impact = targetCenter.add(side.scale(slot * 0.31)).add(0, (row - (rows - 1) * 0.5) * 0.40, 0);
                GateWeaponEntity weapon = new GateWeaponEntity(level(), this, random.nextInt(GateWeaponEntity.WEAPON_TYPES),
                        attackDamage() * damageMultiplier, null, 6 + (int) (Math.abs(slot) * 1.25) + row * 2);
                weapon.setPos(origin);
                weapon.setAimPoint(impact);
                weapon.aimAt(impact);
                level().addFreshEntity(weapon);
            }
        }
    }

    /** Gate of Babylon: Infinite treasury, rains noble phantasms. */
    private final ServantAction gateOfBabylon = act("skill1", 36).rooted().cooldown(80).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.gate");
            sound(GWSounds.NP_CHARGE, 1.5f, 0.9f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(8f).b(4).color(GOLD).life(20).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 5) {
            Vec3 facing = aim().subtract(position()).multiply(1, 0, 1);
            if (facing.lengthSqr() < 1.0E-4) facing = forward();
            Vfx.of(VfxKind.VAULT_CANOPY, position()).dir(facing.normalize()).life(40).follow(this).range(96).send(level());
            // The sky behind the opened gates turns to gold.
            Vfx.atmosphere(level(), position(), 0xFF1A1006, 0xFFE8B040, 0xFFFFE8A0, 0.45f, 0.5f, 0, 0, 44);
            Vfx.lensStreak(level(), position().add(0, 4, 0).subtract(facing.normalize().scale(2)), 16, GOLD, 0xFFFFF8D8, 12);
        }
        if (t == 11 || t == 19 || t == 27) {
            fireVolley(10, 4, 0.32f);
        }
    });

    /** Sha Naqba Imuru: Omniscience, sees all possibilities. */
    private final ServantAction shaNaqbaImuru = act("skill2", 20).rooted().cooldown(150).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.omniscience");
            sound(GWSounds.MAGIC_CAST, 1.8f, 1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(10f).b(2).d(14).colors(GOLD, RED).life(25).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 10) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 500, 2));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 500, 3));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
            // Mark all enemies
            for (LivingEntity e : enemiesNear(position(), 30)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 500, 0));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.3f).b(15).colors(GOLD, RED).life(15).send(level());
            sound(GWSounds.BUFF, 1.5f, 1.2f);
        }
    });

    /** Golden Rule: Wealth and treasure manipulation. */
    private final ServantAction goldenRule = act("skill3", 18).rooted().cooldown(120).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.golden_rule");
            sound(GWSounds.BUFF, 1.3f, 1.1f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(6f).b(2).d(10).colors(TREASURE_GOLD, GOLD).life(18).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 9) {
            heal(getMaxHealth() * 0.2f);
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 1));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 2));
            for (LivingEntity e : alliesNear(position(), 12)) {
                e.heal(15.0f);
                e.addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 1));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.6, 0)).a(0.25f).b(12).colors(TREASURE_GOLD, GOLD).life(12).send(level());
            sound(GWSounds.HEAL, 1.4f, 1.1f);
        }
    });

    /** Gate of Babylon (Expanded): Unleashes a storm of noble phantasms from the treasury. */
    private final ServantAction gateExpanded = act("skill4", 40).rooted().cooldown(160).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.gate_expanded");
            sound(GWSounds.NP_CHARGE, 1.8f, 0.8f);
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(10f).b(5).color(GOLD).life(25).variant(Vfx.P_GLOW).send(level());
        }
        if (t == 8) {
            Vec3 facing = aim().subtract(position()).multiply(1, 0, 1);
            if (facing.lengthSqr() < 1.0E-4) facing = forward();
            Vfx.of(VfxKind.VAULT_CANOPY, position()).dir(facing.normalize()).life(50).follow(this).range(128).send(level());
            Vfx.atmosphere(level(), position(), 0xFF1A1006, 0xFFE8B040, 0xFFFFE8A0, 0.6f, 0.7f, 0, 0, 55);
        }
        if (t >= 12 && t <= 32 && t % 4 == 0) {
            fireVolley(14, 5, 0.38f);
            Vfx.of(VfxKind.SHOCKWAVE, position().add(0, 1.5, 0)).a(4f).b(1).color(GOLD).life(12).send(level());
            sound(GWSounds.SHOOT, 1.3f, 1.1f);
        }
    });

    /** King's Treasury (Ultimate): Summons Ea's fragments for a moment of absolute authority. */
    private final ServantAction kingTreasury = act("skill5", 30).rooted().cooldown(300).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.treasury");
            sound(GWSounds.MAGIC_CAST, 2f, 0.7f);
            Vfx.of(VfxKind.CIRCLE, position().add(0, 0.05, 0)).a(12f).b(3).d(16).colors(RED, GOLD).life(28).variant(Vfx.TEX_SUMMON).send(level());
        }
        if (t == 15) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 3));
            addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 4));
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 2));
            addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
            for (LivingEntity e : enemiesNear(position(), 25)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 2));
            }
            Vfx.of(VfxKind.BURST, position().add(0, 1.8, 0)).a(0.5f).b(20).colors(RED, GOLD).life(20).send(level());
            sound(GWSounds.BUFF, 2f, 1.1f);
            Vfx.flash(level(), position(), 1.2f, 80, 0xFFFF304D, 15);
        }
    });

    /** Enuma Elish - Proto: The primordial sword's resonance, a concentrated anti-world beam. */
    private final ServantAction enumaProto = act("skill6", 45).rooted().cinematic().cooldown(400).onTick((t, tg) -> {
        if (t == 0) {
            speak("grailwar.speech.gilgamesh.enuma_proto");
            sound(GWSounds.NP_CHARGE, 2.5f, 0.6f);
            Vfx.of(VfxKind.GATHER, local(0.62, 1.55, 0.6)).a(6f).b(4).colors(RED, GOLD).life(30).variant(Vfx.P_EMBER).follow(this).send(level());
        }
        if (t == 20 && tg != null) {
            sound(GWSounds.LASER, 3.5f, 0.5f);
            sound(GWSounds.NP_RELEASE, 3f, 0.8f);
            Vec3 origin = local(0.62, 1.45, 0.35);
            Vec3 dir = aimDir();
            Vec3 end = position().add(origin).add(dir.scale(80));

            Vfx.of(VfxKind.BEAM, position().add(origin)).dir(end.subtract(position().add(origin))).a(3f).b(6).c(7f)
                    .colors(0xFFFF304D, 0xFFFFC0C9).life(35).variant(1).range(200).send(level());
            Vfx.of(VfxKind.TORRENT, position().add(origin)).dir(end.subtract(position().add(origin))).a(5f).colors(0xFFFF304D, 0xFFFFC0C9).life(40).variant(1).range(200).send(level());
            Vfx.of(VfxKind.MACH_RINGS, position().add(origin)).dir(dir.scale(50)).a(8f).b(10).colors(0xFFB0102A, 0xFFFFB0B8).life(30).range(200).send(level());
            Vfx.of(VfxKind.SCREEN_DISTORT, position().add(origin)).a(2.5f).c(2f).d(0.8f).life(30).variant(0).send(level());

            Vfx.shockwave(level(), position().add(0, 0.2, 0), 35, 0xFFFF5256, 40, true);
            Vfx.flash(level(), position().add(origin), 2.5f, 160, 0xFFFF4058, 20);
            Vfx.shake(level(), position().add(origin), 2.5f, 120, 40);

            for (LivingEntity e : enemiesInCapsule(position().add(origin), end, 6.0)) {
                if (strike(e, magicPower() * 6.0f, npSource(), 5.0, true)) {
                    e.setDeltaMovement(e.getDeltaMovement().add(0, 4.0, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 400, 4));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, 4));
                }
            }
            Vfx.burst(level(), position().add(origin), Vfx.P_GLOW, 60, 1.2f, 0.6f, GOLD, 35);
            Vfx.burst(level(), position().add(origin), Vfx.P_SHARD, 50, 1.8f, 0.5f, RED, 30);
        }
    });

    /** Enuma Elish: The sword that splits heaven and earth. */
    private final ServantAction np = act("np", 130).rooted().cinematic().clash(35, 100, 0xFFFF3A52).onTick(this::npTick);
    private final ServantAction snowfieldClash = act("snowfield_clash", 80).rooted().freeFacing();

    public void poseForSnowfieldClash() {
        startAction(snowfieldClash, null);
    }

    public GilgameshEntity(EntityType<? extends ServantEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public ServantType servantType() {
        return ServantType.GILGAMESH;
    }

    protected float magicPower() {
        return attackDamage() * 1.6f;
    }

    @Override
    protected void serverTick() {
        if (comboTimer > 0 && --comboTimer == 0) combo = 0;
        if (gateCooldown > 0) gateCooldown--;
        // Gold particles
        if (tickCount % 25 == 0) {
            Vfx.of(VfxKind.BURST, position().add((random.nextDouble() - 0.5) * 2, 1.6 + random.nextDouble() * 2, (random.nextDouble() - 0.5) * 2))
                    .dir(new Vec3((random.nextDouble() - 0.5) * 0.1, 0.1, (random.nextDouble() - 0.5) * 0.1))
                    .a(0.08f).b(1).colors(GOLD, TREASURE_GOLD).life(20).send(level());
        }
    }

    @Nullable
    @Override
    protected ServantAction chooseAction(LivingEntity target, double dist) {
        if (dist > 10 && dist < 30 && ready(enumaProto) && random.nextInt(200) == 0) return enumaProto;
        if (dist < 25 && ready(gateExpanded) && random.nextInt(120) == 0) return gateExpanded;
        if (dist < 18 && ready(kingTreasury) && random.nextInt(180) == 0) return kingTreasury;
        if (dist < 20 && ready(gateOfBabylon) && random.nextInt(80) == 0) return gateOfBabylon;
        if (dist < 25 && ready(shaNaqbaImuru) && random.nextInt(150) == 0) return shaNaqbaImuru;
        if (dist < 15 && ready(goldenRule) && random.nextInt(100) == 0) return goldenRule;
        if (dist <= 18 && cooldowns.getInt("ranged") <= 0) {
            comboTimer = 25;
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

    private void npTick(int t, @Nullable LivingEntity tg) {
        if (t == 0) {
            // Phase 0: Charge - Time dilation, vignette, chromatic aberration
            Vfx.npTitle(level(), position(), "grailwar.np.gilgamesh", ENUMA_GOLD, GOLD, 130);
            speak("grailwar.speech.gilgamesh.np1");
            sound(GWSounds.NP_CHARGE, 3f, 0.5f);

            // Cinematic charge sequence
            Vfx.timeDilation(level(), position(), 1f, 40, 0.3f, 0.8f, 0.5f);
            Vfx.of(VfxKind.DOME, position().add(0, 0.1, 0)).a(7f).color(0x18B40D20).life(34).follow(this).send(level());

            // Gate of Babylon opening particles
            Vfx.of(VfxKind.GATHER, position().add(0, 1.8, 0)).a(8f).b(5).color(RED).life(30).variant(Vfx.P_EMBER).follow(this).send(level());
            Vfx.burst(level(), position().add(0, 2, 0), Vfx.P_EMBER, 24, 0.5f, 0.3f, RED, 25);
            // A crimson lattice of the treasury folds in on itself into the golden orb Ea is drawn from.
            Vfx.of(VfxKind.TREASURY_LATTICE, local(0.62, 1.55, 0.6)).a(2.3f).colors(0xFFE0283A, 0xFFFFD86B)
                    .life(16).follow(this).range(96).send(level());
        }
        if (t == 8) {
            sound(GWSounds.MAGIC_CAST, 2f, 0.8f);
            SpellVisuals.drawEa(this, 38);
            Vec3 hand = local(0.62, 1.45, 0.35);
            Vec3 blade = dirLocal(0.12, 0.78, 0.50);
            Vfx.of(VfxKind.EA_PRESSURE, hand).dir(blade).life(27).follow(this).range(96).send(level());
            Vfx.of(VfxKind.GATHER, hand).a(6.5f).b(3).colors(0xFFD22235, 0xFFFF7C52)
                    .variant(Vfx.P_EMBER).life(26).follow(this).send(level());
        }
        if (t == 15) {
            Vfx.of(VfxKind.GATHER, local(0.62, 2.0, 0.8)).a(4.5f).b(3)
                    .colors(0xFFB21029, 0xFFFF4D3B).variant(Vfx.P_EMBER).life(18).follow(this).send(level());
        }
        if (t == 30) {
            speak("grailwar.speech.gilgamesh.np2");
            // Phase 1: Name card
            Vfx.npCinematic(level(), position(), 1, 20, true, true, ServantType.GILGAMESH.ordinal(), this);
        }
        if (t == 35) {
            // Phase 2: Release - Enuma Elish!
            sound(GWSounds.LASER, 3f, 0.6f);
            sound(GWSounds.EXPLOSION, 2.5f, 0.7f);
            sound(GWSounds.NP_RELEASE, 3f, 0.9f);

            Vec3 origin = position().add(0, 1.6, 0);
            Vec3 heading = aimDir();
            Vec3 end = origin.add(heading.scale(128));

            // Main beam with spiral
            Vfx.of(VfxKind.BEAM, origin).dir(heading.scale(128)).a(2.5f).b(5).c(6f)
                    .colors(0xFFFF304D, 0xFFFFC0C9).life(30).variant(1).range(192).send(level());

            // Secondary beam
            Vfx.of(VfxKind.BEAM, origin).dir(heading.scale(100)).a(3.5f).b(3)
                    .colors(0xFFAC183E, 0xFFFF654E).life(20).variant(2).range(192).send(level());

            // Reality tear effect
            Vfx.of(VfxKind.SCREEN_DISTORT, origin).a(2f).c(1.5f).d(0.5f).life(25).variant(0).send(level());
            // The storm that splits the world: a dark crimson torrent, shock rings and the ground torn upward.
            Vfx.of(VfxKind.TORRENT, origin).dir(heading.scale(110)).a(4.4f).colors(0xFFFF304D, 0xFFFFC0C9).life(34).variant(1).range(192).send(level());
            Vfx.of(VfxKind.MACH_RINGS, origin).dir(heading.scale(46)).a(7).b(9).colors(0xFFB0102A, 0xFFFFB0B8).life(28).range(192).send(level());
            Vfx.of(VfxKind.DEBRIS_LIFT, position()).a(16).b(52).colors(0xFF1A1012, 0xFFFF3040).life(64).range(140).send(level());

            // Massive shockwave
            Vfx.shockwave(level(), position().add(0, 0.2, 0), 30, 0xFFFF5256, 35, true);
            Vfx.flash(level(), origin, 2f, 128, 0xFFFF4058, 15);
            Vfx.shake(level(), origin, 2f, 100, 30);

            // Time stop moment at release
            Vfx.counterClash(level(), origin, 3f, 15, 0.1f, 1.5f, ServantType.GILGAMESH.ordinal());

            // Enuma Elish - anti-world beam damage
            if (tg != null) {
                for (LivingEntity e : enemiesInCapsule(origin, end, 5.0)) {
                    if (strike(e, magicPower() * 8.0f, npSource(), 4.0, true)) {
                        e.setDeltaMovement(e.getDeltaMovement().add(0, 3.0, 0));
                        e.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 300, 3));
                    }
                }
            }
            // World-splitting explosion
            for (LivingEntity e : enemiesNear(position(), 40)) {
                if (strike(e, magicPower() * 5.0f, npSource(), 3.0, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 500, 3));
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 500, 4));
                }
            }

            // Aftermath particles
            Vfx.burst(level(), origin, Vfx.P_GLOW, 50, 1f, 0.5f, GOLD, 30);
            Vfx.burst(level(), origin, Vfx.P_SHARD, 40, 1.5f, 0.4f, RED, 25);
        }
        if (t == 50) {
            // Phase 3: Impact - screen effects
            Vfx.npCinematic(level(), position(), 3, 10, true, false, ServantType.GILGAMESH.ordinal(), this);
        }
        if (t >= 50 && t <= 120 && t % 6 == 0) {
            for (LivingEntity e : enemiesNear(position(), 40)) {
                if (strike(e, magicPower() * 3.0f, npSource(), 1.5, true)) {
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 150, 2));
                }
            }
            // Ongoing reality distortion
            Vfx.of(VfxKind.SCREEN_DISTORT, position().add(0, 0.2, 0)).a(0.5f).c(0.3f).d(0.5f).life(8).variant(1).send(level());
        }
        if (t == 90) {
            // Phase 4: Aftermath
            Vfx.npCinematic(level(), position(), 4, 30, false, false, ServantType.GILGAMESH.ordinal(), this);
        }
    }
}
