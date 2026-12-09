package com.grailwar.client;

import com.grailwar.net.GWNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Client-side Holy Grail War state for HUD rendering and UI.
 */
public final class WarClientState {
    public enum Phase { WAITING, PREPARATION, WAR, FINISHED }

    private static Phase phase = Phase.WAITING;
    private static int phaseTimer = 0;
    private static int participants = 0;
    private static boolean grailSpawned = false;
    @Nullable private static Vec3 grailPos;
    @Nullable private static UUID winner;
    private static boolean alive = true;
    private static boolean servantAlive = false;
    private static int kills = 0;
    private static int servantDeaths = 0;

    public static void onSync(GWNetwork.WarSync p) {
        phase = Phase.valueOf(p.phase().toUpperCase());
        phaseTimer = p.phaseTimer();
        participants = p.participants();
        grailSpawned = p.grailSpawned();
        if (p.grailPos() != 0) {
            long pos = p.grailPos();
            int x = (int) (pos >> 38);
            int y = (int) ((pos << 26) >> 52);
            int z = (int) ((pos << 38) >> 38);
            grailPos = new Vec3(x + 0.5, y + 1, z + 0.5);
        } else {
            grailPos = null;
        }
        winner = p.winner();
        alive = p.alive();
        servantAlive = p.servantAlive();
        kills = p.kills();
        servantDeaths = p.servantDeaths();
    }

    public static Phase getPhase() { return phase; }
    public static int getPhaseTimer() { return phaseTimer; }
    public static int getParticipants() { return participants; }
    public static boolean isGrailSpawned() { return grailSpawned; }
    @Nullable public static Vec3 getGrailPos() { return grailPos; }
    @Nullable public static UUID getWinner() { return winner; }
    public static boolean isAlive() { return alive; }
    public static boolean isServantAlive() { return servantAlive; }
    public static int getKills() { return kills; }
    public static int getServantDeaths() { return servantDeaths; }

    public static String getPhaseTimerString() {
        int minutes = phaseTimer / 1200;
        int seconds = (phaseTimer % 1200) / 20;
        return String.format("%d:%02d", minutes, seconds);
    }

    public static Component getPhaseDisplay() {
        return switch (phase) {
            case WAITING -> Component.translatable("grailwar.phase.waiting");
            case PREPARATION -> Component.translatable("grailwar.phase.preparation", getPhaseTimerString());
            case WAR -> Component.translatable("grailwar.phase.war", getPhaseTimerString());
            case FINISHED -> Component.translatable("grailwar.phase.finished", winner != null ?
                    Minecraft.getInstance().level.getEntities(EntityTypeTest.forClass(Entity.class), new AABB(Vec3.ZERO, Vec3.ZERO).inflate(10000), e -> e.getUUID().equals(winner)).stream().findFirst().map(e -> e.getDisplayName().getString()).orElse("Unknown") : "Draw");
        };
    }
}
