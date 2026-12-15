package com.grailwar;

import com.grailwar.net.GWNetwork;
import com.grailwar.registry.*;
import com.grailwar.structure.ModStructures;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(GrailWar.MODID)
public class GrailWar {
    public static final String MODID = "grailwar";
    public static final Logger LOG = LoggerFactory.getLogger("GrailWar");

    public GrailWar(IEventBus modBus, ModContainer container) {
        GWBlocks.BLOCKS.register(modBus);
        GWItems.ITEMS.register(modBus);
        GWBlockEntities.BLOCK_ENTITIES.register(modBus);
        GWEntities.ENTITIES.register(modBus);
        GWParticles.PARTICLES.register(modBus);
        GWSounds.SOUNDS.register(modBus);
        GWAttachments.ATTACHMENTS.register(modBus);
        GWEffects.EFFECTS.register(modBus);
        GWCreativeTab.TABS.register(modBus);
        GWLoot.MODIFIERS.register(modBus);
        ModStructures.STRUCTURES.register(modBus);
        ModStructures.PROCESSORS.register(modBus);
        modBus.addListener(GWNetwork::register);
        modBus.addListener(GWEntities::registerAttributes);
        container.registerConfig(ModConfig.Type.SERVER, GWConfig.SERVER_SPEC);
        container.registerConfig(ModConfig.Type.CLIENT, GWConfig.CLIENT_SPEC);
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) com.grailwar.client.GWConfigScreen.register(container);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
