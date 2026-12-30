package com.ae2emc.pattern;

/**
 * Duck interface implemented (via mixin) by AE2's {@code PatternEncodingTermMenu}. Holds the per-open-menu "Use EMC"
 * toggle. The value is server-authoritative and synced to the client through AE2's {@code @GuiSync} mechanism.
 */
public interface EmcModeHolder {
    boolean ae2emc$isEmcMode();

    void ae2emc$setEmcMode(boolean emcMode);
}
