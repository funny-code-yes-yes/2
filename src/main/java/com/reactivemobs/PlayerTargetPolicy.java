package com.reactivemobs;

final class PlayerTargetPolicy {
    private PlayerTargetPolicy() {}

    static boolean canBeTargeted(boolean creative, boolean spectator) {
        return !creative && !spectator;
    }
}
