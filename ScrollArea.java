package net.jjfrags.csgocases;

import net.minecraft.client.gui.DrawContext;

/** A clipped scroll viewport with a draggable scrollbar on its right edge. */
public final class ScrollArea {
    public static final int BAR = 8;

    public int x, y, w, h, contentH;
    public double scroll;
    private boolean dragging;
    private double grab;

    public void set(int x, int y, int w, int h) {
        this.x = x;
        this.y = y;
        this.w = w;
        this.h = h;
        clamp();
    }

    public void setContent(int contentHeight) {
        this.contentH = contentHeight;
        clamp();
    }

    public int innerW() {
        return w - BAR - 2;
    }

    public int max() {
        return Math.max(0, contentH - h);
    }

    private void clamp() {
        scroll = Math.max(0, Math.min(scroll, max()));
    }

    public boolean inside(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    public boolean insideContent(double mx, double my) {
        return mx >= x && mx < x + innerW() && my >= y && my < y + h;
    }

    /** Screen Y for a Y inside the scrolled content. */
    public int toScreenY(int contentY) {
        return y + contentY - (int) Math.round(scroll);
    }

    /** Content Y for a screen Y. */
    public int toContentY(double screenY) {
        return (int) Math.floor(screenY - y + scroll);
    }

    private int thumbH() {
        if (contentH <= h) return h;
        return Math.max(16, (int) ((long) h * h / contentH));
    }

    private int thumbY() {
        int track = h - thumbH();
        int m = max();
        return y + (m == 0 ? 0 : (int) Math.round(track * scroll / m));
    }

    public void begin(DrawContext c) {
        c.enableScissor(x, y, x + innerW(), y + h);
    }

    public void end(DrawContext c) {
        c.disableScissor();
        drawBar(c);
    }

    private void drawBar(DrawContext c) {
        int bx = x + w - BAR;
        c.fill(bx, y, x + w, y + h, 0xFF14171D);
        int ty = thumbY(), th = thumbH();
        int col = dragging ? 0xFFFFC83D : (max() > 0 ? 0xFF8FA1BC : 0xFF3A404A);
        c.fill(bx + 1, ty + 1, x + w - 1, ty + th - 1, col);
    }

    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return false;
        if (mx >= x + w - BAR && mx < x + w && my >= y && my < y + h && max() > 0) {
            int ty = thumbY(), th = thumbH();
            if (my >= ty && my < ty + th) {
                grab = my - ty;
            } else {
                grab = th / 2.0; // jump so the thumb centres on the click
                moveTo(my);
            }
            dragging = true;
            return true;
        }
        return false;
    }

    private void moveTo(double my) {
        int th = thumbH();
        double track = h - th;
        double top = my - grab - y;
        double f = track <= 0 ? 0 : Math.max(0, Math.min(1, top / track));
        scroll = max() * f;
    }

    public boolean mouseDragged(double mx, double my) {
        if (!dragging) return false;
        moveTo(my);
        return true;
    }

    public void mouseReleased() {
        dragging = false;
    }

    public boolean isDragging() {
        return dragging;
    }

    public boolean mouseScrolled(double mx, double my, double amount) {
        if (!inside(mx, my) || max() == 0) return false;
        scroll -= amount * 18;
        clamp();
        return true;
    }
}
