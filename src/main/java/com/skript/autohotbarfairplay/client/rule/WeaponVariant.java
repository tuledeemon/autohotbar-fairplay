package com.skript.autohotbarfairplay.client.rule;

public enum WeaponVariant {
   BEST("Best"),
   HIGHEST_DURABILITY("Highest durability"),
   FASTEST("Fastest"),
   BEST_MATERIAL("Best material"),
   BREACH("Breach"),
   DENSITY("Density"),
   HARDEST("Hardest"),
   SOFTEST("Softest"),
   MOST_AMOUNT("Most amount"),
   BLAST_RESISTANT("Blast resistant"),
   LUMINOUS("Luminous"),
   IMPALING("Impaling"),
   LOYALTY("Loyalty"),
   RIPTIDE("Riptide"),
   CHANNELING("Channeling"),
   LUNGE("Lunge");

   private final String label;

   private WeaponVariant(String label) {
      this.label = label;
   }

   public String label() {
      return this.label;
   }
}
