package com.npctranslator.chatbubble;

import com.npctranslator.config.ModConfig;
import com.npctranslator.platform.Game;
import com.npctranslator.ui.Canvas;
import com.npctranslator.ui.Paper;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** What an NPC says, as strips of ticker tape hung on a wire above its head. */
public final class ChatBubbleRenderer {

    private static final int LINE_ROOM = 165;
    private static final int MAX_LINES = 6;
    private static final int STRIP = 11;
    private static final int WIRE = 12;

    private ChatBubbleRenderer() {
    }

    public static void render(Canvas canvas) {
        ModConfig config = ModConfig.INSTANCE;
        Minecraft client = Minecraft.getInstance();
        if (!config.enabled || !config.enableChatBubbles || client.level == null || client.player == null) return;

        for (List<ChatBubble> stack : ChatBubbleManager.getActiveBubbleStacks()) {
            if (stack.isEmpty()) continue;
            ChatBubble newest = stack.get(stack.size() - 1);
            follow(client, newest);
            double range = config.chatBubbleMaxDistance;
            if (client.player.distanceToSqr(newest.x, newest.y, newest.z) > range * range) continue;
            int[] head = onScreen(client, newest);
            if (head != null) drawStack(canvas, client.font, stack, head[0], head[1]);
        }
    }

    private static void follow(Minecraft client, ChatBubble bubble) {
        Entity entity = bubble.entityId == -1 ? null : client.level.getEntity(bubble.entityId);
        if (entity == null) return;
        Vec3 at = entity.getPosition(client.getDeltaTracker().getGameTimeDeltaPartialTick(true));
        bubble.x = at.x;
        bubble.y = at.y + (entity instanceof ArmorStand ? 0.35 : entity.getEyeHeight() + 0.45);
        bubble.z = at.z;
    }

    private static int[] onScreen(Minecraft client, ChatBubble bubble) {
        int width = client.getWindow().getGuiScaledWidth();
        int height = client.getWindow().getGuiScaledHeight();
        Camera camera = Game.camera();
        Vec3 eye = camera.position();
        Vector3f view = new Vector3f((float) (bubble.x - eye.x), (float) (bubble.y - eye.y), (float) (bubble.z - eye.z));
        new Quaternionf(camera.rotation()).conjugate().transform(view);
        if (view.z >= -0.5f) return null; // Behind the camera, which looks down -Z.

        double halfHeight = -view.z * Math.tan(Math.toRadians(Game.fov()) / 2);
        int x = (int) Math.round(width / 2.0 + view.x / halfHeight * height / 2.0);
        int y = (int) Math.round(height / 2.0 - view.y / halfHeight * height / 2.0);
        boolean visible = x > -200 && x < width + 200 && y > -200 && y < height + 200;
        return visible ? new int[]{x, y} : null;
    }

    private static void drawStack(Canvas canvas, Font font, List<ChatBubble> stack, int headX, int headY) {
        ChatBubble newest = stack.get(stack.size() - 1);
        float fresh = newest.getAlpha();
        int bottom = headY - WIRE;
        // The wire kinks once, the way a bent one does.
        canvas.fill(headX, bottom, 1, WIRE / 2, Paper.fade(0x2B2823, fresh));
        canvas.fill(headX + 1, bottom + WIRE / 2, 1, WIRE - WIRE / 2, Paper.fade(0x2B2823, fresh));

        for (int i = stack.size() - 1; i >= 0; i--) {
            ChatBubble bubble = stack.get(i);
            float alpha = bubble.getAlpha();
            if (alpha <= 0.02f) continue;
            float age = (stack.size() - 1 - i) * 0.5f;
            int seed = bubble.msgId.hashCode();
            List<FormattedCharSequence> lines = font.split(FormattedText.of(bubble.text), LINE_ROOM);
            for (int l = Math.min(lines.size(), MAX_LINES) - 1; l >= 0; l--) {
                int width = font.width(lines.get(l)) + 10;
                int x = headX - width / 2 + Math.floorMod(seed * 7 + l * 5, 5) - 2;
                bottom -= STRIP + 1;
                Paper.strip(canvas, x, bottom, width, STRIP, seed + l * 13, alpha, age);
                canvas.text(lines.get(l), x + 5, bottom + 2, Paper.fade(0x3B3229, alpha), false);
            }
            bottom -= 2;
        }

        Component name = Component.literal(newest.speakerName);
        int width = font.width(name) + 8;
        int x = headX - width / 2 - 6;
        bottom -= STRIP - 1;
        canvas.fill(x, bottom, width, STRIP, Paper.fade(0x8E2C22, fresh));
        canvas.fill(x, bottom, width, 1, Paper.fade(0xB0392D, fresh));
        canvas.fill(x, bottom + STRIP - 1, width, 1, Paper.fade(0x5E1A13, fresh));
        canvas.text(name, x + 4, bottom + 2, Paper.fade(0xF7F0DC, fresh), false);
    }
}
