package com.grailwar.master;

import com.grailwar.core.ServantType;
import com.grailwar.core.Stance;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Per-player Master state: magic circuits (mana), Command Seals and the servant contract. */
public class MasterData implements INBTSerializable<CompoundTag> {
    public static final int MAX_SEALS = 3;

    private boolean master;
    private int seals;
    private int sealRegen;
    private float mana = 100;
    private float bonusMana;
    @Nullable private ServantType servant;
    @Nullable private UUID servantUuid;
    private CompoundTag snapshot = new CompoundTag();
    /** True while the servant is in spirit form (not materialized as an entity). */
    private boolean spirit = true;
    private boolean restoreOnLogin;
    private int respawnCooldown;
    private Stance stance = Stance.GUARD;
    private int bond;
    private boolean incarnated;
    private int wishes;
    private int warsWon;
    /** Servants still under contract but waiting in spirit form while another one is active, oldest first. */
    private final List<Reserve> reserve = new ArrayList<>();
    /** Client copy of the reserve: only who is waiting. */
    public List<ServantType> clientReserve = List.of();

    // ---------------------------------------------------------- client display cache (synced, not saved)
    public float clientServantHp, clientServantMaxHp, clientServantNp;
    public int clientServantEntity = -1;
    public int clientNpCooldown;
    /** Client: per active skill, cooldown left / full cooldown / grimoire index, as of {@link #clientSyncTick}. */
    public int[] clientSkillCd = new int[0], clientSkillMax = new int[0], clientSkillLang = new int[0];
    public int clientDashCd, clientCombo, clientComboLen;
    public long clientSyncTick;

    // ---------------------------------------------------------- transient server state
    public int missingTicks;
    public int syncTimer;
    public boolean dirty = true;
    public int sealFlash; // client animation

    public boolean isMaster() {
        return master;
    }

    public void setMaster(boolean m) {
        master = m;
        dirty = true;
    }

    public int seals() {
        return seals;
    }

    public void setSeals(int s) {
        seals = Mth.clamp(s, 0, MAX_SEALS);
        dirty = true;
    }

    public float mana() {
        return mana;
    }

    public float maxMana() {
        return 100 + bonusMana + (incarnated ? 0 : 0);
    }

    public void setMana(float m) {
        float nm = Mth.clamp(m, 0, maxMana());
        if (Math.abs(nm - mana) > 0.001f) {
            mana = nm;
            dirty = true;
        }
    }

    public boolean consumeMana(float amount) {
        if (mana < amount) return false;
        setMana(mana - amount);
        return true;
    }

    public void addBonusMana(float b) {
        bonusMana += b;
        dirty = true;
    }

    public float bonusMana() {
        return bonusMana;
    }

    @Nullable
    public ServantType servant() {
        return servant;
    }

    public boolean hasServant() {
        return servant != null;
    }

    public void bind(ServantType type) {
        servant = type;
        master = true;
        spirit = false;
        snapshot = new CompoundTag();
        respawnCooldown = 0;
        bond = 0;
        incarnated = false;
        dirty = true;
    }

    /** A contracted servant waiting in spirit form, with everything needed to call it back as it was. */
    public record Reserve(ServantType type, CompoundTag snapshot, int bond, boolean incarnated, int respawn) {
        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putString("type", type.id);
            t.put("snapshot", snapshot);
            t.putInt("bond", bond);
            t.putBoolean("incarnated", incarnated);
            t.putInt("respawn", respawn);
            return t;
        }

        @Nullable
        static Reserve load(CompoundTag t) {
            ServantType type = ServantType.byId(t.getString("type"));
            return type == null ? null : new Reserve(type, t.getCompound("snapshot"), t.getInt("bond"), t.getBoolean("incarnated"), t.getInt("respawn"));
        }
    }

    /** Most servants one Master can hold under contract at once, active one included. */
    public static final int MAX_CONTRACTS = 80;

    public List<Reserve> reserve() {
        return reserve;
    }

    public int contractCount() {
        return reserve.size() + (servant != null ? 1 : 0);
    }

    /** True if this type is already bound to this Master, active or waiting. */
    public boolean holds(ServantType type) {
        if (servant == type) return true;
        for (Reserve r : reserve) if (r.type() == type) return true;
        return false;
    }

    /** Sends the active servant (already in spirit form, snapshot saved) to the back of the reserve. */
    public void shelveActive() {
        if (servant == null) return;
        reserve.add(new Reserve(servant, snapshot.copy(), bond, incarnated, respawnCooldown));
        servant = null;
        servantUuid = null;
        snapshot = new CompoundTag();
        spirit = true;
        respawnCooldown = 0;
        bond = 0;
        incarnated = false;
        dirty = true;
    }

    /** Makes reserve entry {@code i} the active servant (in spirit form); the caller shelves the old one first. */
    public boolean activate(int i) {
        if (i < 0 || i >= reserve.size() || servant != null) return false;
        Reserve r = reserve.remove(i);
        servant = r.type();
        servantUuid = null;
        snapshot = r.snapshot();
        spirit = true;
        respawnCooldown = r.respawn();
        bond = r.bond();
        incarnated = r.incarnated();
        master = true;
        dirty = true;
        return true;
    }

    /** Lets a waiting servant's contract lapse. */
    public void dropReserve(int i) {
        if (i >= 0 && i < reserve.size()) {
            reserve.remove(i);
            dirty = true;
        }
    }

    /** Ticks the re-materialization wait of servants in reserve, so one that fell recovers while another fights. */
    public void tickReserve() {
        for (int i = 0; i < reserve.size(); i++) {
            Reserve r = reserve.get(i);
            if (r.respawn() > 0) reserve.set(i, new Reserve(r.type(), r.snapshot(), r.bond(), r.incarnated(), r.respawn() - 1));
        }
    }

    public void releaseContract() {
        servant = null;
        servantUuid = null;
        snapshot = new CompoundTag();
        spirit = true;
        respawnCooldown = 0;
        dirty = true;
    }

    @Nullable
    public UUID servantUuid() {
        return servantUuid;
    }

    public void setServantUuid(@Nullable UUID uuid) {
        servantUuid = uuid;
        dirty = true;
    }

    public CompoundTag snapshot() {
        return snapshot;
    }

    public void setSnapshot(CompoundTag tag) {
        snapshot = tag;
    }

    public boolean isSpirit() {
        return spirit;
    }

    public void setSpirit(boolean s) {
        spirit = s;
        dirty = true;
    }

    public boolean restoreOnLogin() {
        return restoreOnLogin;
    }

    public void setRestoreOnLogin(boolean b) {
        restoreOnLogin = b;
    }

    public int respawnCooldown() {
        return respawnCooldown;
    }

    public void setRespawnCooldown(int t) {
        respawnCooldown = t;
        dirty = true;
    }

    public Stance stance() {
        return stance;
    }

    public void setStance(Stance s) {
        stance = s;
        dirty = true;
    }

    public int bond() {
        return bond;
    }

    public int bondLevel() {
        return Math.min(10, bond / 600);
    }

    public void addBond(int b) {
        int before = bondLevel();
        bond = Math.min(6000, bond + b);
        if (bondLevel() != before) dirty = true;
    }

    public boolean incarnated() {
        return incarnated;
    }

    public void setIncarnated(boolean b) {
        incarnated = b;
        dirty = true;
    }

    public int sealRegen() {
        return sealRegen;
    }

    public void setSealRegen(int t) {
        sealRegen = t;
    }

    public int wishes() {
        return wishes;
    }

    public void addWish() {
        wishes++;
        dirty = true;
    }

    // ---------------------------------------------------------- NBT
    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("master", master);
        t.putInt("seals", seals);
        t.putInt("sealRegen", sealRegen);
        t.putFloat("mana", mana);
        t.putFloat("bonusMana", bonusMana);
        if (servant != null) t.putString("servant", servant.id);
        if (servantUuid != null) t.putUUID("servantUuid", servantUuid);
        t.put("snapshot", snapshot);
        t.putBoolean("spirit", spirit);
        t.putBoolean("restore", restoreOnLogin);
        t.putInt("respawn", respawnCooldown);
        t.putInt("stance", stance.ordinal());
        t.putInt("bond", bond);
        t.putBoolean("incarnated", incarnated);
        t.putInt("wishes", wishes);
        t.putInt("warsWon", warsWon);
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (Reserve r : reserve) list.add(r.save());
        t.put("reserve", list);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag t) {
        master = t.getBoolean("master");
        seals = t.getInt("seals");
        sealRegen = t.getInt("sealRegen");
        mana = t.getFloat("mana");
        bonusMana = t.getFloat("bonusMana");
        servant = t.contains("servant") ? ServantType.byId(t.getString("servant")) : null;
        servantUuid = t.hasUUID("servantUuid") ? t.getUUID("servantUuid") : null;
        snapshot = t.getCompound("snapshot");
        spirit = !t.contains("spirit") || t.getBoolean("spirit");
        restoreOnLogin = t.getBoolean("restore");
        respawnCooldown = t.getInt("respawn");
        stance = Stance.byId(t.getInt("stance"));
        bond = t.getInt("bond");
        incarnated = t.getBoolean("incarnated");
        wishes = t.getInt("wishes");
        warsWon = t.getInt("warsWon");
        reserve.clear();
        for (net.minecraft.nbt.Tag e : t.getList("reserve", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            Reserve r = Reserve.load((CompoundTag) e);
            if (r != null) reserve.add(r);
        }
        dirty = true;
    }

    /** Compact tag used for client sync. */
    public CompoundTag syncTag(float servantHp, float servantMaxHp, float servantNp, int servantEntity, int npCooldown) {
        CompoundTag t = new CompoundTag();
        t.putBoolean("master", master);
        t.putInt("seals", seals);
        t.putFloat("mana", mana);
        t.putFloat("bonusMana", bonusMana);
        if (servant != null) t.putString("servant", servant.id);
        t.putBoolean("spirit", spirit);
        t.putInt("respawn", respawnCooldown);
        t.putInt("stance", stance.ordinal());
        t.putInt("bond", bond);
        t.putBoolean("incarnated", incarnated);
        t.putFloat("hp", servantHp);
        t.putFloat("maxHp", servantMaxHp);
        t.putFloat("np", servantNp);
        t.putInt("entity", servantEntity);
        t.putInt("npCd", npCooldown);
        net.minecraft.nbt.ListTag waiting = new net.minecraft.nbt.ListTag();
        for (Reserve r : reserve) waiting.add(net.minecraft.nbt.StringTag.valueOf(r.type().id));
        t.put("reserve", waiting);
        return t;
    }

    public void readSync(CompoundTag t) {
        int oldSeals = seals;
        master = t.getBoolean("master");
        seals = t.getInt("seals");
        mana = t.getFloat("mana");
        bonusMana = t.getFloat("bonusMana");
        servant = t.contains("servant") ? ServantType.byId(t.getString("servant")) : null;
        spirit = t.getBoolean("spirit");
        respawnCooldown = t.getInt("respawn");
        stance = Stance.byId(t.getInt("stance"));
        bond = t.getInt("bond");
        incarnated = t.getBoolean("incarnated");
        clientServantHp = t.getFloat("hp");
        clientServantMaxHp = t.getFloat("maxHp");
        clientServantNp = t.getFloat("np");
        clientServantEntity = t.getInt("entity");
        clientNpCooldown = t.getInt("npCd");
        List<ServantType> waiting = new ArrayList<>();
        for (net.minecraft.nbt.Tag e : t.getList("reserve", net.minecraft.nbt.Tag.TAG_STRING)) {
            ServantType type = ServantType.byId(e.getAsString());
            if (type != null) waiting.add(type);
        }
        clientReserve = List.copyOf(waiting);
        clientSkillCd = t.getIntArray("skCd");
        clientSkillMax = t.getIntArray("skMax");
        clientSkillLang = t.getIntArray("skLang");
        clientDashCd = t.getInt("dashCd");
        clientCombo = t.getInt("combo");
        clientComboLen = t.getInt("comboLen");
        clientSyncTick = net.minecraft.Util.getMillis() / 50;
        if (oldSeals != seals) sealFlash = 30;
    }
}
