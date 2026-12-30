package com.ae2emc.pattern;

/** Duck interface added to AE2's CraftConfirmMenu by CraftConfirmMenuMixin (fields synced to the client). */
public interface EmcConfirmHolder {
    /** The player chose to generate missing ingredients with EMC (the current plan was calculated with EMC). */
    boolean ae2emc$isUseEmc();

    /** Server: change the choice and recalculate the plan. */
    void ae2emc$setUseEmc(boolean useEmc);

    /** An EMC alternative exists for this request (or is in use). */
    boolean ae2emc$isEmcOffered();

    /** Total EMC the EMC-generated steps cost (of the EMC alternative, or of the current plan when in use). */
    long ae2emc$getEmcCost();
}
