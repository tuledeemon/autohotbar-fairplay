package com.skript.autohotbarfairplay.client;

import com.skript.autohotbarfairplay.client.rule.ItemRule;
import com.skript.autohotbarfairplay.client.rule.RuleMatcher;
import com.skript.autohotbarfairplay.client.rule.WeaponEval;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.ItemStack;

public final class HotbarRearranger {
   private HotbarRearranger() {
   }

   public static HotbarRearranger.Plan plan(Config cfg, List<ItemStack> snapshot) {
      int[] desired = new int[9];
      Arrays.fill(desired, -1);
      boolean[] slotFilled = new boolean[9];
      boolean[] used = new boolean[36];
      int maxRules = 0;

      for (int hb = 0; hb < 9; hb++) {
         maxRules = Math.max(maxRules, cfg.activeSlots().get(hb).rules.size());
      }

      boolean[][] matched = new boolean[9][Math.max(1, maxRules)];
      boolean[] noSkip = new boolean[36];
      Set<String> noClaimed = new HashSet<>();

      for (int hb = 0; hb < 9; hb++) {
         Config.SlotConfig sc = cfg.activeSlots().get(hb);

         for (int ri = 0; ri < sc.rules.size() && ri < matched[hb].length; ri++) {
            ItemRule r = sc.rules.get(ri);
            if (r != null && (r.kind == ItemRule.Kind.SPECIFIC || r.kind == ItemRule.Kind.WEAPON)) {
               matched[hb][ri] = RuleMatcher.findBestSlot(r, snapshot, noSkip, noClaimed) != -1;
            }
         }
      }

      for (int iter = 0; iter < 16; iter++) {
         boolean changed = false;

         for (int hb = 0; hb < 9; hb++) {
            Config.SlotConfig sc = cfg.activeSlots().get(hb);

            for (int rix = 0; rix < sc.rules.size() && rix < matched[hb].length; rix++) {
               ItemRule r = sc.rules.get(rix);
               if (r != null && r.kind == ItemRule.Kind.CONDITIONAL) {
                  boolean newVal = evalCondMatched(cfg, matched, r, 0);
                  if (newVal != matched[hb][rix]) {
                     matched[hb][rix] = newVal;
                     changed = true;
                  }
               }
            }
         }

         if (!changed) {
            break;
         }
      }

      Set<String> claimedIds = new HashSet<>();

      for (int prio = 0; prio < maxRules; prio++) {
         for (int hb = 0; hb < 9; hb++) {
            if (!slotFilled[hb]) {
               Config.SlotConfig sc = cfg.activeSlots().get(hb);
               if (prio < sc.rules.size()) {
                  ItemRule rule = sc.rules.get(prio);
                  if (rule != null) {
                     resolveRuleForSlot(cfg, snapshot, used, claimedIds, desired, slotFilled, matched, hb, prio, rule, 0);
                  }
               }
            }
         }
      }

      return new HotbarRearranger.Plan(desired);
   }

   private static boolean evalRuleMatched(Config cfg, boolean[][] matched, ItemRule r, int depth) {
      if (r != null && depth <= 8) {
         return switch (r.kind) {
            case SPECIFIC, WEAPON -> {
               int hb = findRulePos(cfg, r, 0);
               int ri = findRulePos(cfg, r, 1);
               yield hb >= 0 && ri >= 0 && ri < matched[hb].length && matched[hb][ri];
            }
            case EMPTY -> false;
            case CONDITIONAL -> evalCondMatched(cfg, matched, r, depth + 1);
         };
      } else {
         return false;
      }
   }

   private static boolean evalCondMatched(Config cfg, boolean[][] matched, ItemRule r, int depth) {
      if (depth > 8) {
         return false;
      } else {
         boolean cond = condRuleMatched(matched, r.condSlot, r.condRule);
         ItemRule.Action act = cond ? r.thenAction : r.elseAction;
         int refSlot = cond ? r.thenSlot : r.elseSlot;
         int refRule = cond ? r.thenRule : r.elseRule;
         if (act == null) {
            act = ItemRule.Action.PROCEED;
         }
         return switch (act) {
            case PROCEED, STOP -> false;
            case USE_RULE -> {
               if (refSlot >= 0 && refSlot < 9) {
                  Config.SlotConfig sc = cfg.activeSlots().get(refSlot);
                  if (refRule >= 0 && refRule < sc.rules.size()) {
                     ItemRule target = sc.rules.get(refRule);
                     if (target == null) {
                        yield false;
                     } else {
                        switch (target.kind) {
                           case SPECIFIC:
                           case WEAPON:
                              yield refRule < matched[refSlot].length && matched[refSlot][refRule];
                           case EMPTY:
                              yield false;
                           case CONDITIONAL:
                              yield evalCondMatched(cfg, matched, target, depth + 1);
                           default:
                              throw new MatchException(null, null);
                        }
                     }
                  } else {
                     yield false;
                  }
               } else {
                  yield false;
               }
            }
         };
      }
   }

   private static int findRulePos(Config cfg, ItemRule r, int dim) {
      for (int hb = 0; hb < 9; hb++) {
         Config.SlotConfig sc = cfg.activeSlots().get(hb);

         for (int ri = 0; ri < sc.rules.size(); ri++) {
            if (sc.rules.get(ri) == r) {
               return dim == 0 ? hb : ri;
            }
         }
      }

      return -1;
   }

   private static void resolveRuleForSlot(
      Config cfg,
      List<ItemStack> snapshot,
      boolean[] used,
      Set<String> claimedIds,
      int[] desired,
      boolean[] slotFilled,
      boolean[][] matched,
      int hb,
      int prio,
      ItemRule rule,
      int depth
   ) {
      if (depth <= 4) {
         switch (rule.kind) {
            case SPECIFIC:
            case WEAPON:
               int found = RuleMatcher.findBestSlot(rule, snapshot, used, claimedIds);
               if (found != -1) {
                  desired[hb] = found;
                  used[found] = true;
                  claimedIds.add(WeaponEval.stackSignature(snapshot.get(found)));
                  slotFilled[hb] = true;
                  matched[hb][prio] = true;
               }
               break;
            case EMPTY:
               slotFilled[hb] = true;
               break;
            case CONDITIONAL:
               boolean cond = condRuleMatched(matched, rule.condSlot, rule.condRule);
               ItemRule.Action act = cond ? rule.thenAction : rule.elseAction;
               int refSlot = cond ? rule.thenSlot : rule.elseSlot;
               int refRule = cond ? rule.thenRule : rule.elseRule;
               applyAction(cfg, snapshot, used, claimedIds, desired, slotFilled, matched, hb, prio, act, refSlot, refRule, depth);
         }
      }
   }

   private static boolean condRuleMatched(boolean[][] matched, int slot, int rule) {
      if (slot < 0 || slot >= matched.length) {
         return false;
      } else {
         return rule >= 0 && rule < matched[slot].length ? matched[slot][rule] : false;
      }
   }

   private static void applyAction(
      Config cfg,
      List<ItemStack> snapshot,
      boolean[] used,
      Set<String> claimedIds,
      int[] desired,
      boolean[] slotFilled,
      boolean[][] matched,
      int hb,
      int prio,
      ItemRule.Action action,
      int refSlot,
      int refRule,
      int depth
   ) {
      if (action == null) {
         action = ItemRule.Action.PROCEED;
      }

      switch (action) {
         case PROCEED:
         default:
            break;
         case STOP:
            slotFilled[hb] = true;
            break;
         case USE_RULE:
            if (refSlot < 0 || refSlot >= 9) {
               return;
            }

            Config.SlotConfig slot = cfg.activeSlots().get(refSlot);
            if (refRule < 0 || refRule >= slot.rules.size()) {
               return;
            }

            ItemRule target = slot.rules.get(refRule);
            if (target == null) {
               return;
            }

            resolveRuleForSlot(cfg, snapshot, used, claimedIds, desired, slotFilled, matched, hb, prio, target, depth + 1);
      }
   }

   public static final class Plan {
      public final int[] desired;

      public Plan(int[] desired) {
         this.desired = desired;
      }
   }
}
