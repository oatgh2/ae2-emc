package com.ae2emc.pattern;

/** Duck interface added to AE2's CraftingCalculation by CraftingCalculationMixin. */
public interface EmcCalculationHolder {
    /** Whether this calculation may plan ingredients through EMC patterns. */
    boolean ae2emc$usesEmc();
}
