package com.grailwar.client;

import com.grailwar.GrailWar;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.net.GWNetwork;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Set;

/**
 * Client half of possession: while the Master rides inside their servant the mouse and number keys drive the
 * servant's own moves, the camera pulls back behind it, and the Master's body and vanilla bars disappear.
 */
@EventBusSubscriber(modid = GrailWar.MODID, value = Dist.CLIENT)
public final class PossessionClient {
    private static final Set<ResourceLocation> HIDDEN = Set.of(VanillaGuiLayers.HOTBAR, VanillaGuiLayers.PLAYER_HEALTH, VanillaGuiLayers.FOOD_LEVEL,
            VanillaGuiLayers.ARMOR_LEVEL, VanillaGuiLayers.EXPERIENCE_BAR, VanillaGuiLayers.EXPERIENCE_LEVEL, VanillaGuiLayers.SELECTED_ITEM_NAME,
            VanillaGuiLayers.VEHICLE_HEALTH, VanillaGuiLayers.JUMP_METER, VanillaGuiLayers.AIR_LEVEL, VanillaGuiLayers.CROSSHAIR);

    private static boolean wasPossessing;
    @Nullable private static CameraType cameraBefore;
    private static int attackHeld, lockId = -1;

    private PossessionClient() {}

    /** The servant the local player is possessing, or null. */
    @Nullable
    public static ServantEntity possessed() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null ? possessedBy(mc.player) : null;
    }

    @Nullable
    public static ServantEntity possessedBy(Player p) {
        return p.getVehicle() instanceof ServantEntity s && p.getUUID().equals(s.getOwnerUUID()) ? s : null;
    }

    /** Entity id the next move will be aimed at (crosshair first, then the nearest foe ahead), or -1. */
    public static int lockTarget() {
        return lockId;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ServantEntity s = p != null ? possessedBy(p) : null;
        boolean now = s != null;
        if (now != wasPossessing) {
            wasPossessing = now;
            if (now) {
                cameraBefore = mc.options.getCameraType();
                mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                // replaces vanilla's "press Shift to dismount"
                mc.gui.setOverlayMessage(net.minecraft.network.chat.Component.translatable("grailwar.msg.possess", s.getDisplayName(),
                        mc.options.keyShift.getTranslatedKeyMessage(), Keys.POSSESS.getTranslatedKeyMessage()), false);
            } else if (cameraBefore != null) {
                mc.options.setCameraType(cameraBefore);
                cameraBefore = null;
            }
            attackHeld = 0;
        }
        if (s == null) {
            lockId = -1;
            return;
        }
        lockId = findLock(p, s);
        if (mc.screen != null || com.grailwar.client.gui.SkillWheel.isOpen()) {
            attackHeld = 0;
            return;
        }
        // consumed here, before vanilla reads them: the hand and the hotbar belong to the servant now
        boolean attacked = false;
        while (mc.options.keyAttack.consumeClick()) attacked = true;
        if (attacked) {
            send(basicCommand(mc), lockId);
            attackHeld = 0;
        } else if (mc.options.keyAttack.isDown() && ++attackHeld % 6 == 0) {
            send(basicCommand(mc), lockId);
        }
        if (!mc.options.keyAttack.isDown()) attackHeld = 0;
        while (mc.options.keyUse.consumeClick()) send(GWNetwork.ServantCommand.DASH, -1);
        for (int i = 0; i < 9; i++) {
            while (mc.options.keyHotbarSlots[i].consumeClick()) {
                if (i < 3) send(GWNetwork.ServantCommand.SKILL_1 + i, lockId);
                else if (i < p.getData(com.grailwar.registry.GWAttachments.MASTER).clientSkillCd.length) send(GWNetwork.ServantCommand.SKILL_SLOT + i, lockId);
            }
        }
        while (mc.options.keyPickItem.consumeClick()) {
            // nothing to pick with a servant's hands
        }
        if (mc.options.keyJump.isDown()) send(GWNetwork.ServantCommand.JUMP, -1);
    }

    private static int basicCommand(Minecraft mc) {
        if (mc.options.keyLeft.isDown() != mc.options.keyRight.isDown()) {
            return mc.options.keyLeft.isDown() ? GWNetwork.ServantCommand.BASIC_LEFT : GWNetwork.ServantCommand.BASIC_RIGHT;
        }
        return mc.options.keyUp.isDown() ? GWNetwork.ServantCommand.BASIC_ADVANCE : GWNetwork.ServantCommand.BASIC;
    }

    private static void send(int action, int target) {
        PacketDistributor.sendToServer(new GWNetwork.ServantCommand(action, target));
    }

    /**
     * Crosshair target if any, else the foe nearest the facing within 18 blocks. The cone is measured flat from the
     * servant's body (the camera floats above its head, which would push close foes out of any view cone) and
     * widens up close, so whatever stands in front of the blade is the one it swings at.
     */
    private static int findLock(LocalPlayer p, ServantEntity s) {
        int look = Keys.lookTarget(p);
        if (look >= 0) return look;
        Vec3 body = s.position();
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        Vec3 fwd = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        double best = Double.MAX_VALUE;
        int id = -1;
        for (Entity e : p.level().getEntities(s, s.getBoundingBox().inflate(18), e -> e instanceof LivingEntity && e.isAlive() && e != p)) {
            if (!(e instanceof Enemy) && !(e instanceof ServantEntity other && !p.getUUID().equals(other.getOwnerUUID()))) continue;
            Vec3 to = e.position().subtract(body);
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double dist = flat.length();
            if (dist > 18 || Math.abs(to.y) > 8) continue;
            double ang = dist < 1e-3 ? 0 : Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(fwd), -1, 1)));
            if (dist > 1.8 && ang > (dist < 4 ? 70 : 35)) continue;
            double score = ang + dist * 1.5;
            if (score < best) {
                best = score;
                id = e.getId();
            }
        }
        return id;
    }

    /** No swinging, mining, placing or picking while possessing: those clicks were already turned into moves. */
    @SubscribeEvent
    public static void interaction(InputEvent.InteractionKeyMappingTriggered e) {
        if (possessed() != null) {
            e.setCanceled(true);
            e.setSwingHand(false);
        }
    }

    @SubscribeEvent
    public static void hidePlayer(RenderPlayerEvent.Pre e) {
        if (possessedBy(e.getEntity()) != null) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void hideHand(RenderHandEvent e) {
        if (possessed() != null) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void cameraDistance(CalculateDetachedCameraDistanceEvent e) {
        ServantEntity s = possessed();
        if (s != null) e.setDistance(e.getDistance() + 0.6f + Math.max(0, s.getBbHeight() - 2f) * 1.6f);
    }

    /** Chat moves up out of the way of the action bar. */
    @SubscribeEvent
    public static void chat(net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent.Chat e) {
        if (possessed() != null) e.setPosY(e.getPosY() - 40);
    }

    @SubscribeEvent
    public static void hideBars(RenderGuiLayerEvent.Pre e) {
        if (HIDDEN.contains(e.getName()) && possessed() != null) e.setCanceled(true);
    }
}
