package dev.thanhluong.solo_economy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record HudPayload(long balance, long playTicks, int players) implements CustomPayload {
    public static final Id<HudPayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "hud"));
    public static final PacketCodec<RegistryByteBuf, HudPayload> CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_LONG, HudPayload::balance,
            PacketCodecs.VAR_LONG, HudPayload::playTicks,
            PacketCodecs.VAR_INT, HudPayload::players,
            HudPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
