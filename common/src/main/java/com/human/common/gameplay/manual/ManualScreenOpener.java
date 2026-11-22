package com.human.common.gameplay.manual;

import java.util.function.Consumer;

/**
 * The common-side bridge to the manual screen. The item is common code and must never import a client class, so
 * HumanClient installs the real opener at client start and the item only ever calls {@link #open}. On a dedicated
 * server the opener is never installed and the call does nothing.
 */
public final class ManualScreenOpener {

    private static Consumer<ManualVolume> opener = volume -> {};

    private ManualScreenOpener() {}

    public static void install(Consumer<ManualVolume> clientOpener) {
        opener = clientOpener == null ? volume -> {} : clientOpener;
    }

    public static void open(ManualVolume volume) {
        opener.accept(volume);
    }
}
