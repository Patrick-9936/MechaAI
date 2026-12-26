package com.projectvoid.botsim;

/**
 * Thread-safe ability availability flags written by AbilityDetector on the capture
 * thread and read by Navigator/BotEngine. Field names are semantic renames of the
 * original single letters a/b/c (class name kept because it is tiny and shared).
 */
public final class C0273a {
    public volatile boolean superReady;
    public volatile boolean gadgetReady;
    public volatile boolean hyperReady;
}
