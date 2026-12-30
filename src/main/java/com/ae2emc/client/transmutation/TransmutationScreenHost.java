package com.ae2emc.client.transmutation;

import org.jetbrains.annotations.Nullable;

/** Implemented (via mixin) by AE2's Pattern Encoding Terminal screen. */
public interface TransmutationScreenHost {
    @Nullable
    TransmutationController ae2emc$getTransmutation();
}
