package com.skript.autohotbarfairplay.client;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AutoHotbarClient implements ClientModInitializer {
   public static final String MOD_ID = "autohotbar_fairplay";
   public static final Logger LOGGER = LoggerFactory.getLogger("autohotbar_fairplay");

   public void onInitializeClient() {
      ConfigManager.init();
      Keybinds.register();
      Commands.register();
      LOGGER.info("AutoHotbar loaded — config at {}", ConfigManager.path());
   }
}
