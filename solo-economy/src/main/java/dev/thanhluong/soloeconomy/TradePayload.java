package dev.thanhluong.soloeconomy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record TradePayload(boolean sell, String itemId, int count) implements CustomPayload {
    public static final Id<TradePayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "trade"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TradePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, TradePayload::sell,
            ByteBufCodecs.STRING_UTF8, TradePayload::itemId,
            ByteBufCodecs.VAR_INT, TradePayload::count,
            TradePayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
