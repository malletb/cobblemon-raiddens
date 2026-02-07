package com.necro.raid.dens.common.network.packets;

import com.necro.raid.dens.common.CobblemonRaidDens;
import com.necro.raid.dens.common.client.gui.RaidDenGuiManager;
import com.necro.raid.dens.common.client.gui.screens.RaidRewardOverlay;
import com.necro.raid.dens.common.network.ClientPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public record CaptureChancePacket(int captureChance) implements CustomPacketPayload, ClientPacket {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CobblemonRaidDens.MOD_ID, "capture_chance");
    public static final Type<CaptureChancePacket> PACKET_TYPE = new Type<>(ID);
    public static final StreamCodec<FriendlyByteBuf, CaptureChancePacket> CODEC = StreamCodec.ofMember(CaptureChancePacket::write, CaptureChancePacket::read);

    public void write(FriendlyByteBuf buf) {
        buf.writeInt(this.captureChance);
    }

    public static CaptureChancePacket read(FriendlyByteBuf buf) {
        return new CaptureChancePacket(buf.readInt());
    }

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return PACKET_TYPE;
    }

    @Override
    public void handleClient() {
        if (RaidDenGuiManager.OVERLAY_QUEUE.isEmpty()) return;
        if (RaidDenGuiManager.OVERLAY_QUEUE.getFirst() instanceof RaidRewardOverlay overlay) {
            overlay.setCaptureChance(this.captureChance);
        }
    }
}
