package cosmos.model;

import java.awt.Color;

public final class ScaleItem {
    public final String id;
    public final double logScale;
    public final String name;
    public final String category;
    public final double sizeMeters;
    public final String displaySize;
    public final Color accent;
    public final String quickLabel;
    public final String fact;
    public final String[][] stats;

    public ScaleItem(String id, double logScale, String name, String category,
                     double sizeMeters, String displaySize, Color accent,
                     String quickLabel, String fact, String[][] stats) {
        this.id = id;
        this.logScale = logScale;
        this.name = name;
        this.category = category;
        this.sizeMeters = sizeMeters;
        this.displaySize = displaySize;
        this.accent = accent;
        this.quickLabel = quickLabel;
        this.fact = fact;
        this.stats = stats;
    }

    public static String humanRatioText(double sizeM) {
        double human = 1.7;
        double r = sizeM / human;
        if (Math.abs(Math.log10(r)) < 0.05) {
            return "Reference baseline: 1.0x human height (1.7 m)";
        }
        if (r >= 1.0) {
            if (r >= 1e9) return String.format("%.2f billion x taller than you", r / 1e9);
            if (r >= 1e6) return String.format("%.2f million x taller than you", r / 1e6);
            if (r >= 1000) return String.format("%,d x taller than you", Math.round(r));
            return String.format("%.1f x taller than you", r);
        } else {
            double inv = 1.0 / r;
            if (inv >= 1e9) return String.format("%.2f billion x smaller than you", inv / 1e9);
            if (inv >= 1e6) return String.format("%.2f million x smaller than you", inv / 1e6);
            if (inv >= 1000) return String.format("%,d x smaller than you", Math.round(inv));
            return String.format("%.1f x smaller than you", inv);
        }
    }
}
