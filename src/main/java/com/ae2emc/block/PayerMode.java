package com.ae2emc.block;

/** Whose EMC an EMC Assembler spends. Only the owner may change it. */
public enum PayerMode {
    /** The player who requested the craft (default). Automated requests fall back to the owner. */
    REQUESTER,
    /** Always the owner of the assembler. */
    OWNER,
    /** Requester first; what is missing comes from the owner. */
    BOTH;

    public PayerMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static PayerMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : REQUESTER;
    }

    public String translationKey() {
        return "ae2emc.assembler.mode." + name().toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * How much to take from the requester and from the owner for {@code cost}, given what each can pay, or null if it
     * cannot be paid. {@code hasRequester} is false for automated requests (no player), which the owner pays.
     */
    public static long[] split(PayerMode mode, long cost, boolean hasRequester, long requesterEmc, long ownerEmc,
            boolean sameAccount) {
        if (cost <= 0) {
            return null;
        }
        if (!hasRequester || mode == OWNER) {
            return ownerEmc >= cost ? new long[] { 0, cost } : null;
        }
        if (mode == REQUESTER || sameAccount) {
            return requesterEmc >= cost ? new long[] { cost, 0 } : null;
        }
        long fromRequester = Math.min(cost, Math.max(0, requesterEmc));
        long fromOwner = cost - fromRequester;
        return ownerEmc >= fromOwner ? new long[] { fromRequester, fromOwner } : null;
    }
}
