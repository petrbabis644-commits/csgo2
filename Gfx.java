package net.jjfrags.csgocases;

import net.jjfrags.csgocases.Models.Finish;
import net.jjfrags.csgocases.Models.KnifeType;
import net.jjfrags.csgocases.Models.Sticker;
import net.jjfrags.csgocases.Models.StickerDesign;
import net.jjfrags.csgocases.Models.StickerTier;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Drawing helpers: colours, buttons, pixel stickers and the pseudo-3D knife renderer. */
public final class Gfx {
    private Gfx() {}

    // ================================================================== colour helpers
    private static int cl(int v) {
        return v < 0 ? 0 : Math.min(v, 255);
    }

    public static int rgb(int r, int g, int b) {
        return 0xFF000000 | (cl(r) << 16) | (cl(g) << 8) | cl(b);
    }

    public static int mul(int c, double f) {
        return rgb((int) (((c >> 16) & 255) * f), (int) (((c >> 8) & 255) * f), (int) ((c & 255) * f));
    }

    public static int lerp(int a, int b, double t) {
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
        return rgb(r, g, bl);
    }

    public static int hsv(double h, double s, double v) {
        h = ((h % 1.0) + 1.0) % 1.0;
        double hh = h * 6.0;
        int i = (int) Math.floor(hh);
        double f = hh - i;
        double p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        double r, g, b;
        switch (i % 6) {
            case 0: r = v; g = t; b = p; break;
            case 1: r = q; g = v; b = p; break;
            case 2: r = p; g = v; b = t; break;
            case 3: r = p; g = q; b = v; break;
            case 4: r = t; g = p; b = v; break;
            default: r = v; g = p; b = q; break;
        }
        return rgb((int) (r * 255), (int) (g * 255), (int) (b * 255));
    }

    public static double hash01(int x, int y, int seed) {
        int h = x * 374761393 + y * 668265263 + seed * 1442695041;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= (h >>> 16);
        return (h & 0x7fffffff) / (double) 0x7fffffff;
    }

    // ================================================================== basic widgets
    public static void rect(DrawContext c, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        c.fill(x, y, x + w, y + h, color);
    }

    public static void border(DrawContext c, int x, int y, int w, int h, int color) {
        rect(c, x, y, w, 1, color);
        rect(c, x, y + h - 1, w, 1, color);
        rect(c, x, y, 1, h, color);
        rect(c, x + w - 1, y, 1, h, color);
    }

    public static void panel(DrawContext c, int x, int y, int w, int h, int fill, int line) {
        rect(c, x, y, w, h, fill);
        border(c, x, y, w, h, line);
    }

    public static void text(DrawContext c, TextRenderer tr, String s, int x, int y, int color) {
        c.drawText(tr, s, x, y, color, true);
    }

    public static void textCentered(DrawContext c, TextRenderer tr, String s, int cx, int y, int color) {
        c.drawText(tr, s, cx - tr.getWidth(s) / 2, y, color, true);
    }

    public static String trim(TextRenderer tr, String s, int maxW) {
        if (tr.getWidth(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && tr.getWidth(t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }

    public static void button(DrawContext c, TextRenderer tr, int x, int y, int w, int h,
                              String label, boolean hover, boolean enabled, int accent) {
        int bg = !enabled ? 0xFF23262D : hover ? lerp(0xFF2B303A, accent, 0.45) : 0xFF2B303A;
        panel(c, x, y, w, h, bg, enabled ? accent : 0xFF3A3F49);
        textCentered(c, tr, label, x + w / 2, y + (h - 8) / 2, enabled ? 0xFFFFFFFF : 0xFF7A808C);
    }

    // ================================================================== stickers
    public static int letterColor(char ch) {
        switch (ch) {
            case 'W': return 0xFFF2F2F2;
            case 'K': return 0xFF15151A;
            case 'R': return 0xFFE53950;
            case 'Y': return 0xFFFFD33D;
            case 'O': return 0xFFFF8A2B;
            case 'G': return 0xFF3DBE5A;
            case 'B': return 0xFF3A7BFF;
            case 'C': return 0xFF45E0F0;
            case 'P': return 0xFFFF8FB8;
            case 'D': return 0xFF5A6272;
            default: return 0xFFFFFFFF;
        }
    }

    /** Colour of one sticker pixel (0 = transparent). Holo tiers animate over time. */
    public static int stickerPixel(StickerDesign d, StickerTier t, int px, int py, long time) {
        char ch = d.art[py].charAt(px);
        if (ch == '.') return 0;
        int base = letterColor(ch);
        switch (t) {
            case GLITTER: {
                double s = hash01(px, py, (int) (time / 140));
                return s > 0.88 ? lerp(base, 0xFFFFFFFF, 0.85) : base;
            }
            case FOIL: {
                double band = 0.5 + 0.5 * Math.sin((px + py) * 0.9 + time / 260.0);
                return lerp(mul(base, 0.85), 0xFFFFF4C8, band * 0.45);
            }
            case HOLO: {
                double hue = (px + py) / 16.0 + time / 2500.0;
                return lerp(base, hsv(hue, 0.55, 1.0), 0.55);
            }
            case TITAN_HOLO: {
                double hue = (px - py) / 10.0 + time / 900.0;
                int c = lerp(base, hsv(hue, 0.85, 1.0), 0.65);
                double shine = Math.max(0, Math.sin((px + py) * 0.8 - time / 180.0));
                return lerp(c, 0xFFFFFFFF, shine * 0.55);
            }
            default:
                return base;
        }
    }

    public static int tierBorder(StickerTier t, long time) {
        if (t == StickerTier.TITAN_HOLO) return hsv(time / 1200.0, 0.7, 1.0);
        return Models.RARITY_COLORS[t.rarity];
    }

    /** Draws a sticker icon. size should be a multiple of 8 for crisp pixels. */
    public static void drawSticker(DrawContext c, Sticker s, int x, int y, int size, long time) {
        int u = Math.max(1, size / 8);
        int total = u * 8;
        panel(c, x - 1, y - 1, total + 2, total + 2, 0xFF191C22, tierBorder(s.tier, time));
        for (int py = 0; py < 8; py++) {
            for (int px = 0; px < 8; px++) {
                int col = stickerPixel(s.design, s.tier, px, py, time);
                if (col != 0) rect(c, x + px * u, y + py * u, u, u, col);
            }
        }
    }

    // ================================================================== knife colours
    // palette order: base, light, dark, edge, handle, accent
    private static final Map<Finish, int[]> PALETTES = new EnumMap<>(Finish.class);

    static {
        PALETTES.put(Finish.RUBY, new int[]{0xFFC4122F, 0xFFFF5470, 0xFF6B0A1A, 0xFFFFC9D3, 0xFF7E0E22, 0xFFFFB3C0});
        PALETTES.put(Finish.EMERALD, new int[]{0xFF14A857, 0xFF58F09A, 0xFF085A2B, 0xFFD0FFE4, 0xFF0B6B33, 0xFFB8FFD6});
        PALETTES.put(Finish.BLACK_ICE, new int[]{0xFF181B22, 0xFF3A4252, 0xFF0A0B0F, 0xFFB8E4FF, 0xFF14161C, 0xFF6EC3F5});
        PALETTES.put(Finish.ICED_OUT, new int[]{0xFFBFE6FA, 0xFFFFFFFF, 0xFF86C7E8, 0xFFFFFFFF, 0xFF9AD6F2, 0xFFFFFFFF});
    }

    public static int knifeColor(Finish f, char part, int cx, int cy, long time) {
        int[] p = PALETTES.get(f);
        int base = p[0], light = p[1], dark = p[2], edge = p[3], handle = p[4], accent = p[5];
        double facet = ((cx * 3 + cy * 5) % 7) / 6.0;
        int col;
        switch (part) {
            case 'E': col = edge; break;
            case 'T': col = dark; break;
            case 'F': col = lerp(base, dark, 0.55); break;
            case 'B': col = lerp(base, light, facet * 0.55); break;
            case 'H': col = lerp(handle, light, facet * 0.25); break;
            case 'R': col = lerp(accent, handle, 0.4); break;
            default: col = accent; break; // G, P
        }
        switch (f) {
            case RUBY:
            case EMERALD: {
                double g = (((cx + cy) - time / 120.0) % 20 + 20) % 20;
                if (g < 1.5) col = lerp(col, 0xFFFFFFFF, 0.35);
                break;
            }
            case BLACK_ICE: {
                double fr = (((cx + cy * 0.6) - time / 90.0) % 16 + 16) % 16;
                if (fr < 2.2) col = lerp(col, 0xFFBFE9FF, 0.55 * (1 - fr / 2.2));
                if (hash01(cx, cy, 3) > 0.92) col = lerp(col, 0xFF9FD8FF, 0.5);
                break;
            }
            case ICED_OUT: {
                double ph = hash01(cx, cy, 5) * 6.283;
                double tw = 0.5 + 0.5 * Math.sin(time / 170.0 + ph);
                col = lerp(col, 0xFFFFFFFF, 0.35 * tw);
                if (tw > 0.93) col = 0xFFFFFFFF;
                else if (tw < 0.12 && hash01(cx, cy, 9) > 0.8) col = hsv(hash01(cx, cy, 11) + time / 2000.0, 0.45, 1.0);
                break;
            }
            default:
                break;
        }
        return col;
    }

    // ================================================================== knife models
    static final class Box {
        final int cx, cy;
        final double zc, t;
        final char part;

        Box(int cx, int cy, double zc, double t, char part) {
            this.cx = cx;
            this.cy = cy;
            this.zc = zc;
            this.t = t;
            this.part = part;
        }
    }

    public static final class Model {
        final List<Box> boxes = new ArrayList<>();
        char[][] grid;
        double[][] extent; // thickness used for hiding interior side faces
        int w, h;
        double[][] slots = new double[2][2]; // sticker centres in cell units
        int[] order;
        double[] depth;
        double bodyT = 0.8;   // thickness of flat body parts (guns are chunkier than blades)
        double handleT = 2.6; // thickness of 'H' parts
        double guardT = 2.9;  // thickness of 'G' and 'P' parts
        double stickZ = 0.43; // how far in front of / behind the body stickers sit
    }

    private static final Map<KnifeType, Model> MODELS = new EnumMap<>(KnifeType.class);

    public static Model model(KnifeType t) {
        Model m = MODELS.get(t);
        if (m == null) {
            m = build(t);
            MODELS.put(t, m);
        }
        return m;
    }

    private static char[][] newGrid(int w, int h) {
        char[][] g = new char[h][w];
        for (char[] r : g) Arrays.fill(r, '.');
        return g;
    }

    private static void rectFill(char[][] g, int x0, int y0, int x1, int y1, char p) {
        for (int y = y0; y <= y1; y++)
            for (int x = x0; x <= x1; x++)
                if (y >= 0 && y < g.length && x >= 0 && x < g[0].length) g[y][x] = p;
    }

    private static void ring(char[][] g, double cx, double cy, double rin, double rout, char p) {
        for (int y = 0; y < g.length; y++)
            for (int x = 0; x < g[0].length; x++) {
                double d = Math.hypot(x + 0.5 - cx, y + 0.5 - cy);
                if (d > rin && d <= rout) g[y][x] = p;
            }
    }

    private static void set(char[][] g, int x, int y, char p) {
        if (y >= 0 && y < g.length && x >= 0 && x < g[0].length) g[y][x] = p;
    }

    private static Model build(KnifeType t) {
        Model m = new Model();
        boolean split = false;
        switch (t) {
            case BAYONET: {
                m.w = 34;
                m.h = 16;
                char[][] g = newGrid(m.w, m.h);
                rectFill(g, 0, 6, 1, 9, 'G');
                rectFill(g, 2, 6, 10, 9, 'H');
                set(g, 4, 7, 'P');
                set(g, 8, 7, 'P');
                rectFill(g, 11, 4, 12, 11, 'G');
                for (int x = 13; x <= 32; x++) {
                    int top = 5, bot = 10;
                    if (x > 27) {
                        int k = x - 27;
                        top = 5 + (k + 1) / 2;
                        bot = 10 - k / 2;
                    }
                    for (int y = top; y <= bot; y++) {
                        char p = (y == top) ? 'T' : (y == bot) ? 'E' : (y == 7 && x >= 14 && x <= 25) ? 'F' : 'B';
                        g[y][x] = p;
                    }
                }
                m.grid = g;
                m.slots[0] = new double[]{18.5, 7.5};
                m.slots[1] = new double[]{24.5, 7.5};
                break;
            }
            case KARAMBIT: {
                m.w = 34;
                m.h = 22;
                char[][] g = newGrid(m.w, m.h);
                ring(g, 3.5, 11.5, 1.5, 3.4, 'R');
                rectFill(g, 6, 10, 15, 13, 'H');
                set(g, 9, 11, 'P');
                set(g, 12, 11, 'P');
                rectFill(g, 15, 9, 16, 14, 'G');
                for (int x = 17; x <= 33; x++) {
                    int tt = x - 17;
                    double yc = 11.5 + tt * tt / 34.0;
                    double hh = Math.max(0.5, 2.6 - tt * 0.14);
                    int top = (int) Math.round(yc - hh), bot = (int) Math.round(yc + hh);
                    for (int y = top; y <= bot; y++) {
                        if (y < 0 || y >= m.h) continue;
                        g[y][x] = (y == top) ? 'E' : (y == bot) ? 'T' : 'B';
                    }
                }
                m.grid = g;
                m.slots[0] = new double[]{19.5, 11.5 + 2.5 * 2.5 / 34.0 + 0.5};
                m.slots[1] = new double[]{24.5, 11.5 + 7.5 * 7.5 / 34.0 + 0.5};
                break;
            }
            case BUTTERFLY: {
                m.w = 34;
                m.h = 16;
                split = true;
                char[][] g = newGrid(m.w, m.h);
                rectFill(g, 1, 6, 12, 10, 'H');
                set(g, 2, 8, 'P');
                set(g, 7, 8, 'P');
                set(g, 12, 8, 'P');
                rectFill(g, 13, 5, 14, 11, 'G');
                for (int x = 15; x <= 31; x++) {
                    int top = 6, bot = 10;
                    if (x > 26) {
                        int k = x - 26;
                        top = 6 + (k + 1) / 2;
                        bot = 10 - k / 3;
                    }
                    for (int y = top; y <= bot; y++) {
                        char p = (y == top) ? 'T' : (y == bot) ? 'E' : (y == 8 && x >= 16 && x <= 24) ? 'F' : 'B';
                        g[y][x] = p;
                    }
                }
                m.grid = g;
                m.slots[0] = new double[]{19.5, 8.0};
                m.slots[1] = new double[]{24.5, 8.0};
                break;
            }
            case AWP:
            case AK47:
            case M4:
            case NEGEV:
            case BOW:
            case CROSSBOW: { // art lives in Shapes.java
                Shapes.Spec sp = Shapes.of(t.name());
                m.w = sp.art[0].length();
                m.h = sp.art.length;
                char[][] g = newGrid(m.w, m.h);
                for (int y = 0; y < m.h; y++)
                    for (int x = 0; x < m.w; x++) g[y][x] = sp.art[y].charAt(x);
                m.grid = g;
                m.slots = sp.slots;
                m.bodyT = sp.bodyT;
                m.handleT = 2.2;
                m.guardT = 2.2;
                m.stickZ = sp.bodyT / 2 + 0.03;
                break;
            }
            default: { // TALON
                m.w = 34;
                m.h = 20;
                char[][] g = newGrid(m.w, m.h);
                ring(g, 3.5, 14.5, 1.4, 3.2, 'R');
                rectFill(g, 6, 13, 15, 16, 'H');
                set(g, 9, 14, 'P');
                set(g, 12, 14, 'P');
                rectFill(g, 16, 12, 17, 17, 'G');
                for (int x = 18; x <= 33; x++) {
                    int tt = x - 18;
                    double yc = 14.5 - tt * tt / 30.0;
                    double hh = Math.max(0.5, 2.6 - tt * 0.12);
                    int top = (int) Math.round(yc - hh), bot = (int) Math.round(yc + hh);
                    for (int y = top; y <= bot; y++) {
                        if (y < 0 || y >= m.h) continue;
                        g[y][x] = (y == top) ? 'T' : (y == bot) ? 'E' : 'B';
                    }
                }
                m.grid = g;
                m.slots[0] = new double[]{21.5, 14.5 - 3.0 * 3.0 / 30.0 + 0.5};
                m.slots[1] = new double[]{26.5, 14.5 - 8.0 * 8.0 / 30.0 + 0.5};
                break;
            }
        }
        // grid -> boxes
        m.extent = new double[m.h][m.w];
        for (int y = 0; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                char p = m.grid[y][x];
                if (p == '.') continue;
                switch (p) {
                    case 'H':
                        if (split) {
                            m.boxes.add(new Box(x, y, 0.95, 0.9, 'H'));
                            m.boxes.add(new Box(x, y, -0.95, 0.9, 'H'));
                            if (x >= 6) m.boxes.add(new Box(x, y, 0, 0.8, 'B'));
                            m.extent[y][x] = 2.8;
                        } else {
                            m.boxes.add(new Box(x, y, 0, m.handleT, 'H'));
                            m.extent[y][x] = m.handleT;
                        }
                        break;
                    case 'G':
                    case 'P':
                        m.boxes.add(new Box(x, y, 0, m.guardT, p));
                        m.extent[y][x] = m.guardT;
                        break;
                    case 'R':
                        m.boxes.add(new Box(x, y, 0, 1.4, 'R'));
                        m.extent[y][x] = 1.4;
                        break;
                    default:
                        m.boxes.add(new Box(x, y, 0, m.bodyT, p));
                        m.extent[y][x] = m.bodyT;
                        break;
                }
            }
        }
        m.order = new int[m.boxes.size()];
        for (int i = 0; i < m.order.length; i++) m.order[i] = i;
        m.depth = new double[m.boxes.size()];
        return m;
    }

    // ================================================================== 3D drawing
    public static final double STICKER_CELLS = 2.6;

    private static void fillF(DrawContext c, double xa, double ya, double xb, double yb, int color) {
        int x1 = (int) Math.round(Math.min(xa, xb));
        int x2 = (int) Math.round(Math.max(xa, xb));
        int y1 = (int) Math.round(Math.min(ya, yb));
        int y2 = (int) Math.round(Math.max(ya, yb));
        if (x2 <= x1) x2 = x1 + 1;
        if (y2 <= y1) y2 = y1 + 1;
        c.fill(x1, y1, x2, y2, color);
    }

    /**
     * Draws a knife rotated around the vertical axis. (ox, oy) is the screen centre.
     * Under a pure Y rotation every face is an axis aligned rectangle, so only fill() is needed.
     */
    public static void drawKnife3D(DrawContext c, KnifeType type, Finish fin, Sticker[] stickers,
                                   double ox, double oy, double cell, double yawDeg, long time) {
        Model m = model(type);
        double yaw = Math.toRadians(yawDeg);
        double co = Math.cos(yaw), si = Math.sin(yaw);
        double mx = m.w / 2.0, my = m.h / 2.0;
        int n = m.boxes.size();
        for (int i = 0; i < n; i++) {
            Box b = m.boxes.get(i);
            double lx = b.cx + 0.5 - mx;
            m.depth[i] = -lx * si + b.zc * co;
        }
        // insertion sort, far to near (nearly sorted frame to frame)
        for (int i = 1; i < n; i++) {
            int key = m.order[i];
            double kd = m.depth[key];
            int j = i - 1;
            while (j >= 0 && m.depth[m.order[j]] > kd) {
                m.order[j + 1] = m.order[j];
                j--;
            }
            m.order[j + 1] = key;
        }
        double frontShade = 0.72 + 0.28 * Math.abs(co);
        double sideShade = 0.45 + 0.30 * Math.abs(si);
        boolean frontVisible = co >= 0;
        for (int oi = 0; oi < n; oi++) {
            Box b = m.boxes.get(m.order[oi]);
            double lx = b.cx + 0.5 - mx;
            double ly = b.cy + 0.5 - my;
            int color = knifeColor(fin, b.part, b.cx, b.cy, time);
            double y1 = oy + (ly - 0.5) * cell, y2 = oy + (ly + 0.5) * cell;
            // side face
            if (Math.abs(si) * b.t * cell >= 0.5) {
                int nxCell = si >= 0 ? b.cx - 1 : b.cx + 1;
                double nb = (nxCell < 0 || nxCell >= m.w) ? 0 : m.extent[b.cy][nxCell];
                if (nb < b.t - 0.01) {
                    double lxs = si >= 0 ? lx - 0.5 : lx + 0.5;
                    double xa = ox + (lxs * co + (b.zc - b.t / 2) * si) * cell;
                    double xb = ox + (lxs * co + (b.zc + b.t / 2) * si) * cell;
                    fillF(c, xa, y1, xb, y2, mul(color, sideShade));
                }
            }
            // flat face (front or back)
            double zf = b.zc + (frontVisible ? b.t / 2 : -b.t / 2);
            double xa = ox + ((lx - 0.5) * co + zf * si) * cell;
            double xb = ox + ((lx + 0.5) * co + zf * si) * cell;
            fillF(c, xa, y1, xb, y2, mul(color, frontVisible ? frontShade : frontShade * 0.88));
        }
        // stickers
        if (stickers != null) {
            for (int k = 0; k < 4; k++) {
                Sticker s = stickers[k];
                if (s == null) continue;
                boolean frontSlot = k < 2;
                if (frontSlot && co < 0.12) continue;
                if (!frontSlot && co > -0.12) continue;
                drawStickerOnBlade(c, m, s, k, ox, oy, cell, co, si, mx, my, time);
            }
        }
    }

    private static void drawStickerOnBlade(DrawContext c, Model m, Sticker s, int k, double ox, double oy,
                                           double cell, double co, double si, double mx, double my, long time) {
        double[] sp = m.slots[k % 2];
        boolean front = k < 2;
        double z = front ? m.stickZ : -m.stickZ;
        double p = STICKER_CELLS / 8.0;
        double left = sp[0] - mx - STICKER_CELLS / 2;
        double top = sp[1] - my - STICKER_CELLS / 2;
        for (int py = 0; py < 8; py++) {
            for (int px = 0; px < 8; px++) {
                int sx = front ? px : 7 - px; // mirrored when seen from the back
                int col = stickerPixel(s.design, s.tier, sx, py, time);
                if (col == 0) continue;
                double xa = ox + ((left + px * p) * co + z * si) * cell;
                double xb = ox + ((left + (px + 1) * p) * co + z * si) * cell;
                double ya = oy + (top + py * p) * cell;
                double yb = oy + (top + (py + 1) * p) * cell;
                fillF(c, xa, ya, xb, yb, col);
            }
        }
    }

    /** Screen position (x, y) of a sticker slot centre. */
    public static double[] slotScreen(KnifeType type, int k, double ox, double oy, double cell, double yawDeg) {
        Model m = model(type);
        double yaw = Math.toRadians(yawDeg);
        double co = Math.cos(yaw), si = Math.sin(yaw);
        double[] sp = m.slots[k % 2];
        double z = k < 2 ? m.stickZ : -m.stickZ;
        double sx = ox + ((sp[0] - m.w / 2.0) * co + z * si) * cell;
        double sy = oy + (sp[1] - m.h / 2.0) * cell;
        return new double[]{sx, sy};
    }

    public static double modelCell(KnifeType type, double availW, double availH) {
        Model m = model(type);
        return Math.min(availW / (m.w + 3.0), availH / (m.h + 3.0));
    }

    // ================================================================== flat (cheap) drawing for lists
    /** Front view without depth, used for cards. About 40 fills per knife. */
    public static void drawKnifeFlat(DrawContext c, KnifeType type, Finish fin, double x, double y,
                                     double cell, long time) {
        Model m = model(type);
        for (int gy = 0; gy < m.h; gy++) {
            int gx = 0;
            while (gx < m.w) {
                char p = m.grid[gy][gx];
                if (p == '.') {
                    gx++;
                    continue;
                }
                int start = gx;
                while (gx < m.w && gx - start < 4 && m.grid[gy][gx] == p) gx++;
                int col = knifeColor(fin, p, start, gy, time);
                fillF(c, x + start * cell, y + gy * cell, x + gx * cell, y + (gy + 1) * cell, col);
            }
        }
    }

    /** Cell size that fits a model into a card sprite area of availW x availH pixels. */
    public static double cardCell(KnifeType type, double availW, double availH) {
        Model m = model(type);
        return Math.min(availW / m.w, availH / m.h);
    }

    public static int flatWidth(KnifeType type, double cell) {
        return (int) Math.round(model(type).w * cell);
    }

    public static int flatHeight(KnifeType type, double cell) {
        return (int) Math.round(model(type).h * cell);
    }
}
