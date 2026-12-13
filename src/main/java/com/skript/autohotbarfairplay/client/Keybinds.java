package com.skript.autohotbarfairplay.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.skript.autohotbarfairplay.client.modmenu.ConfigScreen;
import com.skript.autohotbarfairplay.client.modmenu.WheelScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public final class Keybinds {
   public static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("autohotbar_fairplay", "main"));
   public static KeyMapping SHOW_LAYOUT;
   public static KeyMapping OPEN_CONFIG;

   private Keybinds() {
   }

   public static void register() {
      SHOW_LAYOUT = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autohotbar_fairplay.show_layout", Type.KEYSYM, 82, CATEGORY));
      OPEN_CONFIG = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.autohotbar_fairplay.open_config", Type.KEYSYM, 72, CATEGORY));
      ClientTickEvents.END_CLIENT_TICK.register(Keybinds::onTick);
   }

   private static void onTick(Minecraft mc) {
      if (mc != null) {
         while (SHOW_LAYOUT.consumeClick()) {
            if (mc.screen == null && mc.player != null) {
               Config cfg = ConfigManager.get();
               if (cfg.enabled) {
                  if (cfg.complexity == Config.Complexity.SIMPLE) {
                     mc.setScreen(new WheelScreen(null, cfg, idx -> {
                        cfg.activeLayout = idx;
                        ConfigManager.save();
                        armOverlay(mc);
                     }));
                  } else {
                     armOverlay(mc);
                  }
               }
            }
         }

         while (OPEN_CONFIG.consumeClick()) {
            if (mc.screen == null) {
               mc.setScreen(new ConfigScreen(null));
            }
         }
      }
   }

   private static void armOverlay(Minecraft mc) {
      InventoryOverlay.armNext();
      if (mc.player != null) {
         mc.gui.setOverlayMessage(Component.literal("§7AutoHotbar Fairplay: open inventory to see layout"), false);
      }
   }
}
