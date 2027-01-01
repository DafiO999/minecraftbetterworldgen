package com.dafifi.betterworldgen.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.dafifi.betterworldgen.WorldgenSetting;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class SettingPicturesTest {
    @Test
    void everySettingShowsWhatItsValueDoes() {
        for (WorldgenSetting setting : WorldgenSetting.values()) {
            // It only says which arrangement was rolled and has no card.
            if (setting == WorldgenSetting.LAYOUT_SEED) continue;
            int[] lowest = SettingPictures.of(setting, setting.min());
            int[] usual = SettingPictures.of(setting, setting.vanilla());
            int[] highest = SettingPictures.of(setting, setting.max());
            assertFalse(Arrays.equals(lowest, highest), setting + " looks the same at both ends");
            for (int[] picture : new int[][] {lowest, usual, highest}) {
                assertEquals(SettingPictures.WIDTH * SettingPictures.HEIGHT, picture.length);
                for (int pixel : picture) assertEquals(0xFF, pixel >>> 24, setting + " has a hole in its picture");
            }
        }
    }

    /** The atlas recognizes pictures by their array. */
    @Test
    void picturesAreKept() {
        WorldgenSetting setting = WorldgenSetting.MOUNTAIN_HEIGHT;
        int[] picture = SettingPictures.of(setting, 1.5);
        assertSame(picture, SettingPictures.of(setting, 1.5));
        assertSame(SettingPictures.faded(picture), SettingPictures.faded(picture));
    }

    @Test
    void everyPageAndButtonHasItsOwnIcon() {
        for (WorldgenIcons.Page one : WorldgenIcons.Page.values()) {
            for (WorldgenIcons.Page other : WorldgenIcons.Page.values()) {
                assertEquals(one == other, Arrays.equals(WorldgenIcons.page(one), WorldgenIcons.page(other)), one + " and " + other);
            }
        }
        for (WorldgenIcons.Action action : WorldgenIcons.Action.values()) {
            assertEquals(WorldgenIcons.SIZE * WorldgenIcons.SIZE, WorldgenIcons.action(action).length);
        }
    }
}
