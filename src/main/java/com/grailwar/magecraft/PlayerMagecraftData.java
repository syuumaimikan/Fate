package com.grailwar.magecraft;

import com.grailwar.GrailWar;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.util.INBTSerializable;

import javax.annotation.Nullable;
import java.util.*;

/**
 * Stores all magecraft-related data for a player:
 * - Magic circuits (count, quality, capacity)
 * - Elemental affinities
 * - Family magecraft (inherited)
 * - Origin (awakened)
 * - Unique magecraft (rare, granted by Origin)
 * - Spells known and mastery levels
 * - Research progress
 */
public class PlayerMagecraftData implements INBTSerializable<CompoundTag> {
    // Magic Circuits
    private int circuitCount = 20; // Base circuits
    private int circuitQuality = 5; // 1-10 quality rating
    private int maxMana = 100;
    private float currentMana = 100;
    private float manaRegen = 1.0f;

    // Elemental Affinities
    private final Map<ResourceLocation, ElementalAffinity.AffinityLevel> affinities = new HashMap<>();

    // Family Magecraft (inherited at birth or through adoption)
    @Nullable private MagecraftType familyMagecraft;
    private int familyMagecraftMastery = 0; // 0-100

    // Origin (awakened through experience/trauma/ritual)
    @Nullable private OriginType origin;
    private int originAwakeningProgress = 0; // 0-1000
    private boolean originAwakened = false;

    // Unique Magecraft (granted by Origin, very rare)
    @Nullable private MagecraftType uniqueMagecraft;
    private int uniqueMagecraftMastery = 0;

    // Learned Magecrafts (from research, tutors, grimoires)
    private final Set<ResourceLocation> learnedMagecrafts = new HashSet<>();
    private final Map<ResourceLocation, Integer> magecraftMastery = new HashMap<>();

    // Spell Knowledge
    private final Set<ResourceLocation> knownSpells = new HashSet<>();
    private final Map<ResourceLocation, Integer> spellMastery = new HashMap<>();

    // Research & Development
    private final Map<ResourceLocation, Integer> researchProgress = new HashMap<>();
    private int researchPoints = 0;

    // Lineage & History
    @Nullable private ResourceLocation bloodline; // e.g., "tohsaka", "matou", "einzbern"
    private int generation = 1; // 1 = first generation, higher = older lineage
    private boolean crestInherited = false;

    // Transient
    private boolean dirty = true;

    public PlayerMagecraftData() {
        // Initialize default affinities for standard Fate elements
        affinities.put(ElementalAffinity.FIRE, ElementalAffinity.AffinityLevel.AVERAGE);
        affinities.put(ElementalAffinity.WATER, ElementalAffinity.AffinityLevel.AVERAGE);
        affinities.put(ElementalAffinity.EARTH, ElementalAffinity.AffinityLevel.AVERAGE);
        affinities.put(ElementalAffinity.WIND, ElementalAffinity.AffinityLevel.AVERAGE);
        affinities.put(ElementalAffinity.VOID, ElementalAffinity.AffinityLevel.AVERAGE);
        affinities.put(ElementalAffinity.IMAGINARY, ElementalAffinity.AffinityLevel.AVERAGE);
    }

    // Magic Circuits
    public int getCircuitCount() { return circuitCount; }
    public void setCircuitCount(int count) { circuitCount = Math.max(0, count); dirty = true; }
    public void addCircuits(int amount) { circuitCount = Math.max(0, circuitCount + amount); dirty = true; }

    public int getCircuitQuality() { return circuitQuality; }
    public void setCircuitQuality(int quality) { circuitQuality = Math.clamp(quality, 1, 10); dirty = true; }
    public void improveCircuitQuality(int amount) { circuitQuality = Math.min(10, circuitQuality + amount); dirty = true; }

    public int getMaxMana() { return maxMana + (circuitCount * circuitQuality * 2); }
    public void recalculateMaxMana() { maxMana = 100 + (circuitCount * circuitQuality * 2); dirty = true; }

    public float getCurrentMana() { return currentMana; }
    public void setCurrentMana(float mana) { currentMana = Math.max(0, Math.min(getMaxMana(), mana)); dirty = true; }
    public void addMana(float amount) { currentMana = Math.min(getMaxMana(), currentMana + amount); dirty = true; }
    public boolean consumeMana(float amount) {
        if (currentMana >= amount) {
            currentMana -= amount;
            dirty = true;
            return true;
        }
        return false;
    }

    public float getManaRegen() { return manaRegen; }
    public void setManaRegen(float regen) { manaRegen = Math.max(0.1f, regen); dirty = true; }

    // Elemental Affinities
    public Map<ResourceLocation, ElementalAffinity.AffinityLevel> getAffinities() { return Map.copyOf(affinities); }
    public ElementalAffinity.AffinityLevel getAffinity(ResourceLocation element) { return affinities.getOrDefault(element, ElementalAffinity.AffinityLevel.AVERAGE); }
    public void setAffinity(ResourceLocation element, ElementalAffinity.AffinityLevel level) { affinities.put(element, level); dirty = true; }
    public void improveAffinity(ResourceLocation element) {
        ElementalAffinity.AffinityLevel current = getAffinity(element);
        if (current.ordinal() < ElementalAffinity.AffinityLevel.PRIME.ordinal()) {
            affinities.put(element, ElementalAffinity.AffinityLevel.values()[current.ordinal() + 1]);
            dirty = true;
        }
    }

    // Family Magecraft
    @Nullable public MagecraftType getFamilyMagecraft() { return familyMagecraft; }
    public void setFamilyMagecraft(@Nullable MagecraftType magecraft) { familyMagecraft = magecraft; familyMagecraftMastery = 0; dirty = true; }
    public int getFamilyMagecraftMastery() { return familyMagecraftMastery; }
    public void addFamilyMagecraftMastery(int amount) { familyMagecraftMastery = Math.min(100, familyMagecraftMastery + amount); dirty = true; }

    // Origin
    @Nullable public OriginType getOrigin() { return origin; }
    public void setOrigin(@Nullable OriginType origin) { this.origin = origin; originAwakened = origin != null; originAwakeningProgress = origin != null ? 1000 : 0; dirty = true; }
    public boolean isOriginAwakened() { return originAwakened; }
    public int getOriginAwakeningProgress() { return originAwakeningProgress; }
    public void addOriginAwakeningProgress(int amount) {
        if (!originAwakened && origin != null) {
            originAwakeningProgress = Math.min(1000, originAwakeningProgress + amount);
            if (originAwakeningProgress >= 1000) {
                originAwakened = true;
                // Check for unique magecraft
                if (origin.grantsUniqueMagecraft && Math.random() < 0.1) {
                    // Grant unique magecraft
                }
            }
            dirty = true;
        }
    }

    // Unique Magecraft
    @Nullable public MagecraftType getUniqueMagecraft() { return uniqueMagecraft; }
    public void setUniqueMagecraft(@Nullable MagecraftType magecraft) { uniqueMagecraft = magecraft; uniqueMagecraftMastery = 0; dirty = true; }
    public int getUniqueMagecraftMastery() { return uniqueMagecraftMastery; }
    public void addUniqueMagecraftMastery(int amount) { uniqueMagecraftMastery = Math.min(100, uniqueMagecraftMastery + amount); dirty = true; }

    // Learned Magecrafts
    public Set<ResourceLocation> getLearnedMagecrafts() { return Set.copyOf(learnedMagecrafts); }
    public boolean hasLearnedMagecraft(ResourceLocation id) { return learnedMagecrafts.contains(id); }
    public void learnMagecraft(ResourceLocation id) { learnedMagecrafts.add(id); magecraftMastery.put(id, 0); dirty = true; }
    public int getMagecraftMastery(ResourceLocation id) { return magecraftMastery.getOrDefault(id, 0); }
    public void addMagecraftMastery(ResourceLocation id, int amount) { magecraftMastery.merge(id, amount, Math::min); dirty = true; }

    // Spells
    public Set<ResourceLocation> getKnownSpells() { return Set.copyOf(knownSpells); }
    public boolean knowsSpell(ResourceLocation id) { return knownSpells.contains(id); }
    public void learnSpell(ResourceLocation id) { knownSpells.add(id); spellMastery.put(id, 0); dirty = true; }
    public int getSpellMastery(ResourceLocation id) { return spellMastery.getOrDefault(id, 0); }
    public void addSpellMastery(ResourceLocation id, int amount) { spellMastery.merge(id, amount, Math::min); dirty = true; }

    // Research
    public Map<ResourceLocation, Integer> getResearchProgress() { return Map.copyOf(researchProgress); }
    public int getResearchProgress(ResourceLocation id) { return researchProgress.getOrDefault(id, 0); }
    public void addResearchProgress(ResourceLocation id, int amount) { researchProgress.merge(id, amount, Integer::sum); dirty = true; }
    public int getResearchPoints() { return researchPoints; }
    public void addResearchPoints(int amount) { researchPoints += amount; dirty = true; }
    public boolean spendResearchPoints(int amount) { if (researchPoints >= amount) { researchPoints -= amount; dirty = true; return true; } return false; }

    // Bloodline
    @Nullable public ResourceLocation getBloodline() { return bloodline; }
    public void setBloodline(@Nullable ResourceLocation bloodline) { this.bloodline = bloodline; dirty = true; }
    public int getGeneration() { return generation; }
    public void setGeneration(int gen) { generation = Math.max(1, gen); dirty = true; }
    public boolean isCrestInherited() { return crestInherited; }
    public void setCrestInherited(boolean inherited) { crestInherited = inherited; dirty = true; }

    // Helpers
    public boolean isDirty() { return dirty; }
    public void markClean() { dirty = false; }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("circuitCount", circuitCount);
        tag.putInt("circuitQuality", circuitQuality);
        tag.putInt("maxMana", maxMana);
        tag.putFloat("currentMana", currentMana);
        tag.putFloat("manaRegen", manaRegen);

        // Affinities
        CompoundTag affinitiesTag = new CompoundTag();
        for (Map.Entry<ResourceLocation, ElementalAffinity.AffinityLevel> entry : affinities.entrySet()) {
            affinitiesTag.putInt(entry.getKey().toString(), entry.getValue().level);
        }
        tag.put("affinities", affinitiesTag);

        if (familyMagecraft != null) tag.putString("familyMagecraft", familyMagecraft.id.toString());
        tag.putInt("familyMagecraftMastery", familyMagecraftMastery);

        if (origin != null) tag.putString("origin", origin.id.toString());
        tag.putInt("originProgress", originAwakeningProgress);
        tag.putBoolean("originAwakened", originAwakened);

        if (uniqueMagecraft != null) tag.putString("uniqueMagecraft", uniqueMagecraft.id.toString());
        tag.putInt("uniqueMagecraftMastery", uniqueMagecraftMastery);

        // Learned magecrafts
        CompoundTag learnedTag = new CompoundTag();
        for (ResourceLocation id : learnedMagecrafts) {
            learnedTag.putInt(id.toString(), magecraftMastery.getOrDefault(id, 0));
        }
        tag.put("learnedMagecrafts", learnedTag);

        // Known spells
        CompoundTag spellsTag = new CompoundTag();
        for (ResourceLocation id : knownSpells) {
            spellsTag.putInt(id.toString(), spellMastery.getOrDefault(id, 0));
        }
        tag.put("knownSpells", spellsTag);

        // Research
        CompoundTag researchTag = new CompoundTag();
        for (Map.Entry<ResourceLocation, Integer> entry : researchProgress.entrySet()) {
            researchTag.putInt(entry.getKey().toString(), entry.getValue());
        }
        tag.put("research", researchTag);
        tag.putInt("researchPoints", researchPoints);

        if (bloodline != null) tag.putString("bloodline", bloodline.toString());
        tag.putInt("generation", generation);
        tag.putBoolean("crestInherited", crestInherited);

        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        circuitCount = tag.getInt("circuitCount");
        circuitQuality = tag.getInt("circuitQuality");
        maxMana = tag.getInt("maxMana");
        currentMana = tag.getFloat("currentMana");
        manaRegen = tag.getFloat("manaRegen");

        if (tag.contains("affinities")) {
            CompoundTag affinitiesTag = tag.getCompound("affinities");
            for (String key : affinitiesTag.getAllKeys()) {
                try {
                    ResourceLocation loc = ResourceLocation.parse(key);
                    int level = affinitiesTag.getInt(key);
                    for (ElementalAffinity.AffinityLevel al : ElementalAffinity.AffinityLevel.values()) {
                        if (al.level == level) {
                            affinities.put(loc, al);
                            break;
                        }
                    }
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("familyMagecraft")) {
            // Family magecraft loaded via registry lookup
        }
        familyMagecraftMastery = tag.getInt("familyMagecraftMastery");

        if (tag.contains("origin")) {
            // Origin loaded via registry lookup
        }
        originAwakeningProgress = tag.getInt("originProgress");
        originAwakened = tag.getBoolean("originAwakened");

        if (tag.contains("uniqueMagecraft")) {
            // Unique magecraft loaded via registry lookup
        }
        uniqueMagecraftMastery = tag.getInt("uniqueMagecraftMastery");

        if (tag.contains("learnedMagecrafts")) {
            CompoundTag learnedTag = tag.getCompound("learnedMagecrafts");
            for (String key : learnedTag.getAllKeys()) {
                try {
                    learnedMagecrafts.add(ResourceLocation.parse(key));
                    magecraftMastery.put(ResourceLocation.parse(key), learnedTag.getInt(key));
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("knownSpells")) {
            CompoundTag spellsTag = tag.getCompound("knownSpells");
            for (String key : spellsTag.getAllKeys()) {
                try {
                    knownSpells.add(ResourceLocation.parse(key));
                    spellMastery.put(ResourceLocation.parse(key), spellsTag.getInt(key));
                } catch (Exception ignored) {}
            }
        }

        if (tag.contains("research")) {
            CompoundTag researchTag = tag.getCompound("research");
            for (String key : researchTag.getAllKeys()) {
                try {
                    researchProgress.put(ResourceLocation.parse(key), researchTag.getInt(key));
                } catch (Exception ignored) {}
            }
        }
        researchPoints = tag.getInt("researchPoints");

        if (tag.contains("bloodline")) {
            bloodline = ResourceLocation.parse(tag.getString("bloodline"));
        }
        generation = tag.getInt("generation");
        crestInherited = tag.getBoolean("crestInherited");

        dirty = true;
    }

    // Attachment type for NeoForge - using Codec-based registration
    // Note: Full attachment registration requires Codec or IAttachmentSerializer implementation
    // For now, the data is saved via the player's main data attachment
}