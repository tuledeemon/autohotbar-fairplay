package com.skript.autohotbarfairplay.client;

import com.skript.autohotbarfairplay.client.rule.ItemRule;
import java.util.ArrayList;
import java.util.List;

public class Config {
   public boolean enabled = true;
   public boolean translucentUI = false;
   public Config.Complexity complexity = Config.Complexity.COMPLEX;
   public List<Config.SlotConfig> slots = defaultSlots();
   public List<Layout> layouts = defaultLayouts();
   public int activeLayout = 0;
   public Config.LabelPosition manualLabelPosition = Config.LabelPosition.ABOVE;
   public int manualHighlightAlpha = 102;
   public int manualHighlightColor = -13577896;

   private static List<Config.SlotConfig> defaultSlots() {
      List<Config.SlotConfig> list = new ArrayList<>(9);

      for (int i = 0; i < 9; i++) {
         list.add(new Config.SlotConfig());
      }

      return list;
   }

   private static List<Layout> defaultLayouts() {
      List<Layout> list = new ArrayList<>();
      list.add(new Layout("Layout 1", "minecraft:stone"));
      return list;
   }

   public List<Config.SlotConfig> activeSlots() {
      if (this.complexity == Config.Complexity.SIMPLE && this.layouts != null && !this.layouts.isEmpty()) {
         int idx = Math.max(0, Math.min(this.layouts.size() - 1, this.activeLayout));
         Layout p = this.layouts.get(idx);
         if (p != null && p.slots != null) {
            return p.slots;
         }
      }

      return this.slots;
   }

   public Config copy() {
      Config c = new Config();
      c.enabled = this.enabled;
      c.translucentUI = this.translucentUI;
      c.complexity = this.complexity == null ? Config.Complexity.COMPLEX : this.complexity;
      c.activeLayout = this.activeLayout;
      c.slots = new ArrayList<>(9);

      for (Config.SlotConfig s : this.slots) {
         c.slots.add(s == null ? new Config.SlotConfig() : s.copy());
      }

      while (c.slots.size() < 9) {
         c.slots.add(new Config.SlotConfig());
      }

      c.layouts = new ArrayList<>();

      for (Layout p : this.layouts == null ? new ArrayList() : this.layouts) {
         c.layouts.add(p == null ? new Layout() : p.copy());
      }

      if (c.layouts.isEmpty()) {
         c.layouts.add(new Layout("Layout 1", "minecraft:stone"));
      }

      c.manualLabelPosition = this.manualLabelPosition == null ? Config.LabelPosition.ABOVE : this.manualLabelPosition;
      c.manualHighlightAlpha = this.manualHighlightAlpha;
      c.manualHighlightColor = this.manualHighlightColor;
      return c;
   }

   public void normalize() {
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

         for (ItemRule rule : this.slots.get(i).rules) {
            if (rule != null) {
               rule.normalize();
            }
         }
      }

      if (this.complexity == null) {
         this.complexity = Config.Complexity.COMPLEX;
      }

      if (this.layouts == null) {
         this.layouts = new ArrayList<>();
      }

      if (this.layouts.isEmpty()) {
         this.layouts.add(new Layout("Layout 1", "minecraft:stone"));
      }

      while (this.layouts.size() > 9) {
         this.layouts.remove(this.layouts.size() - 1);
      }

      for (Layout p : this.layouts) {
         if (p != null) {
            p.normalize();
         }
      }

      this.activeLayout = Math.max(0, Math.min(this.layouts.size() - 1, this.activeLayout));
      if (this.manualLabelPosition == null) {
         this.manualLabelPosition = Config.LabelPosition.ABOVE;
      }

      if (this.manualHighlightAlpha < 0) {
         this.manualHighlightAlpha = 0;
      }

      if (this.manualHighlightAlpha > 255) {
         this.manualHighlightAlpha = 255;
      }
   }

   public static enum Complexity {
      COMPLEX,
      SIMPLE;
   }

   public static enum LabelPosition {
      ABOVE,
      BELOW,
      OVERLAY;
   }

   public static class SlotConfig {
      public List<ItemRule> rules = new ArrayList<>();

      public Config.SlotConfig copy() {
         Config.SlotConfig s = new Config.SlotConfig();

         for (ItemRule r : this.rules) {
            s.rules.add(r == null ? null : r.copy());
         }

         return s;
      }
   }
}
