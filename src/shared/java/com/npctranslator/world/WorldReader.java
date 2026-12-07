package com.npctranslator.world;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.chatbubble.ChatBubbleManager;
import com.npctranslator.config.ModConfig;
import com.npctranslator.platform.Game;
import com.npctranslator.platform.Outside;
import com.npctranslator.text.ColorCodes;
import com.npctranslator.text.Sentences;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.TranslationDictionary;
import com.npctranslator.translate.Translator;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Reads the sign or the floating text the player looks at and puts the translation in front of it. */
public final class WorldReader {

    /** Floating text counts as looked at within about eight degrees. */
    private static final double AIM = Math.cos(Math.toRadians(8));
    /** Servers stack one entity per line. */
    private static final double LINE_GAP = 0.6;

    private record Text(Component line, Vec3 at) {
    }

    /** @param at where the bubble points to */
    private record Found(List<String> lines, Vec3 at) {
    }

    private static boolean working;

    private WorldReader() {
    }

    public static void read() {
        Minecraft client = Minecraft.getInstance();
        if (working || !ModConfig.INSTANCE.enabled || client.player == null || client.level == null) return;
        Found found = sign(client);
        if (found == null) found = hologram(client);
        if (found == null) {
            Game.addChatLine(Component.translatable("npctranslator.read.nothing").withStyle(ChatFormatting.GRAY));
            return;
        }
        List<String> texts = Sentences.group(found.lines, Sentences.SIGN).stream().map(Sentences::join).toList();
        Vec3 at = found.at;
        Translator.Target target = NPCTranslatorClient.target();
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        working = true;
        NPCTranslatorClient.work(provider, () -> {
            try {
                String text = ChatBubbleManager.stripColor(String.join("\n", ask(texts, target, provider)));
                client.execute(() -> show(text, at));
            } catch (TranslateException e) {
                client.execute(() -> Game.addChatLine(NPCTranslatorClient.explain(e).withStyle(ChatFormatting.RED)));
            } finally {
                client.execute(() -> working = false);
            }
        });
    }

    private static void show(String text, Vec3 at) {
        if (Minecraft.getInstance().player == null) return;
        if (ModConfig.INSTANCE.enableChatBubbles) ChatBubbleManager.post(text, at.x, at.y, at.z);
        else Game.addChatLine(Component.literal(text));
    }

    /**
     * Blocking. What stands on signs and in books may be private, so it is not written to the
     * dictionary, which players pass on.
     */
    static List<String> ask(List<String> texts, Translator.Target target, ModConfig.TranslationProvider provider) throws TranslateException {
        List<String> answers = new ArrayList<>(texts);
        List<Integer> missing = new ArrayList<>();
        for (int i = 0; i < texts.size(); i++) {
            String known = texts.get(i).isBlank() ? texts.get(i) : TranslationDictionary.get(texts.get(i), target.code(), provider);
            if (known != null) answers.set(i, known);
            else missing.add(i);
        }
        if (missing.isEmpty()) return answers;
        List<String> fresh = NPCTranslatorClient.TRANSLATOR.itemLines(missing.stream().map(texts::get).toList(), target, provider);
        for (int i = 0; i < fresh.size(); i++) {
            if (fresh.get(i) != null) answers.set(missing.get(i), fresh.get(i));
        }
        return answers;
    }

    private static Found sign(Minecraft client) {
        HitResult hit = client.player.pick(ModConfig.INSTANCE.chatBubbleMaxDistance, 1, false);
        if (!(hit instanceof BlockHitResult block) || !(client.level.getBlockEntity(block.getBlockPos()) instanceof SignBlockEntity sign)) return null;
        List<String> lines = coded(Outside.read(sign, client.player));
        return lines.isEmpty() ? null : new Found(lines, Vec3.atCenterOf(block.getBlockPos()).add(0, 0.55, 0));
    }

    private static List<String> coded(List<Component> lines) {
        return lines.stream().map(line -> ColorCodes.write(line).replaceAll("\\s+", " ").strip())
                .filter(line -> ChatBubbleManager.stripColor(line).codePoints().anyMatch(Character::isLetter)).toList();
    }

    private static Found hologram(Minecraft client) {
        LocalPlayer player = client.player;
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1);
        double range = ModConfig.INSTANCE.chatBubbleMaxDistance;
        List<Text> texts = new ArrayList<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            Text text = entity instanceof Player || entity.distanceToSqr(player) > range * range ? null : text(entity);
            if (text != null) texts.add(text);
        }
        Text aimed = texts.stream().filter(text -> aim(text, eye, view) > AIM).max(Comparator.comparingDouble(text -> aim(text, eye, view))).orElse(null);
        if (aimed == null || !inSight(client, eye, aimed.at)) return null;

        List<Text> stack = new ArrayList<>(texts.stream().filter(text -> Math.abs(text.at.x - aimed.at.x) < 0.3 && Math.abs(text.at.z - aimed.at.z) < 0.3)
                .sorted(Comparator.comparingDouble((Text text) -> text.at.y).reversed()).toList());
        int first = stack.indexOf(aimed);
        int last = first;
        while (first > 0 && stack.get(first - 1).at.y - stack.get(first).at.y < LINE_GAP) first--;
        while (last + 1 < stack.size() && stack.get(last).at.y - stack.get(last + 1).at.y < LINE_GAP) last++;
        // One text display can hold several lines.
        List<Component> lines = stack.subList(first, last + 1).stream().flatMap(text -> ColorCodes.write(text.line).lines())
                .map(line -> (Component) ColorCodes.read(line)).toList();
        List<String> coded = coded(lines);
        return coded.isEmpty() ? null : new Found(coded, stack.get(first).at.add(0, 0.2, 0));
    }

    private static Text text(Entity entity) {
        if (entity instanceof Display.TextDisplay display) {
            Display.TextDisplay.TextRenderState state = display.textRenderState();
            return state == null ? null : new Text(state.text(), entity.position());
        }
        if (entity.getCustomName() == null || !entity.isCustomNameVisible()) return null;
        return new Text(entity.getCustomName(), entity.position().add(0, entity.getBbHeight() + 0.5, 0));
    }

    private static double aim(Text text, Vec3 eye, Vec3 view) {
        return text.at.subtract(eye).normalize().dot(view);
    }

    private static boolean inSight(Minecraft client, Vec3 eye, Vec3 at) {
        return client.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, client.player)).getType() == HitResult.Type.MISS;
    }
}
