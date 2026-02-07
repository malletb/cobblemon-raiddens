package com.necro.raid.dens.common.compat;

public enum ModCompat {
    COBBLEDOLLARS("cobbledollars"),
    DISTANT_HORIZONS("distanthorizons"),
    MEGA_SHOWDOWN("mega_showdown"),
    RCT_API("rctapi"),
    SIZE_VARIATIONS("cobblemonsizevariation"),
    RAID_DEN_KEYS("raid_den_keys");

    private final String modid;
    private boolean loaded;

    ModCompat(String modid) {
        this.modid = modid;
        this.loaded = false;
    }

    public String getModid() {
        return this.modid;
    }

    public boolean isLoaded() {
        return this.loaded;
    }

    public void setLoaded(boolean loaded) {
        this.loaded = loaded;
    }
}
