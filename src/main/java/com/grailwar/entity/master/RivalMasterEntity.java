package com.grailwar.entity.master;

import com.grailwar.core.ServantType;
import com.grailwar.core.Stance;
import com.grailwar.entity.proj.SpellBoltEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magus.MagusManager;
import com.grailwar.registry.GWDamage;
import com.grailwar.registry.GWEntities;
import com.grailwar.registry.GWSounds;
import com.grailwar.registry.GWEffects;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * A Master of the war, out at night beside their Servant. They keep the Servant between themselves and the enemy, work
 * the craft of their house at whoever threatens them, spend a Command Seal when the Servant is in trouble and, beaten,
 * yield rather than die: they flee, and the Servant they leave behind may answer a new Master.
 */
public class RivalMasterEntity extends PathfinderMob implements Enemy {
    /** Who walks the night, with whom, and how they fight: health, size, and the band of distance they keep. */
    public enum Rival {
        RIN("rin", ServantType.EMIYA, 40, 1f, 9, 16, 0xFFD8283C),
        ILLYA("illya", ServantType.HERACLES, 32, 0.82f, 12, 20, 0xFFE8E4F2),
        KIREI("kirei", ServantType.GILGAMESH, 70, 1f, 1.5, 5, 0xFFB8A06A),
        SAKURA("sakura", ServantType.MEDUSA, 40, 1f, 8, 14, 0xFF7A3A9A),
        WAVER("waver", ServantType.ISKANDAR, 30, 1f, 14, 22, 0xFF5A7AAA),
        KUZUKI("kuzuki", ServantType.MEDEA, 60, 1f, 1.2, 4, 0xFF8A6AB8),
        KAYNETH("kayneth", ServantType.DIARMUID, 45, 1f, 8, 16, 0xFFC8CCD8);

        public final String id;
        public final ServantType servant;
        public final float health;
        public final float scale;
        public final double near;
        public final double far;
        public final int color;

        Rival(String id, ServantType servant, float health, float scale, double near, double far, int color) {
            this.id = id;
            this.servant = servant;
            this.health = health;
            this.scale = scale;
            this.near = near;
            this.far = far;
            this.color = color;
        }

        public Component displayName() {
            return Component.translatable("grailwar.rival_master." + id);
        }

        public String line(String what) {
            return "grailwar.rival_master." + id + "." + what;
        }

        public static Rival byOrdinal(int i) {
            Rival[] all = values();
            return all[Math.floorMod(i, all.length)];
        }
    }

    private static final EntityDataAccessor<Integer> DATA_WHO = SynchedEntityData.defineId(RivalMasterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(RivalMasterEntity.class, EntityDataSerializers.BYTE);
    private static final byte CASTING = 1, YIELDED = 2, ORDERING = 4;
    private static final int SEAL_RED = 0xFFE0203A;

    @Nullable private UUID servantId;
    private int seals = 3;
    private int sealCd;
    private int castCd = 40;
    private int castTicks;
    private int volley;
    private int step;
    private int missing;
    private int lastSpoke = -1000;
    /** Counting down to their exit; -1 while they are still in the fight. */
    private int leaveTicks = -1;
    /** Their Servant goes with them when they leave (dawn), rather than staying behind as a stray. */
    private boolean takeServant;
    private boolean greeted;

    // ==== Enhanced AI fields ====
    private int orderCd = 0;
    private int tacticStep = 0;
    private int lastSealUse = -1000;
    private int retreatCooldown = 0;
    private boolean hasUsedSealForEmpower = false;
    private boolean hasUsedSealForHeal = false;
    private boolean hasUsedSealForTeleport = false;
    private int structureSpawnCooldown = 0;
    private int coordinationTimer = 0;
    private Stance orderedStance = Stance.AGGRESSIVE;
    private int stanceCd = 0;

    // Archetype-specific spell state
    private int rinJewelCharge = 0;
    private int illyaBirdSwarm = 0;
    private int kireiBlackKeyBurst = 0;
    private int sakuraShadowTendrils = 0;
    private int waverStrategy = 0;
    private int kuzukiSnakeStrikes = 0;
    private int kaynethMercuryVolley = 0;

    public RivalMasterEntity(EntityType<? extends RivalMasterEntity> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.ARMOR, 2)
                .add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_WHO, 0);
        b.define(DATA_STATE, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 16f));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    // =================================================================== who they are
    public Rival rival() {
        return Rival.byOrdinal(entityData.get(DATA_WHO));
    }

    public void setRival(Rival r) {
        entityData.set(DATA_WHO, r.ordinal());
        Objects.requireNonNull(getAttribute(Attributes.MAX_HEALTH)).setBaseValue(r.health);
        setHealth(getMaxHealth());
        setCustomName(r.displayName());
    }

    public boolean casting() {
        return (entityData.get(DATA_STATE) & CASTING) != 0;
    }

    public boolean yielded() {
        return (entityData.get(DATA_STATE) & YIELDED) != 0;
    }

    private void setState(byte bit, boolean on) {
        byte v = entityData.get(DATA_STATE);
        entityData.set(DATA_STATE, (byte) (on ? v | bit : v & ~bit));
    }

    /** Still the Master of the Servant they came with: in the fight, not yielded, not leaving it behind. */
    public boolean holdsServant() {
        return isAlive() && !yielded() && servantId != null;
    }

    @Nullable
    public ServantEntity servant() {
        if (servantId == null || !(level() instanceof ServerLevel sl)) return null;
        return sl.getEntity(servantId) instanceof ServantEntity s && s.isAlive() ? s : null;
    }

    /** Summons the Servant if it's not already present. */
    public void summonServantIfMissing() {
        if (servantId != null) return; // Already has a servant
        if (!(level() instanceof ServerLevel sl)) return;

        Rival r = rival();
        ServantEntity s = r.servant.entityType().create(sl);
        if (s == null) return;

        s.moveTo(getX(), getY(), getZ(), getYRot(), 0);
        s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.EVENT, null);
        s.endRogueVigor();
        sl.addFreshEntity(s);

        servantId = s.getUUID();
        s.bindRival(getUUID(), r.id);

        Vfx.of(VfxKind.PILLAR, s.position()).a(1.0f).b(18).colors(r.servant.color, 0xFFFFFFFF).life(36).range(160).send(sl);
        Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.2, 0)).a(7).b(1).color(r.servant.color).life(22).variant(1).send(sl);
        sl.playSound(null, s.blockPosition(), GWSounds.MATERIALIZE.get(), SoundSource.HOSTILE, 2f, 0.9f);

        say(r.line("summon"));
    }

    /** Orders the Servant to use a specific skill by index (0-7). Returns true if order was given. */
    public boolean orderServantSkill(int skillIndex) {
        ServantEntity s = servant();
        if (s == null) return false;
        if (orderCd > 0) return false;

        var slots = s.skillSlots();
        if (skillIndex < 0 || skillIndex >= slots.size()) return false;

        var slot = slots.get(skillIndex);
        var action = slot.action();
        if (s.cooldownLeft(action) > 0) return false;

        LivingEntity target = getTarget();
        if (action.needsTargetFlag() && target == null) {
            target = pickTarget(s);
        }

        if (action.needsTargetFlag() && target == null) return false;

        s.startAction(action, target);
        orderCd = 40;
        say(rival().line("order_skill" + (skillIndex + 1)));
        return true;
    }

    /** Orders the Servant to use Noble Phantasm. Returns true if order was given. */
    public boolean orderServantNP() {
        ServantEntity s = servant();
        if (s == null) return false;
        if (orderCd > 0) return false;
        if (s.getNp() < 100) return false;

        LivingEntity target = getTarget();
        if (target == null) {
            target = pickTarget(s);
        }
        if (target == null) return false;

        s.npOrdered = true;
        s.npAimOverride = target.position().add(0, target.getBbHeight() * 0.5, 0);
        orderCd = 60;
        say(rival().line("order_np"));
        return true;
    }

    public int seals() {
        return seals;
    }

    /** Who their craft may touch: the other side of the war, never their own Servant or another rival Master. */
    public boolean isFoe(Entity e) {
        if (!(e instanceof LivingEntity le) || !le.isAlive() || e == this || e.isSpectator()) return false;
        if (e.getUUID().equals(servantId) || e instanceof RivalMasterEntity) return false;
        if (e instanceof ServantEntity s && servantId != null && servantId.equals(s.rivalMaster())) return false;
        if (e instanceof ServantEntity s && s.rivalMaster() != null && s.boundToRival()) return false;
        if (e instanceof Player p) return !p.isCreative();
        if (e instanceof ServantEntity s) return s.isContracted() || s.getTarget() == this;
        if (e instanceof Enemy) return true;
        return e instanceof Mob m && (m.getTarget() == this || (servantId != null && m.getTarget() != null && servantId.equals(m.getTarget().getUUID())));
    }

    // =================================================================== spawning
    /** A rival Master and their Servant step out of the dark at {@code at}, the Servant in front. */
    @Nullable
    public static RivalMasterEntity spawnPair(ServerLevel sl, Rival r, Vec3 at, float yaw) {
        ServantEntity s = r.servant.entityType().create(sl);
        RivalMasterEntity m = GWEntities.RIVAL_MASTER.get().create(sl);
        if (s == null || m == null) return null;
        s.moveTo(at.x, at.y, at.z, yaw, 0);
        s.finalizeSpawn(sl, sl.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.EVENT, null);
        // a Servant with a Master to supply it has no stray's desperate vigor
        s.endRogueVigor();
        double rad = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(rad), 0, Math.cos(rad));
        Vec3 spot = at.subtract(forward.scale(2.6)).add(new Vec3(-forward.z, 0, forward.x).scale(1.1));
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(spot.x), (int) Math.floor(spot.z));
        m.moveTo(spot.x, Math.abs(y - at.y) < 4 ? y : at.y, spot.z, yaw, 0);
        m.setRival(r);
        // the teacher has no Command Seals: Caster's true Master was gone before she found him
        if (r == Rival.KUZUKI) m.seals = 0;
        m.servantId = s.getUUID();
        s.bindRival(m.getUUID(), r.id);
        sl.addFreshEntity(s);
        sl.addFreshEntity(m);
        Vfx.of(VfxKind.PILLAR, s.position()).a(1.0f).b(18).colors(r.servant.color, 0xFFFFFFFF).life(36).range(160).send(sl);
        Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.2, 0)).a(7).b(1).color(r.servant.color).life(22).variant(1).send(sl);
        Vfx.burst(sl, m.position().add(0, 1, 0), Vfx.P_GLOW, 16, 0.1f, 0.2f, r.color, 20);
        sl.playSound(null, s.blockPosition(), GWSounds.MATERIALIZE.get(), SoundSource.HOSTILE, 2f, 0.9f);
        return m;
    }

    // =================================================================== the fight
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        Rival r = rival();
        if (castTicks > 0 && --castTicks == 0) setState(CASTING, false);
        if (orderCd > 0) orderCd--;
        if (sealCd > 0) sealCd--;
        if (retreatCooldown > 0) retreatCooldown--;
        if (stanceCd > 0) stanceCd--;
        if (structureSpawnCooldown > 0) structureSpawnCooldown--;

        if (leaveTicks >= 0) {
            tickLeaving();
            return;
        }
        ServantEntity s = servant();
        if (s == null) {
            // Try to summon Servant if missing
            if (++missing > 100) {
                if (random.nextInt(5) == 0) {
                    summonServantIfMissing();
                }
            }
            if (missing > 300) leave(false);
            return;
        }
        missing = 0;
        step++;
        if (!greeted) {
            Player p = level().getNearestPlayer(this, 24);
            if (p != null && !p.isCreative() && !p.isSpectator()) {
                greeted = true;
                say(r.line("greet"));
            }
        }

        LivingEntity t = pickTarget(s);
        if (t != getTarget()) setTarget(t);
        // a Servant guards its Master: whoever the Master is fighting, the Servant turns to
        if (t != null && s.getTarget() == null) s.setTarget(guardTarget(t));

        // --- Master-Servant Coordination ---
        if (step % 20 == 0 && s.isAlive()) {
            coordinateWithServant(s, t);
        }

        // --- Command Seal Usage Logic ---
        if (seals > 0 && sealCd <= 0 && s.getTarget() != null) {
            evaluateSealUsage(s, t);
        }

        // --- Stance Orders ---
        if (stanceCd <= 0 && t != null) {
            evaluateStanceOrder(s, t);
        }

        // --- Strategic Skill/NP Orders ---
        if (t != null && orderCd <= 0 && step % 40 == 0) {
            evaluateSkillOrders(s, t);
        }

        // --- Archetype-specific spell casting ---
        if (castCd > 0) castCd--;
        if (step % 10 == 0) move(r, s, t);
        if (t != null) {
            getLookControl().setLookAt(t, 30, 30);
            double d = distanceTo(t);
            if (castCd <= 0 && d < 24 && hasLineOfSight(t)) {
                cast(r, t, d);
                // Also cast archetype-specific advanced spells
                castAdvanced(r, t, d);
            }
        }

        // --- Retreat/Yield Evaluation ---
        if (retreatCooldown <= 0 && shouldRetreat(s, t)) {
            initiateRetreat(s);
        }

        // morning ends the night's war; they withdraw unless a fight still holds them
        if (step % 100 == 0 && level().isDay() && t == null && s.getTarget() == null) leave(true);
    }

    @Nullable
    private LivingEntity pickTarget(ServantEntity s) {
        LivingEntity cur = getTarget();
        if (cur != null && cur.isAlive() && isFoe(cur) && distanceToSqr(cur) < 40 * 40) return cur;
        LivingEntity st = s.getTarget();
        if (st instanceof ServantEntity os && os.isContracted()) {
            // the surest way to win a Servant's fight is to find its Master
            ServerPlayer owner = os.getOwnerPlayer();
            if (owner != null && isFoe(owner) && owner.distanceToSqr(this) < 32 * 32) return owner;
        }
        return st != null && isFoe(st) ? st : null;
    }

    /** What the Servant should turn on when the Master is threatened: a player's own Servant, if it stands near. */
    private LivingEntity guardTarget(LivingEntity t) {
        if (t instanceof ServerPlayer p) {
            ServantEntity theirs = com.grailwar.master.MasterManager.findServant(p);
            if (theirs != null && theirs.isAlive() && theirs.distanceToSqr(this) < 32 * 32) return theirs;
        }
        return t;
    }

    private void move(Rival r, ServantEntity s, @Nullable LivingEntity t) {
        if (t == null) {
            if (distanceToSqr(s) > 36) getNavigation().moveTo(s, 1.0);
            return;
        }
        double d = distanceTo(t);
        Vec3 away = position().subtract(t.position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize();
        if (d < r.near) {
            Vec3 to = position().add(away.scale(6));
            getNavigation().moveTo(to.x, to.y, to.z, 1.25);
        } else if (d > r.far) {
            getNavigation().moveTo(t, 1.05);
        } else {
            Vec3 side = new Vec3(-away.z, 0, away.x).scale(random.nextBoolean() ? 3 : -3);
            Vec3 to = position().add(side);
            getNavigation().moveTo(to.x, to.y, to.z, 0.9);
        }
    }

    private void cast(Rival r, LivingEntity t, double d) {
        Vec3 hand = position().add(0, getBbHeight() * 0.78, 0).add(getLookAngle().multiply(1, 0, 1).scale(0.5));
        Vec3 aim = t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(hand).normalize();
        castTicks = 12;
        setState(CASTING, true);
        swing(InteractionHand.MAIN_HAND);
        switch (r) {
            case RIN -> {
                if (++volley % 3 == 0) {
                    // a jewel with ten years of mana in it
                    bolt(hand, aim, SpellBoltEntity.JEWEL, 7, 1.8f, 0xFFE03040, 0).variant(SpellBoltEntity.GEM_RUBY);
                    Vfx.burst(level(), hand, Vfx.P_SPARK, 12, 0.15f, 0.2f, 0xFFE03040, 12);
                    sound(GWSounds.MAGIC_CAST, 1.2f, 1.1f);
                    castCd = 60;
                } else {
                    // the curse finger, fired like a machine gun
                    for (int i = -1; i <= 1; i++) bolt(hand, aim, SpellBoltEntity.GANDR, 2f, 2.1f, 0xFF201018, i * 2.5f);
                    sound(GWSounds.MAGIC_BOLT, 1f, 0.8f);
                    castCd = 40;
                }
            }
            case ILLYA -> {
                // birds spun from her own hair, each loosing a needle of light
                for (int i = -1; i <= 1; i++) {
                    bolt(hand.add(0, 0.6, 0), aim, SpellBoltEntity.NEEDLE, 2.5f, 1.5f, 0xFFE8E4F2, i * 22f).homing(t).maxAge(60);
                }
                Vfx.burst(level(), hand.add(0, 0.6, 0), Vfx.P_FEATHER, 10, 0.12f, 0.25f, 0xFFF2F0FA, 20);
                sound(GWSounds.WINGS, 0.9f, 1.4f);
                castCd = 60;
            }
            case KIREI -> {
                if (d < 3.2) {
                    // one step and a palm that goes through the guard
                    t.invulnerableTime = 0;
                    if (t.hurt(GWDamage.source(level(), GWDamage.PHYSICAL, this, this), 7)) {
                        Vec3 push = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                        t.knockback(1.6, -push.x, -push.z);
                        t.hurtMarked = true;
                    }
                    Vfx.of(VfxKind.SHOCKWAVE, t.position().add(0, 1, 0)).dir(aim).a(2.2f).b(0.4f).color(0xFFE8D8B0).life(10).send(level());
                    Vfx.shake(level(), position(), 0.3f, 12, 6);
                    sound(GWSounds.BIG_IMPACT, 1f, 1.2f);
                    castCd = 26;
                } else {
                    for (int i = -1; i <= 1; i++) bolt(hand, aim, SpellBoltEntity.BLACK_KEY, 3, 2.4f, 0xFFD7DCE6, i * 6f);
                    sound(GWSounds.THROW, 1f, 1f);
                    castCd = 50;
                }
            }
            case SAKURA -> {
                // the shadow rises under the target and drinks
                Vec3 at = t.position();
                for (LivingEntity e : MagusManager.foesNear(this, at, 2.6)) {
                    e.invulnerableTime = 0;
                    if (e.hurt(GWDamage.source(level(), GWDamage.MAGECRAFT, this, this), 4)) heal(2);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
                }
                Vfx.of(VfxKind.CIRCLE, at.add(0, 0.05, 0)).a(2.6f).b(-3).d(4).colors(0xFF1A0A20, 0xFFB0283C).life(30).variant(Vfx.TEX_BLOOD).send(level());
                Vfx.burst(level(), at.add(0, 0.6, 0), Vfx.P_SMOKE, 20, 0.12f, 0.5f, 0xFF140818, 30);
                sound(GWSounds.CURSE, 1f, 0.8f);
                castCd = 55;
            }
            case WAVER -> {
                bolt(hand, aim, SpellBoltEntity.BULLET, 2.5f, 2.2f, 0xFF8AB0E0, 0);
                sound(GWSounds.MAGIC_BOLT, 0.8f, 1.3f);
                castCd = 40;
            }
            case KUZUKI -> {
                if (d < 3) {
                    // a fist that bends like a snake around the guard, hardened by his Servant's craft
                    t.invulnerableTime = 0;
                    if (t.hurt(GWDamage.source(level(), GWDamage.PHYSICAL, this, this), 6)) {
                        Vec3 push = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                        t.knockback(0.5, -push.x, -push.z);
                        t.hurtMarked = true;
                    }
                    Vec3 at = t.position().add(0, t.getBbHeight() * 0.6, 0);
                    Vfx.slash(level(), at, aim.cross(new Vec3(0, 1, 0)).normalize(), 0.9f, 140, random.nextInt(360), 0xFF8A6AB8, 0xFFF0E8FF, 6);
                    Vfx.burst(level(), at, Vfx.P_SPARK, 6, 0.12f, 0.15f, 0xFFB8A0E8, 8);
                    sound(GWSounds.SWING, 1f, 1.5f);
                    castCd = 18;
                } else {
                    castTicks = 0;
                    setState(CASTING, false);
                }
            }
            case KAYNETH -> {
                // the mercury of the lord's mystic code lashes out as a blade
                Vec3 at = t.position().add(0, t.getBbHeight() * 0.5, 0);
                for (LivingEntity e : MagusManager.foesNear(this, at, 1.8)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level(), GWDamage.MAGECRAFT, this, this), 5);
                }
                Vec3 from = position().add(0, 1, 0);
                Vfx.of(VfxKind.BEAM, from).dir(at.subtract(from)).a(0.12f).b(3).c(0).colors(0xFFC8CCD8, 0xFFFFFFFF).life(8).variant(2).send(level());
                Vfx.slash(level(), at, aim.cross(new Vec3(0, 1, 0)).normalize(), 1.4f, 160, random.nextInt(360), 0xFFC8CCD8, 0xFFFFFFFF, 8);
                sound(GWSounds.SHING, 1f, 0.8f);
                castCd = 45;
            }
        }
    }

    private SpellBoltEntity bolt(Vec3 from, Vec3 dir, int kind, float dmg, float speed, int color, float yawOffset) {
        SpellBoltEntity b = new SpellBoltEntity(level(), this, kind, dmg, 1f, color);
        Vec3 d = yawOffset != 0 ? dir.yRot((float) Math.toRadians(yawOffset)) : dir;
        b.setPos(from);
        b.shoot(d, speed);
        level().addFreshEntity(b);
        return b;
    }

    private void useSeal(ServantEntity s) {
        seals--;
        sealCd = 600;
        say(rival().line("seal"));
        s.empower(20 * 30);
        s.heal(s.getMaxHealth() * 0.2f);
        Vec3 hand = position().add(0, getBbHeight() * 0.7, 0);
        Vfx.burst(level(), hand, Vfx.P_SPARK, 30, 0.2f, 0.2f, SEAL_RED, 20);
        Vfx.of(VfxKind.LIGHTNING, hand).dir(s.position().add(0, 1, 0).subtract(hand)).a(0.25f).b(1.2f).color(SEAL_RED).life(10).variant(2).send(level());
        Vfx.of(VfxKind.PILLAR, s.position()).a(1.0f).b(5).colors(SEAL_RED, 0xFFFFC0C0).life(30).send(level());
        level().playSound(null, blockPosition(), GWSounds.SEAL.get(), SoundSource.HOSTILE, 1.2f, 1f);
    }

    // =================================================================== yielding and leaving
    @Override
    public boolean hurt(DamageSource src, float amount) {
        if (level().isClientSide) return false;
        boolean absolute = src.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        // a beaten Master is let go
        if (leaveTicks >= 0 && !absolute) return false;
        Entity a = src.getEntity();
        if (a != null && a.getUUID().equals(servantId)) return false;
        if (!absolute && amount >= getHealth()) {
            super.hurt(src, Math.max(0, getHealth() - 1f));
            setHealth(1f);
            yieldTo();
            return true;
        }
        return super.hurt(src, amount);
    }

    /** Beaten: they give up the fight and the Servant, and run. */
    private void yieldTo() {
        setState(YIELDED, true);
        setPose(Pose.CROUCHING);
        say(rival().line("yield"));
        setTarget(null);
        getNavigation().stop();
        ServantEntity s = servant();
        if (s != null) {
            s.releaseFromRival();
            s.setTarget(null);
        }
        servantId = null;
        bested();
        leaveTicks = 60;
        Vfx.burst(level(), position().add(0, 1, 0), Vfx.P_GLOW, 20, 0.12f, 0.2f, rival().color, 24);
    }

    /** Their Servant fell: there is nothing left to fight with. */
    public void servantFell() {
        if (leaveTicks >= 0) return;
        say(rival().line("lost"));
        setTarget(null);
        getNavigation().stop();
        servantId = null;
        bested();
        leaveTicks = 70;
    }

    private void leave(boolean dawn) {
        if (leaveTicks >= 0) return;
        if (dawn && level().getNearestPlayer(this, 48) != null) say(rival().line("dawn"));
        takeServant = true;
        setTarget(null);
        getNavigation().stop();
        leaveTicks = 40;
    }

    private void tickLeaving() {
        getNavigation().stop();
        if (--leaveTicks > 0) return;
        Vec3 c = position().add(0, 1, 0);
        Vfx.burst(level(), c, Vfx.P_GLOW, 30, 0.2f, 0.25f, rival().color, 20);
        Vfx.of(VfxKind.FLASH, c).a(0.3f).b(16).color(rival().color).life(10).send(level());
        level().playSound(null, blockPosition(), GWSounds.TELEPORT.get(), SoundSource.HOSTILE, 1f, 1.2f);
        ServantEntity s = servant();
        if (takeServant && s != null) {
            Vfx.burst(level(), s.position().add(0, 1, 0), Vfx.P_GLOW, 40, 0.2f, 0.25f, 0xFFFFE9A0, 30);
            level().playSound(null, s.blockPosition(), GWSounds.DEMATERIALIZE.get(), SoundSource.HOSTILE, 1.2f, 1f);
            s.discard();
        }
        discard();
    }

    /** Everyone who saw this Master beaten will not meet them again for a while (see {@link com.grailwar.war.RivalMasters}). */
    private void bested() {
        for (Player p : level().players()) {
            if (p instanceof ServerPlayer sp && p.distanceToSqr(this) < 64 * 64) com.grailwar.war.RivalMasters.bested(sp, rival());
        }
    }

    @Override
    public void die(DamageSource src) {
        if (!level().isClientSide && leaveTicks < 0) {
            ServantEntity s = servant();
            if (s != null) s.releaseFromRival();
        }
        super.die(src);
    }

    @Override
    public void checkDespawn() {
        super.checkDespawn();
        if (isRemoved()) {
            // left behind far from anyone: the pair goes back into the night together
            ServantEntity s = servant();
            if (s != null) s.discard();
        }
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return true;
    }

    // =================================================================== speech, sound, data
    private void say(String key) {
        if (tickCount - lastSpoke < 40) return;
        lastSpoke = tickCount;
        Component line = Component.translatable("grailwar.speech.format", rival().displayName(), Component.translatable(key));
        for (Player p : level().players()) {
            if (p.distanceToSqr(this) < 48 * 48) p.displayClientMessage(line, false);
        }
    }

    private void sound(net.neoforged.neoforge.registries.DeferredHolder<SoundEvent, SoundEvent> s, float vol, float pitch) {
        level().playSound(null, blockPosition(), s.get(), SoundSource.HOSTILE, vol, pitch);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Rival", rival().id);
        if (servantId != null) tag.putUUID("Servant", servantId);
        tag.putInt("Seals", seals);
        tag.putBoolean("Greeted", greeted);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Rival r : Rival.values()) if (r.id.equals(tag.getString("Rival"))) entityData.set(DATA_WHO, r.ordinal());
        servantId = tag.hasUUID("Servant") ? tag.getUUID("Servant") : null;
        seals = tag.getInt("Seals");
        greeted = tag.getBoolean("Greeted");
    }

    // =================================================================== Missing AI Methods

    private void coordinateWithServant(ServantEntity s, @Nullable LivingEntity t) {
        if (t == null || !s.isAlive()) return;
        // Master coordinates with servant: set target if servant has none
        if (s.getTarget() == null) {
            s.setTarget(t);
        }
        // If master is in danger and servant is far, call servant back
        if (distanceTo(t) < 6 && s.distanceTo(this) > 10) {
            s.getNavigation().moveTo(this, 1.5);
        }
        // Share target positioning for combo setups
        if (coordinationTimer > 0) coordinationTimer--;
        if (coordinationTimer == 0 && s.currentAction() != null && s.currentAction().isCinematic()) {
            coordinationTimer = 60;
            // Signal servant to prepare follow-up
            if (s.stance() == Stance.AGGRESSIVE) {
                s.setStance(Stance.HOLD);
            }
        }
    }

    private void evaluateSealUsage(ServantEntity s, LivingEntity t) {
        if (seals <= 0 || sealCd > 0) return;
        // Use seal for empowerment when servant is low and we haven't used empower seal yet
        if (s.getHealth() < s.getMaxHealth() * 0.25f && !hasUsedSealForEmpower && seals > 0) {
            useSeal(s);
            hasUsedSealForEmpower = true;
            sealCd = 200;
            return;
        }
        // Use seal for heal when servant is critically low
        if (s.getHealth() < s.getMaxHealth() * 0.1f && !hasUsedSealForHeal && seals > 0) {
            useSeal(s);
            hasUsedSealForHeal = true;
            sealCd = 200;
            return;
        }
        // Use seal for teleport when master is about to die
        if (getHealth() < getMaxHealth() * 0.2f && !hasUsedSealForTeleport && seals > 0) {
            useSeal(s);
            hasUsedSealForTeleport = true;
            sealCd = 200;
            return;
        }
    }

    private void evaluateStanceOrder(ServantEntity s, @Nullable LivingEntity t) {
        if (t == null || s.getHealth() > s.getMaxHealth() * 0.7f) return;
        Stance current = s.stance();
        Stance desired = switch (current) {
            case AGGRESSIVE -> s.getHealth() < s.getMaxHealth() * 0.4f ? Stance.GUARD : Stance.HOLD;
            case GUARD -> s.getHealth() < s.getMaxHealth() * 0.2f ? Stance.PASSIVE : Stance.HOLD;
            case HOLD -> s.getHealth() < s.getMaxHealth() * 0.5f ? Stance.GUARD : Stance.AGGRESSIVE;
            case PASSIVE -> Stance.GUARD;
        };
        if (desired != current) {
            s.setStance(desired);
            say(rival().line("stance_" + desired.name().toLowerCase()));
        }
        stanceCd = 200;
    }

    /** Evaluates and orders the Servant to use skills or NP based on the situation. */
    private void evaluateSkillOrders(ServantEntity s, LivingEntity t) {
        double dist = distanceTo(t);

        // Order NP if Servant has full NP gauge and target is in range
        if (s.getNp() >= 100 && dist < 30 && random.nextInt(3) == 0) {
            if (orderServantNP()) return;
        }

        // Order specific skills based on situation
        var slots = s.skillSlots();
        if (slots.isEmpty()) return;

        // Find skills by type
        var offensiveSkills = s.skillsOfType(ServantEntity.SkillType.OFFENSIVE);
        var defensiveSkills = s.skillsOfType(ServantEntity.SkillType.DEFENSIVE);
        var supportSkills = s.skillsOfType(ServantEntity.SkillType.SUPPORT);
        var utilitySkills = s.skillsOfType(ServantEntity.SkillType.UTILITY);

        // If servant is low health, order defensive/support skills
        if (s.getHealth() < s.getMaxHealth() * 0.4f) {
            if (!defensiveSkills.isEmpty() && random.nextInt(2) == 0) {
                int idx = slots.indexOf(defensiveSkills.get(random.nextInt(defensiveSkills.size())));
                if (idx >= 0) orderServantSkill(idx);
                return;
            }
            if (!supportSkills.isEmpty()) {
                int idx = slots.indexOf(supportSkills.get(random.nextInt(supportSkills.size())));
                if (idx >= 0) orderServantSkill(idx);
                return;
            }
        }

        // If target is far, order utility skills (mobility)
        if (dist > 15 && !utilitySkills.isEmpty() && random.nextInt(3) == 0) {
            int idx = slots.indexOf(utilitySkills.get(random.nextInt(utilitySkills.size())));
            if (idx >= 0) orderServantSkill(idx);
            return;
        }

        // Default: order offensive skills
        if (!offensiveSkills.isEmpty() && random.nextInt(2) == 0) {
            int idx = slots.indexOf(offensiveSkills.get(random.nextInt(offensiveSkills.size())));
            if (idx >= 0) orderServantSkill(idx);
            return;
        }
    }

    private void castAdvanced(Rival r, LivingEntity t, double d) {
        if (d > 30 || castCd > 0) return;
        Vec3 hand = position().add(0, getBbHeight() * 0.78, 0).add(getLookAngle().multiply(1, 0, 1).scale(0.5));
        Vec3 aim = t.position().add(0, t.getBbHeight() * 0.55, 0).subtract(hand).normalize();
        castTicks = 15;
        setState(CASTING, true);
        swing(InteractionHand.MAIN_HAND);

        switch (r) {
            case RIN -> {
                // Jewel Rain - multiple high-damage projectiles
                for (int i = -2; i <= 2; i++) {
                    bolt(hand, aim.yRot((float) Math.toRadians(i * 15)), SpellBoltEntity.JEWEL, 8, 2.5f, 0xFFE03040, 0)
                            .variant(SpellBoltEntity.GEM_RUBY);
                }
                Vfx.burst(level(), hand, Vfx.P_SPARK, 20, 0.2f, 0.3f, 0xFFE03040, 15);
                sound(GWSounds.MAGIC_CAST, 1.5f, 1f);
                castCd = 80;
            }
            case ILLYA -> {
                // Dress of Heaven - massive heal + buff to servant
                ServantEntity s = servant();
                if (s != null) {
                    s.heal(s.getMaxHealth() * 0.5f);
                    s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 400, 2));
                    s.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 2));
                    Vfx.of(VfxKind.DOME, s.position()).a(3f).color(0x40E8E4F2).life(400).follow(s).send(level());
                }
                sound(GWSounds.HEAL, 2f, 1f);
                castCd = 120;
            }
            case KIREI -> {
                // Baptism Rite - area purification
                for (LivingEntity e : MagusManager.foesNear(this, t.position(), 6)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level(), GWDamage.MAGECRAFT, this, this), 10);
                    e.removeEffect(MobEffects.REGENERATION);
                    e.removeEffect(MobEffects.DAMAGE_BOOST);
                }
                Vfx.of(VfxKind.CIRCLE, t.position().add(0, 0.05, 0)).a(5f).b(3).d(8).colors(0xFFB8A06A, 0xFFFFFFFF).life(30).variant(Vfx.TEX_RUNE).send(level());
                sound(GWSounds.HOLY_CHOIR, 2f, 1f);
                castCd = 100;
            }
            case SAKURA -> {
                // Shadow Tendrils - multiple target immobilization
                for (int i = 0; i < 4; i++) {
                    LivingEntity target = (i == 0) ? t : MagusManager.randomFoeNear(this, t.position(), 10);
                    if (target != null) {
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 2));
                        target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 200, 1));
                        Vfx.of(VfxKind.BEAM, position().add(0, 1.5, 0)).dir(target.position().subtract(position())).a(0.15f).b(2).colors(0xFF1A0A20, 0xFFB0283C).life(12).variant(Vfx.TEX_BLOOD).send(level());
                    }
                }
                sound(GWSounds.CURSE, 1.5f, 0.8f);
                castCd = 70;
            }
            case WAVER -> {
                // Tactical Analysis - mark targets, buff servant
                ServantEntity s = servant();
                if (s != null) {
                    s.addEffect(new MobEffectInstance(MobEffects.LUCK, 600, 2));
                    s.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                }
                for (LivingEntity e : MagusManager.foesNear(this, t.position(), 12)) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                }
                Vfx.of(VfxKind.BURST, position().add(0, 1, 0)).a(0.25f).b(15).colors(0xFF5A7AAA, 0xFFFFFFFF).life(15).send(level());
                sound(GWSounds.BUFF, 1.5f, 1.2f);
                castCd = 60;
            }
            case KUZUKI -> {
                // Snake Fist - melee combo if close
                if (d < 4) {
                    for (int i = 0; i < 3; i++) {
                        t.invulnerableTime = 0;
                        if (t.hurt(GWDamage.source(level(), GWDamage.PHYSICAL, this, this), 4)) {
                            Vec3 push = t.position().subtract(position()).multiply(1, 0, 1).normalize();
                            t.knockback(0.3, -push.x, -push.z);
                        }
                    }
                    Vfx.slash(level(), t.position().add(0, t.getBbHeight() * 0.6, 0), aim.cross(new Vec3(0, 1, 0)).normalize(), 0.7f, 120, random.nextInt(360), 0xFF8A6AB8, 0xFFF0E8FF, 5);
                    sound(GWSounds.SWING, 1.2f, 1.4f);
                }
                castCd = 25;
            }
            case KAYNETH -> {
                // Volumen Hydrargyrum - mercury blade
                Vec3 at = t.position().add(0, t.getBbHeight() * 0.5, 0);
                Vec3 from = position().add(0, 1.2, 0);
                Vfx.of(VfxKind.BEAM, from).dir(at.subtract(from)).a(0.2f).b(5).c(1).colors(0xFFC8CCD8, 0xFFFFFFFF).life(12).variant(2).send(level());
                for (LivingEntity e : MagusManager.foesNear(this, at, 2.5)) {
                    e.invulnerableTime = 0;
                    e.hurt(GWDamage.source(level(), GWDamage.MAGECRAFT, this, this), 8);
                }
                sound(GWSounds.SHING, 1.2f, 0.8f);
                castCd = 55;
            }
        }
    }

    private boolean shouldRetreat(ServantEntity s, @Nullable LivingEntity t) {
        if (t == null) return false;
        // Retreat if servant is dead/dying and master is low health
        if ((s == null || !s.isAlive() || s.getHealth() < s.getMaxHealth() * 0.15f) && getHealth() < getMaxHealth() * 0.3f) return true;
        // Retreat if vastly outnumbered
        long foes = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20), this::isFoe).stream().filter(e -> e instanceof ServantEntity || e instanceof Player).count();
        return foes >= 3 && getHealth() < getMaxHealth() * 0.4f;
    }

    private void initiateRetreat(ServantEntity s) {
        retreatCooldown = 600;
        leaveTicks = 80;
        say(rival().line("retreat"));
        if (s != null && s.isAlive()) {
            s.setTarget(null);
            Vec3 retreatPos = position().add(0, 1, 0);
            s.getNavigation().moveTo(retreatPos.x, retreatPos.y, retreatPos.z, 1.5);
        }
        // Use a command seal to empower servant for escape
        if (seals > 0 && s != null) {
            useSeal(s);
            seals--;
        }
    }
}
