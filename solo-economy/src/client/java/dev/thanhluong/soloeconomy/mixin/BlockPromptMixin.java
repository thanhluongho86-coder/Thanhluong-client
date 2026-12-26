package dev.thanhluong.soloeconomy.mixin;

import dev.thanhluong.soloeconomy.BlockConfirmScreen;
import dev.thanhluong.soloeconomy.PriceCatalog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public abstract class BlockPromptMixin {
    @Inject(method = "attackBlock", at = @At("HEAD"), cancellable = true)
    private void soloEconomy$confirmPaidBlock(BlockPos pos, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.getServer() == null || client.player == null || client.world == null) return;
        int price = PriceCatalog.blockSellPrice(client.world.getBlockState(pos).getBlock());
        if (price <= 0) return;
        String name = client.world.getBlockState(pos).getBlock().getName().getString();
        client.setScreen(new BlockConfirmScreen(pos, name, price));
        cir.setReturnValue(false);
    }
}
