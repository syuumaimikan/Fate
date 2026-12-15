package com.grailwar.event;

import com.grailwar.core.ServantType;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.master.MasterData;
import com.grailwar.master.MasterManager;
import com.grailwar.registry.GWItems;
import com.grailwar.war.GrailWarManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;

/** /grailwar — status for everyone, testing tools for operators. */
public final class GWCommands {
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("grailwar")
                .then(Commands.literal("status").executes(GWCommands::status))
                .then(Commands.literal("release").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MasterManager.releaseContract(p);
                    return 1;
                }))
                .then(Commands.literal("servants").executes(GWCommands::servants))
                .then(Commands.literal("bloodline")
                        .executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            MasterData md = MasterManager.data(p);
                            if (!md.born()) com.grailwar.magus.MagusManager.birth(p, null, false);
                            com.grailwar.magus.MagusManager.announce(p, md);
                            return 1;
                        })
                        .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                                .then(Commands.argument("house", StringArgumentType.word())
                                        .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                                java.util.Arrays.stream(com.grailwar.magus.Bloodline.values()).map(l -> l.id), b))
                                        .executes(c -> {
                                            ServerPlayer p = c.getSource().getPlayerOrException();
                                            var line = com.grailwar.magus.Bloodline.byId(StringArgumentType.getString(c, "house"));
                                            if (line == null) return 0;
                                            com.grailwar.magus.MagusManager.birth(p, line, true);
                                            return 1;
                                        }))))
                .then(Commands.literal("cast")
                        .then(Commands.argument("spell", StringArgumentType.word())
                                .suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(
                                        com.grailwar.magus.MagusManager.known(MasterManager.data(c.getSource().getPlayerOrException()))
                                                .stream().map(sp -> sp.id), b))
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    var sp = com.grailwar.magus.Spell.byId(StringArgumentType.getString(c, "spell"));
                                    return sp != null && com.grailwar.magus.MagusManager.cast(p, sp, p.isShiftKeyDown()) ? 1 : 0;
                                })))
                .then(Commands.literal("switch")
                        .then(Commands.argument("number", IntegerArgumentType.integer(1, MasterData.MAX_CONTRACTS)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            return MasterManager.switchServant(p, IntegerArgumentType.getInteger(c, "number") - 1) ? 1 : 0;
                        })))
                .then(Commands.literal("summon").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("servant", StringArgumentType.word()).suggests(GWCommands::suggestServants)
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    ServantType t = servant(c);
                                    if (t == null) return 0;
                                    MasterManager.contract(p, t, p.position().add(p.getLookAngle().multiply(2, 0, 2)));
                                    return 1;
                                })))
                .then(Commands.literal("rogue").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("servant", StringArgumentType.word()).suggests(GWCommands::suggestServants)
                                .executes(c -> {
                                    ServerPlayer p = c.getSource().getPlayerOrException();
                                    ServantType t = servant(c);
                                    if (t == null) return 0;
                                    return MasterManager.spawnRogueNear(p, t) != null ? 1 : 0;
                                })))
                .then(Commands.literal("seals").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("count", IntegerArgumentType.integer(0, MasterData.MAX_SEALS)).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            MasterData md = MasterManager.data(p);
                            md.setMaster(true);
                            md.setSeals(IntegerArgumentType.getInteger(c, "count"));
                            return 1;
                        })))
                .then(Commands.literal("refill").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    MasterData md = MasterManager.data(p);
                    md.setMana(md.maxMana());
                    md.setRespawnCooldown(0);
                    ServantEntity s = MasterManager.findServant(p);
                    if (s != null) {
                        s.setNp(100);
                        s.setHealth(s.getMaxHealth());
                    }
                    return 1;
                }))
                .then(Commands.literal("grail").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.getInventory().placeItemBackInInventory(new ItemStack(GWItems.HOLY_GRAIL.get()));
                    return 1;
                }))
                // War management commands
                .then(Commands.literal("war").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("start").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            GrailWarManager.get().registerParticipant(p);
                            if (GrailWarManager.get().getPhase() == GrailWarManager.Phase.WAITING) {
                                GrailWarManager.get().startPreparation();
                            }
                            return 1;
                        }))
                        .then(Commands.literal("force_start").executes(c -> {
                            GrailWarManager.get().startWar();
                            return 1;
                        }))
                        .then(Commands.literal("end").executes(c -> {
                            GrailWarManager.get().endWar(null);
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(c -> {
                            GrailWarManager.get().resetWar();
                            return 1;
                        }))
                        .then(Commands.literal("join").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            if (GrailWarManager.get().registerParticipant(p)) {
                                c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.war.joined").withStyle(ChatFormatting.GREEN), false);
                            } else {
                                c.getSource().sendFailure(Component.translatable("grailwar.cmd.war.cannot_join"));
                            }
                            return 1;
                        }))
                        .then(Commands.literal("leave").executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            GrailWarManager.get().unregisterParticipant(p.getUUID());
                            c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.war.left").withStyle(ChatFormatting.GREEN), false);
                            return 1;
                        }))
                        .then(Commands.literal("status").executes(c -> {
                            GrailWarManager w = GrailWarManager.get();
                            c.getSource().sendSuccess(() -> Component.literal("Phase: " + w.getPhase().id + " | Timer: " + w.getPhaseTimer() / 20 + "s | Players: " + w.getParticipantCount())
                                    .withStyle(ChatFormatting.AQUA), false);
                            return 1;
                        })))
                .then(Commands.literal("contract_item").requires(s -> s.hasPermission(2)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    p.getInventory().placeItemBackInInventory(new ItemStack(GWItems.CONTRACT_ITEM.get()));
                    return 1;
                })));
    }

    private static ServantType servant(CommandContext<CommandSourceStack> c) {
        String id = StringArgumentType.getString(c, "servant");
        ServantType t = ServantType.byId(id);
        if (t == null) c.getSource().sendFailure(Component.translatable("grailwar.cmd.unknown_servant", id));
        return t;
    }

    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestServants(
            CommandContext<CommandSourceStack> c, com.mojang.brigadier.suggestion.SuggestionsBuilder b) {
        return SharedSuggestionProvider.suggest(Arrays.stream(ServantType.values()).map(t -> t.id), b);
    }

    private static int status(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        MasterData md = MasterManager.data(p);
        if (!md.isMaster()) {
            c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.not_master").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.status", md.seals(), (int) md.mana(), (int) md.maxMana(),
                md.servant() != null ? md.servant().trueName() : Component.literal("-"), md.bondLevel()).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    /** Lists the active Servant and every Servant waiting in reserve, numbered for /grailwar switch. */
    private static int servants(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        MasterData md = MasterManager.data(p);
        if (md.servant() == null && md.reserve().isEmpty()) {
            c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.no_servants").withStyle(ChatFormatting.GRAY), false);
            return 0;
        }
        if (md.servant() != null) {
            ServantType t = md.servant();
            c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.servants.active", t.servantClass.displayName(), t.trueName())
                    .withStyle(ChatFormatting.GOLD), false);
        }
        for (int i = 0; i < md.reserve().size(); i++) {
            MasterData.Reserve r = md.reserve().get(i);
            int n = i + 1;
            c.getSource().sendSuccess(() -> Component.translatable("grailwar.cmd.servants.waiting", n, r.type().servantClass.displayName(), r.type().trueName())
                    .withStyle(ChatFormatting.YELLOW), false);
        }
        return 1;
    }

    private GWCommands() {}
}
