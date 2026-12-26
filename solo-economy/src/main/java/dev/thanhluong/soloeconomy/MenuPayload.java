package dev.thanhluong.soloeconomy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

public record MenuPayload(String menu, long balance) implements CustomPayload {
    public static final Id<MenuPayload> ID = new Id<>(Identifier.of(SoloEconomy.MOD_ID, "menu"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MenuPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, MenuPayload::menu,
            ByteBufCodecs.VAR_LONG, MenuPayload::balance,
            MenuPayload::new);
    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
