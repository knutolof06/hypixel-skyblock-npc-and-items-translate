package com.npctranslator.chatbubble;

import com.npctranslator.config.ModConfig;
import com.npctranslator.config.ModConfig.Design;
import com.npctranslator.platform.Game;
import com.npctranslator.ui.Canvas;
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

/** Shows what an NPC says above its head. {@link Balloon} paints it. */
public final class ChatBubbleRenderer {

    private static final int LINE_ROOM = 165;
    private static final int MAX_LINES = 6;
    private static final int MAX_LINES_READING = 14;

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
        Design chosen = ModConfig.INSTANCE.design;
        Balloon balloon = new Balloon(canvas, font, chosen == null ? Design.PLAIN : chosen, headX, headY);
        ChatBubble newest = stack.get(stack.size() - 1);
        balloon.post(newest.getAlpha());
        for (int i = stack.size() - 1; i >= 0; i--) {
            ChatBubble bubble = stack.get(i);
            float alpha = bubble.getAlpha();
            if (alpha <= 0.02f) continue;
            List<FormattedCharSequence> lines = font.split(FormattedText.of(bubble.text), LINE_ROOM);
            if (lines.isEmpty()) continue;
            if (!bubble.original.isEmpty()) balloon.caption(bubble.original, LINE_ROOM, alpha);
            int most = bubble.speakerName.isEmpty() ? MAX_LINES_READING : MAX_LINES;
            balloon.message(lines.subList(0, Math.min(lines.size(), most)), alpha, (stack.size() - 1 - i) * 0.5f, bubble.msgId.hashCode());
        }
        if (!newest.speakerName.isEmpty()) balloon.name(Component.literal(newest.speakerName).getVisualOrderText(), newest.getAlpha());
    }
}
