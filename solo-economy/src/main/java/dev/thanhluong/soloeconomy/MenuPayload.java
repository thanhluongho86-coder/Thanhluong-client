package dev.thanhluong.soloeconomy;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record MenuPayload(String menu, long balance) implements CustomPayload {
    public static final Id<MenuPayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "menu"));
    public static final PacketCodec<RegistryByteBuf, MenuPayload> CODEC = StreamCodec.composite(
            PacketCodecs.STRING_UTF8, MenuPayload::menu,
            PacketCodecs.VAR_LONG, MenuPayload::balance,
            MenuPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
