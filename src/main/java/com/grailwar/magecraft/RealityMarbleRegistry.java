package com.grailwar.magecraft;

import com.grailwar.GrailWar;
import com.grailwar.magecraft.realitymarbles.GardenOfAvalon;
import com.grailwar.magecraft.realitymarbles.HangingGardens;
import com.grailwar.magecraft.realitymarbles.IonioiHetairoi;
import com.grailwar.magecraft.realitymarbles.UnlimitedBladeWorks;
import net.minecraft.resources.ResourceLocation;

/**
 * Reality Marble Registry - Registration and initialization.
 * Note: Reality Marbles are registered via Data Packs (JSON files)
 * in data/grailwar/reality_marbles/
 */
public class RealityMarbleRegistry {
    // Reality Marbles are registered via Data Packs (JSON files)
    // in data/grailwar/reality_marbles/
    // These are just references for code access

    public static void init() {
        // Initialize reality marble system
    }

    // Static references for code access (actual registration via Data Packs)
    public static final UnlimitedBladeWorks UNLIMITED_BLADE_WORKS = new UnlimitedBladeWorks();
    public static final IonioiHetairoi IONIOI_HETAIROI = new IonioiHetairoi();
    public static final GardenOfAvalon GARDEN_OF_AVALON = new GardenOfAvalon();
    public static final HangingGardens HANGING_GARDENS = new HangingGardens();

    // Additional Reality Marbles (to be implemented)
    // NAMeless_FOREST (Tsubaki) - already implemented as Tsubaki's NP
    // RHONGOMYNIAD (Artoria's Lance) - future
    // RUIN_OF_THE_WORLD (Gilgamesh's true form) - future
}