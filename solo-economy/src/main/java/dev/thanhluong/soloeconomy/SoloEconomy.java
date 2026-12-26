package dev.thanhluong.soloeconomy;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Entry point for the standalone Solo Economy mod. */
public final class SoloEconomy implements ModInitializer {
    public static final String MOD_ID = "solo_economy";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Solo Economy initialized. Singleplayer-only economy systems are being assembled.");
    }
}
