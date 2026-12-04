package dev.cyb3rl00m.undying.api;

/** The four states of the Undying Curse. */
public enum Form {
    NORMAL,
    GHOST,
    ZOMBIE,
    SKELETON;

    /** Ghost, Zombie and Skeleton: RPGStats is suspended in all three. */
    public boolean isUndead() {
        return this != NORMAL;
    }

    /** Zombie and Skeleton have a body that burns in the sun and obeys undead potion rules. */
    public boolean hasUndeadBody() {
        return this == ZOMBIE || this == SKELETON;
    }

    public static Form byOrdinal(int ordinal) {
        Form[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : NORMAL;
    }
}
