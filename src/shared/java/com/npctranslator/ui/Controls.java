package com.npctranslator.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/** The hardware in the four wells of the desk. Each row is 88 wide: the part, its label, sometimes a value. */
final class Controls {

    private static final int ROW_WIDTH = 86;
    private static final int LABEL_X = 19;
    private static final int LABEL_ROOM = ROW_WIDTH - LABEL_X;

    private Controls() {
    }

    static Component board(String key) {
        return Component.translatable("npctranslator.board." + key);
    }

    static Component option(String key) {
        return Component.translatable("text.autoconfig.npc_translator.option." + key);
    }

    static final class Toggle extends Part {
        private final String option;
        private final Component label;
        private final BooleanSupplier value;
        private final Consumer<Boolean> change;

        Toggle(int x, int y, String option, Component label, BooleanSupplier value, Consumer<Boolean> change) {
            super(x, y, ROW_WIDTH, 13);
            this.option = option;
            this.label = label;
            this.value = value;
            this.change = change;
        }

        @Override
        Component name() {
            return option(option);
        }

        @Override
        Component note() {
            return option(option + ".tooltip");
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            sprite(canvas, x, y + 1, value.getAsBoolean() ? 16 : 0, 0, 14, 11);
            write(canvas, font, label, x + LABEL_X, y + 3, LABEL_ROOM, LABEL, true);
        }

        @Override
        void use(int direction) {
            boolean next = !value.getAsBoolean();
            change.accept(next);
            sound(SoundEvents.LEVER_CLICK, next ? 1.5f : 1.2f);
        }
    }

    static final class Dial extends Part {
        private final String option;
        private final Component label;
        private final double min;
        private final double max;
        private final double step;
        private final DoubleSupplier value;
        private final DoubleConsumer change;
        private final DoubleFunction<Component> format;

        Dial(int x, int y, String option, Component label, double min, double max, double step,
             DoubleSupplier value, DoubleConsumer change, DoubleFunction<Component> format) {
            super(x, y, ROW_WIDTH, 13);
            this.option = option;
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.value = value;
            this.change = change;
            this.format = format;
        }

        @Override
        Component name() {
            return Component.empty().append(option(option)).append(": ").append(format.apply(value.getAsDouble()));
        }

        @Override
        Component note() {
            return option(option + ".tooltip");
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            sprite(canvas, x, y, 64, 0, 13, 13);
            double turn = Math.toRadians(-220 + 260 * (value.getAsDouble() - min) / (max - min));
            for (int i = 2; i <= 4; i++) {
                canvas.fill(x + 6 + (int) Math.round(Math.cos(turn) * i), y + 6 + (int) Math.round(Math.sin(turn) * i), 1, 1, 0xFFF7F0DC);
            }
            Component shown = format.apply(value.getAsDouble());
            if (label == null) {
                write(canvas, font, shown, x + LABEL_X, y + 3, LABEL_ROOM, VALUE, true);
                return;
            }
            int valueWidth = widthOf(font, shown);
            write(canvas, font, label, x + LABEL_X, y + 3, LABEL_ROOM - valueWidth - 3, LABEL, true);
            canvas.text(shown, x + ROW_WIDTH - valueWidth, y + 3, VALUE, true);
        }

        /** Dials stop at their ends when turned, but a click on the last position starts over. */
        @Override
        void use(int direction) {
            double next = value.getAsDouble() + step * direction;
            if (next > max + step / 2) next = min;
            if (next < min - step / 2) next = max;
            set(next);
        }

        void turn(int direction) {
            set(value.getAsDouble() + step * direction);
        }

        private void set(double wanted) {
            double next = min + Math.round((Math.clamp(wanted, min, max) - min) / step) * step;
            if (Math.abs(next - value.getAsDouble()) < step / 10) return;
            change.accept(next);
            sound(SoundEvents.COMPARATOR_CLICK, 1.6f + (float) ((next - min) / (max - min)) * 0.3f);
        }
    }

    static final class Push extends Part {
        private final Component label;
        private final Component name;
        private final Supplier<Component> note;
        private final Supplier<String> value;
        private final Runnable action;

        Push(int x, int y, Component label, Component name, Supplier<Component> note, Supplier<String> value, Runnable action) {
            super(x, y, ROW_WIDTH, 13);
            this.label = label;
            this.name = name;
            this.note = note;
            this.value = value;
            this.action = action;
        }

        @Override
        Component name() {
            return name;
        }

        @Override
        Component note() {
            return note.get();
        }

        @Override
        void draw(Canvas canvas, Font font, boolean held) {
            sprite(canvas, x, y + 1, held ? 48 : 32, 0, 14, 11);
            Component shown = Component.literal(value.get());
            int valueWidth = widthOf(font, shown);
            write(canvas, font, label, x + LABEL_X, y + 3, LABEL_ROOM - valueWidth - 3, LABEL, true);
            canvas.text(shown, x + ROW_WIDTH - valueWidth, y + 3, VALUE, true);
        }

        @Override
        void use(int direction) {
            sound(SoundEvents.UI_BUTTON_CLICK.value(), 1.3f);
            action.run();
        }
    }
}
