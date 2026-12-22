package com.drehverschluss.journeyscope.data;

/** Difficulty zone of a structure. "There is no zone here" and "not known yet" are different answers. */
public record Zone(State state, String key, int level) {
    public enum State { UNKNOWN, NONE, PRESENT }

    public static final int MAX_KEY_LENGTH = 256;
    public static final Zone UNKNOWN = new Zone(State.UNKNOWN, "", 0);
    public static final Zone NONE = new Zone(State.NONE, "", 0);

    /** @param key translation key of the zone type */
    public static Zone of(String key, int level) {
        return new Zone(State.PRESENT, key.length() > MAX_KEY_LENGTH ? key.substring(0, MAX_KEY_LENGTH) : key, Math.max(0, level));
    }

    public boolean isKnown() {
        return state != State.UNKNOWN;
    }

    public boolean isPresent() {
        return state == State.PRESENT;
    }
}
