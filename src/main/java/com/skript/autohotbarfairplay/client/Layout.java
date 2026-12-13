package com.skript.autohotbarfairplay.client;

import com.skript.autohotbarfairplay.client.rule.ItemRule;
import java.util.ArrayList;
import java.util.List;

public class Layout {
   public String name = "Layout";
   public String iconItemId = "minecraft:stone";
   public List<Config.SlotConfig> slots = defaultSlots();

   public Layout() {
   }

   public Layout(String name, String iconItemId) {
      this.name = name;
      this.iconItemId = iconItemId;
   }

   private static List<Config.SlotConfig> defaultSlots() {
      List<Config.SlotConfig> list = new ArrayList<>(9);

      for (int i = 0; i < 9; i++) {
         list.add(new Config.SlotConfig());
      }

      return list;
   }

   public Layout copy() {
      Layout p = new Layout();
      p.name = this.name;
      p.iconItemId = this.iconItemId;
      p.slots = new ArrayList<>(9);

      for (Config.SlotConfig s : this.slots) {
         p.slots.add(s == null ? new Config.SlotConfig() : s.copy());
      }

      while (p.slots.size() < 9) {
         p.slots.add(new Config.SlotConfig());
      }

      return p;
   }

   public void normalize() {
      if (this.name == null || this.name.isBlank()) {
         this.name = "Layout";
      }

      if (this.iconItemId == null || this.iconItemId.isBlank()) {
         this.iconItemId = "minecraft:stone";
      }

      if (this.slots == null) {
         this.slots = new ArrayList<>();
      }

      while (this.slots.size() < 9) {
         this.slots.add(new Config.SlotConfig());
      }

      while (this.slots.size() > 9) {
         this.slots.remove(this.slots.size() - 1);
      }

      for (int i = 0; i < 9; i++) {
         if (this.slots.get(i) == null) {
            this.slots.set(i, new Config.SlotConfig());
         }

         if (this.slots.get(i).rules == null) {
            this.slots.get(i).rules = new ArrayList<>();
         }

         for (ItemRule r : this.slots.get(i).rules) {
            if (r != null) {
               r.normalize();
            }
         }
      }
   }
}
