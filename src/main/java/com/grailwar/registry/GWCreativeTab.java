package com.grailwar.registry;

import com.grailwar.GrailWar;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GWCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GrailWar.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.grailwar"))
            .icon(() -> new ItemStack(GWItems.HOLY_GRAIL.get()))
            .displayItems((params, out) -> {
                out.accept(GWItems.MERCURY_CHALK.get());
                out.accept(GWItems.GRIMOIRE.get());
                out.accept(GWItems.SEAL_INK.get());
                out.accept(GWItems.CATALYST_ARTHUR.get());
                out.accept(GWItems.CATALYST_CU.get());
                out.accept(GWItems.CATALYST_GIL.get());
                out.accept(GWItems.CATALYST_MEDUSA.get());
                out.accept(GWItems.CATALYST_MEDEA.get());
                out.accept(GWItems.CATALYST_KOJIRO.get());
                out.accept(GWItems.CATALYST_HERACLES.get());
                out.accept(GWItems.CATALYST_ENKIDU.get());
                out.accept(GWItems.CATALYST_RICHARD.get());
                out.accept(GWItems.CATALYST_ALCIDES.get());
                out.accept(GWItems.CATALYST_HIPPOLYTA.get());
                out.accept(GWItems.CATALYST_DUMAS.get());
                out.accept(GWItems.CATALYST_ASSASSIN_ALAMUT.get());
                out.accept(GWItems.CATALYST_JACK.get());
                out.accept(GWItems.CATALYST_PALE_RIDER.get());
                out.accept(GWItems.CATALYST_LORD_LOGRES.get());
                out.accept(GWItems.CATALYST_KAWAKAMI_GENSAI.get());
                out.accept(GWItems.CATALYST_LILITH.get());
                out.accept(GWItems.CATALYST_METATRON_JEANNE.get());
                out.accept(GWItems.CATALYST_U_OLGA_MARIE.get());
                out.accept(GWItems.CATALYST_NEMO_NOAH.get());
                out.accept(GWItems.CATALYST_OBERON.get());
                out.accept(GWItems.CATALYST_CASTORIA.get());
                out.accept(GWItems.CATALYST_MORGAN.get());
                out.accept(GWItems.AZOTH_SWORD.get());
                out.accept(GWItems.BLACK_KEY.get());
                out.accept(GWItems.KANSHOU_BAKUYA.get());
                out.accept(GWItems.NANAYA_KNIFE.get());
                out.accept(GWItems.TIGER_SHINAI.get());
                out.accept(GWItems.JEWEL_SWORD.get());
                out.accept(GWItems.CONTENDER.get());
                out.accept(GWItems.CONTENDER_ROUND.get());
                out.accept(GWItems.CALICO.get());
                out.accept(GWItems.PARABELLUM_ROUNDS.get());
                out.accept(GWItems.MAPO_TOFU.get());
                out.accept(GWItems.EMIYA_BENTO.get());
                out.accept(GWItems.CIEL_CURRY.get());
                out.accept(GWItems.KOHAKU_MEDICINE.get());
                out.accept(GWItems.KINGS_WINE.get());
                out.accept(GWItems.HAMBURGER.get());
                out.accept(GWItems.OBANYAKI.get());
                out.accept(GWItems.ICE_CREAM.get());
                out.accept(GWItems.BLACK_TEA.get());
                out.accept(GWItems.HISUI_COOKING.get());
                out.accept(GWItems.MYSTIC_EYE_KILLER.get());
                out.accept(GWItems.SPIRIT_ORIGIN.get());
                out.accept(GWItems.GRAIL_FRAGMENT.get());
                out.accept(GWItems.COUNTERFEIT_SHARD.get());
                out.accept(GWItems.HOLY_GRAIL.get());
                out.accept(GWItems.LEYLINE_ANCHOR.get());
                out.accept(GWItems.PARK_MARKER.get());
                out.accept(GWItems.MIRROR_MARKER.get());
                out.accept(GWItems.WORKSHOP_MARKER.get());
                out.accept(GWItems.SNOWFIELD_MARKER.get());
                GWItems.SPAWN_EGGS.values().forEach(e -> out.accept(e.get()));
            })
            .build());

    private GWCreativeTab() {}
}
