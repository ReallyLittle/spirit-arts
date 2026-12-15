package dev.spiritarts.data;

/** Params of an ultimate ability that costs a share of max SE like a dome (shortfall paid in health). */
public interface UltimateCost {
    float seCostFraction();

    float backlashPctPerHp();
}
