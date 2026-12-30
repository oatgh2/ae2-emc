package com.ae2emc.pattern;

/** Duck interface added to AE2's CraftConfirmMenu: EMC the current crafting plan will spend (synced to the client). */
public interface EmcPlanCostHolder {
    long ae2emc$getPlanEmcCost();
}
