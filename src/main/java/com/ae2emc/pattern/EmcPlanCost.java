package com.ae2emc.pattern;

import appeng.api.networking.crafting.ICraftingPlan;

public final class EmcPlanCost {
    private EmcPlanCost() {
    }

    /** Total EMC charged by the EMC patterns in this plan (0 if it uses none). */
    public static long of(ICraftingPlan plan) {
        long total = 0;
        for (var entry : plan.patternTimes().entrySet()) {
            if (entry.getKey() instanceof EmcPatternDetails emc) {
                total = saturatedAdd(total, times(emc.getEmcCost(), entry.getValue()));
            }
        }
        return total;
    }

    private static long saturatedAdd(long a, long b) {
        long r = a + b;
        return ((a ^ r) & (b ^ r)) < 0 ? Long.MAX_VALUE : r;
    }

    /** a × b, saturating at Long.MAX_VALUE. */
    public static long times(long a, long b) {
        long hi = Math.multiplyHigh(a, b);
        long lo = a * b;
        return (hi == 0 && lo >= 0) ? lo : Long.MAX_VALUE;
    }
}
