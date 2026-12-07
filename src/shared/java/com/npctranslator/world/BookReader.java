package com.npctranslator.world;

import com.npctranslator.NPCTranslatorClient;
import com.npctranslator.config.ModConfig;
import com.npctranslator.mixin.BookAccessor;
import com.npctranslator.mixin.ScreenInvoker;
import com.npctranslator.platform.Game;
import com.npctranslator.text.ColorCodes;
import com.npctranslator.text.Sentences;
import com.npctranslator.translate.TranslateException;
import com.npctranslator.translate.Translator;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.client.gui.screens.inventory.BookViewScreen.BookAccess;
import net.minecraft.client.gui.screens.inventory.LecternScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

/** Translates an open book, page for page. Longer sentences get more pages. */
public final class BookReader {

    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_LINES = 14;
    /** Books go up to 100 pages. The rest of a longer one stays as it is. */
    private static final int MAX_PAGES = 40;
    private static final String NEW_PAGE = "\f";

    /** The last book, so the player can turn it over as often as they like. */
    private record Turned(BookAccess original, BookAccess translated, String language) {
    }

    private static Turned turned;
    private static Button button;
    private static boolean working;

    private BookReader() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, opened, width, height) -> {
            if (!(opened instanceof BookViewScreen book) || !ModConfig.INSTANCE.enabled) return;
            int bottom = 0;
            for (var child : opened.children()) {
                if (child instanceof AbstractWidget widget) bottom = Math.max(bottom, widget.getY() + widget.getHeight());
            }
            boolean room = bottom + 24 <= height;
            button = Button.builder(label(book), pressed -> press(book)).bounds(room ? width / 2 - 100 : 2, room ? bottom + 4 : 2, room ? 200 : 90, 20).build();
            ((ScreenInvoker) opened).npctranslator$add(button);
            ScreenKeyboardEvents.afterKeyPress(opened).register((screen, event) -> {
                if (NPCTranslatorClient.readKey.matches(event)) press(book);
            });
        });
    }

    private static Component label(BookViewScreen book) {
        boolean translated = turned != null && pages(book) == turned.translated;
        return Component.translatable(translated ? "npctranslator.read.original" : "npctranslator.read.book", NPCTranslatorClient.readKey.getTranslatedKeyMessage());
    }

    private static BookAccess pages(BookViewScreen book) {
        return ((BookAccessor) book).npctranslator$pages();
    }

    private static void press(BookViewScreen book) {
        BookAccess pages = pages(book);
        Translator.Target target = NPCTranslatorClient.target();
        if (working || pages.pages().isEmpty()) return;
        if (turned != null && pages == turned.translated) {
            turn(book, turned.original);
        } else if (turned != null && pages.equals(turned.original) && turned.language.equals(target.code())) {
            turn(book, turned.translated);
        } else {
            translate(book, pages, target);
        }
    }

    private static void translate(BookViewScreen book, BookAccess pages, Translator.Target target) {
        ModConfig.TranslationProvider provider = ModConfig.INSTANCE.chatTranslationProvider;
        List<String> paragraphs = paragraphs(pages.pages().stream().limit(MAX_PAGES).map(ColorCodes::write).toList());
        Minecraft client = Minecraft.getInstance();
        working = true;
        button.setMessage(Component.translatable("npctranslator.read.working", provider.displayName));
        NPCTranslatorClient.work(provider, () -> {
            try {
                List<String> answers = WorldReader.ask(paragraphs, target, provider);
                client.execute(() -> {
                    working = false;
                    List<Component> bound = bind(client.font, answers);
                    bound.addAll(pages.pages().stream().skip(MAX_PAGES).toList());
                    turned = new Turned(pages, new BookAccess(bound), target.code());
                    if (Game.screen() == book && pages(book).equals(pages)) turn(book, turned.translated);
                });
            } catch (TranslateException e) {
                client.execute(() -> {
                    working = false;
                    button.setMessage(NPCTranslatorClient.explain(e));
                });
            }
        });
    }

    private static void turn(BookViewScreen book, BookAccess pages) {
        if (book instanceof LecternScreen) {
            // The server counts the pages of a lectern, so the translation is a book of its own.
            Minecraft.getInstance().player.closeContainer();
            Game.setScreen(new BookViewScreen(pages));
        } else {
            book.setBookAccess(pages);
            button.setMessage(label(book));
        }
    }

    /** The paragraphs of all pages. A sentence that runs over the edge of a page is put together. */
    static List<String> paragraphs(List<String> pages) {
        List<String> all = new ArrayList<>();
        for (String page : pages) {
            List<String> lines = new ArrayList<>();
            String codes = "";
            for (String line : page.stripTrailing().split("\n", -1)) {
                lines.add(Sentences.plain(line).isEmpty() ? "" : codes + line.strip());
                codes = Sentences.active(codes + line);
            }
            String last = all.isEmpty() ? "" : Sentences.plain(all.get(all.size() - 1));
            String first = Sentences.plain(lines.get(0));
            boolean runsOn = !last.isEmpty() && !first.isEmpty() && Character.isLetter(last.charAt(last.length() - 1)) | last.endsWith(",") && Character.isLowerCase(first.charAt(0));
            if (runsOn) all.set(all.size() - 1, all.get(all.size() - 1) + " " + lines.remove(0));
            else if (!all.isEmpty()) all.add(NEW_PAGE);
            all.addAll(lines);
        }
        return all;
    }

    private static List<Component> bind(Font font, List<String> paragraphs) {
        List<Component> pages = new ArrayList<>();
        MutableComponent page = Component.empty();
        int lines = 0;
        for (String paragraph : paragraphs) {
            List<Component> wrapped = paragraph.equals(NEW_PAGE) || paragraph.isBlank() ? List.of(Component.empty()) : Sentences.wrap(font, ColorCodes.read(paragraph), PAGE_WIDTH);
            for (Component line : wrapped) {
                if (lines == PAGE_LINES || paragraph.equals(NEW_PAGE)) {
                    pages.add(page);
                    page = Component.empty();
                    lines = 0;
                }
                if (paragraph.equals(NEW_PAGE)) continue;
                page.append(line).append("\n");
                lines++;
            }
        }
        pages.add(page);
        return pages;
    }
}
