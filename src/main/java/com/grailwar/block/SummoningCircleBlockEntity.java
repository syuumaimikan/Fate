package com.grailwar.block;

import com.grailwar.core.ServantType;
import com.grailwar.item.CatalystItem;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.particle.FxOptions;
import com.grailwar.registry.GWAttachments;
import com.grailwar.registry.GWBlockEntities;
import com.grailwar.registry.GWParticles;
import com.grailwar.registry.GWItems;
import com.grailwar.registry.GWSounds;
import com.grailwar.util.FxUtil;
import com.grailwar.vfx.Vfx;
import com.grailwar.vfx.VfxKind;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Holds the catalyst and runs the ten-second summoning ritual:
 * chant → gathering winds → arcing prana → the circle overloads → a heroic spirit answers.
 */
public class SummoningCircleBlockEntity extends BlockEntity {
    public static final int RITUAL_TICKS = 200;
    public static final int SUMMON_TICK = 176;
    public static final float MANA_COST = 50;
    public static final int CHALK = 0xFFDDE8FF;
    public static final int PRANA = 0xFF8FC8FF;
    private static final int[] CHANT_TICKS = {4, 34, 64, 94, 124, 152};

    private ItemStack catalyst = ItemStack.EMPTY;
    private int ritual = -1;
    @Nullable private UUID ritualist;
    @Nullable private ServantType pending;
    /** The ritual was fed a Counterfeit Grail Shard: a random hero of the false war answers, bound by a False contract. */
    private boolean falseRitual;
    public static final int FALSE_RED = 0xFFE02838, FALSE_GOLD = 0xFFE0A030;
    /** Client-side animation clocks. */
    public int clientAge;
    public int clientRitual = -1;
    private boolean freshSync;

    public SummoningCircleBlockEntity(BlockPos pos, BlockState state) {
        super(GWBlockEntities.SUMMONING_CIRCLE.get(), pos, state);
    }

    public ItemStack catalyst() {
        return catalyst;
    }

    public void setCatalyst(ItemStack stack) {
        catalyst = stack;
        changed();
    }

    public boolean isRitualActive() {
        return ritual >= 0;
    }

    public int ritualTicks() {
        return ritual;
    }

    /** Ritual tint once the answering spirit is known (client sees it through the sync tag). */
    public int tint() {
        if (falseRitual) return FALSE_RED;
        return pending != null ? pending.color : PRANA;
    }

    private Vec3 center() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, 0.07, 0);
    }

    private void changed() {
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    // =================================================================== ritual
    public void tryBeginRitual(Player player) {
        if (!(player instanceof ServerPlayer sp) || isRitualActive()) return;
        MasterData md = sp.getData(GWAttachments.MASTER);
        if (md.hasServant()) {
            sp.displayClientMessage(Component.translatable("grailwar.msg.already_contracted").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (md.isMaster() && md.mana() < MANA_COST) {
            sp.displayClientMessage(Component.translatable("grailwar.msg.no_mana").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        ServantType type = null;
        boolean counterfeit = catalyst.is(GWItems.COUNTERFEIT_SHARD.get());
        if (catalyst.getItem() instanceof CatalystItem c) type = c.servant();
        if (type == null) type = randomAvailable(sp, counterfeit);
        if (type == null) {
            sp.displayClientMessage(Component.translatable("grailwar.msg.no_spirit_answers").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (md.isMaster()) md.consumeMana(MANA_COST);
        pending = type;
        falseRitual = counterfeit;
        ritualist = sp.getUUID();
        ritual = 0;
        changed();
        Vec3 c = center();
        int c1 = counterfeit ? FALSE_GOLD : CHALK, c2 = counterfeit ? FALSE_RED : PRANA;
        Vfx.of(VfxKind.CIRCLE, c).a(2.6f).b(1.2f).d(30).colors(c1, c2).life(RITUAL_TICKS).variant(Vfx.TEX_SUMMON).range(64).send(level);
        Vfx.of(VfxKind.CIRCLE, c.add(0, 0.02, 0)).a(3.5f).b(-2.4f).d(40).colors(c2, c1).life(RITUAL_TICKS).variant(Vfx.TEX_RUNE).range(64).send(level);
        if (counterfeit) {
            // the false grail: the circle cracks as it is forced open
            Vfx.of(VfxKind.GROUND_CRACK, c.add(0, 0.03, 0)).a(3.2f).color(FALSE_RED).life(RITUAL_TICKS).range(64).send(level);
            sp.displayClientMessage(Component.translatable("grailwar.msg.false_ritual").withStyle(ChatFormatting.RED, ChatFormatting.ITALIC), true);
        }
        level.playSound(null, worldPosition, GWSounds.CHANT.get(), SoundSource.PLAYERS, 1.2f, 1f);
    }

    @Nullable
    private static ServantType randomAvailable(ServerPlayer sp, boolean counterfeit) {
        EnumSet<ServantType> taken = EnumSet.noneOf(ServantType.class);
        for (ServerPlayer o : sp.server.getPlayerList().getPlayers()) {
            ServantType t = o.getData(GWAttachments.MASTER).servant();
            if (t != null) taken.add(t);
        }
        List<ServantType> pool = new ArrayList<>();
        for (ServantType t : ServantType.values()) {
            if (!taken.contains(t) && (!counterfeit || t.answersCounterfeitGrail())) pool.add(t);
        }
        if (pool.isEmpty() && !counterfeit) return ServantType.values()[sp.getRandom().nextInt(ServantType.values().length)];
        return pool.isEmpty() ? null : pool.get(sp.getRandom().nextInt(pool.size()));
    }

    public void abortRitual(boolean fx) {
        if (!isRitualActive()) return;
        ritual = -1;
        pending = null;
        falseRitual = false;
        if (fx && level instanceof ServerLevel sl) {
            Vec3 c = center();
            Vfx.burst(sl, c.add(0, 0.5, 0), Vfx.P_SMOKE, 30, 0.12f, 1f, 0xFF404858, 40);
            sl.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1f, 0.6f);
            ServerPlayer p = ritualist == null ? null : sl.getServer().getPlayerList().getPlayer(ritualist);
            if (p != null) p.displayClientMessage(Component.translatable("grailwar.msg.ritual_failed").withStyle(ChatFormatting.DARK_GRAY), true);
        }
        ritualist = null;
        changed();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SummoningCircleBlockEntity be) {
        if (!be.isRitualActive()) return;
        ServerLevel sl = (ServerLevel) level;
        ServerPlayer p = be.ritualist == null ? null : sl.getServer().getPlayerList().getPlayer(be.ritualist);
        if (p == null || !p.isAlive() || p.level() != level || p.distanceToSqr(Vec3.atCenterOf(pos)) > 12 * 12 || be.pending == null) {
            be.abortRitual(true);
            return;
        }
        int t = be.ritual++;
        be.ritualTick(sl, p, t);
        if (be.ritual >= RITUAL_TICKS) {
            be.ritual = -1;
            be.pending = null;
            be.ritualist = null;
            be.changed();
        }
    }

    private void ritualTick(ServerLevel sl, ServerPlayer p, int t) {
        Vec3 c = center();
        RandomSource r = sl.random;
        float k = t / (float) SUMMON_TICK;
        for (int i = 0; i < CHANT_TICKS.length; i++) {
            if (t == CHANT_TICKS[i]) {
                Vfx.of(VfxKind.CHANT, c).text("grailwar.chant." + i).a(1).color(0xFFE8F0FF).color2(PRANA).life(i == CHANT_TICKS.length - 1 ? 44 : 32).range(32).send(sl);
                sl.playSound(null, worldPosition, GWSounds.RUNE.get(), SoundSource.PLAYERS, 0.6f + k * 0.6f, 0.7f + i * 0.08f);
            }
        }
        if (t < SUMMON_TICK) {
            // winds spiral inward with rising density
            if (t % 3 == 0) {
                Vfx.of(VfxKind.GATHER, c.add(0, 0.4, 0)).a(4.5f + k * 2).b(1 + k * 4).color(k > 0.6f ? tint() : CHALK).life(12).variant(Vfx.P_WIND).range(48).send(sl);
            }
            if (t % 4 == 0) {
                double ang = r.nextDouble() * Math.PI * 2;
                FxUtil.particle(sl, GWParticles.RUNE.get().opt(PRANA, 0.16f, 40, -0.004f, 0.96f, FxOptions.GLOWY | FxOptions.FADE_IN),
                        c.x + Math.cos(ang) * 2.4, c.y + 0.1, c.z + Math.sin(ang) * 2.4, 2, 0.1, 0.05, 0.1, 0.02);
            }
            if (t % 20 == 0) sl.playSound(null, worldPosition, GWSounds.WIND_BURST.get(), SoundSource.PLAYERS, 0.3f + k * 0.8f, 0.6f + k * 0.5f);
        }
        if (t >= 60 && t < SUMMON_TICK && t % 8 == 0) {
            // prana arcs from the rim to the centre
            double ang = r.nextDouble() * Math.PI * 2;
            Vec3 from = c.add(Math.cos(ang) * 2.5, 0.2, Math.sin(ang) * 2.5);
            Vec3 to = c.add(0, 1.2 + r.nextDouble(), 0);
            Vfx.of(VfxKind.LIGHTNING, from).dir(to.subtract(from)).a(0.06f).b(0.35f).color(t > 120 ? tint() : PRANA).life(6).variant(1).range(48).send(sl);
            sl.playSound(null, worldPosition, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 0.4f, 1.6f + r.nextFloat() * 0.3f);
        }
        if (t >= 100 && t < SUMMON_TICK && t % 10 == 0) Vfx.shake(sl, c, 0.15f + (t - 100) / 300f, 24, 12);
        if (t == 120) Vfx.of(VfxKind.CIRCLE, c.add(0, 2.4, 0)).a(1.6f).b(6).d(10).colors(tint(), 0xFFFFFFFF).life(SUMMON_TICK - 120 + 8).variant(Vfx.TEX_RUNE).range(64).send(sl);
        if (t == 150) {
            Vfx.of(VfxKind.GATHER, c.add(0, 1.2, 0)).a(7).b(6).color(tint()).life(26).variant(Vfx.P_GLOW).range(64).send(sl);
            Vfx.of(VfxKind.FLARE, c.add(0, 1.2, 0)).a(2.5f).color(tint()).life(26).range(64).send(sl);
            sl.playSound(null, worldPosition, GWSounds.NP_CHARGE.get(), SoundSource.PLAYERS, 1.4f, 0.8f);
        }
        if (t == SUMMON_TICK) summon(sl, p, c);
        if (t > SUMMON_TICK && t % 2 == 0 && t < SUMMON_TICK + 16) {
            FxUtil.particle(sl, GWParticles.EMBER.get().opt(tint(), 0.14f, 50, -0.01f, 0.96f, FxOptions.GLOWY), c.x, c.y + 0.4, c.z, 8, 1.8, 0.3, 1.8, 0.05);
        }
    }

    private void summon(ServerLevel sl, ServerPlayer p, Vec3 c) {
        ServantType type = pending;
        if (type == null) return;
        if (falseRitual) {
            if (p.getData(GWAttachments.MASTER).hasServant()) {
                abortRitual(true);
                return;
            }
            ServantType answering = type;
            if (sl.getServer().getPlayerList().getPlayers().stream()
                    .anyMatch(player -> player.getData(GWAttachments.MASTER).servant() == answering)) {
                type = randomAvailable(p, true);
                if (type == null) {
                    abortRitual(true);
                    return;
                }
                pending = type;
            }
        }
        int col = type.color;
        // lightning from the heavens, the circle overloads
        Vfx.of(VfxKind.LIGHTNING, c.add(0, 40, 0)).dir(new Vec3(0, -40, 0)).a(0.5f).b(3f).color(col).life(14).variant(5).range(192).send(sl);
        Vfx.of(VfxKind.PILLAR, c).a(2.2f).b(40).colors(col, 0xFFFFFFFF).life(36).range(192).send(sl);
        Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.2, 0)).a(14).b(1.2f).color(col).life(26).variant(1).range(128).send(sl);
        Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 1.0, 0)).a(9).b(0.8f).color(0xFFFFFFFF).life(18).range(128).send(sl);
        Vfx.of(VfxKind.CIRCLE, c.add(0, 0.1, 0)).a(5f).b(8).c(0.0f).d(2).colors(col, 0xFFFFFFFF).life(50).variant(Vfx.TEX_SUMMON).range(96).send(sl);
        Vfx.flash(sl, c, 1f, 40, 0xFFFFFFFF, 26);
        Vfx.shake(sl, c, 1.2f, 40, 24);
        Vfx.burst(sl, c.add(0, 1, 0), Vfx.P_SPARK, 90, 0.7f, 0.22f, col, 36);
        Vfx.burst(sl, c.add(0, 0.5, 0), Vfx.P_SMOKE, 40, 0.35f, 1.6f, 0xFFB8C0D0, 60);
        Vfx.burst(sl, c.add(0, 1.5, 0), Vfx.P_RUNE, 40, 0.25f, 0.2f, 0xFFFFFFFF, 50);
        sl.playSound(null, worldPosition, GWSounds.THUNDER.get(), SoundSource.PLAYERS, 3f, 0.9f);
        sl.playSound(null, worldPosition, GWSounds.SUMMON_BURST.get(), SoundSource.PLAYERS, 2f, 1f);
        sl.playSound(null, worldPosition, GWSounds.HOLY_CHOIR.get(), SoundSource.PLAYERS, 1.2f, 1f);
        if (falseRitual) {
            Vfx.of(VfxKind.SCREEN_CRACK, c.add(0, 1.2, 0)).b(10).color(FALSE_RED).life(20).range(48).send(sl);
            Vfx.of(VfxKind.SHOCKWAVE, c.add(0, 0.4, 0)).a(11).b(0.8f).color(FALSE_GOLD).life(22).range(128).send(sl);
            Vfx.burst(sl, c.add(0, 1.2, 0), Vfx.P_SHARD, 50, 0.6f, 0.2f, FALSE_GOLD, 36);
            sl.playSound(null, worldPosition, GWSounds.SHATTER.get(), SoundSource.PLAYERS, 1.6f, 0.7f);
        }
        catalyst = ItemStack.EMPTY;
        MasterManager.contract(p, type, c.add(0, 0.05, 0), falseRitual);
        falseRitual = false;
        changed();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, SummoningCircleBlockEntity be) {
        be.clientAge++;
        if (be.freshSync) {
            be.freshSync = false;
            be.clientRitual = be.ritual;
        } else if (be.clientRitual >= 0 && ++be.clientRitual >= RITUAL_TICKS) {
            be.clientRitual = -1;
        }
        RandomSource r = level.random;
        Vec3 c = Vec3.atBottomCenterOf(pos);
        if (r.nextInt(be.clientRitual >= 0 ? 1 : 8) == 0) {
            double ang = r.nextDouble() * Math.PI * 2, rad = 0.4 + r.nextDouble() * 1.2;
            level.addParticle(GWParticles.GLOW.get().opt(CHALK & 0x80FFFFFF | 0x80000000, 0.12f, 30, -0.003f, 0.97f, FxOptions.GLOWY | FxOptions.FADE_IN),
                    c.x + Math.cos(ang) * rad, c.y + 0.08, c.z + Math.sin(ang) * rad, 0, 0.004, 0);
        }
        if (!be.catalyst.isEmpty() && r.nextInt(4) == 0) {
            level.addParticle(GWParticles.SPARK.get().opt(0xFFFFE7A0, 0.06f, 20, -0.002f, 0.95f, FxOptions.GLOWY), c.x + (r.nextDouble() - 0.5) * 0.5,
                    c.y + 1.0 + (r.nextDouble() - 0.5) * 0.4, c.z + (r.nextDouble() - 0.5) * 0.5, 0, 0.01, 0);
        }
    }

    // =================================================================== persistence & sync
    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.saveAdditional(tag, reg);
        if (!catalyst.isEmpty()) tag.put("Catalyst", catalyst.save(reg));
        if (falseRitual) tag.putBoolean("False", true);
        tag.putInt("Ritual", ritual);
        if (pending != null) tag.putString("Pending", pending.id);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider reg) {
        super.loadAdditional(tag, reg);
        catalyst = tag.contains("Catalyst") ? ItemStack.parseOptional(reg, tag.getCompound("Catalyst")) : ItemStack.EMPTY;
        ritual = tag.contains("Ritual") ? tag.getInt("Ritual") : -1;
        pending = tag.contains("Pending") ? ServantType.byId(tag.getString("Pending")) : null;
        falseRitual = tag.getBoolean("False");
        freshSync = true;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // a ritual interrupted by unloading never resumes
        if (level != null && !level.isClientSide && ritual >= 0) {
            ritual = -1;
            pending = null;
            ritualist = null;
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider reg) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, reg);
        return tag;
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
