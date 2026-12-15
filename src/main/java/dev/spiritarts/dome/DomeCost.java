package dev.spiritarts.dome;

/** What casting a dome costs: a fraction of max SE, with any shortfall paid in health (Backlash). */
public final class DomeCost {
    private DomeCost() {}

    /** @param healthLoss health points (half hearts) lost to Backlash */
    public record Cost(float seAfter, int healthLoss) {}

    public static Cost of(float se, float maxSe, float costFraction, float pctPerHp) {
        float cost = costFraction * maxSe;
        if (se >= cost) return new Cost(se - cost, 0);
        double missingPct = (cost - se) / maxSe * 100.0;
        return new Cost(0f, (int) Math.ceil(missingPct / pctPerHp - 1e-6));
    }
}
