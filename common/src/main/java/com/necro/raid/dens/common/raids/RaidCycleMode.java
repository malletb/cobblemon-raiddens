package com.necro.raid.dens.common.raids;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

public enum RaidCycleMode implements StringRepresentable {
    NONE("none", true, true),
    BUCKET("bucket", false, false),
    LOCK_BOTH("lock_both", true, true),
    LOCK_TIER("lock_tier", true, false),
    LOCK_TYPE("lock_type", false, true),
    ALL("all", false, false),
    DESTROY_BUCKET("destroy_bucket", false, false, true),
    DESTROY_LOCK_BOTH("destroy_lock_both", true, true, true),
    DESTROY_LOCK_TIER("destroy_lock_tier", true, false, true),
    DESTROY_LOCK_TYPE("destroy_lock_type", false, true, true),
    DESTROY_ALL("destroy_all", false, false, true);

    private final String id;
    private final boolean lockTier;
    private final boolean lockType;
    private final boolean destroy;

    RaidCycleMode(String id, boolean lockTier, boolean lockType) {
        this(id, lockTier, lockType, false);
    }

    RaidCycleMode(String id, boolean lockTier, boolean lockType, boolean destroy) {
        this.id = id;
        this.lockTier = lockTier;
        this.lockType = lockType;
        this.destroy = destroy;
    }

    public boolean canCycleTier() {
        return !this.lockTier;
    }

    public boolean canCycleType() {
        return !this.lockType;
    }

    public boolean isDestroyMode() {
        return this.destroy;
    }

    public boolean isBucketMode() {
        return this == BUCKET || this == DESTROY_BUCKET;
    }

    public static RaidCycleMode fromString(String name) {
        if (name == null) return NONE;
        try { return valueOf(name); }
        catch (IllegalArgumentException e) {
            for (RaidCycleMode mode : values()) {
                if (mode.getSerializedName().equalsIgnoreCase(name)) return mode;
            }
            return NONE;
        }
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.id;
    }
}
