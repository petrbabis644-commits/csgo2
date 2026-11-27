package net.jjfrags.csgocases;

import net.jjfrags.csgocases.Models.CaseDef;
import net.jjfrags.csgocases.Models.Knife;
import net.jjfrags.csgocases.Models.Odds;
import net.jjfrags.csgocases.Models.Save;
import net.jjfrags.csgocases.Models.Sticker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/** Main menu: Cases, Inventory and Sell tabs. */
public class MainScreen extends Screen {

    private static final int CARD_W = 52, CARD_H = 50, STEP = 56, STRIP_N = 46, WIN_IDX = 39;
    private static final long OPEN_MS = 4600;
    private static final int INV_W = 60, INV_H = 52, GAP = 4;

    private static final class Drop {
        Knife knife;
        Sticker sticker;

        int rarity() {
            return knife != null ? knife.rarity() : sticker.rarity();
        }
    }

    /** One sellable thing: a weapon or a sticker. */
    private static final class SellEntry {
        Knife k;
        Sticker s;

        long id() {
            return k != null ? k.id : s.id;
        }

        int value() {
            return k != null ? Models.value(k) : Models.value(s);
        }

        int rarity() {
            return k != null ? k.rarity() : s.rarity();
        }
    }

    private static final class R {
        int x, y, w, h;

        void set(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        boolean in(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    // state
    private int tab = 0;      // 0 = cases, 1 = inventory, 2 = sell
    private int invSub = 0;   // 0 = blades, 1 = guns, 2 = stickers
    private int caseSel = 0;
    private long selKnife = -1, selSticker = -1;

    private final ScrollArea caseScroll = new ScrollArea();
    private final ScrollArea oddsScroll = new ScrollArea();
    private final ScrollArea invScroll = new ScrollArea();
    private final ScrollArea sellScroll = new ScrollArea();

    // sell tab
    private final Set<Long> sellSel = new HashSet<>();
    private List<SellEntry> sellList = new ArrayList<>();
    private long sellConfirmUntil;
    private String sellMsg;
    private long sellMsgUntil;
    private int sellCols = 1;

    // case opening
    private List<Drop> strip;
    private int stripCase = -1;
    private boolean opening, settled;
    private long openStart;
    private double jitter, settledOffset;
    private Drop pending;
    private String resultText;
    private int resultRarity;

    private List<Odds> odds;
    private int oddsCase = -1;

    private List<Knife> blades = new ArrayList<>();
    private List<Knife> guns = new ArrayList<>();
    private List<Sticker> stickers = new ArrayList<>();

    // layout
    private int px, py, pw, ph, cx, cy, cw, ch;
    private int stripX, stripY, stripW, stripH;
    private int prevX, prevY, prevW, prevH;
    private int cols = 1;
    private int sellPX, sellPY, sellPW, sellPH;
    private final R rClose = new R(), rTabCases = new R(), rTabInv = new R(), rTabSell = new R(), rHelp = new R(), rOpen = new R();
    private boolean tutorialOpen;
    private final R rSubBlades = new R(), rSubGuns = new R(), rSubStickers = new R(), rEquip = new R(), rCustom = new R();
    private final R rSellAll = new R(), rSellJunk = new R(), rSellClear = new R(), rSellDo = new R();

    private final Random random = new Random();

    public MainScreen() {
        super(Text.literal("CS Cases"));
        Models.Store.ensurePlayable();
    }

    private List<Knife> weaponList() {
        return invSub == 1 ? guns : blades;
    }

    private TextRenderer tr() {
        return MinecraftClient.getInstance().textRenderer;
    }

    private CaseDef currentCase() {
        return Models.CASES.get(caseSel);
    }

    // ================================================================== layout
    private void layout() {
        pw = Math.min(width - 8, 480);
        ph = Math.min(height - 8, 264);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        cx = px + 6;
        cy = py + 26;
        cw = pw - 12;
        ch = ph - 32;

        rClose.set(px + pw - 22, py + 5, 16, 16);
        rTabCases.set(px + 6, py + 5, 70, 16);
        rTabInv.set(px + 80, py + 5, 92, 16);
        rTabSell.set(px + 176, py + 5, 50, 16);
        rHelp.set(px + pw - 92, py + 5, 34, 16);

        // cases tab
        caseScroll.set(cx, cy, 116, ch);
        caseScroll.setContent(Models.CASES.size() * 28);
        int rx = cx + 122, rw = cw - 122;
        rOpen.set(rx, cy + 24, 130, 18);
        stripX = rx;
        stripY = cy + 48;
        stripW = rw;
        stripH = CARD_H + 4;
        int oy = stripY + stripH + 14;
        oddsScroll.set(rx, oy, rw, Math.max(24, cy + ch - oy));
        if (oddsCase != caseSel || odds == null) {
            odds = Models.oddsFor(currentCase());
            oddsCase = caseSel;
        }
        oddsScroll.setContent(odds.size() * 13 + 2);

        // inventory tab
        refreshLists();
        rSubBlades.set(cx, cy, 84, 15);
        rSubGuns.set(cx + 88, cy, 70, 15);
        rSubStickers.set(cx + 162, cy, 92, 15);
        int leftW = (int) (cw * 0.60);
        invScroll.set(cx, cy + 19, leftW, ch - 19);
        prevX = cx + leftW + 6;
        prevY = cy + 19;
        prevW = cw - leftW - 6;
        prevH = ch - 19;
        rEquip.set(prevX + 4, prevY + prevH - 42, prevW - 8, 18);
        rCustom.set(prevX + 4, prevY + prevH - 22, prevW - 8, 18);
        cols = Math.max(1, (invScroll.innerW() - GAP) / (INV_W + GAP));
        int count = invSub == 2 ? stickers.size() : weaponList().size();
        int rows = (count + cols - 1) / cols;
        invScroll.setContent(GAP + rows * (INV_H + GAP));

        // sell tab
        sellScroll.set(cx, cy, leftW, ch);
        sellCols = Math.max(1, (sellScroll.innerW() - GAP) / (INV_W + GAP));
        int sellRows = (sellList.size() + sellCols - 1) / sellCols;
        sellScroll.setContent(GAP + sellRows * (INV_H + GAP));
        sellPX = cx + leftW + 6;
        sellPY = cy;
        sellPW = cw - leftW - 6;
        sellPH = ch;
        int bx = sellPX + 4, bw = sellPW - 8, half = (bw - 4) / 2;
        rSellDo.set(bx, sellPY + sellPH - 22, bw, 18);
        rSellJunk.set(bx, sellPY + sellPH - 44, bw, 18);
        rSellAll.set(bx, sellPY + sellPH - 66, half, 18);
        rSellClear.set(bx + half + 4, sellPY + sellPH - 66, half, 18);
    }

    private void refreshLists() {
        Save s = Models.Store.get();
        blades = new ArrayList<>();
        guns = new ArrayList<>();
        for (Knife k : s.knives) {
            if (k.type.isGun()) guns.add(k);
            else blades.add(k);
        }
        Comparator<Knife> byRarity = Comparator.comparingInt((Knife k) -> -k.rarity())
                .thenComparingInt(k -> k.type.ordinal())
                .thenComparingLong(k -> -k.id);
        blades.sort(byRarity);
        guns.sort(byRarity);
        stickers = new ArrayList<>(s.stickers);
        stickers.sort(Comparator.comparingInt((Sticker k) -> -k.rarity())
                .thenComparingInt(k -> k.design.ordinal())
                .thenComparingLong(k -> -k.id));

        // everything you own, best first, for the sell tab
        sellList = new ArrayList<>();
        for (Knife k : s.knives) {
            SellEntry e = new SellEntry();
            e.k = k;
            sellList.add(e);
        }
        for (Sticker st : s.stickers) {
            SellEntry e = new SellEntry();
            e.s = st;
            sellList.add(e);
        }
        sellList.sort(Comparator.comparingInt((SellEntry e) -> -e.value()).thenComparingLong(e -> -e.id()));
        Set<Long> alive = new HashSet<>();
        for (SellEntry e : sellList) alive.add(e.id());
        sellSel.retainAll(alive);
    }

    private Knife findKnife(long id) {
        for (Knife k : weaponList()) if (k.id == id) return k;
        return null;
    }

    private Sticker findSticker(long id) {
        for (Sticker s : stickers) if (s.id == id) return s;
        return null;
    }

    // ================================================================== rendering
    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        layout();
        TextRenderer tr = tr();
        long now = System.currentTimeMillis();
        if (opening && now - openStart >= OPEN_MS) finishOpen();

        Gfx.panel(c, px, py, pw, ph, 0xF0101319, 0xFF3A404A);
        Gfx.rect(c, px + 1, py + 1, pw - 2, 24, 0xFF181C24);
        Gfx.button(c, tr, rTabCases.x, rTabCases.y, rTabCases.w, rTabCases.h, "CASES",
                tab == 0 || rTabCases.in(mouseX, mouseY), true, tab == 0 ? 0xFFFFC83D : 0xFF5A6272);
        Gfx.button(c, tr, rTabInv.x, rTabInv.y, rTabInv.w, rTabInv.h, "INVENTORY",
                tab == 1 || rTabInv.in(mouseX, mouseY), true, tab == 1 ? 0xFFFFC83D : 0xFF5A6272);
        Gfx.button(c, tr, rTabSell.x, rTabSell.y, rTabSell.w, rTabSell.h, "SELL",
                tab == 2 || rTabSell.in(mouseX, mouseY), true, tab == 2 ? 0xFFFFC83D : 0xFF5A6272);
        Gfx.button(c, tr, rHelp.x, rHelp.y, rHelp.w, rHelp.h, "HELP",
                tutorialOpen || rHelp.in(mouseX, mouseY), true, 0xFF35C4D8);
        String coins = "Coins: " + Models.Store.get().coins;
        Gfx.text(c, tr, coins, px + pw - 28 - tr.getWidth(coins), py + 9, 0xFFFFC83D);
        Gfx.button(c, tr, rClose.x, rClose.y, rClose.w, rClose.h, "X", rClose.in(mouseX, mouseY), true, 0xFFE0475B);

        if (tutorialOpen) {
            renderTutorial(c, tr);
            return;
        }

        if (tab == 0) renderCases(c, tr, mouseX, mouseY, now);
        else if (tab == 1) renderInventory(c, tr, mouseX, mouseY, now);
        else renderSell(c, tr, mouseX, mouseY, now);
    }


    private void renderTutorial(DrawContext c, TextRenderer tr) {
        int w = Math.min(width - 28, 430);
        int h = Math.min(height - 28, 205);
        int x = (width - w) / 2, y = (height - h) / 2;
        Gfx.panel(c, x, y, w, h, 0xF0141820, 0xFF35C4D8);
        Gfx.text(c, tr, "CSGO CASES — TUTORIAL", x + 12, y + 10, 0xFF35C4D8);
        String[] lines = {
                "1. Open the menu with Left Arrow (←).",
                "2. Choose Knife Crate, Guns Crate or Sticker Case.",
                "3. Press OPEN to spend coins and get a random drop.",
                "4. Open INVENTORY to inspect your knives, guns and stickers.",
                "5. Select a weapon and use CUSTOMIZE to place stickers.",
                "6. Open SELL, select items and press SELL SELECTED.",
                "7. Weapons with applied stickers are worth more when sold.",
                "8. Press HELP again or Escape to close this tutorial."
        };
        int yy = y + 31;
        for (String line : lines) {
            Gfx.text(c, tr, line, x + 14, yy, 0xFFD0D6E2);
            yy += 20;
        }
    }
    private void renderCases(DrawContext c, TextRenderer tr, int mouseX, int mouseY, long now) {
        List<CaseDef> cases = Models.CASES;
        caseScroll.begin(c);
        for (int i = 0; i < cases.size(); i++) {
            CaseDef def = cases.get(i);
            int ry = caseScroll.toScreenY(i * 28);
            if (ry + 26 < caseScroll.y || ry > caseScroll.y + caseScroll.h) continue;
            boolean sel = i == caseSel;
            Gfx.panel(c, caseScroll.x, ry, caseScroll.innerW(), 26, sel ? 0xFF262B36 : 0xFF1A1E26,
                    sel ? def.color : 0xFF2E3440);
            Gfx.rect(c, caseScroll.x + 3, ry + 3, 6, 20, def.color);
            Gfx.text(c, tr, Gfx.trim(tr, def.name, caseScroll.innerW() - 18), caseScroll.x + 13, ry + 9, 0xFFFFFFFF);
        }
        caseScroll.end(c);

        CaseDef def = currentCase();
        int rx = stripX, rw = stripW;
        Gfx.text(c, tr, Gfx.trim(tr, def.name, rw), rx, cy + 1, def.color);
        Gfx.text(c, tr, Gfx.trim(tr, def.desc, rw), rx, cy + 12, 0xFF9AA5B5);
        boolean canAfford = Models.Store.get().coins >= def.price;
        Gfx.button(c, tr, rOpen.x, rOpen.y, rOpen.w, rOpen.h, opening ? "OPENING..." : "OPEN - " + def.price + " COINS",
                rOpen.in(mouseX, mouseY), !opening && canAfford, 0xFF2FBF6B);
        if (!opening && !canAfford) {
            Gfx.text(c, tr, Gfx.trim(tr, "Not enough coins - sell items!", rw - 136), rx + 136, cy + 29, 0xFFE0475B);
        } else if (resultText != null && !opening) {
            Gfx.text(c, tr, Gfx.trim(tr, resultText, rw - 136), rx + 136, cy + 29,
                    Models.RARITY_COLORS[resultRarity]);
        }

        // roulette strip
        ensureStrip();
        Gfx.panel(c, stripX, stripY, stripW, stripH, 0xFF0D0F14, 0xFF2E3440);
        double offset = 0;
        if (opening) {
            double u = Math.min(1.0, (now - openStart) / (double) OPEN_MS);
            offset = targetOffset() * (1 - Math.pow(1 - u, 4));
        } else if (settled) {
            offset = settledOffset;
        }
        c.enableScissor(stripX + 1, stripY + 1, stripX + stripW - 1, stripY + stripH - 1);
        for (int i = 0; i < strip.size(); i++) {
            double x = stripX + 2 + i * STEP - offset;
            if (x + CARD_W < stripX || x > stripX + stripW) continue;
            drawDropCard(c, tr, strip.get(i), (int) Math.round(x), stripY + 2, now, settled && i == WIN_IDX);
        }
        c.disableScissor();
        Gfx.rect(c, stripX + stripW / 2 - 1, stripY + 1, 2, stripH - 2, 0xFFFFC83D);

        // contents list with scrollbar
        Gfx.text(c, tr, "Contents (chance per open)", rx, oddsScroll.y - 11, 0xFF9AA5B5);
        oddsScroll.begin(c);
        for (int i = 0; i < odds.size(); i++) {
            Odds o = odds.get(i);
            int ry = oddsScroll.toScreenY(1 + i * 13);
            if (ry + 13 < oddsScroll.y || ry > oddsScroll.y + oddsScroll.h) continue;
            Gfx.rect(c, oddsScroll.x, ry, oddsScroll.innerW(), 12, i % 2 == 0 ? 0xFF171A21 : 0xFF1B1F27);
            Gfx.rect(c, oddsScroll.x + 3, ry + 2, 5, 8, Models.RARITY_COLORS[o.rarity]);
            String p = String.format(Locale.ROOT, "%.2f%%", o.percent);
            int pw2 = tr.getWidth(p);
            Gfx.text(c, tr, Gfx.trim(tr, o.name, oddsScroll.innerW() - pw2 - 20), oddsScroll.x + 12, ry + 2,
                    Models.RARITY_COLORS[o.rarity]);
            Gfx.text(c, tr, p, oddsScroll.x + oddsScroll.innerW() - pw2 - 4, ry + 2, 0xFFD0D6E2);
        }
        oddsScroll.end(c);
    }

    private double targetOffset() {
        return WIN_IDX * STEP + 2 + CARD_W / 2.0 + jitter - stripW / 2.0;
    }

    private void ensureStrip() {
        if (strip != null && stripCase == caseSel) return;
        strip = new ArrayList<>();
        for (int i = 0; i < STRIP_N; i++) strip.add(randomDrop(currentCase()));
        stripCase = caseSel;
        settled = false;
    }

    private Drop randomDrop(CaseDef def) {
        Drop d = new Drop();
        if (Models.rollsSticker(def, random)) d.sticker = Models.rollSticker(def, random);
        else d.knife = Models.rollKnife(def, random);
        return d;
    }

    private void drawDropCard(DrawContext c, TextRenderer tr, Drop d, int x, int y, long now, boolean glow) {
        int rc = Models.RARITY_COLORS[d.rarity()];
        int line = glow ? 0xFFFFFFFF : Gfx.lerp(0xFF2E3440, rc, 0.5);
        if (d.knife != null) drawKnifeCard(c, tr, d.knife, x, y, CARD_W, CARD_H, now, line, false);
        else drawStickerCard(c, tr, d.sticker, x, y, CARD_W, CARD_H, now, line);
    }

    private void drawKnifeCard(DrawContext c, TextRenderer tr, Knife k, int x, int y, int w, int h, long now,
                               int lineColor, boolean equipped) {
        int rc = Models.RARITY_COLORS[k.rarity()];
        Gfx.panel(c, x, y, w, h, 0xFF1B1F27, lineColor);
        Gfx.rect(c, x + 1, y + h - 3, w - 2, 2, rc);
        double cell = Gfx.cardCell(k.type, w - 8, 30);
        int iw = Gfx.flatWidth(k.type, cell), ih = Gfx.flatHeight(k.type, cell);
        Gfx.drawKnifeFlat(c, k.type, k.finish, x + (w - iw) / 2.0, y + 3 + (30 - ih) / 2.0, cell, now);
        Gfx.textCentered(c, tr, Gfx.trim(tr, k.type.shortName, w - 2), x + w / 2, y + 32, 0xFFE8ECF4);
        Gfx.textCentered(c, tr, Gfx.trim(tr, k.finish.label, w - 2), x + w / 2, y + 40, rc);
        if (equipped) {
            Gfx.rect(c, x + 2, y + 2, 9, 10, 0xFF2FBF6B);
            Gfx.text(c, tr, "E", x + 4, y + 3, 0xFFFFFFFF);
        }
        int n = k.stickerCount();
        if (n > 0) Gfx.text(c, tr, "+" + n, x + w - 12, y + 3, 0xFFFFC83D);
    }

    private void drawStickerCard(DrawContext c, TextRenderer tr, Sticker s, int x, int y, int w, int h, long now,
                                 int lineColor) {
        int rc = Models.RARITY_COLORS[s.rarity()];
        Gfx.panel(c, x, y, w, h, 0xFF1B1F27, lineColor);
        Gfx.rect(c, x + 1, y + h - 3, w - 2, 2, rc);
        Gfx.drawSticker(c, s, x + (w - 24) / 2, y + 5, 24, now);
        Gfx.textCentered(c, tr, Gfx.trim(tr, s.design.label, w - 2), x + w / 2, y + 32, 0xFFE8ECF4);
        Gfx.textCentered(c, tr, Gfx.trim(tr, s.tier.label, w - 2), x + w / 2, y + 40, rc);
    }

    private void renderInventory(DrawContext c, TextRenderer tr, int mouseX, int mouseY, long now) {
        Gfx.button(c, tr, rSubBlades.x, rSubBlades.y, rSubBlades.w, rSubBlades.h, "Blades (" + blades.size() + ")",
                invSub == 0 || rSubBlades.in(mouseX, mouseY), true, invSub == 0 ? 0xFFFFC83D : 0xFF5A6272);
        Gfx.button(c, tr, rSubGuns.x, rSubGuns.y, rSubGuns.w, rSubGuns.h, "Guns (" + guns.size() + ")",
                invSub == 1 || rSubGuns.in(mouseX, mouseY), true, invSub == 1 ? 0xFFFFC83D : 0xFF5A6272);
        Gfx.button(c, tr, rSubStickers.x, rSubStickers.y, rSubStickers.w, rSubStickers.h,
                "Stickers (" + stickers.size() + ")",
                invSub == 2 || rSubStickers.in(mouseX, mouseY), true, invSub == 2 ? 0xFFFFC83D : 0xFF5A6272);
        int hintX = cx + 262;
        Gfx.text(c, tr, Gfx.trim(tr, "Right-click an item to customize", cx + cw - hintX),
                hintX, cy + 4, 0xFF7A808C);

        List<Knife> weapons = weaponList();
        int count = invSub == 2 ? stickers.size() : weapons.size();
        invScroll.begin(c);
        for (int idx = 0; idx < count; idx++) {
            int col = idx % cols, row = idx / cols;
            int x = invScroll.x + GAP + col * (INV_W + GAP);
            int y = invScroll.toScreenY(GAP + row * (INV_H + GAP));
            if (y + INV_H < invScroll.y || y > invScroll.y + invScroll.h) continue;
            if (invSub != 2) {
                Knife k = weapons.get(idx);
                boolean sel = k.id == selKnife;
                int rc = Models.RARITY_COLORS[k.rarity()];
                drawKnifeCard(c, tr, k, x, y, INV_W, INV_H, now, sel ? 0xFFFFFFFF : Gfx.lerp(0xFF2E3440, rc, 0.5),
                        Models.isEquipped(k));
            } else {
                Sticker s = stickers.get(idx);
                boolean sel = s.id == selSticker;
                int rc = Models.RARITY_COLORS[s.rarity()];
                drawStickerCard(c, tr, s, x, y, INV_W, INV_H, now, sel ? 0xFFFFFFFF : Gfx.lerp(0xFF2E3440, rc, 0.5));
            }
        }
        invScroll.end(c);
        if (count == 0) {
            Gfx.textCentered(c, tr, "Nothing here yet - open some cases!", invScroll.x + invScroll.innerW() / 2,
                    invScroll.y + 20, 0xFF7A808C);
        }

        // preview panel
        Gfx.panel(c, prevX, prevY, prevW, prevH, 0xFF12151B, 0xFF2E3440);
        if (invSub != 2) {
            Knife k = findKnife(selKnife);
            if (k == null) {
                Gfx.textCentered(c, tr, invSub == 1 ? "Select a gun" : "Select a blade", prevX + prevW / 2,
                        prevY + prevH / 2 - 4, 0xFF7A808C);
                return;
            }
            double cell = Math.min(Gfx.modelCell(k.type, prevW - 10, 100), 6.0);
            Gfx.drawKnife3D(c, k.type, k.finish, k.applied, prevX + prevW / 2.0, prevY + 54, cell,
                    (now / 22.0) % 360.0, now);
            int rc = Models.RARITY_COLORS[k.rarity()];
            Gfx.textCentered(c, tr, Gfx.trim(tr, k.displayName(), prevW - 6), prevX + prevW / 2, prevY + 110, rc);
            Gfx.textCentered(c, tr, Models.RARITY_NAMES[k.rarity()], prevX + prevW / 2, prevY + 121, rc);
            Gfx.textCentered(c, tr, "Stickers: " + k.stickerCount() + "/4", prevX + prevW / 2, prevY + 132,
                    0xFFB8C0CE);
            Gfx.textCentered(c, tr, "Sells for " + Models.value(k) + " coins", prevX + prevW / 2, prevY + 143,
                    0xFFFFC83D);
            if (Models.isEquipped(k)) {
                Gfx.textCentered(c, tr, "EQUIPPED", prevX + prevW / 2, prevY + 154, 0xFF2FBF6B);
            }
            Gfx.button(c, tr, rEquip.x, rEquip.y, rEquip.w, rEquip.h, Models.isEquipped(k) ? "UNEQUIP" : "EQUIP",
                    rEquip.in(mouseX, mouseY), true, 0xFF2FBF6B);
            Gfx.button(c, tr, rCustom.x, rCustom.y, rCustom.w, rCustom.h, "CUSTOMIZE (3D)",
                    rCustom.in(mouseX, mouseY), true, 0xFFFFC83D);
        } else {
            Sticker s = findSticker(selSticker);
            if (s == null) {
                Gfx.textCentered(c, tr, "Select a sticker", prevX + prevW / 2, prevY + prevH / 2 - 4, 0xFF7A808C);
                return;
            }
            int rc = Models.RARITY_COLORS[s.rarity()];
            Gfx.drawSticker(c, s, prevX + prevW / 2 - 32, prevY + 18, 64, now);
            Gfx.textCentered(c, tr, Gfx.trim(tr, s.design.label, prevW - 6), prevX + prevW / 2, prevY + 92, 0xFFFFFFFF);
            Gfx.textCentered(c, tr, s.tier.label, prevX + prevW / 2, prevY + 104, rc);
            Gfx.textCentered(c, tr, Models.RARITY_NAMES[s.rarity()], prevX + prevW / 2, prevY + 115, rc);
            Gfx.textCentered(c, tr, "Sells for " + Models.value(s) + " coins", prevX + prevW / 2, prevY + 126,
                    0xFFFFC83D);
            Gfx.textCentered(c, tr, "Put it on a blade or gun via", prevX + prevW / 2, prevY + 143, 0xFF7A808C);
            Gfx.textCentered(c, tr, "Customize (3D)", prevX + prevW / 2, prevY + 154, 0xFF7A808C);
        }
    }

    // ================================================================== sell tab
    private void drawSellCard(DrawContext c, TextRenderer tr, SellEntry e, int x, int y, int w, int h, long now,
                              boolean selected) {
        int rc = Models.RARITY_COLORS[e.rarity()];
        int line = selected ? 0xFF2FBF6B : Gfx.lerp(0xFF2E3440, rc, 0.5);
        Gfx.panel(c, x, y, w, h, selected ? 0xFF1C2A22 : 0xFF1B1F27, line);
        Gfx.rect(c, x + 1, y + h - 3, w - 2, 2, rc);
        String name;
        if (e.k != null) {
            Knife k = e.k;
            double cell = Gfx.cardCell(k.type, w - 8, 30);
            int iw = Gfx.flatWidth(k.type, cell), ih = Gfx.flatHeight(k.type, cell);
            Gfx.drawKnifeFlat(c, k.type, k.finish, x + (w - iw) / 2.0, y + 3 + (30 - ih) / 2.0, cell, now);
            name = k.type.shortName;
            int n = k.stickerCount();
            if (n > 0) Gfx.text(c, tr, "+" + n, x + w - 12, y + 3, 0xFFFFC83D);
        } else {
            Gfx.drawSticker(c, e.s, x + (w - 24) / 2, y + 5, 24, now);
            name = e.s.design.label;
        }
        Gfx.textCentered(c, tr, Gfx.trim(tr, name, w - 2), x + w / 2, y + 32, 0xFFE8ECF4);
        Gfx.textCentered(c, tr, e.value() + "c", x + w / 2, y + 40, 0xFFFFC83D);
        if (selected) {
            Gfx.rect(c, x + 2, y + 2, 9, 10, 0xFF2FBF6B);
            Gfx.text(c, tr, "S", x + 4, y + 3, 0xFFFFFFFF);
        }
    }

    private void renderSell(DrawContext c, TextRenderer tr, int mouseX, int mouseY, long now) {
        sellScroll.begin(c);
        for (int idx = 0; idx < sellList.size(); idx++) {
            int col = idx % sellCols, row = idx / sellCols;
            int x = sellScroll.x + GAP + col * (INV_W + GAP);
            int y = sellScroll.toScreenY(GAP + row * (INV_H + GAP));
            if (y + INV_H < sellScroll.y || y > sellScroll.y + sellScroll.h) continue;
            SellEntry e = sellList.get(idx);
            drawSellCard(c, tr, e, x, y, INV_W, INV_H, now, sellSel.contains(e.id()));
        }
        sellScroll.end(c);
        if (sellList.isEmpty()) {
            Gfx.textCentered(c, tr, "Nothing to sell - open some cases!", sellScroll.x + sellScroll.innerW() / 2,
                    sellScroll.y + 20, 0xFF7A808C);
        }

        Gfx.panel(c, sellPX, sellPY, sellPW, sellPH, 0xFF12151B, 0xFF2E3440);
        long total = 0;
        for (SellEntry e : sellList) if (sellSel.contains(e.id())) total += e.value();
        int mid = sellPX + sellPW / 2;
        Gfx.textCentered(c, tr, "SELL ITEMS", mid, sellPY + 6, 0xFFFFFFFF);
        Gfx.textCentered(c, tr, "Selected: " + sellSel.size(), mid, sellPY + 22, 0xFFB8C0CE);
        Gfx.textCentered(c, tr, "You get: " + total + " coins", mid, sellPY + 34, 0xFFFFC83D);
        Gfx.textCentered(c, tr, "Balance: " + Models.Store.get().coins, mid, sellPY + 46, 0xFFB8C0CE);
        Gfx.textCentered(c, tr, "Click items to select them.", mid, sellPY + 66, 0xFF7A808C);
        Gfx.textCentered(c, tr, "Stickers on sold weapons", mid, sellPY + 77, 0xFF7A808C);
        Gfx.textCentered(c, tr, "go back to your inventory.", mid, sellPY + 88, 0xFF7A808C);
        if (sellMsg != null && now < sellMsgUntil) {
            Gfx.textCentered(c, tr, Gfx.trim(tr, sellMsg, sellPW - 8), mid, sellPY + 106, 0xFF2FBF6B);
        }

        Gfx.button(c, tr, rSellAll.x, rSellAll.y, rSellAll.w, rSellAll.h, "ALL", rSellAll.in(mouseX, mouseY),
                !sellList.isEmpty(), 0xFF5A6272);
        Gfx.button(c, tr, rSellClear.x, rSellClear.y, rSellClear.w, rSellClear.h, "CLEAR",
                rSellClear.in(mouseX, mouseY), !sellSel.isEmpty(), 0xFF5A6272);
        Gfx.button(c, tr, rSellJunk.x, rSellJunk.y, rSellJunk.w, rSellJunk.h, "SELECT JUNK (<= RARE)",
                rSellJunk.in(mouseX, mouseY), !sellList.isEmpty(), 0xFF5A6272);
        boolean confirm = now < sellConfirmUntil && !sellSel.isEmpty();
        String label = sellSel.isEmpty() ? "SELL SELECTED" : confirm ? "CLICK AGAIN TO SELL" : "SELL SELECTED (" + sellSel.size() + ")";
        Gfx.button(c, tr, rSellDo.x, rSellDo.y, rSellDo.w, rSellDo.h, label, rSellDo.in(mouseX, mouseY),
                !sellSel.isEmpty(), confirm ? 0xFFE0475B : 0xFF2FBF6B);
    }

    // ================================================================== case opening
    private void startOpen() {
        CaseDef def = currentCase();
        if (!Models.Store.spend(def.price)) return;
        strip = new ArrayList<>();
        for (int i = 0; i < STRIP_N; i++) strip.add(randomDrop(def));
        pending = randomDrop(def);
        strip.set(WIN_IDX, pending);
        jitter = (random.nextDouble() - 0.5) * CARD_W * 0.7;
        stripCase = caseSel;
        opening = true;
        settled = false;
        resultText = null;
        openStart = System.currentTimeMillis();
    }

    private void finishOpen() {
        Save save = Models.Store.get();
        Drop d = pending;
        if (d.knife != null) {
            d.knife.id = Models.Store.newId();
            save.knives.add(d.knife);
            selKnife = d.knife.id;
            invSub = d.knife.type.isGun() ? 1 : 0;
            resultText = "You got: " + d.knife.displayName();
            resultRarity = d.knife.rarity();
        } else {
            d.sticker.id = Models.Store.newId();
            save.stickers.add(d.sticker);
            selSticker = d.sticker.id;
            invSub = 2;
            resultText = "You got: " + d.sticker.displayName();
            resultRarity = d.sticker.rarity();
        }
        Models.Store.write();
        Models.Store.ensurePlayable();
        opening = false;
        settled = true;
        settledOffset = targetOffset();
        pending = null;
    }

    // ================================================================== input
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        double mx = click.x(), my = click.y();
        int b = click.button();
        if (b == 0) {
            if (rClose.in(mx, my)) {
                close();
                return true;
            }
            if (rTabCases.in(mx, my)) {
                tab = 0;
                return true;
            }
            if (rTabInv.in(mx, my)) {
                tab = 1;
                return true;
            }
            if (rTabSell.in(mx, my)) {
                tab = 2;
                return true;
            }
            if (rHelp.in(mx, my)) {
                tutorialOpen = true;
                return true;
            }
        }
        if (tab == 0) return casesClick(mx, my, b);
        return tab == 1 ? invClick(mx, my, b) : sellClick(mx, my, b);
    }

    private boolean casesClick(double mx, double my, int b) {
        if (caseScroll.mouseClicked(mx, my, b)) return true;
        if (oddsScroll.mouseClicked(mx, my, b)) return true;
        if (b != 0) return false;
        if (caseScroll.insideContent(mx, my)) {
            int idx = caseScroll.toContentY(my) / 28;
            if (idx >= 0 && idx < Models.CASES.size() && !opening) {
                if (idx != caseSel) {
                    caseSel = idx;
                    strip = null;
                    oddsScroll.scroll = 0;
                }
            }
            return true;
        }
        if (rOpen.in(mx, my) && !opening) {
            if (Models.Store.get().coins >= currentCase().price) startOpen();
            return true;
        }
        return false;
    }

    private boolean invClick(double mx, double my, int b) {
        if (invScroll.mouseClicked(mx, my, b)) return true;
        if (b == 0 && rSubBlades.in(mx, my)) {
            invSub = 0;
            invScroll.scroll = 0;
            return true;
        }
        if (b == 0 && rSubGuns.in(mx, my)) {
            invSub = 1;
            invScroll.scroll = 0;
            return true;
        }
        if (b == 0 && rSubStickers.in(mx, my)) {
            invSub = 2;
            invScroll.scroll = 0;
            return true;
        }
        if (invScroll.insideContent(mx, my)) {
            int relX = (int) (mx - invScroll.x - GAP);
            int relY = invScroll.toContentY(my) - GAP;
            if (relX >= 0 && relY >= 0 && relX % (INV_W + GAP) < INV_W && relY % (INV_H + GAP) < INV_H) {
                int col = relX / (INV_W + GAP), row = relY / (INV_H + GAP);
                int idx = row * cols + col;
                if (col < cols) {
                    if (invSub != 2 && idx < weaponList().size()) {
                        Knife k = weaponList().get(idx);
                        selKnife = k.id;
                        if (b == 1) openKnifeScreen(k);
                    } else if (invSub == 2 && idx < stickers.size()) {
                        selSticker = stickers.get(idx).id;
                    }
                }
            }
            return true;
        }
        if (b == 0 && invSub != 2) {
            Knife k = findKnife(selKnife);
            if (k != null) {
                if (rEquip.in(mx, my)) {
                    Models.toggleEquip(k);
                    return true;
                }
                if (rCustom.in(mx, my)) {
                    openKnifeScreen(k);
                    return true;
                }
            }
        }
        return false;
    }

    private boolean sellClick(double mx, double my, int b) {
        if (sellScroll.mouseClicked(mx, my, b)) return true;
        if (b != 0) return false;
        long now = System.currentTimeMillis();
        if (sellScroll.insideContent(mx, my)) {
            int relX = (int) (mx - sellScroll.x - GAP);
            int relY = sellScroll.toContentY(my) - GAP;
            if (relX >= 0 && relY >= 0 && relX % (INV_W + GAP) < INV_W && relY % (INV_H + GAP) < INV_H) {
                int col = relX / (INV_W + GAP), row = relY / (INV_H + GAP);
                int idx = row * sellCols + col;
                if (col < sellCols && idx < sellList.size()) {
                    long id = sellList.get(idx).id();
                    if (!sellSel.remove(id)) sellSel.add(id);
                    sellConfirmUntil = 0;
                }
            }
            return true;
        }
        if (rSellAll.in(mx, my)) {
            sellSel.clear();
            for (SellEntry e : sellList) sellSel.add(e.id());
            sellConfirmUntil = 0;
            return true;
        }
        if (rSellJunk.in(mx, my)) {
            sellSel.clear();
            for (SellEntry e : sellList) if (e.rarity() <= 2) sellSel.add(e.id());
            sellConfirmUntil = 0;
            return true;
        }
        if (rSellClear.in(mx, my)) {
            sellSel.clear();
            sellConfirmUntil = 0;
            return true;
        }
        if (rSellDo.in(mx, my) && !sellSel.isEmpty()) {
            if (now < sellConfirmUntil) {
                int n = sellSel.size();
                int gained = Models.sell(sellSel);
                sellSel.clear();
                sellConfirmUntil = 0;
                selKnife = -1;
                selSticker = -1;
                sellMsg = "Sold " + n + (n == 1 ? " item" : " items") + " for " + gained + " coins!";
                sellMsgUntil = now + 4000;
            } else {
                sellConfirmUntil = now + 3000; // second click within 3 seconds confirms
            }
            return true;
        }
        return false;
    }

    private void openKnifeScreen(Knife k) {
        MinecraftClient.getInstance().setScreen(new KnifeScreen(this, k));
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        double mx = click.x(), my = click.y();
        if (caseScroll.mouseDragged(mx, my)) return true;
        if (oddsScroll.mouseDragged(mx, my)) return true;
        if (invScroll.mouseDragged(mx, my)) return true;
        if (sellScroll.mouseDragged(mx, my)) return true;
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        caseScroll.mouseReleased();
        oddsScroll.mouseReleased();
        invScroll.mouseReleased();
        sellScroll.mouseReleased();
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (tab == 0) {
            if (caseScroll.mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
            if (oddsScroll.mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
        } else if (tab == 1) {
            if (invScroll.mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
        } else if (sellScroll.mouseScrolled(mouseX, mouseY, verticalAmount)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (tutorialOpen && (input.key() == GLFW.GLFW_KEY_ESCAPE || input.key() == GLFW.GLFW_KEY_LEFT)) {
            tutorialOpen = false;
            return true;
        }
        if (input.key() == GLFW.GLFW_KEY_LEFT) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
