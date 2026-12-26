package dev.thanhluong.soloeconomy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradePayload(boolean sell, String itemId, int count) implements CustomPayload {
    public static final Id<TradePayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "trade"));
    public static final PacketCodec<RegistryByteBuf, TradePayload> CODEC = StreamCodec.composite(
            PacketCodecs.BOOL, TradePayload::sell,
            PacketCodecs.STRING, TradePayload::itemId,
            PacketCodecs.VAR_INT, TradePayload::count,
            TradePayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
