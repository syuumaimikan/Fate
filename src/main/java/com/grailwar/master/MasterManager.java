package com.grailwar.master;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.net.GWNetwork;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Server-side Master logic: contracts, materialization, Command Seals, mana and sync. */
public final class MasterManager {
    public static final int SEAL_RED = 0xFFFF1E3C;

    public static MasterData data(Player p) {
        return p.getData(GWAttachments.MASTER);
    }

    // ======================================================================= tick
    public static void tick(ServerPlayer p) {
        MasterData md = data(p);
        com.grailwar.magus.MagusManager.tick(p);
        com.grailwar.world.StructureEncounters.tick(p);
        if (!md.isMaster() && !md.hasServant()) {
            // a magus without a Servant still breathes mana back in through their circuits
            if (md.mana() < md.maxMana()) md.setMana(md.mana() + md.circuitRegen() + md.bonusMana() * 0.0003f);
            if (md.dirty && ++md.syncTimer >= 4) sync(p, md, null);
            return;
        }
        // magic circuits
        float regen = md.circuitRegen() + md.bonusMana() * 0.0003f;
        if (md.hasServant() && !md.isSpirit() && !md.incarnated()) regen -= 0.025f;
        if (md.mana() < md.maxMana()) md.setMana(md.mana() + regen);

        // command seal regeneration
        int regenTicks = GWConfig.SEAL_REGEN_TICKS.get();
        if (regenTicks > 0 && md.seals() < MasterData.MAX_SEALS) {
            md.setSealRegen(md.sealRegen() + 1);
            if (md.sealRegen() >= regenTicks) {
                md.setSealRegen(0);
                md.setSeals(md.seals() + 1);
                p.displayClientMessage(Component.translatable("grailwar.msg.seal_regen").withStyle(ChatFormatting.RED), false);
                p.level().playSound(null, p.blockPosition(), GWSounds.SEAL.get(), SoundSource.PLAYERS, 0.6f, 1.4f);
            }
        }

        md.tickReserve();
        if (md.respawnCooldown() > 0) {
            md.setRespawnCooldown(md.respawnCooldown() - 1);
            if (md.respawnCooldown() == 0) {
                p.displayClientMessage(Component.translatable("grailwar.msg.servant_ready", md.servant() != null ? md.servant().servantClass.displayName() : "")
                        .withStyle(ChatFormatting.GOLD), false);
            }
        }

        ServantEntity s = findServant(p);
        if (md.hasServant() && !md.isSpirit() && md.respawnCooldown() <= 0) {
            if (s == null) {
                if (++md.missingTicks > 30) {
                    md.missingTicks = 0;
                    s = materialize(p, false);
                }
            } else {
                md.missingTicks = 0;
            }
        }
        if (s != null && p.tickCount % 200 == 0) md.addBond(2);

        if (md.dirty || ++md.syncTimer >= 4) sync(p, md, s);

        // rogue servants are drawn to Masters at night
        double chance = GWConfig.ROGUE_SPAWN_CHANCE.get();
        if (chance > 0 && md.isMaster() && p.tickCount % 1200 == 600 && p.level().isNight() && p.getRandom().nextDouble() < chance) {
            spawnRogueNear(p, null);
        }
        com.grailwar.war.RivalMasters.tick(p, md);
        com.grailwar.war.Brokers.tick(p);
    }

    public static void sync(ServerPlayer p, MasterData md, @Nullable ServantEntity s) {
        float hp, max, np;
        int id = -1;
        if (s != null) {
            hp = s.getHealth();
            max = s.getMaxHealth();
            np = s.getNp();
            id = s.getId();
        } else {
            CompoundTag snap = md.snapshot();
            max = md.servant() != null ? md.servant().maxHealth : 0;
            hp = snap.contains("Health") ? snap.getFloat("Health") : max;
            np = snap.getFloat("NP");
        }
        CompoundTag tag = md.syncTag(hp, max, np, id, 0);
        if (s != null) s.writeSkillSync(tag);
        PacketDistributor.sendToPlayer(p, new GWNetwork.MasterSync(tag));
        md.dirty = false;
        md.syncTimer = 0;
    }

    @Nullable
    public static ServantEntity findServant(ServerPlayer p) {
        MasterData md = data(p);
        if (md.servantUuid() == null) return null;
        Entity e = p.serverLevel().getEntity(md.servantUuid());
        return e instanceof ServantEntity s && s.isAlive() ? s : null;
    }

    // ======================================================================= contract
    /** Establishes a contract after a successful summoning ritual. */
    public static ServantEntity contract(ServerPlayer p, ServantType type, Vec3 pos) {
        return contract(p, type, pos, false);
    }

    public static ServantEntity contract(ServerPlayer p, ServantType type, Vec3 pos, boolean falseContract) {
        MasterData md = data(p);
        ServantEntity old = findServant(p);
        if (md.servant() != null && md.servant() != type && md.contractCount() < MasterData.MAX_CONTRACTS) {
            // a second summoning does not cut the first contract: that Servant steps back and waits in reserve
            if (old != null) {
                if (p.getVehicle() == old) p.stopRiding();
                md.setSnapshot(old.saveSnapshot());
                dissolveFx(old);
            }
            md.shelveActive();
        }
        if (old != null) old.discard();
        for (int i = 0; i < md.reserve().size(); i++) {
            if (md.reserve().get(i).type() == type) {
                md.dropReserve(i);
                break;
            }
        }
        boolean first = !md.isMaster();
        md.bind(type);
        if (first || md.seals() == 0) md.setSeals(MasterData.MAX_SEALS);
        md.setMana(md.maxMana());
        ServerLevel level = p.serverLevel();
        ServantEntity e = type.entityType().create(level);
        if (e == null) return null;
        e.setOwnerUUID(p.getUUID());
        e.setStance(md.stance());
        e.moveTo(pos.x, pos.y, pos.z, 0, 0);
        e.faceToward(p.position());
        e.onContracted();
        if (falseContract) e.setFalseServant(true);
        level.addFreshEntity(e);
        md.setServantUuid(e.getUUID());
        md.setSpirit(false);
        md.setSnapshot(e.saveSnapshot());
        e.playSummonAnimation();

        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("grailwar.title.summoned", type.servantClass.displayName())
                .withStyle(s -> s.withColor(type.color & 0xFFFFFF))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(type.trueName().copy().withStyle(ChatFormatting.GRAY)));
        if (falseContract) {
            p.displayClientMessage(Component.translatable("grailwar.msg.false_contract").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), false);
        }
        if (first) {
            p.displayClientMessage(Component.translatable("grailwar.msg.war_begins").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            p.displayClientMessage(Component.translatable("grailwar.msg.seals_granted").withStyle(ChatFormatting.RED), false);
        }
        sync(p, md, e);
        return e;
    }

    public static void releaseContract(ServerPlayer p) {
        MasterData md = data(p);
        ServantEntity s = findServant(p);
        if (s != null) {
            dissolveFx(s);
            s.discard();
        }
        md.releaseContract();
        p.displayClientMessage(Component.translatable("grailwar.msg.contract_released").withStyle(ChatFormatting.GRAY), false);
        if (!md.reserve().isEmpty() && md.activate(0)) {
            // the next Servant in reserve answers instead
            ServantEntity next = md.respawnCooldown() <= 0 ? materialize(p, true) : null;
            sync(p, md, next);
            return;
        }
        sync(p, md, null);
    }

    /** Break an active contract while leaving the struck Servant in the world. */
    public static boolean severContract(ServantEntity servant) {
        ServerPlayer owner = servant.getOwnerPlayer();
        if (owner == null || owner.level() != servant.level()) return false;
        MasterData md = data(owner);
        if (md.isSpirit() || !servant.getUUID().equals(md.servantUuid()) || md.servant() != servant.servantType()) return false;
        servant.ejectPassengers();
        md.releaseContract();
        servant.setOwnerUUID(null);
        // Unlike spawning a new rogue, severing a contract must not heal or reset the Servant.
        if (servant.isAlive()) {
            servant.setFlag(ServantEntity.F_ROGUE, true);
            servant.setTarget(null);
            servant.setPersistenceRequired();
        }
        owner.displayClientMessage(Component.translatable("grailwar.msg.contract_disrupted").withStyle(ChatFormatting.RED), false);
        sync(owner, md, null);
        return true;
    }

    // ======================================================================= materialize
    @Nullable
    public static ServantEntity materialize(ServerPlayer p, boolean manual) {
        MasterData md = data(p);
        ServantType type = md.servant();
        if (type == null) return null;
        ServerLevel level = p.serverLevel();
        ServantEntity e = type.entityType().create(level);
        if (e == null) return null;
        CompoundTag snap = md.snapshot();
        if (!snap.isEmpty()) {
            e.load(snap);
            e.setUUID(java.util.UUID.randomUUID());
        }
        e.setOwnerUUID(p.getUUID());
        e.setStance(md.stance());
        e.setTarget(null);
        if (md.incarnated()) e.applyIncarnation();
        Vec3 spot = spotNear(p, 2.0);
        e.moveTo(spot.x, spot.y, spot.z, p.getYRot(), 0);
        e.setYHeadRot(p.getYRot());
        e.setYBodyRot(p.getYRot());
        level.addFreshEntity(e);
        md.setServantUuid(e.getUUID());
        md.setSpirit(false);
        md.setSnapshot(e.saveSnapshot());
        materializeFx(e);
        sync(p, md, e);
        return e;
    }

    public static void dematerialize(ServerPlayer p) {
        MasterData md = data(p);
        ServantEntity s = findServant(p);
        if (s != null) {
            md.setSnapshot(s.saveSnapshot());
            dissolveFx(s);
            s.discard();
        }
        md.setSpirit(true);
        sync(p, md, null);
    }

    public static void materializeFx(ServantEntity e) {
        int c = e.servantType().color;
        Vfx.of(VfxKind.PILLAR, e.position()).a(0.7f).b(3.5f).colors(c, 0xFFFFFFFF).life(22).send(e.level());
        Vfx.of(VfxKind.CIRCLE, e.position().add(0, 0.05, 0)).a(1.6f).b(4).d(4).colors(c, 0xFFFFFFFF).life(26).variant(Vfx.TEX_SUMMON).send(e.level());
        Vfx.of(VfxKind.GATHER, e.position().add(0, 1, 0)).a(2.2f).b(2).color(c).life(12).variant(Vfx.P_GLOW).send(e.level());
        e.sound(GWSounds.MATERIALIZE, 1f, 1f);
    }

    public static void dissolveFx(ServantEntity e) {
        Vfx.burst(e.level(), e.position().add(0, e.getBbHeight() * 0.5, 0), Vfx.P_GLOW, 50, 0.08f, 0.16f, e.servantType().color, 30);
        Vfx.of(VfxKind.SPIRAL, e.position()).dir(new Vec3(0, 3, 0)).a(0.7f).b(2).color(e.servantType().color).life(20).variant(Vfx.P_SPARK).send(e.level());
        e.sound(GWSounds.DEMATERIALIZE, 0.9f, 1.1f);
    }

    private static Vec3 spotNear(ServerPlayer p, double dist) {
        Vec3 look = p.getLookAngle().multiply(1, 0, 1);
        if (look.lengthSqr() < 1e-4) look = new Vec3(0, 0, 1);
        look = look.normalize();
        Vec3 right = new Vec3(-look.z, 0, look.x);
        Vec3[] candidates = {p.position().add(right.scale(dist)).add(look.scale(-0.5)), p.position().add(right.scale(-dist)),
                p.position().add(look.scale(-dist)), p.position().add(look.scale(dist)), p.position()};
        for (Vec3 c : candidates) {
            BlockPos bp = BlockPos.containing(c);
            for (int dy = 0; dy <= 2; dy++) {
                BlockPos q = bp.above(dy);
                if (p.level().getBlockState(q).getCollisionShape(p.level(), q).isEmpty()
                        && p.level().getBlockState(q.above()).getCollisionShape(p.level(), q.above()).isEmpty()) {
                    return new Vec3(c.x, q.getY(), c.z);
                }
            }
        }
        return p.position();
    }

    public static void onServantDeath(ServerPlayer owner, ServantEntity s) {
        MasterData md = data(owner);
        if (!s.getUUID().equals(md.servantUuid())) return;
        md.setServantUuid(null);
        md.setSpirit(true);
        md.setSnapshot(new CompoundTag());
        md.setRespawnCooldown(GWConfig.SERVANT_RESPAWN_TICKS.get());
        owner.displayClientMessage(Component.translatable("grailwar.msg.servant_fallen", s.servantType().servantClass.displayName(),
                GWConfig.SERVANT_RESPAWN_TICKS.get() / 20).withStyle(ChatFormatting.DARK_RED), false);
        sync(owner, md, null);
    }

    // ======================================================================= orders
    /** A Master's skill order, or the possessing Master's own use of it. */
    private static void orderSkill(ServerPlayer p, ServantEntity s, int slot, @Nullable LivingEntity target) {
        boolean possessed = p.getVehicle() == s;
        if (target == null && !possessed && s.getTarget() != null && s.getTarget().isAlive()) target = s.getTarget();
        if (target == null && slot < s.skillSlots().size() && s.skillSlots().get(slot).action().needsTargetFlag()) target = nearestFoe(s, 12);
        var slots = s.skillSlots();
        Component name = slot < slots.size()
                ? Component.translatable("grailwar.skill." + s.servantType().id + "." + slots.get(slot).lang()) : Component.empty();
        ServantEntity.Order r = s.orderSkill(slot, target, target == null ? aimPoint(p) : null);
        switch (r) {
            case STARTED, QUEUED -> {
                if (!possessed) {
                    p.displayClientMessage(Component.translatable(r == ServantEntity.Order.STARTED ? "grailwar.msg.skill_order" : "grailwar.msg.skill_queued", name)
                            .withStyle(ChatFormatting.GOLD), true);
                    // a thread of the Master's will runs to the servant
                    Vfx.of(VfxKind.BEAM, p.getEyePosition().add(0, -0.4, 0)).dir(s.position().add(0, 1.2, 0).subtract(p.getEyePosition().add(0, -0.4, 0)))
                            .a(0.05f).b(1).colors(s.servantType().color, 0xFFFFE9A0).life(6).variant(3).send(p.level());
                    Vfx.of(VfxKind.CIRCLE, s.position().add(0, 0.05, 0)).a(1.4f).b(6).d(3).colors(s.servantType().color, 0xFFFFE9A0).life(18)
                            .variant(Vfx.TEX_RUNE).follow(s).send(p.level());
                }
            }
            case COOLDOWN -> p.displayClientMessage(Component.translatable("grailwar.msg.skill_cooldown", name,
                    String.format("%.1f", s.cooldownLeft(slots.get(slot).action()) / 20f)).withStyle(ChatFormatting.GRAY), true);
            case NO_TARGET -> p.displayClientMessage(Component.translatable("grailwar.msg.skill_no_target", name).withStyle(ChatFormatting.GRAY), true);
            case NONE -> p.displayClientMessage(Component.translatable("grailwar.msg.skill_none").withStyle(ChatFormatting.GRAY), true);
            case BUSY -> p.displayClientMessage(Component.translatable("grailwar.msg.skill_busy").withStyle(ChatFormatting.GRAY), true);
        }
    }

    @Nullable
    private static LivingEntity nearestFoe(ServantEntity s, double range) {
        LivingEntity best = null;
        double bd = range * range;
        for (LivingEntity e : s.level().getEntitiesOfClass(LivingEntity.class, s.getBoundingBox().inflate(range), s::isHostileTo)) {
            double d = e.distanceToSqr(s);
            if (d < bd) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    /** Where the Master is looking: the first block hit within 48 blocks, else a point 32 blocks out. */
    public static Vec3 aimPoint(ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(48));
        var hit = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        return hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS ? hit.getLocation() : eye.add(p.getLookAngle().scale(32));
    }

    /** Possession: the Master's body dissolves into the servant, who now moves and fights by the Master's hand. */
    public static void togglePossession(ServerPlayer p, @Nullable ServantEntity s) {
        if (s != null && p.getVehicle() == s) {
            p.stopRiding();
            return;
        }
        if (s == null) {
            p.displayClientMessage(Component.translatable("grailwar.msg.not_materialized"), true);
            return;
        }
        if (s.isCinematic()) return;
        if (s.distanceToSqr(p) > 32 * 32) {
            p.displayClientMessage(Component.translatable("grailwar.msg.possess_far"), true);
            return;
        }
        if (p.isPassenger()) p.stopRiding();
        if (s.currentAction() != null) s.endAction();
        int c = s.servantType().color;
        Vec3 from = p.position().add(0, 1, 0), to = s.position().add(0, 1.2, 0);
        Vfx.of(VfxKind.SPIRAL, from).dir(to.subtract(from)).a(0.5f).b(3).color(c).life(14).variant(Vfx.P_GLOW).send(p.level());
        Vfx.burst(p.level(), from, Vfx.P_GLOW, 30, 0.2f, 0.3f, 0xFFFFE9A0, 20);
        Vfx.of(VfxKind.PILLAR, s.position()).a(0.9f).b(3.5f).colors(c, 0xFFFFFFFF).life(16).send(p.level());
        Vfx.of(VfxKind.CIRCLE, s.position().add(0, 0.05, 0)).a(2.2f).b(-8).d(3).colors(c, 0xFFFFE9A0).life(26).variant(Vfx.TEX_RUNE).send(p.level());
        Vfx.of(VfxKind.SHOCKWAVE, s.position().add(0, 0.2, 0)).a(4f).b(0).color(c).life(12).send(p.level());
        p.level().playSound(null, s.getX(), s.getY(), s.getZ(), GWSounds.MATERIALIZE.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 1.3f);
        s.setTarget(null);
        if (p.startRiding(s, true)) p.displayClientMessage(Component.translatable("grailwar.possess.footwork"), true);
    }

    public static void handleCommand(ServerPlayer p, int action, int targetId) {
        MasterData md = data(p);
        if (!md.hasServant()) {
            p.displayClientMessage(Component.translatable("grailwar.msg.no_servant"), true);
            return;
        }
        ServantEntity s = findServant(p);
        LivingEntity target = null;
        if (targetId >= 0 && p.level().getEntity(targetId) instanceof LivingEntity le && le != s && le != p && le.isAlive()
                && le.distanceToSqr(p) < 96 * 96) {
            target = le;
        }
        if (action >= GWNetwork.ServantCommand.SKILL_SLOT && action < GWNetwork.ServantCommand.SKILL_SLOT + 32) {
            if (s == null) p.displayClientMessage(Component.translatable("grailwar.msg.not_materialized"), true);
            else orderSkill(p, s, action - GWNetwork.ServantCommand.SKILL_SLOT, target);
            return;
        }
        switch (action) {
            case GWNetwork.ServantCommand.NOBLE_PHANTASM -> {
                // mid-struggle the key leans the Master's mana into the beam instead
                if (s != null && com.grailwar.combat.NPClashSystem.push(s, p)) return;
                if (s == null) {
                    p.displayClientMessage(Component.translatable("grailwar.msg.not_materialized"), true);
                    return;
                }
                if (s.getNp() < 100) {
                    p.displayClientMessage(Component.translatable("grailwar.msg.np_not_ready", (int) s.getNp()), true);
                    return;
                }
                if (target == null) target = s.getTarget();
                if (target != null && !s.isHostileTo(target) && target != s.getTarget()) s.setTarget(target);
                s.npAimOverride = p.getEyePosition().add(p.getLookAngle().scale(28));
                if (target != null) s.setTarget(target);
                if (s.releaseNoblePhantasmNow(target)) {
                    Component name = s.servantType() == ServantType.ALICE_KUONJI && p.isShiftKeyDown()
                            ? Component.translatable("grailwar.np.alice_kuonji.wandersnatch") : s.servantType().npName();
                    p.displayClientMessage(Component.translatable("grailwar.msg.np_order", name).withStyle(ChatFormatting.GOLD), true);
                }
            }
            case GWNetwork.ServantCommand.STANCE -> {
                md.setStance(md.stance().next());
                if (s != null) {
                    s.setStance(md.stance());
                    if (md.stance() == com.grailwar.core.Stance.PASSIVE) s.setTarget(null);
                }
                p.displayClientMessage(Component.translatable("grailwar.msg.stance", md.stance().displayName()).withStyle(ChatFormatting.AQUA), true);
            }
            case GWNetwork.ServantCommand.SPIRIT_FORM -> {
                if (s != null) {
                    if (s.isCinematic()) return;
                    dematerialize(p);
                    p.displayClientMessage(Component.translatable("grailwar.msg.spirit_form"), true);
                } else if (md.respawnCooldown() > 0) {
                    p.displayClientMessage(Component.translatable("grailwar.msg.respawn_wait", md.respawnCooldown() / 20), true);
                } else if (md.mana() >= 10 || p.isCreative()) {
                    if (!p.isCreative()) md.consumeMana(10);
                    materialize(p, true);
                    p.displayClientMessage(Component.translatable("grailwar.msg.materialized"), true);
                } else {
                    p.displayClientMessage(Component.translatable("grailwar.msg.no_mana_materialize"), true);
                }
            }
            case GWNetwork.ServantCommand.SKILL_1, GWNetwork.ServantCommand.SKILL_2, GWNetwork.ServantCommand.SKILL_3 -> {
                if (s == null) {
                    p.displayClientMessage(Component.translatable("grailwar.msg.not_materialized"), true);
                    return;
                }
                int slot = action - GWNetwork.ServantCommand.SKILL_1;
                if (s.servantType() == ServantType.ALICE_KUONJI && p.isShiftKeyDown() && slot < 2) slot += 3;
                orderSkill(p, s, slot, target);
            }
            case GWNetwork.ServantCommand.BASIC, GWNetwork.ServantCommand.BASIC_ADVANCE,
                 GWNetwork.ServantCommand.BASIC_LEFT, GWNetwork.ServantCommand.BASIC_RIGHT -> {
                if (s == null || p.getVehicle() != s) return;
                ServantEntity.Footwork footwork = switch (action) {
                    case GWNetwork.ServantCommand.BASIC_ADVANCE -> ServantEntity.Footwork.ADVANCE;
                    case GWNetwork.ServantCommand.BASIC_LEFT -> ServantEntity.Footwork.LEFT;
                    case GWNetwork.ServantCommand.BASIC_RIGHT -> ServantEntity.Footwork.RIGHT;
                    default -> ServantEntity.Footwork.STAND;
                };
                s.possessedAttack(target, target == null ? aimPoint(p) : null, footwork);
            }
            case GWNetwork.ServantCommand.DASH -> {
                if (s != null && p.getVehicle() == s) s.possessedDash();
            }
            case GWNetwork.ServantCommand.JUMP -> {
                if (s != null && p.getVehicle() == s) s.possessedJump();
            }
            case GWNetwork.ServantCommand.POSSESS -> togglePossession(p, s);
            case GWNetwork.ServantCommand.ATTACK -> {
                if (s == null || target == null) return;
                s.setTarget(target);
                Vfx.of(VfxKind.CIRCLE, target.position().add(0, 0.05, 0)).a(Math.max(1f, target.getBbWidth() * 1.2f)).b(6).d(3)
                        .colors(0xFFFF3030, 0xFFFF3030).life(30).variant(Vfx.TEX_RUNE).follow(target).send(p.level());
                p.displayClientMessage(Component.translatable("grailwar.msg.attack_order", target.getDisplayName()).withStyle(ChatFormatting.RED), true);
            }
            default -> {}
        }
    }

    @Nullable
    public static LivingEntity lookTarget(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        Vec3 end = eye.add(p.getLookAngle().scale(range));
        HitResult block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (block.getType() != HitResult.Type.MISS) end = block.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, new AABB(eye, end).inflate(1.5),
                e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator() && e != findServant(p), range * range);
        return hit != null ? (LivingEntity) hit.getEntity() : null;
    }

    // ======================================================================= command seals
    public static void useCommandSeal(ServerPlayer p, int order) {
        MasterData md = data(p);
        if (!md.hasServant()) {
            p.displayClientMessage(Component.translatable("grailwar.msg.no_servant"), true);
            return;
        }
        if (md.seals() <= 0) {
            p.displayClientMessage(Component.translatable("grailwar.msg.no_seals").withStyle(ChatFormatting.DARK_RED), true);
            return;
        }
        ServantEntity s = findServant(p);
        if (order != GWNetwork.SealOrder.RESTORE && md.respawnCooldown() > 0) {
            p.displayClientMessage(Component.translatable("grailwar.msg.respawn_wait", md.respawnCooldown() / 20), true);
            return;
        }
        int sealIndex = md.seals();
        md.setSeals(md.seals() - 1);
        sealFx(p, sealIndex);
        if (s != null && com.grailwar.combat.NPClashSystem.sealPush(s)) {
            p.displayClientMessage(Component.translatable("grailwar.combat.struggle.seal").withStyle(ChatFormatting.RED), true);
        }
        String[] names = {"come", "unleash", "empower", "restore"};
        String lineKey = "grailwar.seal.order." + (order >= 0 && order < names.length ? names[order] : "come") + ".line";
        p.server.getPlayerList().getPlayers().stream().filter(o -> o.level() == p.level() && o.distanceToSqr(p) < 48 * 48)
                .forEach(o -> o.displayClientMessage(Component.translatable("grailwar.seal.chant", p.getDisplayName(),
                        Component.translatable("grailwar.seal.ordinal." + sealIndex), Component.translatable(lineKey)).withStyle(ChatFormatting.RED), false));

        switch (order) {
            case GWNetwork.SealOrder.COME -> {
                if (s == null) {
                    md.setSpirit(false);
                    s = materialize(p, true);
                } else {
                    Vfx.burst(p.level(), s.position().add(0, 1, 0), Vfx.P_SPARK, 40, 0.2f, 0.2f, SEAL_RED, 20);
                    Vec3 spot = spotNear(p, 1.6);
                    s.teleportTo(spot.x, spot.y, spot.z);
                    s.getNavigation().stop();
                    materializeFx(s);
                }
                if (s != null) {
                    s.removeAllEffects();
                    sealLightning(p, s);
                }
            }
            case GWNetwork.SealOrder.UNLEASH -> {
                if (s == null) {
                    md.setSpirit(false);
                    s = materialize(p, true);
                }
                if (s != null) {
                    s.setNp(100);
                    s.setFlag(ServantEntity.F_UNLEASHED, true);
                    sealLightning(p, s);
                    LivingEntity t = lookTarget(p, 64);
                    if (t == null) t = s.getTarget();
                    if (t != null) s.setTarget(t);
                    s.npAimOverride = p.getEyePosition().add(p.getLookAngle().scale(28));
                    if (!s.releaseNoblePhantasmNow(t)) s.setFlag(ServantEntity.F_UNLEASHED, false);
                }
            }
            case GWNetwork.SealOrder.EMPOWER -> {
                if (s == null) {
                    md.setSpirit(false);
                    s = materialize(p, true);
                }
                if (s != null) {
                    s.empower(20 * 90);
                    sealLightning(p, s);
                    Vfx.of(VfxKind.PILLAR, s.position()).a(1.0f).b(5).colors(SEAL_RED, 0xFFFFC0C0).life(30).send(p.level());
                }
            }
            case GWNetwork.SealOrder.RESTORE -> {
                if (md.respawnCooldown() > 0 || s == null) {
                    md.setRespawnCooldown(0);
                    md.setSpirit(false);
                    s = materialize(p, true);
                }
                if (s != null) {
                    s.setHealth(s.getMaxHealth());
                    s.removeAllEffects();
                    s.addNp(50);
                    sealLightning(p, s);
                    Vfx.of(VfxKind.DOME, s.position().add(0, 0.2, 0)).a(2.2f).color(0xFFFF6070).life(40).follow(s).send(p.level());
                }
            }
            default -> {}
        }
        sync(p, md, s);
    }

    private static void sealFx(ServerPlayer p, int index) {
        Vec3 hand = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.5, 0);
        Vfx.burst(p.level(), hand, Vfx.P_SPARK, 40, 0.25f, 0.2f, SEAL_RED, 25);
        Vfx.burst(p.level(), hand, Vfx.P_GLOW, 20, 0.12f, 0.35f, SEAL_RED, 20);
        Vfx.of(VfxKind.SHOCKWAVE, p.position().add(0, 0.1, 0)).a(5f).b(1f).color(SEAL_RED).life(18).send(p.level());
        Vfx.of(VfxKind.CIRCLE, p.position().add(0, 0.05, 0)).a(2.4f).b(-5).d(3).colors(SEAL_RED, 0xFFFF8090).life(30).variant(Vfx.TEX_SUMMON).follow(p).send(p.level());
        PacketDistributor.sendToPlayer(p, Vfx.of(VfxKind.FLASH, p.position()).a(0.45f).b(8).color(SEAL_RED).life(14).payload());
        PacketDistributor.sendToPlayer(p, Vfx.of(VfxKind.SHAKE, p.position()).a(0.6f).b(8).life(10).payload());
        p.level().playSound(null, p.blockPosition(), GWSounds.SEAL.get(), SoundSource.PLAYERS, 1.2f, 1f);
        p.level().playSound(null, p.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.4f, 1.8f);
    }

    private static void sealLightning(ServerPlayer p, ServantEntity s) {
        Vec3 a = p.position().add(0, 1.2, 0);
        Vec3 b = s.position().add(0, s.getBbHeight() * 0.6, 0);
        Vfx.of(VfxKind.LIGHTNING, a).dir(b.subtract(a)).a(0.12f).b(0.6f).color(SEAL_RED).life(10).variant(2).send(p.level());
        Vfx.of(VfxKind.AURA, s.position()).a(1f).color(SEAL_RED).life(40).follow(s).variant(Vfx.P_SPARK).send(p.level());
    }

    // ======================================================================= grail
    public static void grantWish(ServerPlayer p, int wish) {
        InteractionHand hand = p.getMainHandItem().is(GWItems.HOLY_GRAIL.get()) ? InteractionHand.MAIN_HAND
                : p.getOffhandItem().is(GWItems.HOLY_GRAIL.get()) ? InteractionHand.OFF_HAND : null;
        if (hand == null) return;
        MasterData md = data(p);
        switch (wish) {
            case 0 -> md.setSeals(MasterData.MAX_SEALS);
            case 1 -> {
                md.addBonusMana(100);
                md.setMana(md.maxMana());
            }
            case 2 -> {
                if (!md.hasServant()) {
                    p.displayClientMessage(Component.translatable("grailwar.msg.no_servant"), true);
                    return;
                }
                md.setIncarnated(true);
                ServantEntity s = findServant(p);
                if (s != null) s.applyIncarnation();
            }
            case 3 -> {
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.NETHERITE_INGOT, 4));
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.DIAMOND, 24));
                p.getInventory().placeItemBackInInventory(new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 2));
            }
            default -> {
                return;
            }
        }
        p.getItemInHand(hand).shrink(1);
        md.addWish();
        Vec3 pos = p.position();
        Vfx.of(VfxKind.PILLAR, pos).a(2f).b(40).colors(0xFFFFE27A, 0xFFFFFFFF).life(60).range(192).send(p.level());
        Vfx.of(VfxKind.CIRCLE, pos.add(0, 0.05, 0)).a(6f).b(2).d(10).colors(0xFFFFD34D, 0xFFFFFFFF).life(80).variant(Vfx.TEX_SUMMON).send(p.level());
        Vfx.of(VfxKind.SHOCKWAVE, pos.add(0, 0.2, 0)).a(18).b(1).color(0xFFFFE27A).life(30).send(p.level());
        Vfx.flash(p.level(), pos, 0.8f, 32, 0xFFFFF4D0, 30);
        Vfx.burst(p.level(), pos.add(0, 1.5, 0), Vfx.P_SPARK, 120, 0.4f, 0.3f, 0xFFFFE27A, 40);
        p.level().playSound(null, p.blockPosition(), GWSounds.HOLY_CHOIR.get(), SoundSource.PLAYERS, 1.5f, 1f);
        p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        p.displayClientMessage(Component.translatable("grailwar.wish.granted." + wish).withStyle(ChatFormatting.GOLD), false);
        sync(p, md, findServant(p));
    }

    // ======================================================================= rogue servants
    @Nullable
    public static ServantEntity spawnRogueNear(ServerPlayer p, @Nullable ServantType forced) {
        ServerLevel level = p.serverLevel();
        if (!level.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(96), ServantEntity::isRogue).isEmpty() && forced == null) return null;
        List<ServantType> pool = new ArrayList<>(List.of(ServantType.values()));
        MasterData md = data(p);
        // strays the Master could still bind come first: Heroic Spirits already under contract don't appear again
        if (pool.stream().anyMatch(t -> !md.holds(t))) pool.removeIf(md::holds);
        ServantType type = forced != null ? forced : pool.get(p.getRandom().nextInt(pool.size()));
        double ang = p.getRandom().nextDouble() * Math.PI * 2;
        double dist = forced != null ? 10 : 26 + p.getRandom().nextDouble() * 12;
        int x = (int) (p.getX() + Math.cos(ang) * dist);
        int z = (int) (p.getZ() + Math.sin(ang) * dist);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        ServantEntity e = type.entityType().create(level);
        if (e == null) return null;
        e.moveTo(x + 0.5, y, z + 0.5, p.getRandom().nextFloat() * 360, 0);
        e.finalizeSpawn(level, level.getCurrentDifficultyAt(e.blockPosition()), MobSpawnType.EVENT, null);
        boolean fake = type.answersCounterfeitGrail();
        if (fake) e.setFalseServant(true);
        level.addFreshEntity(e);
        Vec3 pos = e.position();
        if (fake) {
            Vfx.of(VfxKind.CIRCLE, pos.add(0, 0.1, 0)).a(5f).b(4).d(6).colors(0xFFE0A030, 0xFFE02838).life(60).variant(Vfx.TEX_GATE).range(160).send(level);
            Vfx.of(VfxKind.GROUND_CRACK, pos.add(0, 0.04, 0)).a(4f).color(0xFFE02838).life(80).range(160).send(level);
        }
        Vfx.of(VfxKind.LIGHTNING, pos.add(0, 30, 0)).dir(new Vec3(0, -30, 0)).a(0.4f).b(2.5f).color(type.color).life(12).variant(4).range(160).send(level);
        Vfx.of(VfxKind.PILLAR, pos).a(1.2f).b(30).colors(type.color, 0xFFFFFFFF).life(40).range(160).send(level);
        Vfx.of(VfxKind.SHOCKWAVE, pos.add(0, 0.2, 0)).a(10).b(1).color(type.color).life(25).variant(1).send(level);
        level.playSound(null, e.blockPosition(), GWSounds.THUNDER.get(), SoundSource.HOSTILE, 4f, 0.8f);
        for (ServerPlayer o : level.players()) {
            if (o.distanceToSqr(e) < 128 * 128) {
                o.displayClientMessage(Component.translatable(fake ? "grailwar.msg.false_rogue_appears" : "grailwar.msg.rogue_appears",
                        type.servantClass.displayName()).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            }
        }
        FxUtil.particle(level, GWParticles.SMOKE.get().opt(0xFF202030, 2.5f, 60, -0.01f, 0.94f, FxOptions.SHRINK | FxOptions.NO_COLLIDE),
                pos.x, pos.y + 1, pos.z, 40, 1.5, 1, 1.5, 0.05);
        return e;
    }

    // ======================================================================= contract rogue servant
    public static void contractRogue(ServerPlayer p, int servantId) {
        contractRogue(p, servantId, false);
    }

    /**
     * Offers a contract to a Servant without a Master. It accepts once it has been beaten down to half its health (three
     * quarters when the offer is written on a Contract), or at any health for a catalyst of its own, a Spirit Origin, or a
     * Counterfeit Grail Shard if it is a False Servant. A Servant already bound to this Master steps back into spirit form
     * and waits in reserve, so every stray Servant met can be kept; {@link #switchServant} calls one back.
     *
     * @param writ the offer is made with a Contract (longer reach, lower bar)
     * @return true if the contract was made
     */
    public static boolean contractRogue(ServerPlayer p, int servantId, boolean writ) {
        if (!(p.level().getEntity(servantId) instanceof ServantEntity target) || !target.isAlive() || !target.isRogue()
                || target.isSceneActor()) {
            p.displayClientMessage(Component.translatable("grailwar.msg.no_rogue_target").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        double reach = writ ? com.grailwar.item.ContractItem.RANGE + 2 : 8;
        if (target.distanceToSqr(p) > reach * reach) {
            p.displayClientMessage(Component.translatable("grailwar.msg.rogue_too_far").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (target.isContracted()) {
            p.displayClientMessage(Component.translatable("grailwar.msg.rogue_already_contracted").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        MasterData md = data(p);
        ServantType type = target.servantType();
        if (md.holds(type)) {
            p.displayClientMessage(Component.translatable("grailwar.msg.rogue_same_spirit", type.trueName()).withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        if (md.contractCount() >= MasterData.MAX_CONTRACTS) {
            p.displayClientMessage(Component.translatable("grailwar.msg.contracts_full").withStyle(ChatFormatting.GRAY), true);
            return false;
        }

        float bar = writ ? 0.75f : 0.5f;
        boolean subdued = p.isCreative() || target.getHealth() <= target.getMaxHealth() * bar;
        ItemStack offering = subdued ? null : offeringFor(p, target);
        if (!subdued && offering == null) {
            // a Servant still at its strength answers an offer of chains with its weapon
            p.displayClientMessage(Component.translatable("grailwar.msg.rogue_refuses", type.servantClass.displayName(), Math.round(bar * 100))
                    .withStyle(ChatFormatting.RED), true);
            Vfx.burst(p.level(), target.position().add(0, target.getBbHeight() * 0.6, 0), Vfx.P_SPARK, 14, 0.25f, 0.14f, 0xFFE02838, 12);
            if (!p.isCreative()) target.setTarget(p);
            return false;
        }
        if (offering != null) offering.shrink(1);

        // whoever served until now steps back into spirit form and waits in reserve
        ServantType previous = md.servant();
        if (previous != null) {
            ServantEntity old = findServant(p);
            if (old != null) {
                if (p.getVehicle() == old) p.stopRiding();
                md.setSnapshot(old.saveSnapshot());
                dissolveFx(old);
                old.discard();
            }
            md.shelveActive();
        }

        boolean first = !md.isMaster();
        md.bind(type);
        if (first || md.seals() == 0) md.setSeals(MasterData.MAX_SEALS);
        md.setMana(Math.max(md.mana(), md.maxMana() * 0.5f));

        target.setOwnerUUID(p.getUUID());
        target.setStance(md.stance());
        target.endRogueVigor();
        target.setTarget(null);
        target.setLastHurtByMob(null);
        target.endAction();
        if (target.isFalseServant()) target.setFalseServant(true);
        target.onContracted();

        md.setServantUuid(target.getUUID());
        md.setSpirit(false);
        md.setSnapshot(target.saveSnapshot());

        // the pact: a thread of light from the Master's hand, a circle under the Servant, a seal burning onto the hand
        int c = type.color;
        Vfx.of(VfxKind.PILLAR, target.position()).a(1.2f).b(5).colors(c, 0xFFFFFFFF).life(30).send(p.level());
        Vfx.of(VfxKind.CIRCLE, target.position().add(0, 0.05, 0)).a(2.5f).b(6).d(5).colors(c, 0xFFFFFFFF).life(30).variant(Vfx.TEX_SUMMON).send(p.level());
        Vfx.of(VfxKind.LIGHTNING, p.position().add(0, 1.2, 0)).dir(target.position().add(0, 1.2, 0).subtract(p.position().add(0, 1.2, 0))).a(0.12f).b(0.6f).color(c).life(12).variant(2).send(p.level());
        Vfx.of(VfxKind.SHOCKWAVE, target.position().add(0, 0.2, 0)).a(8).b(1).color(c).life(18).variant(1).send(p.level());
        Vfx.circle(p.level(), p.position().add(0, 0.05, 0), new Vec3(0, 1, 0), 1.4f, SEAL_RED, 26, Vfx.TEX_RUNE, 2f);
        target.sound(GWSounds.MATERIALIZE, 1.5f, 1f);
        p.level().playSound(null, p.blockPosition(), GWSounds.SEAL.get(), SoundSource.PLAYERS, 0.7f, 1.2f);
        com.grailwar.dialogue.ServantDialogueSystem.speak(target, com.grailwar.dialogue.ServantDialogueSystem.DialogueTrigger.SPAWN, null, java.util.Map.of());

        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        p.connection.send(new ClientboundSetTitleTextPacket(Component.translatable("grailwar.title.contracted", type.servantClass.displayName())
                .withStyle(s -> s.withColor(type.color & 0xFFFFFF))));
        p.connection.send(new ClientboundSetSubtitleTextPacket(type.trueName().copy().withStyle(ChatFormatting.GRAY)));

        if (previous != null) {
            p.displayClientMessage(Component.translatable("grailwar.msg.servant_shelved", previous.servantClass.displayName(), md.reserve().size())
                    .withStyle(ChatFormatting.GOLD), false);
        }
        if (first) {
            p.displayClientMessage(Component.translatable("grailwar.msg.war_begins").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), false);
            p.displayClientMessage(Component.translatable("grailwar.msg.seals_granted").withStyle(ChatFormatting.RED), false);
        }
        sync(p, md, target);
        return true;
    }

    /** What the Master holds that would win this Servant over at full strength, or null. */
    @Nullable
    private static ItemStack offeringFor(ServerPlayer p, ServantEntity target) {
        ItemStack catalyst = findCatalystInInventory(p, target.servantType());
        if (catalyst != null) return catalyst;
        return target.isFalseServant() ? findItem(p, GWItems.COUNTERFEIT_SHARD.get()) : findItem(p, GWItems.SPIRIT_ORIGIN.get());
    }

    /**
     * Calls back the servant waiting at {@code index} in reserve; the one active now steps back into spirit form and
     * takes the last place in the reserve.
     */
    public static boolean switchServant(ServerPlayer p, int index) {
        MasterData md = data(p);
        if (index < 0 || index >= md.reserve().size()) return false;
        ServantEntity current = findServant(p);
        if (current != null) {
            if (current.isCinematic()) {
                p.displayClientMessage(Component.translatable("grailwar.msg.switch_busy").withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            if (p.getVehicle() == current) p.stopRiding();
            md.setSnapshot(current.saveSnapshot());
            dissolveFx(current);
            current.discard();
        }
        md.setSpirit(true);
        md.shelveActive();
        md.activate(index);
        ServantType type = md.servant();
        if (type == null) return false;
        ServantEntity called = null;
        if (md.respawnCooldown() <= 0) {
            called = materialize(p, true);
        } else {
            md.setSpirit(false);
            p.displayClientMessage(Component.translatable("grailwar.msg.switch_recovering", type.servantClass.displayName(),
                    md.respawnCooldown() / 20).withStyle(ChatFormatting.GRAY), false);
        }
        p.displayClientMessage(Component.translatable("grailwar.msg.servant_switched", type.servantClass.displayName(), type.trueName())
                .withStyle(s -> s.withColor(type.color & 0xFFFFFF)), true);
        if (called != null) com.grailwar.dialogue.ServantDialogueSystem.speak(called,
                com.grailwar.dialogue.ServantDialogueSystem.DialogueTrigger.SPAWN, null, java.util.Map.of());
        sync(p, md, called);
        return true;
    }

    @Nullable
    private static ItemStack findCatalystInInventory(ServerPlayer p, ServantType type) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.getItem() instanceof com.grailwar.item.CatalystItem cat && cat.servantId().equals(type.id)) {
                return stack;
            }
        }
        return null;
    }

    @Nullable
    private static ItemStack findItem(ServerPlayer p, net.minecraft.world.item.Item item) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.is(item)) return stack;
        }
        return null;
    }

    private static void applyEffect(LivingEntity e, MobEffectInstance i) {
        e.addEffect(i);
    }

    @SuppressWarnings("unused")
    private static String id() {
        return GrailWar.MODID;
    }

    private MasterManager() {}
}
