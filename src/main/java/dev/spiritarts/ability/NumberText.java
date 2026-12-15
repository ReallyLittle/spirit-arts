package dev.spiritarts.ability;

import java.util.Locale;

/** Formats numbers for ability descriptions: whole numbers without decimals, others with one. */
public final class NumberText {
    private NumberText() {}

    public static String of(double value) {
        double rounded = Math.round(value * 10.0) / 10.0;
        if (rounded == Math.rint(rounded)) return Long.toString((long) rounded);
        return String.format(Locale.ROOT, "%.1f", rounded);
    }
}
