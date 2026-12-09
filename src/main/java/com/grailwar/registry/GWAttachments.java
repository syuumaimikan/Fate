package com.grailwar.registry;

import com.grailwar.GrailWar;
import com.grailwar.master.MasterData;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class GWAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GrailWar.MODID);

    public static final Supplier<AttachmentType<MasterData>> MASTER = ATTACHMENTS.register("master",
            () -> AttachmentType.serializable(MasterData::new).copyOnDeath().build());

    private GWAttachments() {}
}
