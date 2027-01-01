package io.github.ike2117.wildycraft.client.prayer;

import io.github.ike2117.wildycraft.client.teleport.HomeCanvas;
import java.util.Locale;

/**
 * The looks to choose from. Temporary: once one is chosen for each gesture, this and the other looks go.
 *
 * <p>{@code -Dwildycraft.altarEffect=A} shows one of them for both gestures, and {@code =AC} the first for praying and the second
 * for offering.
 */
enum AltarStyle {
    A(new AltarRibbons()),
    B(new AltarSigil()),
    C(new AltarFlames());

    static final String PROPERTY = "wildycraft.altarEffect";

    /** Draws one frame of both gestures, in blocks from the middle of the altar's foot, along the axes of the world. */
    interface Look {
        void restore(HomeCanvas canvas, AltarScene scene);

        void offer(HomeCanvas canvas, AltarScene scene);
    }

    private final Look look;

    AltarStyle(Look look) {
        this.look = look;
    }

    Look look() {
        return look;
    }

    static AltarStyle chosen(boolean offering) {
        String wanted = System.getProperty(PROPERTY, "A").trim().toUpperCase(Locale.ROOT);
        if (wanted.isEmpty()) {
            return A;
        }
        return switch (wanted.charAt(offering ? wanted.length() - 1 : 0)) {
            case 'B' -> B;
            case 'C' -> C;
            default -> A;
        };
    }
}
