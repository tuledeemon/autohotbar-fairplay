package com.skript.autohotbarfairplay.client.rule;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class RuleMatcher {
   private RuleMatcher() {
   }

   public static int findBestSlot(ItemRule rule, List<ItemStack> stacks, boolean[] skip, Set<String> claimedIds) {
      if (rule == null) {
         return -1;
      } else {
         return switch (rule.kind) {
            case SPECIFIC -> matchSpecific(rule, stacks, skip, claimedIds);
            case WEAPON -> matchWeapon(rule, stacks, skip, claimedIds);
            case CONDITIONAL, EMPTY -> -1;
         };
      }
   }

   private static int matchSpecific(ItemRule rule, List<ItemStack> stacks, boolean[] skip, Set<String> claimedIds) {
      Item want = parseItem(rule.itemId);
      if (want == null) {
         return -1;
      } else {
         for (int i = 0; i < stacks.size(); i++) {
            if (!skip[i]) {
               ItemStack s = stacks.get(i);
               if (!s.isEmpty() && s.is(want) && !claimedIds.contains(WeaponEval.stackSignature(s))) {
                  ItemEnchantments ench = s.getEnchantments();
                  if ((!rule.mustBeEnchanted || ench != null && !ench.isEmpty())
                     && (rule.requiredEnchants == null || rule.requiredEnchants.isEmpty() || meetsEnchantRequirements(s, rule.requiredEnchants))) {
                     return i;
                  }
               }
            }
         }

         return -1;
      }
   }

   private static boolean meetsEnchantRequirements(ItemStack s, Map<String, Integer> required) {
      for (Entry<String, Integer> e : required.entrySet()) {
         Identifier id;
         try {
            id = Identifier.parse(e.getKey());
         } catch (Exception var7) {
            return false;
         }

         ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT, id);
         int level = WeaponEval.enchLevel(s, key);
         if (level < e.getValue()) {
            return false;
         }
      }

      return true;
   }

   private static int matchWeapon(ItemRule rule, List<ItemStack> stacks, boolean[] skip, Set<String> claimedIds) {
      int best = -1;
      double bestScore = Double.NEGATIVE_INFINITY;

      for (int i = 0; i < stacks.size(); i++) {
         if (!skip[i]) {
            ItemStack s = stacks.get(i);
            if (!s.isEmpty() && WeaponEval.matchesCategory(s, rule.weaponCategory) && !claimedIds.contains(WeaponEval.stackSignature(s))) {
               double score = WeaponEval.score(s, rule.weaponCategory, rule.weaponVariant);
               if (score > bestScore) {
                  bestScore = score;
                  best = i;
               }
            }
         }
      }

      return best;
   }

   private static Item parseItem(String id) {
      if (id != null && !id.isBlank()) {
         try {
            Identifier ident = id.contains(":") ? Identifier.parse(id) : Identifier.fromNamespaceAndPath("minecraft", id);
            Item it = (Item)BuiltInRegistries.ITEM.getValue(ident);
            return it == Items.AIR && !ident.getPath().equals("air") ? null : it;
         } catch (Exception var3) {
            return null;
         }
      } else {
         return null;
      }
   }
}
