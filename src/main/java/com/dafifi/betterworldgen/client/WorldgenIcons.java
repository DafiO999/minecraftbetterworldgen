package com.dafifi.betterworldgen.client;

import com.dafifi.betterworldgen.WorldgenSetting;
import com.dafifi.betterworldgen.client.Diorama.Plant;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The icons of the pages and buttons, drawn in code, so they need no textures and no version-specific texture API. All of
 * them are outlined shapes on a transparent background. The pictures on the setting cards are {@link SettingPictures}.
 */
final class WorldgenIcons {
    /** Button icons are drawn pixel for pixel. */
    static final int SIZE = 16;
    /** Page icons are drawn at half size, with two pixels to each one of the screen's. */
    static final int PAGE_PIXELS = 40;
    static final int PAGE_SIZE = PAGE_PIXELS / 2;

    enum Action { DONE, RESET, RANDOMIZE, BACK, DELETE, DEFAULT, NOT_DEFAULT }

    enum Page { READY_MADE, SAVED, LAYOUT, MOUNTAINS, LAND_WATER, TERRAIN, CLIMATE, OTHER_MODS }

    private static final int OUTLINE = 0xFF15181D;
    private static final int SEA = Diorama.SEA;

    private static final Map<Page, int[]> PAGES = new EnumMap<>(Page.class);
    private static final Map<Action, int[]> ACTIONS = new EnumMap<>(Action.class);
    private static final Map<int[], int[]> DIMMED = new IdentityHashMap<>();

    private WorldgenIcons() {}

    static int[] page(Page page) {
        return PAGES.computeIfAbsent(page, WorldgenIcons::drawPage);
    }

    static int[] page(WorldgenSetting.Category category) {
        return page(switch (category) {
            case LAYOUT -> Page.LAYOUT;
            case MOUNTAINS -> Page.MOUNTAINS;
            case LAND_WATER -> Page.LAND_WATER;
            case TERRAIN -> Page.TERRAIN;
            case CLIMATE -> Page.CLIMATE;
            case OTHER_MODS -> Page.OTHER_MODS;
        });
    }

    static int[] action(Action action) {
        return ACTIONS.computeIfAbsent(action, WorldgenIcons::drawAction);
    }

    /** A greyed-out copy of an icon, for buttons that do nothing at the moment; cached so it stays the same array. */
    static int[] dimmed(int[] icon) {
        return DIMMED.computeIfAbsent(icon, WorldgenIcons::dim);
    }

    private static int[] dim(int[] icon) {
        int[] dimmed = new int[icon.length];
        for (int i = 0; i < icon.length; i++) {
            int color = icon[i];
            if (color >>> 24 == 0) continue;
            int grey = (((color >> 16) & 0xFF) * 3 + ((color >> 8) & 0xFF) * 5 + (color & 0xFF) * 2) / 10;
            dimmed[i] = 0xFF000000 | (grey * 2 / 5 + 24) * 0x010101;
        }
        return dimmed;
    }

    // ---- Pages ----

    private static int[] drawPage(Page page) {
        int[] icon = switch (page) {
            case READY_MADE -> star();
            case SAVED -> book();
            case LAYOUT -> land().land((x, z) -> {
                double inland = 6.2 - Math.hypot(x - 7.6, z - 7.6);
                return inland < 0 ? 4 : inland < 1.5 ? SEA : SEA + 2 + inland;
            }).draw();
            case MOUNTAINS -> land().land((x, z) -> SEA + 1 + Math.max(0, Math.max(22 * (1 - Math.hypot(x - 6, z - 6) / 7.5), 13 * (1 - Math.hypot(x - 12, z - 11) / 4.5))))
                .surface((x, z, height) -> height > 20 ? Diorama.SNOW : height > 13 ? Diorama.STONE : Diorama.GRASS).draw();
            case LAND_WATER -> land().land((x, z) -> {
                double inland = Math.abs((x - z) * 0.8 - 1.6 * Math.sin((x + z) * 0.3)) - 3;
                return inland < 0 ? 4 : inland < 1.6 ? SEA : SEA + 4;
            }).draw();
            case TERRAIN -> land().land((x, z) -> SEA + 2 + Math.max(0, 11 * (1 - Math.hypot(x - 3, z - 6) / 8)) + Math.max(0, 5 * (1 - Math.hypot(x - 14, z - 3) / 5)))
                .surface((x, z, height) -> Diorama.GRASS).plant(Plant.OAK, 11.5, 11.5).draw();
            case CLIMATE -> {
                Diorama scene = land().land((x, z) -> SEA + 4).surface((x, z, height) -> x - z < -2.5 ? Diorama.SNOW : x - z < 4 ? Diorama.GRASS : Diorama.SAND)
                    .plant(Plant.SPRUCE, 3.5, 11.5).plant(Plant.CACTUS, 12.5, 3.5);
                int[] pixels = scene.draw();
                scene.disc(20, 8, 5, 0xFFD94F);
                scene.disc(19, 7, 3, 0xFFEE9A);
                yield pixels;
            }
            case OTHER_MODS -> puzzle();
        };
        return outline(icon, PAGE_PIXELS);
    }

    private static Diorama land() {
        return new Diorama(PAGE_PIXELS, PAGE_PIXELS, 9).noSky();
    }

    /** A gold star with its facets lit from the left. */
    private static int[] star() {
        int[] pixels = new int[PAGE_PIXELS * PAGE_PIXELS];
        for (int y = 0; y < PAGE_PIXELS; y++) {
            for (int x = 0; x < PAGE_PIXELS; x++) {
                double dx = x + 0.5 - 20;
                double dy = y + 0.5 - 21.5;
                // Within one of the ten wedges from a tip to the notch beside it.
                double turn = (Math.atan2(dx, -dy) / (Math.PI / 5) + 10) % 10;
                int wedge = (int) Math.floor(turn);
                double across = (wedge % 2 == 0 ? turn - wedge : 1 - turn + wedge) * Math.PI / 5;
                double edge = starEdge(across, 18.5, 8.6);
                if (Math.hypot(dx, dy) > edge) continue;
                int color = wedge % 2 == 0 ? 0xF0AE2B : 0xFFE06A;
                if (wedge == 9 || wedge == 7) color = 0xFFF0A4;
                if (wedge == 4 || wedge == 2) color = 0xD98F1E;
                pixels[y * PAGE_PIXELS + x] = 0xFF000000 | color;
            }
        }
        return pixels;
    }

    /** How far a star reaches at an angle from one of its tips. */
    private static double starEdge(double angle, double tip, double notch) {
        double notchX = notch * Math.sin(Math.PI / 5);
        double notchY = notch * Math.cos(Math.PI / 5);
        return tip * notchX / (notchX * Math.cos(angle) + (tip - notchY) * Math.sin(angle));
    }

    /** A bound book with a map on its cover. */
    private static int[] book() {
        int[] pixels = new int[PAGE_PIXELS * PAGE_PIXELS];
        rect(pixels, 7, 4, 32, 35, 0x8E3B2F);
        rect(pixels, 7, 4, 32, 6, 0xB2564A);
        rect(pixels, 7, 4, 12, 35, 0x6B2A22);
        rect(pixels, 11, 4, 12, 35, 0x52201A);
        rect(pixels, 9, 31, 34, 36, 0xEFE4C4);
        rect(pixels, 9, 33, 34, 34, 0xCDBE97);
        rect(pixels, 7, 31, 9, 36, 0x6B2A22);
        rect(pixels, 7, 35, 34, 37, 0x6B2A22);
        rect(pixels, 32, 6, 34, 36, 0xEFE4C4);
        rect(pixels, 33, 6, 34, 35, 0xCDBE97);
        rect(pixels, 15, 10, 29, 25, 0xE5B94C);
        rect(pixels, 16, 11, 28, 24, 0x3A78DA);
        for (int y = 11; y < 24; y++) {
            for (int x = 16; x < 28; x++) {
                double inland = Math.max(4.2 - Math.hypot(x - 20.5, y - 17), 2.3 - Math.hypot(x - 26, y - 13));
                if (inland > 0) pixels[y * PAGE_PIXELS + x] = 0xFF000000 | (inland < 1 ? Diorama.SAND : Diorama.GRASS);
            }
        }
        return pixels;
    }

    /** Two pieces of a puzzle that fit together. */
    private static int[] puzzle() {
        int[] pixels = new int[PAGE_PIXELS * PAGE_PIXELS];
        for (int y = 0; y < PAGE_PIXELS; y++) {
            for (int x = 0; x < PAGE_PIXELS; x++) {
                boolean knob = Math.hypot(x + 0.5 - 22, y + 0.5 - 20) < 4.5;
                boolean left = x >= 3 && x < 19 && y >= 11 && y < 29 || knob || Math.hypot(x + 0.5 - 11, y + 0.5 - 9) < 4.2;
                boolean right = x >= 19 && x < 37 && y >= 11 && y < 29 || Math.hypot(x + 0.5 - 28, y + 0.5 - 31) < 4.2;
                if (!left && !right) continue;
                int color = left ? 0x62B04A : 0x8A63C8;
                if (y < 13) color = Diorama.scale(color, 1.25);
                if (y >= 27) color = Diorama.scale(color, 0.75);
                if (!left && Math.hypot(x + 0.5 - 22, y + 0.5 - 20) < 6 || left && !knob && x == 18) color = 0x2A2F38;
                pixels[y * PAGE_PIXELS + x] = 0xFF000000 | color;
            }
        }
        return pixels;
    }

    private static void rect(int[] pixels, int x0, int y0, int x1, int y1, int color) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) pixels[y * PAGE_PIXELS + x] = 0xFF000000 | color;
        }
    }

    // ---- Buttons ----

    private static int[] drawAction(Action action) {
        return outline(switch (action) {
            case DONE -> art("GLD", new int[] {0x5BD35B, 0x9BF08A, 0x37983F},
                "                ",
                "                ",
                "            LL  ",
                "           LGGL ",
                "          LGGGD ",
                "         LGGGD  ",
                "  LL    LGGGD   ",
                " LGGL  LGGGD    ",
                " DGGGLLGGGD     ",
                "  DGGGGGGD      ",
                "   DGGGGD       ",
                "    DGGD        ",
                "     DD         ");
            case RESET -> art("WS", new int[] {0xF2F4F7, 0xB4BCC6},
                "                ",
                "     W          ",
                "    WW          ",
                "   WWW          ",
                "  WWWWWWWWW     ",
                " WWWWWWWWWWWW   ",
                "  WWWWWWWWWWWW  ",
                "   SWW    SWWW  ",
                "    SW     SWW  ",
                "     S     WWW  ",
                "          WWWW  ",
                "    WWWWWWWWS   ",
                "    WWWWWWWS    ",
                "    SSSSSS      ");
            // A die standing on a corner, its three sides lit differently.
            case RANDOMIZE -> art("TLRokp", new int[] {0xFFFFFF, 0xD5DAE1, 0xA3ABB6, 0xD23B3B, 0x3A4049, 0x2A2F37},
                "       TT       ",
                "     TTTTTT     ",
                "   TTTTTTTTTT   ",
                " TTTTTooooTTTTT ",
                " LTTTTooooTTTTR ",
                " LLLTTTTTTTTRRR ",
                " LkLLLTTTTRRRRR ",
                " LkkLLLLRRRRppR ",
                " LLkLLLLRRRRppR ",
                " LLLLLLLRRRRRRR ",
                " LLLLLkLRppRRRR ",
                " LLLLLkkRppRRRR ",
                "   LLLLkRRRRR   ",
                "     LLLRRR     ",
                "       LR       ");
            case BACK -> art("WS", new int[] {0xF2F4F7, 0xB4BCC6},
                "                ",
                "                ",
                "      WW        ",
                "     WWW        ",
                "    WWWW        ",
                "   WWWWWWWWWWW  ",
                "  WWWWWWWWWWWW  ",
                " WWWWWWWWWWWWW  ",
                "  SWWWWWWWWWWW  ",
                "   SWWWSSSSSSS  ",
                "    SWWW        ",
                "     SWW        ",
                "      SS        ");
            case DELETE -> art("RLDK", new int[] {0xD9483B, 0xF08373, 0xA32F28, 0x6F1D1A},
                "                ",
                "      LLLL      ",
                "     L    D     ",
                "  LLLLLLLLLLLL  ",
                "  RRRRRRRRRRRD  ",
                "                ",
                "   LRRRRRRRRD   ",
                "   LRKRRKRRKD   ",
                "   LRKRRKRRKD   ",
                "   LRKRRKRRKD   ",
                "   LRKRRKRRKD   ",
                "   LRKRRKRRKD   ",
                "   LRRRRRRRRD   ",
                "    DDDDDDDD    ");
            case DEFAULT -> smallStar(0xFFD94F, 0xFFF0A4, 0xDB9420);
            case NOT_DEFAULT -> smallStar(0x6C7683, 0x8B95A2, 0x505964);
        }, SIZE);
    }

    private static int[] smallStar(int color, int light, int dark) {
        return art("YLD", new int[] {color, light, dark},
            "                ",
            "       LY       ",
            "       LY       ",
            "      LLYY      ",
            "      LLYY      ",
            " LLLLLLYYYYYYYD ",
            "  LLLLLYYYYYYD  ",
            "   LLLLYYYYYD   ",
            "    LLLYYYYD    ",
            "    LLYYYYYD    ",
            "   LLLYYYYYYD   ",
            "   LLYYDDYYYD   ",
            "  LLYD    DYYD  ",
            "  LD        DD  ");
    }

    /** Turns rows of characters into pixels: each character of {@code keys} is the color at the same index. */
    private static int[] art(String keys, int[] colors, String... rows) {
        int[] pixels = new int[SIZE * SIZE];
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {
                int index = keys.indexOf(rows[y].charAt(x));
                if (index >= 0) pixels[y * SIZE + x] = 0xFF000000 | colors[index];
            }
        }
        return pixels;
    }

    /** Surrounds the shapes with a dark edge one pixel wide, so they can be seen on anything. */
    private static int[] outline(int[] pixels, int size) {
        int[] result = pixels.clone();
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (pixels[y * size + x] != 0) continue;
                if (x > 0 && pixels[y * size + x - 1] != 0 || x < size - 1 && pixels[y * size + x + 1] != 0
                    || y > 0 && pixels[(y - 1) * size + x] != 0 || y < size - 1 && pixels[(y + 1) * size + x] != 0) {
                    result[y * size + x] = OUTLINE;
                }
            }
        }
        return result;
    }
}
