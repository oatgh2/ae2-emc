package com.ae2emc.pattern;

/**
 * Implemented (via mixin) by AE2's Pattern Encoding Terminal menu: the "May use EMC" toggle. Server-authoritative and
 * synced to the client by AE2's GUI sync.
 */
public interface EmcToggleHolder {
    boolean ae2emc$isEmcAllowed();

    void ae2emc$setEmcAllowed(boolean allowed);
}
