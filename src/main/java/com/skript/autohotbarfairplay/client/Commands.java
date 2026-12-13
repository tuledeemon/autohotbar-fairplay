package com.skript.autohotbarfairplay.client;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.skript.autohotbarfairplay.client.modmenu.ConfigScreen;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

public final class Commands {
   private Commands() {
   }

   public static void register() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (ClientCommandRegistrationCallback)(dispatcher, registryAccess) -> {
               LiteralArgumentBuilder<FabricClientCommandSource> root = ClientCommands.literal("autohotbar_fairplay");
               root.then(ClientCommands.literal("show").executes(ctx -> {
                  Minecraft mc = Minecraft.getInstance();
                  if (mc.player != null) {
                     InventoryScreen s = new InventoryScreen(mc.player);
                     InventoryOverlay.armFor(s);
                     mc.execute(() -> mc.setScreen(s));
                  }

                  return 1;
               }));
               root.then(
                  ClientCommands.literal("toggle")
                     .executes(
                        ctx -> {
                           ConfigManager.get().enabled = !ConfigManager.get().enabled;
                           ConfigManager.save();
                           ((FabricClientCommandSource)ctx.getSource())
                              .sendFeedback(Component.literal("§7AutoHotbar Fairplay: " + (ConfigManager.get().enabled ? "§aenabled" : "§cdisabled")));
                           return 1;
                        }
                     )
               );
               root.then(ClientCommands.literal("reload").executes(ctx -> {
                  ConfigManager.load();
                  ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§7AutoHotbar Fairplay config reloaded."));
                  return 1;
               }));
               root.then(ClientCommands.literal("config").executes(ctx -> {
                  Minecraft mc = Minecraft.getInstance();
                  mc.execute(() -> mc.setScreen(new ConfigScreen(mc.screen)));
                  return 1;
               }));
               root.then(ClientCommands.literal("help").executes(Commands::help));
               root.executes(Commands::help);
               dispatcher.register(root);
            }
         );
   }

   private static int help(CommandContext<FabricClientCommandSource> ctx) {
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§7── AutoHotbar Fairplay ──"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar_fairplay show §7— open inventory with key labels"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar_fairplay config §7— open the config GUI"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar_fairplay toggle §7— enable / disable the mod"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§f/autohotbar_fairplay reload §7— reload config from disk"));
      ((FabricClientCommandSource)ctx.getSource()).sendFeedback(Component.literal("§8Default keys: R (show layout), H (open config) — rebind in Controls."));
      return 1;
   }
}
