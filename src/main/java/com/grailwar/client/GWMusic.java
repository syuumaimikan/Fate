package com.grailwar.client;

import com.grailwar.GWConfig;
import com.grailwar.GrailWar;
import com.grailwar.block.SummoningCircleBlockEntity;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.registry.GWSounds;
import com.grailwar.world.MusicZones;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The original score. Chooses a track from what is happening around the player and crossfades between them,
 * holding back the vanilla music while one of ours is playing. Plays on the Music channel, so it follows that slider.
 *
 * <ul>
 *   <li>Ritual: a summoning circle close by with a catalyst laid on it, or its ritual underway, and for a while after.</li>
 *   <li>Battle: a servant within 40 blocks in the middle of an attack, skill or Noble Phantasm; holds for 12 s after the last.</li>
 *   <li>Carnival: inside the Misaki amusement park (the server tells us, see {@link MusicZones}).</li>
 *   <li>Night: night-time while a Holy Grail War is being prepared or fought.</li>
 * </ul>
 */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class GWMusic {
    public enum Track {
        NONE(null, 0), NIGHT(GWSounds.MUSIC_NIGHT, 0.85f), CARNIVAL(GWSounds.MUSIC_CARNIVAL, 0.8f),
        BATTLE(GWSounds.MUSIC_BATTLE, 0.9f), RITUAL(GWSounds.MUSIC_RITUAL, 0.9f);

        @Nullable final java.util.function.Supplier<SoundEvent> event;
        final float level;

        Track(@Nullable java.util.function.Supplier<SoundEvent> event, float level) {
            this.event = event;
            this.level = level;
        }
    }

    private static final int BATTLE_HOLD = 240, RITUAL_HOLD = 600;
    private static int zone = MusicZones.NONE;
    private static int battleHold, ritualHold;
    private static Track candidate = Track.NONE, want = Track.NONE;
    private static int candidateAge;
    /** After our music ends, vanilla's waits this long before it may start again, as it pauses between its own songs. */
    private static final int HANDBACK_QUIET = 600;
    private static int quiet;
    @Nullable private static Score playing;
    private static final List<Score> fading = new ArrayList<>();

    public static void setZone(int z) {
        zone = z;
    }

    /** The track the director wants right now (for tests and the debug overlay). */
    public static Track current() {
        return want;
    }

    /** Whether our track is actually sounding (false with no audio device, or between tracks). */
    public static boolean isPlaying() {
        return playing != null && Minecraft.getInstance().getSoundManager().isActive(playing);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !GWConfig.ORIGINAL_SCORE.get()) {
            if (playing != null || !fading.isEmpty()) stopAll(mc);
            want = candidate = Track.NONE;
            quiet = 0;
            return;
        }
        Track t = situation(mc, mc.player);
        if (t != candidate) {
            candidate = t;
            candidateAge = 0;
        } else {
            candidateAge++;
        }
        // a new situation must hold for a second before the score turns, so a boundary does not make it flicker;
        // a fight cuts in at once
        if (candidate != want && (candidateAge >= 20 || candidate == Track.BATTLE)) want = candidate;

        Track now = playing == null ? Track.NONE : playing.track;
        // the sound engine drops sounds on /stopsound or a resource reload: start the track again
        if (playing != null && playing.age > 40 && !mc.getSoundManager().isActive(playing)) {
            playing = null;
            now = Track.NONE;
        }
        if (now != want) {
            if (playing != null) {
                playing.fadeOut(want == Track.BATTLE ? 25 : 70);
                fading.add(playing);
                playing = null;
            }
            if (want != Track.NONE) {
                playing = new Score(want, want == Track.BATTLE ? 15 : 60);
                mc.getSoundManager().play(playing);
            }
        }
        fading.removeIf(Score::isStopped);
        if (playing != null || !fading.isEmpty()) quiet = HANDBACK_QUIET;
        else if (quiet > 0) quiet--;
    }

    /** While one of our tracks plays or fades, and for a while after, the vanilla music stays silent. */
    @SubscribeEvent
    public static void select(SelectMusicEvent e) {
        if (Minecraft.getInstance().level != null && (playing != null || !fading.isEmpty() || quiet > 0)) e.setMusic(null);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        stopAll(Minecraft.getInstance());
        zone = MusicZones.NONE;
        battleHold = ritualHold = quiet = 0;
        want = candidate = Track.NONE;
    }

    private static void stopAll(Minecraft mc) {
        if (playing != null) mc.getSoundManager().stop(playing);
        for (Score s : fading) mc.getSoundManager().stop(s);
        playing = null;
        fading.clear();
    }

    // ------------------------------------------------------------------ what is happening

    private static Track situation(Minecraft mc, LocalPlayer p) {
        if (p.tickCount % 10 == 0 && ritualNear(mc, p)) ritualHold = RITUAL_HOLD;
        else if (ritualHold > 0) ritualHold--;
        if (ritualHold > 0) return Track.RITUAL;

        if (fightNear(mc, p)) battleHold = BATTLE_HOLD;
        else if (battleHold > 0) battleHold--;
        if (battleHold > 0) return Track.BATTLE;

        if (zone == MusicZones.AMUSEMENT_PARK) return Track.CARNIVAL;

        long time = mc.level.getDayTime() % 24000L;
        boolean night = time >= 12800 && time <= 23200;
        WarClientState.Phase phase = WarClientState.getPhase();
        if (night && (phase == WarClientState.Phase.PREPARATION || phase == WarClientState.Phase.WAR)) return Track.NIGHT;
        return Track.NONE;
    }

    private static boolean fightNear(Minecraft mc, LocalPlayer p) {
        for (ServantEntity s : mc.level.getEntitiesOfClass(ServantEntity.class, p.getBoundingBox().inflate(40))) {
            if (!s.isAlive()) continue;
            String act = s.clientActionName();
            if (!act.isEmpty() && !act.equals("summon")) return true;
            // someone else's servant taking hits close by: a fight, even between swings
            if (s.hurtTime > 0 && !p.getUUID().equals(s.getOwnerUUID()) && s.distanceToSqr(p) < 24 * 24) return true;
        }
        return false;
    }

    private static boolean ritualNear(Minecraft mc, LocalPlayer p) {
        int cx = p.chunkPosition().x, cz = p.chunkPosition().z;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx + dx, cz + dz, false);
                if (chunk == null) continue;
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof SummoningCircleBlockEntity c && (c.isRitualActive() || !c.catalyst().isEmpty())
                            && be.getBlockPos().distToCenterSqr(p.position()) < 14 * 14) return true;
                }
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ the playing track

    /** A looping, streamed track whose volume follows a fade envelope (equal-power curve). */
    static final class Score extends AbstractTickableSoundInstance {
        final Track track;
        private float level;
        private float step;
        private boolean out;
        int age;

        Score(Track track, int fadeInTicks) {
            super(track.event.get(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.track = track;
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.step = 1f / Math.max(1, fadeInTicks);
            this.volume = 0.0001f;
        }

        void fadeOut(int ticks) {
            out = true;
            step = Math.max(level, 0.01f) / Math.max(1, ticks);
        }

        @Override
        public void tick() {
            age++;
            level = out ? level - step : Math.min(1f, level + step);
            if (out && level <= 0) {
                stop();
                return;
            }
            float s = (float) Math.sin(level * Math.PI / 2);
            volume = Math.max(0.0001f, s * track.level);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    private GWMusic() {}
}
