package com.npctranslator.ui;

import com.npctranslator.config.ModConfig.Design;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

/**
 * The boards for every day. Their numbers have a minus and a plus, and a click beside those does
 * nothing, so nothing changes by accident.
 */
abstract class EasyDesk extends Desk {

    static final int GREEN = 0xFF3F7F34;
    static final int RED = 0xFF8C3A33;
    /** Arrows as raw characters: in an Arabic game a component would turn them around. */
    static final FormattedCharSequence LEFT = FormattedCharSequence.forward("<", Style.EMPTY);
    static final FormattedCharSequence RIGHT = FormattedCharSequence.forward(">", Style.EMPTY);

    EasyDesk(Screen parent, Design design) {
        super(parent, design);
    }

    /** -1 if the hand is on the minus of this row, 1 if it is on the plus, 0 anywhere else. */
    abstract int signUnderHand(Row row);

    boolean lit(Part part) {
        return part == hovered || part == focused;
    }

    boolean litSign(Row row, int sign) {
        return row == focused || row == hovered && signUnderHand(row) == sign;
    }

    @Override
    boolean pressCasing() {
        if (cardOpen()) return false;
        for (Row row : rows) {
            if (!row.contains(handX, handY) || !(row.setting instanceof Setting.Dial dial)) continue;
            if (signUnderHand(row) != 0) dial.turn(signUnderHand(row));
            return true;
        }
        return false;
    }
}
