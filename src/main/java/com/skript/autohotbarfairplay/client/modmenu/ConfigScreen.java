package com.skript.autohotbarfairplay.client.modmenu;

import com.skript.autohotbarfairplay.client.Config;
import com.skript.autohotbarfairplay.client.ConfigManager;
import com.skript.autohotbarfairplay.client.Layout;
import com.skript.autohotbarfairplay.client.rule.ItemRule;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class ConfigScreen extends Screen {
   private final Screen parent;
   private final Config working;
   private int panelW = 620;
   private int panelH = 460;
   private int panelX;
   private int panelY;
   private int tabsY;
   private int bodyY;
   private int bodyH;
   private ConfigScreen.View view = ConfigScreen.View.COMPLEX_RULES;
   private int editingLayout = -1;
   private int selectedSlot = 0;
   private int hotbarX;
   private int hotbarY;
   private int rulesAreaX;
   private int rulesAreaY;
   private int rulesAreaW;
   private int rulesAreaH;
   private double scrollY = 0.0;
   private double maxScroll = 0.0;
   private double layoutScroll = 0.0;
   private double layoutMaxScroll = 0.0;
   private Button addRuleBtn;
   private Button addLayoutBtn;
   private Button backBtn;
   private static final int RULE_ROW_H = 28;
   private static final int LAYOUT_ROW_H = 30;
   private static final int ICON_BTN = 18;
   private static final int RULE_SLOT_SIZE = 22;

   public ConfigScreen(Screen parent) {
      this(parent, ConfigManager.get());
   }

   public ConfigScreen(Screen parent, Config initial) {
      super(Component.literal("AutoHotbar"));
      this.parent = parent;
      this.working = initial.copy();
      this.view = this.working.complexity == Config.Complexity.SIMPLE ? ConfigScreen.View.LAYOUT_LIST : ConfigScreen.View.COMPLEX_RULES;
   }

   private Provider lookup() {
      Minecraft mc = Minecraft.getInstance();
      return mc.level == null ? null : mc.level.registryAccess();
   }

   private boolean glass() {
      return this.working.translucentUI;
   }

   private List<Config.SlotConfig> currentSlots() {
      return this.view == ConfigScreen.View.LAYOUT_RULES && this.editingLayout >= 0 && this.editingLayout < this.working.layouts.size()
         ? this.working.layouts.get(this.editingLayout).slots
         : this.working.slots;
   }

   protected void init() {
      this.panelW = Math.min(620, this.width - 30);
      this.panelH = Math.min(460, this.height - 30);
      this.panelX = (this.width - this.panelW) / 2;
      this.panelY = (this.height - this.panelH) / 2;
      this.tabsY = this.panelY + 42;
      this.bodyY = this.panelY + 70;
      this.bodyH = this.panelH - 70 - 50;
      this.hotbarY = this.bodyY + 8;
      this.hotbarX = this.panelX + (this.panelW - 198 - 16) / 2;
      this.rulesAreaX = this.panelX + 16;
      this.rulesAreaY = this.bodyY + 60;
      this.rulesAreaW = this.panelW - 32;
      this.rulesAreaH = this.bodyH - 60 - 28;
      int btnW = 70;
      int btnH = 20;
      int by = this.panelY + this.panelH - 28;
      this.addRenderableWidget(
         Button.builder(Component.literal("Cancel"), b -> this.onClose()).bounds(this.panelX + this.panelW - btnW * 2 - 18, by, btnW, btnH).build()
      );
      this.addRenderableWidget(Button.builder(Component.literal("Save"), b -> {
         ConfigManager.apply(this.working);
         this.onClose();
      }).bounds(this.panelX + this.panelW - btnW - 10, by, btnW, btnH).build());
      this.addRuleBtn = Button.builder(Component.literal("+ Add rule"), b -> this.openAddRule())
         .bounds(this.rulesAreaX, this.rulesAreaY + this.rulesAreaH + 4, this.rulesAreaW, 20)
         .build();
      this.addRenderableWidget(this.addRuleBtn);
      this.addLayoutBtn = Button.builder(Component.literal("+ Add layout"), b -> this.addLayout())
         .bounds(this.rulesAreaX, this.rulesAreaY + this.rulesAreaH + 4, this.rulesAreaW, 20)
         .build();
      this.addRenderableWidget(this.addLayoutBtn);
      this.backBtn = Button.builder(Component.literal("< Back"), b -> this.exitLayoutEdit()).bounds(this.panelX + 16, by, 60, 20).build();
      this.addRenderableWidget(this.backBtn);
      this.applyViewVisibility();
   }

   private void applyViewVisibility() {
      this.addRuleBtn.visible = this.view == ConfigScreen.View.COMPLEX_RULES || this.view == ConfigScreen.View.LAYOUT_RULES;
      this.addLayoutBtn.visible = this.view == ConfigScreen.View.LAYOUT_LIST;
      this.backBtn.visible = this.view == ConfigScreen.View.LAYOUT_RULES;
   }

   private void openAddRule() {
      Minecraft mc = Minecraft.getInstance();
      List<ItemRule> rules = this.currentSlots().get(this.selectedSlot).rules;
      int defaultPriority = firstEmptySlot(rules);
      mc.setScreen(new RuleEditScreen(this, null, this.glass(), defaultPriority, (priority, rule) -> this.placeRule(this.selectedSlot, priority, rule, -1)));
   }

   private void openEditRule(int ruleIdx) {
      Minecraft mc = Minecraft.getInstance();
      ItemRule existing = this.currentSlots().get(this.selectedSlot).rules.get(ruleIdx);
      mc.setScreen(new RuleEditScreen(this, existing, this.glass(), ruleIdx, (priority, rule) -> this.placeRule(this.selectedSlot, priority, rule, ruleIdx)));
   }

   private void placeRule(int slot, int priority, ItemRule rule, int oldIdx) {
      List<ItemRule> rules = this.currentSlots().get(slot).rules;
      if (oldIdx >= 0 && oldIdx < rules.size() && oldIdx != priority) {
         rules.set(oldIdx, null);
      }

      while (rules.size() <= priority) {
         rules.add(null);
      }

      rules.set(priority, rule);

      while (!rules.isEmpty() && rules.get(rules.size() - 1) == null) {
         rules.remove(rules.size() - 1);
      }
   }

   private static int firstEmptySlot(List<ItemRule> rules) {
      for (int i = 0; i < rules.size(); i++) {
         if (rules.get(i) == null) {
            return i;
         }
      }

      return rules.size();
   }

   private void addLayout() {
      if (this.working.layouts.size() < 9) {
         this.working.layouts.add(new Layout("Layout " + (this.working.layouts.size() + 1), "minecraft:stone"));
      }
   }

   private void enterLayoutEdit(int idx) {
      this.editingLayout = idx;
      this.selectedSlot = 0;
      this.scrollY = 0.0;
      this.view = ConfigScreen.View.LAYOUT_RULES;
      this.applyViewVisibility();
   }

   private void exitLayoutEdit() {
      this.editingLayout = -1;
      this.view = ConfigScreen.View.LAYOUT_LIST;
      this.applyViewVisibility();
   }

   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int rightY = this.panelY + 14;
      int tgGlassX = this.panelX + this.panelW - 36 - 16;
      if (mx >= tgGlassX && mx <= tgGlassX + 36 && my >= rightY && my <= rightY + 18) {
         this.working.translucentUI = !this.working.translucentUI;
         return true;
      } else {
         int tabW = 80;
         int tabH = 22;
         int t0x = this.panelX + 16;
         int t1x = t0x + tabW + 4;
         if (my >= this.tabsY && my <= this.tabsY + tabH) {
            if (mx >= t0x && mx <= t0x + tabW) {
               this.working.complexity = Config.Complexity.COMPLEX;
               this.view = ConfigScreen.View.COMPLEX_RULES;
               this.applyViewVisibility();
               return true;
            }

            if (mx >= t1x && mx <= t1x + tabW) {
               this.working.complexity = Config.Complexity.SIMPLE;
               this.view = ConfigScreen.View.LAYOUT_LIST;
               this.applyViewVisibility();
               return true;
            }
         }

         return this.view == ConfigScreen.View.LAYOUT_LIST
            ? this.handleLayoutListClick(mx, my, click, doubled)
            : this.handleRuleEditorClick(mx, my, click, doubled);
      }
   }

   private boolean handleRuleEditorClick(double mx, double my, MouseButtonEvent click, boolean doubled) {
      for (int i = 0; i < 9; i++) {
         int sx = this.hotbarX + i * 24;
         if (mx >= sx && mx <= sx + 22 && my >= this.hotbarY && my <= this.hotbarY + 22) {
            if (this.selectedSlot != i) {
               this.selectedSlot = i;
               this.scrollY = 0.0;
            }

            return true;
         }
      }

      if (mx >= this.rulesAreaX && mx <= this.rulesAreaX + this.rulesAreaW && my >= this.rulesAreaY && my <= this.rulesAreaY + this.rulesAreaH) {
         List<ItemRule> rules = this.currentSlots().get(this.selectedSlot).rules;
         int rowIdx = 0;

         for (int r = 0; r < rules.size(); r++) {
            if (rules.get(r) != null) {
               int ry = this.rulesAreaY + rowIdx * 28 - (int)this.scrollY;
               rowIdx++;
               if (!(my < ry) && !(my > ry + 28)) {
                  int xRight = this.rulesAreaX + this.rulesAreaW - 6;
                  int btnY = ry + 5;
                  int xDel = xRight - 18;
                  int xEdit = xDel - 18 - 4;
                  int xDown = xEdit - 18 - 4;
                  int xUp = xDown - 18 - 4;
                  if (!(my < btnY) && !(my > btnY + 18)) {
                     if (mx >= xUp && mx <= xUp + 18) {
                        if (r > 0) {
                           ItemRule tmp = rules.get(r);
                           rules.set(r, rules.get(r - 1));
                           rules.set(r - 1, tmp);
                        }

                        return true;
                     }

                     if (mx >= xDown && mx <= xDown + 18) {
                        if (r < 8) {
                           while (rules.size() <= r + 1) {
                              rules.add(null);
                           }

                           ItemRule tmp = rules.get(r);
                           rules.set(r, rules.get(r + 1));
                           rules.set(r + 1, tmp);

                           while (!rules.isEmpty() && rules.get(rules.size() - 1) == null) {
                              rules.remove(rules.size() - 1);
                           }
                        }

                        return true;
                     }

                     if (mx >= xEdit && mx <= xEdit + 18) {
                        this.openEditRule(r);
                        return true;
                     }

                     if (mx >= xDel && mx <= xDel + 18) {
                        rules.set(r, null);

                        while (!rules.isEmpty() && rules.get(rules.size() - 1) == null) {
                           rules.remove(rules.size() - 1);
                        }

                        return true;
                     }

                     return true;
                  }

                  return true;
               }
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   private boolean handleLayoutListClick(double mx, double my, MouseButtonEvent click, boolean doubled) {
      if (mx >= this.rulesAreaX && mx <= this.rulesAreaX + this.rulesAreaW && my >= this.rulesAreaY && my <= this.rulesAreaY + this.rulesAreaH) {
         for (int i = 0; i < this.working.layouts.size(); i++) {
            int ry = this.rulesAreaY + 4 + i * 30 - (int)this.layoutScroll;
            if (!(my < ry) && !(my > ry + 30)) {
               int sx = this.rulesAreaX + 6;
               int sy = ry + 4;
               if (mx >= sx && mx <= sx + 22 && my >= sy && my <= sy + 22) {
                  int idxFinal = i;
                  Minecraft.getInstance().setScreen(new ItemPickerScreen(this, this.glass(), id -> this.working.layouts.get(idxFinal).iconItemId = id));
                  return true;
               }

               int xRight = this.rulesAreaX + this.rulesAreaW - 6;
               int btnY = ry + 6;
               int xDel = xRight - 18;
               int xEdit = xDel - 18 - 4;
               int xActive = xEdit - 56 - 4;
               if (mx >= xActive && mx <= xActive + 56 && my >= btnY && my <= btnY + 18) {
                  this.working.activeLayout = i;
                  return true;
               }

               if (mx >= xEdit && mx <= xEdit + 18 && my >= btnY && my <= btnY + 18) {
                  this.enterLayoutEdit(i);
                  return true;
               }

               if (mx >= xDel && mx <= xDel + 18 && my >= btnY && my <= btnY + 18) {
                  if (this.working.layouts.size() > 1) {
                     this.working.layouts.remove(i);
                     if (this.working.activeLayout >= this.working.layouts.size()) {
                        this.working.activeLayout = this.working.layouts.size() - 1;
                     }
                  }

                  return true;
               }

               return true;
            }
         }
      }

      return super.mouseClicked(click, doubled);
   }

   public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
      if (mx >= this.rulesAreaX && mx <= this.rulesAreaX + this.rulesAreaW && my >= this.rulesAreaY && my <= this.rulesAreaY + this.rulesAreaH) {
         if (this.view == ConfigScreen.View.LAYOUT_LIST) {
            this.layoutScroll -= vAmt * 18.0;
            if (this.layoutScroll < 0.0) {
               this.layoutScroll = 0.0;
            }

            if (this.layoutScroll > this.layoutMaxScroll) {
               this.layoutScroll = this.layoutMaxScroll;
            }
         } else {
            this.scrollY -= vAmt * 18.0;
            if (this.scrollY < 0.0) {
               this.scrollY = 0.0;
            }

            if (this.scrollY > this.maxScroll) {
               this.scrollY = this.maxScroll;
            }
         }

         return true;
      } else {
         return super.mouseScrolled(mx, my, hAmt, vAmt);
      }
   }

   public void extractBackground(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractBackground(ctx, mx, my, delta);
      boolean glass = this.glass();
      ctx.fill(0, 0, this.width, this.height, glass ? 1140850688 : -1442840576);
      UiTheme.drawPanel(ctx, this.panelX, this.panelY, this.panelW, this.panelH, glass);
      ctx.text(this.font, "AutoHotbar Fairplay", this.panelX + 16, this.panelY + 14, -1, false);
      String sub = this.view == ConfigScreen.View.LAYOUT_RULES && this.editingLayout >= 0
         ? "Editing: " + this.working.layouts.get(this.editingLayout).name
         : "Keybind opens inventory with hotbar-key labels — no auto swaps.";
      ctx.text(this.font, sub, this.panelX + 16, this.panelY + 26, -7434605, false);
      int rightY = this.panelY + 14;
      int tgGlassX = this.panelX + this.panelW - 36 - 16;
      ctx.text(this.font, "Glass", tgGlassX - 35, rightY + 5, -1381654, false);
      UiTheme.drawToggle(ctx, tgGlassX, rightY, this.working.translucentUI);
      int tabW = 80;
      int tabH = 22;
      int t0x = this.panelX + 16;
      int t1x = t0x + tabW + 4;
      boolean tabComplex = this.view == ConfigScreen.View.COMPLEX_RULES;
      boolean tabSimple = this.view == ConfigScreen.View.LAYOUT_LIST || this.view == ConfigScreen.View.LAYOUT_RULES;
      this.drawTab(ctx, t0x, this.tabsY, tabW, tabH, "Complex", tabComplex, mx, my);
      this.drawTab(ctx, t1x, this.tabsY, tabW, tabH, "Simple", tabSimple, mx, my);
      if (this.view == ConfigScreen.View.LAYOUT_LIST) {
         this.drawLayoutList(ctx, mx, my);
      } else {
         this.drawRuleEditor(ctx, mx, my);
      }
   }

   private void drawTab(GuiGraphicsExtractor ctx, int x, int y, int w, int h, String label, boolean selected, int mx, int my) {
      boolean hover = mx >= x && mx <= x + w && my >= y && my <= y + h;
      int bg = selected ? -12961220 : (hover ? 1442840575 : 872415231);
      UiTheme.drawRoundRect(ctx, x, y, x + w, y + h, 5, bg);
      if (selected) {
         UiTheme.drawRoundRect(ctx, x + 4, y + h - 3, x + w - 4, y + h - 1, 1, -13577896);
      }

      int tw = this.font.width(label);
      ctx.text(this.font, label, x + (w - tw) / 2, y + (h - 8) / 2, -855310, false);
   }

   private void drawRuleEditor(GuiGraphicsExtractor ctx, int mx, int my) {
      boolean glass = this.glass();
      this.drawHotbar(ctx, mx, my);
      int hy = this.bodyY + 42;
      Config.SlotConfig sc = this.currentSlots().get(this.selectedSlot);
      int nonNull = 0;

      for (ItemRule r : sc.rules) {
         if (r != null) {
            nonNull++;
         }
      }

      ctx.text(this.font, "Slot " + (this.selectedSlot + 1), this.rulesAreaX, hy, -1, false);
      String count = nonNull + " rule" + (nonNull == 1 ? "" : "s") + " — lower # wins";
      ctx.text(this.font, count, this.rulesAreaX + 60, hy + 1, -7434605, false);
      UiTheme.drawCard(ctx, this.rulesAreaX, this.rulesAreaY, this.rulesAreaW, this.rulesAreaH, glass);
      this.drawRulesList(ctx, mx, my);
   }

   private void drawHotbar(GuiGraphicsExtractor ctx, int mx, int my) {
      boolean glass = this.glass();
      Provider lookup = this.lookup();

      for (int i = 0; i < 9; i++) {
         int sx = this.hotbarX + i * 24;
         boolean hover = mx >= sx && mx <= sx + 22 && my >= this.hotbarY && my <= this.hotbarY + 22;
         UiTheme.drawSlot(ctx, sx, this.hotbarY, hover, i == this.selectedSlot, glass);
         Config.SlotConfig sc = this.currentSlots().get(i);
         ItemRule first = null;

         for (ItemRule r : sc.rules) {
            if (r != null) {
               first = r;
               break;
            }
         }

         if (first != null) {
            ItemStack preview = UiTheme.previewStack(first, lookup);
            UiTheme.drawItemInSlot(ctx, preview, sx, this.hotbarY);
         }

         String num = String.valueOf(i + 1);
         int tw = this.font.width(num);
         ctx.text(this.font, num, sx + (22 - tw) / 2, this.hotbarY + 22 + 3, i == this.selectedSlot ? -855310 : -7434605, false);
      }
   }

   private void drawRulesList(GuiGraphicsExtractor ctx, int mx, int my) {
      List<ItemRule> rules = this.currentSlots().get(this.selectedSlot).rules;
      int contentTop = this.rulesAreaY + 6;
      int contentBottom = this.rulesAreaY + this.rulesAreaH - 6;
      int nonNull = 0;

      for (ItemRule r : rules) {
         if (r != null) {
            nonNull++;
         }
      }

      this.maxScroll = Math.max(0, nonNull * 28 - (contentBottom - contentTop));
      if (this.scrollY > this.maxScroll) {
         this.scrollY = this.maxScroll;
      }

      ctx.enableScissor(this.rulesAreaX + 2, contentTop, this.rulesAreaX + this.rulesAreaW - 2, contentBottom);
      Provider lookup = this.lookup();
      if (nonNull == 0) {
         String msg = "No rules — click \"+ Add rule\" to start";
         int tw = this.font.width(msg);
         ctx.text(this.font, msg, this.rulesAreaX + (this.rulesAreaW - tw) / 2, contentTop + 12, -7434605, false);
      }

      int row = 0;

      for (int rx = 0; rx < rules.size(); rx++) {
         if (rules.get(rx) != null) {
            int ry = contentTop + row * 28 - (int)this.scrollY;
            row++;
            if (ry + 28 >= contentTop) {
               if (ry > contentBottom) {
                  break;
               }

               this.drawRuleRow(ctx, rules.get(rx), rx, ry, mx, my, lookup);
            }
         }
      }

      ctx.disableScissor();
      this.drawScrollbar(ctx, this.scrollY, this.maxScroll);
   }

   private void drawRuleRow(GuiGraphicsExtractor ctx, ItemRule rule, int idx, int ry, int mx, int my, Provider lookup) {
      boolean glass = this.glass();
      int rowX = this.rulesAreaX + 6;
      int rowW = this.rulesAreaW - 12;
      int iconY = ry + 3;
      UiTheme.drawSlot(ctx, rowX, iconY, false, false, glass);
      ItemStack preview = UiTheme.previewStack(rule, lookup);
      UiTheme.drawItemInSlot(ctx, preview, rowX, iconY);
      String prio = "#" + (idx + 1);
      ctx.text(this.font, prio, rowX + 22 + 8, ry + 6, -7434605, false);
      int labelX = rowX + 22 + 8 + this.font.width(prio) + 8;
      String label = rule.shortLabel();
      int labelMaxW = rowX + rowW - labelX - 88 - 8;
      ctx.text(this.font, this.trimToWidth(label, labelMaxW), labelX, ry + 6, -855310, false);
      String enchSub = this.enchSummary(rule);
      if (!enchSub.isEmpty()) {
         ctx.text(this.font, enchSub, labelX, ry + 16, -7434605, false);
      }

      int xRight = rowX + rowW;
      int btnY = ry + 5;
      int xDel = xRight - 18;
      int xEdit = xDel - 18 - 4;
      int xDown = xEdit - 18 - 4;
      int xUp = xDown - 18 - 4;
      this.drawGlyphBtn(ctx, xUp, btnY, "↑", mx, my, -1381654);
      this.drawGlyphBtn(ctx, xDown, btnY, "↓", mx, my, -1381654);
      this.drawGlyphBtn(ctx, xEdit, btnY, "✎", mx, my, -1381654);
      this.drawGlyphBtn(ctx, xDel, btnY, "✕", mx, my, -47814);
   }

   private void drawLayoutList(GuiGraphicsExtractor ctx, int mx, int my) {
      boolean glass = this.glass();
      ctx.text(this.font, "Layouts", this.rulesAreaX, this.bodyY + 42, -1, false);
      String hint = this.working.layouts.size() + " / 9 — click an icon to set thumbnail";
      ctx.text(this.font, hint, this.rulesAreaX + 60, this.bodyY + 43, -7434605, false);
      UiTheme.drawCard(ctx, this.rulesAreaX, this.rulesAreaY, this.rulesAreaW, this.rulesAreaH, glass);
      int contentTop = this.rulesAreaY + 6;
      int contentBottom = this.rulesAreaY + this.rulesAreaH - 6;
      this.layoutMaxScroll = Math.max(0, this.working.layouts.size() * 30 + 8 - (contentBottom - contentTop));
      if (this.layoutScroll > this.layoutMaxScroll) {
         this.layoutScroll = this.layoutMaxScroll;
      }

      ctx.enableScissor(this.rulesAreaX + 2, contentTop, this.rulesAreaX + this.rulesAreaW - 2, contentBottom);

      for (int i = 0; i < this.working.layouts.size(); i++) {
         int ry = contentTop + i * 30 - (int)this.layoutScroll;
         if (ry + 30 >= contentTop) {
            if (ry > contentBottom) {
               break;
            }

            this.drawLayoutRow(ctx, this.working.layouts.get(i), i, ry, mx, my);
         }
      }

      ctx.disableScissor();
      this.drawScrollbar(ctx, this.layoutScroll, this.layoutMaxScroll);
   }

   private void drawLayoutRow(GuiGraphicsExtractor ctx, Layout p, int idx, int ry, int mx, int my) {
      boolean glass = this.glass();
      int sx = this.rulesAreaX + 6;
      int sy = ry + 4;
      boolean slotHover = mx >= sx && mx <= sx + 22 && my >= sy && my <= sy + 22;
      UiTheme.drawSlot(ctx, sx, sy, slotHover, false, glass);
      ItemStack icon = new ItemStack(UiTheme.parseItem(p.iconItemId == null ? "minecraft:stone" : p.iconItemId));
      UiTheme.drawItemInSlot(ctx, icon, sx, sy);
      int nameX = sx + 22 + 10;
      String name = p.name == null ? "Layout" : p.name;
      ctx.text(this.font, name, nameX, ry + 6, -855310, false);
      if (idx == this.working.activeLayout) {
         ctx.text(this.font, "active", nameX, ry + 17, -13577896, false);
      } else {
         ctx.text(this.font, "#" + (idx + 1), nameX, ry + 17, -7434605, false);
      }

      int xRight = this.rulesAreaX + this.rulesAreaW - 6;
      int btnY = ry + 6;
      int xDel = xRight - 18;
      int xEdit = xDel - 18 - 4;
      int xActive = xEdit - 56 - 4;
      boolean isActive = idx == this.working.activeLayout;
      boolean activeHover = mx >= xActive && mx <= xActive + 56 && my >= btnY && my <= btnY + 18;
      UiTheme.drawRoundRect(ctx, xActive, btnY, xActive + 56, btnY + 18, 4, isActive ? -13577896 : (activeHover ? -12040118 : -12961220));
      String btnLbl = isActive ? "active" : "set active";
      int btw = this.font.width(btnLbl);
      ctx.text(this.font, btnLbl, xActive + (56 - btw) / 2, btnY + 5, isActive ? -16777216 : -1381654, false);
      this.drawGlyphBtn(ctx, xEdit, btnY, "✎", mx, my, -1381654);
      this.drawGlyphBtn(ctx, xDel, btnY, "✕", mx, my, -47814);
   }

   private void drawScrollbar(GuiGraphicsExtractor ctx, double scroll, double max) {
      if (!(max <= 0.0)) {
         int sbX = this.rulesAreaX + this.rulesAreaW + 4;
         ctx.fill(sbX, this.rulesAreaY, sbX + 3, this.rulesAreaY + this.rulesAreaH, 872415231);
         int thumbH = (int)Math.max(20.0, this.rulesAreaH * (this.rulesAreaH / (this.rulesAreaH + max)));
         int thumbY = this.rulesAreaY + (int)((this.rulesAreaH - thumbH) * (scroll / max));
         ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, -855638017);
      }
   }

   private String enchSummary(ItemRule rule) {
      if (rule.kind != ItemRule.Kind.SPECIFIC) {
         return "";
      } else if (rule.requiredEnchants != null && !rule.requiredEnchants.isEmpty()) {
         StringBuilder sb = new StringBuilder();
         int i = 0;

         for (Entry<String, Integer> e : rule.requiredEnchants.entrySet()) {
            if (i++ > 0) {
               sb.append(", ");
            }

            String name = e.getKey();
            int colon = name.indexOf(58);
            if (colon >= 0) {
               name = name.substring(colon + 1);
            }

            sb.append(name).append(" ").append(roman(e.getValue()));
            if (sb.length() > 40) {
               sb.append("…");
               break;
            }
         }

         return sb.toString();
      } else {
         return rule.mustBeEnchanted ? "any enchant required" : "";
      }
   }

   private static String roman(int n) {
      return switch (n) {
         case 1 -> "I";
         case 2 -> "II";
         case 3 -> "III";
         case 4 -> "IV";
         case 5 -> "V";
         case 6 -> "VI";
         case 7 -> "VII";
         case 8 -> "VIII";
         case 9 -> "IX";
         case 10 -> "X";
         default -> String.valueOf(n);
      };
   }

   private void drawGlyphBtn(GuiGraphicsExtractor ctx, int x, int y, String glyph, int mx, int my, int color) {
      boolean hover = mx >= x && mx <= x + 18 && my >= y && my <= y + 18;
      UiTheme.drawGlassButton(ctx, x, y, 18, 18, hover);
      int tw = this.font.width(glyph);
      ctx.text(this.font, glyph, x + (18 - tw) / 2, y + 5, color, false);
   }

   private String trimToWidth(String s, int maxW) {
      if (this.font.width(s) <= maxW) {
         return s;
      } else {
         while (s.length() > 1 && this.font.width(s + "…") > maxW) {
            s = s.substring(0, s.length() - 1);
         }

         return s + "…";
      }
   }

   public void extractRenderState(GuiGraphicsExtractor ctx, int mx, int my, float delta) {
      super.extractRenderState(ctx, mx, my, delta);
      if (this.view == ConfigScreen.View.COMPLEX_RULES || this.view == ConfigScreen.View.LAYOUT_RULES) {
         for (int i = 0; i < 9; i++) {
            int sx = this.hotbarX + i * 24;
            if (mx >= sx && mx <= sx + 22 && my >= this.hotbarY && my <= this.hotbarY + 22) {
               Config.SlotConfig sc = this.currentSlots().get(i);
               ItemRule first = null;

               for (ItemRule r : sc.rules) {
                  if (r != null) {
                     first = r;
                     break;
                  }
               }

               if (first != null) {
                  ItemStack preview = UiTheme.previewStack(first, this.lookup());
                  if (!preview.isEmpty()) {
                     ctx.setTooltipForNextFrame(this.font, preview, mx, my);
                  }
               }
               break;
            }
         }
      }
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(this.parent);
   }

   private static enum View {
      COMPLEX_RULES,
      LAYOUT_LIST,
      LAYOUT_RULES;
   }
}
