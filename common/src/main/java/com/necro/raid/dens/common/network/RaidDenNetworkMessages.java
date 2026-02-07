package com.necro.raid.dens.common.network;

import com.necro.raid.dens.common.network.packets.RewardPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.apache.logging.log4j.util.TriConsumer;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class RaidDenNetworkMessages {
    public static BiConsumer<ServerPlayer, Float> SYNC_HEALTH;
    public static BiConsumer<ServerPlayer, Boolean> JOIN_RAID;
    public static BiConsumer<ServerPlayer, String> REQUEST_PACKET;
    public static BiConsumer<ServerPlayer, RewardPacket> REWARD_PACKET;
    public static BiConsumer<ServerPlayer, Integer> CAPTURE_CHANCE;
    public static TriConsumer<ServerLevel, Entity, Float> RESIZE;
    public static BiConsumer<ServerPlayer, Entity> RAID_ASPECT;
    public static TriConsumer<ServerPlayer, String, String> RAID_LOG;

    public static Runnable LEAVE_RAID;
    public static BiConsumer<Boolean, String> REQUEST_RESPONSE;
    public static Consumer<Boolean> REWARD_RESPONSE;
}
