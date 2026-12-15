package com.grailwar.event;

import com.grailwar.GrailWar;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.magecraft.LeylineSites;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWEffects;
import com.grailwar.war.GrailWarManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Game-bus hooks: Master ticking, login persistence, curses, commands, and Holy Grail War. */
@EventBusSubscriber(modid = GrailWar.MODID)
public final class GWEvents {
    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post e) {
        if (e.getEntity() instanceof ServerPlayer sp) MasterManager.tick(sp);
    }

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post e) {
        GrailWarManager.setServerInstance(e.getServer());
        GrailWarManager.get().onServerTick(e);
        for (ServerLevel level : e.getServer().getAllLevels()) {
            GilgameshEnkiduBattleEvent.tick(level);
            MahoyoEncounter.tick(level);
            LeylineSites.get(level).tick(level);
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            MasterData md = MasterManager.data(sp);
            md.dirty = true;
            md.missingTicks = 25;
            GrailWarManager.get().onPlayerJoin(e);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        com.grailwar.magus.MagusManager.forget(e.getEntity());
        if (e.getEntity() instanceof ServerPlayer sp) {
            // step out first, or vanilla would pack the possessed servant into the player file as their mount
            if (sp.getVehicle() instanceof ServantEntity) sp.stopRiding();
            ServantEntity s = MasterManager.findServant(sp);
            if (s != null) {
                MasterManager.data(sp).setSnapshot(s.saveSnapshot());
                s.discard();
            }
            GrailWarManager.get().onPlayerLeave(e);
        }
    }

    @SubscribeEvent
    public static void changeDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) MasterManager.data(sp).missingTicks = 10;
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) MasterManager.data(sp).dirty = true;
    }

    @SubscribeEvent
    public static void entityJoin(EntityJoinLevelEvent e) {
        GrailWarManager.get().onEntityJoin(e);
    }

    @SubscribeEvent
    public static void breakLeyline(BlockEvent.BreakEvent event) {
        if (event.getState().getBlock() instanceof com.grailwar.block.LeylineAnchorBlock
                && event.getLevel() instanceof ServerLevel level && event.getPlayer() instanceof ServerPlayer player
                && !player.hasPermissions(2) && !LeylineSites.get(level).canBreak(level, event.getPos(), player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void livingDeath(LivingDeathEvent e) {
        GrailWarManager.get().onLivingDeath(e);
    }

    @SubscribeEvent
    public static void levelUnload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ServerLevel level) {
            GilgameshEnkiduBattleEvent.stop(level);
            MahoyoEncounter.stop(level);
        }
        if (!e.getLevel().isClientSide()) {
            GrailWarManager.get().save(e.getLevel().getServer());
        }
    }

    @SubscribeEvent
    public static void levelLoad(LevelEvent.Load e) {
        if (!e.getLevel().isClientSide()) {
            GrailWarManager.get().load(e.getLevel().getServer());
        }
    }

    /** Wounds from the cursed spear refuse to close. */
    /** While possessing, the Master has no body of their own: every blow lands on the servant instead. */
    @SubscribeEvent
    public static void possessedDamage(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !(p.getVehicle() instanceof ServantEntity s) || s.possessor() != p) return;
        var src = e.getSource();
        if (src.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD) || src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) return;
        e.setCanceled(true);
        if (src.getEntity() == s || src.getDirectEntity() == s) return;
        if (src.is(net.minecraft.tags.DamageTypeTags.IS_DROWNING) || src.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL)
                || src.is(net.minecraft.world.damagesource.DamageTypes.CRAMMING) || src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return;
        s.hurt(src, e.getAmount());
    }

    @SubscribeEvent
    public static void heal(LivingHealEvent e) {
        if (e.getEntity().hasEffect(GWEffects.THORN_CURSE)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void combatEffects(net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent e) {
        if (e.getEntity().level().isClientSide() || e.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float amount = e.getAmount();
        var vulnerability = e.getEntity().getEffect(GWEffects.DEFENSE_DOWN);
        if (vulnerability != null) amount *= 1.2f + 0.1f * vulnerability.getAmplifier();
        boolean phantasm = e.getSource().is(com.grailwar.registry.GWDamage.NOBLE_PHANTASM)
                || e.getSource().is(com.grailwar.registry.GWDamage.NERO_LAUS)
                || e.getSource().is(com.grailwar.registry.GWDamage.RULE_BREAKER)
                || e.getSource().getEntity() instanceof com.grailwar.entity.servant.ServantEntity s && s.performingNoblePhantasm();
        if (phantasm && e.getSource().getEntity() != e.getEntity()) {
            amount *= com.grailwar.GWConfig.NP_DAMAGE.get().floatValue();
            if (e.getSource().getEntity() instanceof net.minecraft.world.entity.LivingEntity attacker
                    && attacker.hasEffect(GWEffects.NP_POWER_UP)) {
                amount *= 1.3f;
            }
        }
        // a blow struck along the lines of death: it cuts deeper than the blade itself could
        if (e.getSource().getDirectEntity() instanceof ServerPlayer eyes && e.getSource().getEntity() == eyes
                && com.grailwar.magus.MagusManager.eyesOpen(eyes) && e.getEntity() != eyes) {
            amount = amount * 2.5f + 4;
            // the knife that was made for exactly this
            if (com.grailwar.item.MysticWeaponItem.holding(eyes, com.grailwar.item.MysticWeaponItem.Kind.NANAYA_KNIFE)) amount *= 1.4f;
            var t = e.getEntity();
            com.grailwar.vfx.Vfx.of(com.grailwar.vfx.VfxKind.DEATH_LINES, t.position()).a(t.getBbWidth()).b(t.getBbHeight())
                    .life(16).follow(t).send(t.level());
            com.grailwar.vfx.Vfx.impactFrame(t.level(), t.getBoundingBox().getCenter(), com.grailwar.vfx.Vfx.INK_MONO, 2);
        }
        // the Answerer, waiting at a magus's shoulder, strikes before the blow that called it can land
        if (e.getEntity() instanceof ServerPlayer victim && com.grailwar.magus.MagusManager.answer(victim, e.getSource(), amount, phantasm)) {
            e.setCanceled(true);
            return;
        }
        e.setAmount(amount);
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        GWCommands.register(e.getDispatcher());
    }

    private GWEvents() {}
}
