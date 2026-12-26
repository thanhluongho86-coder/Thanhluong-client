package dev.thanhluong.soloeconomy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record BlockPurchasePayload(int x, int y, int z) implements CustomPayload {
    public static final Id<BlockPurchasePayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "block_purchase"));
    public static final PacketCodec<RegistryByteBuf, BlockPurchasePayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, BlockPurchasePayload::x,
            PacketCodecs.VAR_INT, BlockPurchasePayload::y,
            PacketCodecs.VAR_INT, BlockPurchasePayload::z,
            BlockPurchasePayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
