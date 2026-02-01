package com.necro.raid.dens.common.config;

import com.necro.raid.dens.common.raids.RewardDistribution;
import me.shedaniel.autoconfig.annotation.Config;
import me.shedaniel.autoconfig.ConfigData;
import me.shedaniel.cloth.clothconfig.shadowed.blue.endless.jankson.Comment;

import java.util.HashMap;
import java.util.Map;

@Config(name="cobblemonraiddens/common")
public class RaidConfig implements ConfigData {
    @Comment("Enable natural spawning of raid dens. Default: true")
    public boolean enable_spawning = true;
    @Comment("Weighted probability of each raid tier from Tier 1 to Tier 7 per dimension. Leave empty to use overworld/default. Default: {\"minecraft:overworld\": [9.0, 15.0, 25.0, 25.0, 20.0, 5.0, 1.0]}")
    public Map<String, double[]> dimension_tier_weights = new HashMap<>(Map.of(
        "minecraft:overworld", new double[]{9.0, 15.0, 25.0, 25.0, 20.0, 5.0, 1.0}
    ));
    @Comment("How long in seconds until raid dens reset (Set to -1 for no resets). Default: 7200")
    public int reset_time = 7200;
    @Comment("Whether the raid boss and raid tier changes between resets (Options: NONE, LOCK_BOTH, LOCK_TIER, LOCK_TYPE, ALL, DESTROY). Default: DESTROY")
    public String cycle_mode = "DESTROY";
    @Comment("Whether failed raids count towards the max clears. Default: false")
    public boolean max_clears_include_fails = false;
    @Comment("Whether the reward Pokemon attributes (IVs/Shiny/etc.) are synced between all players or rolled individually. Default: false")
    public boolean sync_rewards = true;
    @Comment("Whether raid crystals can be broken. Default: true")
    public boolean can_break = true;
    @Comment("The reward distribution algorithm (RANDOM/DAMAGE/SURVIVOR). Default: RANDOM")
    public RewardDistribution reward_distribution = RewardDistribution.RANDOM;
    @Comment("The maximum number of players in a raid before shared supporting moves are disabled. Default: 4")
    public int max_players_for_support = 4;
    @Comment("Capture chance (%) per raid tier. One attempt only.")
    public Map<String, Integer> capture_chances = new HashMap<>(Map.of(
            "TIER_ONE", 1,
            "TIER_TWO", 40,
            "TIER_THREE", 35,
            "TIER_FOUR", 30,
            "TIER_FIVE", 25,
            "TIER_SIX", 20,
            "TIER_SEVEN", 15
    ));
    public int getCaptureChance(String tierName) {
        Integer value = capture_chances.get(tierName);
        if (value == null) return 35; // fallback

        // clamp 0..100
        if (value < 0) return 0;
        if (value > 100) return 100;
        return value;
    }

}
