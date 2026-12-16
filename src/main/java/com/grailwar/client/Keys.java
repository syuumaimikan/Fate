package com.grailwar.client;

import com.grailwar.client.screen.SealScreen;
import com.grailwar.entity.servant.ServantEntity;
import com.grailwar.net.GWNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Master key bindings: Noble Phantasm, attack order, stance, spirit form, Command Seals. */
public final class Keys {
    public static final String CATEGORY = "key.categories.grailwar";
    public static final KeyMapping NP = new KeyMapping("key.grailwar.np", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping ATTACK = new KeyMapping("key.grailwar.attack", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping STANCE = new KeyMapping("key.grailwar.stance", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping SPIRIT = new KeyMapping("key.grailwar.spirit", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping SEALS = new KeyMapping("key.grailwar.seals", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping ROSTER = new KeyMapping("key.grailwar.roster", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);
    /** Work the selected craft (sneak for its other form). */
    public static final KeyMapping CAST = new KeyMapping("key.grailwar.cast", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Y, CATEGORY);
    /** Open the grimoire: every craft at length, and the bloodline profile. */
    public static final KeyMapping SPELLS = new KeyMapping("key.grailwar.spells", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_U, CATEGORY);
    /** Hold for the wheel of the Master's own crafts; let go over one to make it ready. */
    public static final KeyMapping WHEEL = new KeyMapping("key.grailwar.wheel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    /** Hold for the wheel of the Servant's techniques; let go over one to order it. */
    public static final KeyMapping ARTS = new KeyMapping("key.grailwar.arts", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    /** Switch the mod's world shader on and off. */
    public static final KeyMapping SHADER = new KeyMapping("key.grailwar.shader", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, CATEGORY);
    public static final KeyMapping POSSESS = new KeyMapping("key.grailwar.possess", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, CATEGORY);
    /** Skill orders (Alt+1..8 by default, so the hotbar keys stay free). While possessing, plain 1..8 work too. */
    public static final KeyMapping[] SKILLS = new KeyMapping[8];

    static {
        for (int i = 0; i < 8; i++) {
            SKILLS[i] = new KeyMapping("key.grailwar.skill" + (i + 1), net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
                    net.neoforged.neoforge.client.settings.KeyModifier.ALT, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_1 + i, CATEGORY);
        }
    }

    public static void handle() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || com.grailwar.client.gui.SkillWheel.isOpen()) return;
        boolean possessing = PossessionClient.possessed() != null;
        int aimed = possessing ? PossessionClient.lockTarget() : -2;
        while (NP.consumeClick()) send(GWNetwork.ServantCommand.NOBLE_PHANTASM, aimed != -2 ? aimed : lookTarget(mc.player));
        while (POSSESS.consumeClick()) send(GWNetwork.ServantCommand.POSSESS, -1);
        while (SHADER.consumeClick()) {
            boolean on = !com.grailwar.GWConfig.WORLD_SHADER.get();
            com.grailwar.GWConfig.WORLD_SHADER.set(on);
            com.grailwar.GWConfig.CLIENT_SPEC.save();
            mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable(on ? "grailwar.shader.on" : "grailwar.shader.off"), true);
        }
        for (int i = 0; i < SKILLS.length; i++) {
            while (SKILLS[i].consumeClick()) {
                int action = i < 3 ? GWNetwork.ServantCommand.SKILL_1 + i : GWNetwork.ServantCommand.SKILL_SLOT + i;
                send(action, aimed != -2 ? aimed : lookTarget(mc.player));
            }
        }
        while (ATTACK.consumeClick()) send(GWNetwork.ServantCommand.ATTACK, lookTarget(mc.player));
        while (STANCE.consumeClick()) send(GWNetwork.ServantCommand.STANCE, -1);
        while (SPIRIT.consumeClick()) send(GWNetwork.ServantCommand.SPIRIT_FORM, -1);
        while (SEALS.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new SealScreen());
        }
        while (ROSTER.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new com.grailwar.client.screen.RosterScreen());
        }
        while (CAST.consumeClick()) {
            if (mc.player != null) PacketDistributor.sendToServer(new GWNetwork.CastSpell(-1, mc.player.isShiftKeyDown()));
        }
        while (SPELLS.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new com.grailwar.client.screen.SpellScreen());
        }
    }

    private static void send(int action, int target) {
        PacketDistributor.sendToServer(new GWNetwork.ServantCommand(action, target));
    }

    /** The living entity under the crosshair up to 64 blocks away (excluding our own servant), or -1. */
    public static int lookTarget(Player p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1);
        double range = 64;
        Vec3 end = eye.add(look.scale(range));
        var block = p.level().clip(new net.minecraft.world.level.ClipContext(eye, end, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE, p));
        if (block.getType() != net.minecraft.world.phys.HitResult.Type.MISS) end = block.getLocation();
        AABB box = p.getBoundingBox().expandTowards(look.scale(range)).inflate(1.5);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, end, box, e -> valid(p, e), range * range);
        return hit != null ? hit.getEntity().getId() : -1;
    }

    private static boolean valid(Player p, Entity e) {
        if (!(e instanceof LivingEntity) || !e.isAlive() || e == p || e.isSpectator()) return false;
        return !(e instanceof ServantEntity s && p.getUUID().equals(s.getOwnerUUID()));
    }

    private Keys() {}
}
