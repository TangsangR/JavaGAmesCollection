package cosmos.ui;

import cosmos.model.ScaleItem;

import java.awt.Rectangle;

/**
 * Lightweight hit-testing types shared across renderers and CosmosPanel.
 */
public final class HitTargets {
    private HitTargets() {}

    public static final class HitRect {
        public final Rectangle rect;
        public final String tag;
        public final Runnable action;

        public HitRect(Rectangle rect, String tag, Runnable action) {
            this.rect = rect;
            this.tag = tag;
            this.action = action;
        }
    }

    public static final class HitCircle {
        public final int x, y, r;
        public final ScaleItem item;

        public HitCircle(int x, int y, int r, ScaleItem item) {
            this.x = x;
            this.y = y;
            this.r = r;
            this.item = item;
        }
    }
}
