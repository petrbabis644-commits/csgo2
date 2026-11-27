package net.jjfrags.csgocases;

import net.jjfrags.csgocases.Models.Knife;
import net.jjfrags.csgocases.Models.KnifeType;
import net.jjfrags.csgocases.Models.Save;
import net.jjfrags.csgocases.Models.Sticker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 3D view for blades and guns: drag to turn, drag stickers from the right list onto the weapon, then Apply.
 * Gun skins can be mounted on a Bow or Crossbow model; the stickers follow along.
 */
public class KnifeScreen extends Screen {
    private static final String[] SLOT_NAMES = {"Front 1", "Front 2", "Back 1", "Back 2"};
    private static final int ROW_H = 26;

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

    private final MainScreen parent;
    private final Knife knife;
    private KnifeType mount; // which model is shown (guns can switch to Bow / Crossbow)

    private final Sticker[] slots = new Sticker[4];
    private final List<Sticker> pool = new ArrayList<>();
    private boolean dirty;
    private String toast;
    private long toastUntil;

    private double yaw = 20;
    private boolean autoSpin = true;
    private boolean rotating;
    private long lastFrame;

    private Sticker held;      // sticker being dragged
    private Sticker selected;  // sticker tapped in the list (tap a slot to place it)
    private double dragX, dragY;

    private final ScrollArea list = new ScrollArea();

    private int px, py, pw, ph;
    private int vx, vy, vw, vh;
    private int rightX, rightW;
    private final R rBack = new R(), rApply = new R(), rReset = new R(), rSpin = new R(), rMount = new R();
    private final R[] rSlot = {new R(), new R(), new R(), new R()};

    public KnifeScreen(MainScreen parent, Knife knife) {
        super(Text.literal("Customize"));
        this.parent = parent;
        this.knife = knife;
        this.mount = knife.type;
        loadFromSave();
    }

    private KnifeType viewType() {
        return mount;
    }

    private void cycleMount() {
        if (!knife.type.isGun()) return;
        if (mount == knife.type) mount = KnifeType.BOW;
        else if (mount == KnifeType.BOW) mount = KnifeType.CROSSBOW;
        else mount = knife.type;
    }

    private String mountLabel() {
        if (mount == knife.type) return "Model: " + knife.type.shortName;
        return "Model: " + mount.shortName;
    }

    private TextRenderer tr() {
        return MinecraftClient.getInstance().textRenderer;
    }

    private void loadFromSave() {
        Save s = Models.Store.get();
        pool.clear();
        pool.addAll(s.stickers);
        for (int i = 0; i < 4; i++) slots[i] = knife.applied[i];
        sortPool();
        dirty = false;
        held = null;
        selected = null;
    }

    private void sortPool() {
        pool.sort(Comparator.comparingInt((Sticker s) -> -s.rarity())
                .thenComparingInt(s -> s.design.ordinal())
                .thenComparingLong(s -> -s.id));
    }

    // ================================================================== layout
    private void layout() {
        pw = Math.min(width - 8, 480);
        ph = Math.min(height - 8, 264);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        rightW = 120;
        rightX = px + pw - 6 - rightW;
        vx = px + 6;
        vy = py + 26;
        vw = rightX - 6 - vx;
        vh = ph - 26 - 6 - 36;
        rBack.set(px + 6, py + 5, 56, 16);
        rSpin.set(vx + 4, vy + vh - 18, 70, 14);
        rMount.set(vx + 78, vy + vh - 18, 110, 14);
        int slotW = (vw - 3 * 4) / 4;
        for (int i = 0; i < 4; i++) rSlot[i].set(vx + i * (slotW + 4), vy + vh + 4, slotW, 32);
        rApply.set(rightX, py + ph - 6 - 20, (rightW - 4) / 2, 20);
        rReset.set(rightX + (rightW - 4) / 2 + 4, py + ph - 6 - 20, (rightW - 4) / 2, 20);
        list.set(rightX, vy + 22, rightW, ph - 26 - 6 - 22 - 26);
        list.setContent(pool.size() * ROW_H + 2);
    }

    // ================================================================== render
    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        layout();
        TextRenderer tr = tr();
        long now = System.currentTimeMillis();
        long dt = lastFrame == 0 ? 0 : Math.min(100, now - lastFrame);
        lastFrame = now;
        if (autoSpin && !rotating && held == null) yaw += dt * 0.03;
        yaw = ((yaw % 360) + 360) % 360;

        Gfx.panel(c, px, py, pw, ph, 0xF0101319, 0xFF3A404A);
        Gfx.rect(c, px + 1, py + 1, pw - 2, 24, 0xFF181C24);
        Gfx.button(c, tr, rBack.x, rBack.y, rBack.w, rBack.h, "< BACK", rBack.in(mouseX, mouseY), true, 0xFF5A6272);
        int rc = Models.RARITY_COLORS[knife.rarity()];
        Gfx.text(c, tr, Gfx.trim(tr, knife.displayName(), pw - 190), px + 70, py + 9, rc);
        if (dirty) {
            String u = "Unsaved changes";
            Gfx.text(c, tr, u, px + pw - 8 - tr.getWidth(u), py + 9, 0xFFFFC83D);
        }

        // ---- 3D viewport
        Gfx.panel(c, vx, vy, vw, vh, 0xFF0D0F14, 0xFF2E3440);
        c.enableScissor(vx + 1, vy + 1, vx + vw - 1, vy + vh - 1);
        double cell = Math.min(Gfx.modelCell(viewType(), vw - 10, vh - 28), 9.0);
        double ox = vx + vw / 2.0, oy = vy + vh / 2.0 - 4;
        // floor line
        Gfx.rect(c, vx + 10, (int) (oy + (Gfx.model(viewType()).h / 2.0 + 1.5) * cell),
                vw - 20, 1, 0xFF1F242D);
        Gfx.drawKnife3D(c, viewType(), knife.finish, slots, ox, oy, cell, yaw, now);

        // drop target hints while dragging
        if (held != null) {
            boolean front = Math.cos(Math.toRadians(yaw)) >= 0;
            for (int k = front ? 0 : 2; k < (front ? 2 : 4); k++) {
                double[] p = Gfx.slotScreen(viewType(), k, ox, oy, cell, yaw);
                double w = Gfx.STICKER_CELLS * cell * Math.max(0.35, Math.abs(Math.cos(Math.toRadians(yaw))));
                double h = Gfx.STICKER_CELLS * cell;
                Gfx.border(c, (int) (p[0] - w / 2), (int) (p[1] - h / 2), (int) w, (int) h, 0xFFFFC83D);
            }
        }
        c.disableScissor();
        Gfx.button(c, tr, rSpin.x, rSpin.y, rSpin.w, rSpin.h, autoSpin ? "Spin: ON" : "Spin: OFF",
                rSpin.in(mouseX, mouseY), true, 0xFF5A6272);
        if (knife.type.isGun()) {
            Gfx.button(c, tr, rMount.x, rMount.y, rMount.w, rMount.h, mountLabel(),
                    rMount.in(mouseX, mouseY), true, 0xFFFFC83D);
        }
        Gfx.text(c, tr, "Drag to turn", vx + vw - 6 - tr.getWidth("Drag to turn"), vy + vh - 12, 0xFF5A6272);

        // ---- slot boxes
        for (int i = 0; i < 4; i++) {
            R r = rSlot[i];
            Sticker s = slots[i];
            boolean hover = r.in(mouseX, mouseY);
            Gfx.panel(c, r.x, r.y, r.w, r.h, hover ? 0xFF262B36 : 0xFF1A1E26,
                    s != null ? Models.RARITY_COLORS[s.rarity()] : 0xFF2E3440);
            Gfx.text(c, tr, SLOT_NAMES[i], r.x + 3, r.y + 3, 0xFF7A808C);
            if (s != null) {
                Gfx.drawSticker(c, s, r.x + 4, r.y + 12, 16, now);
                Gfx.text(c, tr, Gfx.trim(tr, s.design.label, r.w - 26), r.x + 24, r.y + 13,
                        Models.RARITY_COLORS[s.rarity()]);
                Gfx.text(c, tr, hover ? "tap = remove" : "", r.x + 24, r.y + 22, 0xFFE0475B);
            } else {
                Gfx.text(c, tr, selected != null ? "tap to place" : "empty", r.x + 6, r.y + 18,
                        selected != null ? 0xFFFFC83D : 0xFF4A505C);
            }
        }

        // ---- sticker list (right)
        Gfx.text(c, tr, "Stickers (" + pool.size() + ")", rightX, vy + 2, 0xFFFFFFFF);
        Gfx.text(c, tr, "drag onto weapon", rightX, vy + 12, 0xFF7A808C);
        list.begin(c);
        for (int i = 0; i < pool.size(); i++) {
            Sticker s = pool.get(i);
            int ry = list.toScreenY(1 + i * ROW_H);
            if (ry + ROW_H < list.y || ry > list.y + list.h) continue;
            boolean sel = s == selected;
            int col = Models.RARITY_COLORS[s.rarity()];
            Gfx.panel(c, list.x, ry, list.innerW(), ROW_H - 2, sel ? 0xFF2A3040 : 0xFF1A1E26,
                    sel ? 0xFFFFFFFF : Gfx.lerp(0xFF2E3440, col, 0.5));
            Gfx.drawSticker(c, s, list.x + 4, ry + 3, 16, now);
            Gfx.text(c, tr, Gfx.trim(tr, s.design.label, list.innerW() - 30), list.x + 26, ry + 4, 0xFFE8ECF4);
            Gfx.text(c, tr, Gfx.trim(tr, s.tier.label, list.innerW() - 30), list.x + 26, ry + 13, col);
        }
        list.end(c);
        if (pool.isEmpty()) {
            Gfx.text(c, tr, "No stickers left.", list.x + 2, list.y + 4, 0xFF7A808C);
            Gfx.text(c, tr, "Open a Sticker Capsule", list.x + 2, list.y + 16, 0xFF7A808C);
            Gfx.text(c, tr, "or Premium Case.", list.x + 2, list.y + 26, 0xFF7A808C);
        }

        Gfx.button(c, tr, rApply.x, rApply.y, rApply.w, rApply.h, "APPLY", rApply.in(mouseX, mouseY), dirty,
                0xFF2FBF6B);
        Gfx.button(c, tr, rReset.x, rReset.y, rReset.w, rReset.h, "RESET", rReset.in(mouseX, mouseY), dirty,
                0xFFE0475B);

        if (toast != null && now < toastUntil) {
            Gfx.textCentered(c, tr, toast, vx + vw / 2, vy + 4, 0xFF2FBF6B);
        }

        // ---- floating dragged sticker
        if (held != null) {
            Gfx.drawSticker(c, held, (int) dragX - 12, (int) dragY - 12, 24, now);
        }
    }

    // ================================================================== sticker logic
    private void place(int slot, Sticker s) {
        Sticker old = slots[slot];
        if (old != null) pool.add(old);
        pool.remove(s);
        slots[slot] = s;
        selected = null;
        held = null;
        dirty = true;
        sortPool();
    }

    private void removeFromSlot(int slot) {
        Sticker old = slots[slot];
        if (old == null) return;
        pool.add(old);
        slots[slot] = null;
        dirty = true;
        sortPool();
    }

    private int nearestSlot(double mx, double my) {
        Layout l = viewport();
        boolean front = Math.cos(Math.toRadians(yaw)) >= 0;
        int best = front ? 0 : 2;
        double bd = Double.MAX_VALUE;
        for (int k = front ? 0 : 2; k < (front ? 2 : 4); k++) {
            double[] p = Gfx.slotScreen(viewType(), k, l.ox, l.oy, l.cell, yaw);
            double d = Math.hypot(p[0] - mx, p[1] - my);
            if (d < bd) {
                bd = d;
                best = k;
            }
        }
        return best;
    }

    private static final class Layout {
        double ox, oy, cell;
    }

    private Layout viewport() {
        Layout l = new Layout();
        l.cell = Math.min(Gfx.modelCell(viewType(), vw - 10, vh - 28), 9.0);
        l.ox = vx + vw / 2.0;
        l.oy = vy + vh / 2.0 - 4;
        return l;
    }

    private void apply() {
        Save s = Models.Store.get();
        for (int i = 0; i < 4; i++) knife.applied[i] = slots[i];
        s.stickers.clear();
        s.stickers.addAll(pool);
        Models.Store.write();
        dirty = false;
        toast = "Applied!";
        toastUntil = System.currentTimeMillis() + 1800;
    }

    // ================================================================== input
    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        layout();
        double mx = click.x(), my = click.y();
        int b = click.button();
        if (list.mouseClicked(mx, my, b)) return true;

        if (b == 0) {
            if (rBack.in(mx, my)) {
                close();
                return true;
            }
            if (dirty && rApply.in(mx, my)) {
                apply();
                return true;
            }
            if (dirty && rReset.in(mx, my)) {
                loadFromSave();
                return true;
            }
            if (rSpin.in(mx, my)) {
                autoSpin = !autoSpin;
                return true;
            }
            if (knife.type.isGun() && rMount.in(mx, my)) {
                cycleMount();
                return true;
            }
        }
        for (int i = 0; i < 4; i++) {
            if (rSlot[i].in(mx, my)) {
                if (b == 1 || (b == 0 && selected == null)) removeFromSlot(i);
                else if (b == 0) place(i, selected);
                return true;
            }
        }
        if (b == 0 && list.insideContent(mx, my)) {
            int idx = (list.toContentY(my) - 1) / ROW_H;
            if (idx >= 0 && idx < pool.size()) {
                held = pool.get(idx);
                selected = held; // a plain tap leaves it selected for tap-to-place
                dragX = mx;
                dragY = my;
            }
            return true;
        }
        if (b == 0 && mx >= vx && mx < vx + vw && my >= vy && my < vy + vh) {
            rotating = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        double mx = click.x(), my = click.y();
        if (list.mouseDragged(mx, my)) return true;
        if (held != null) {
            dragX = mx;
            dragY = my;
            return true;
        }
        if (rotating) {
            yaw += offsetX * 1.2;
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        double mx = click.x(), my = click.y();
        list.mouseReleased();
        rotating = false;
        if (held != null) {
            Sticker s = held;
            held = null;
            boolean overView = mx >= vx && mx < vx + vw && my >= vy && my < vy + vh;
            if (overView) {
                place(nearestSlot(mx, my), s);
            }
            return true;
        }
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (list.mouseScrolled(mouseX, mouseY, verticalAmount)) return true;
        if (mouseX >= vx && mouseX < vx + vw && mouseY >= vy && mouseY < vy + vh) {
            yaw += verticalAmount * 15;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void close() {
        MinecraftClient.getInstance().setScreen(parent);
    }
}
