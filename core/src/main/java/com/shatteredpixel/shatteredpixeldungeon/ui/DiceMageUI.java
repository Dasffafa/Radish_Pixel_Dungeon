package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

public class DiceMageUI {

    public static final int DARK       = 0x120F17;
    public static final int BLACK      = 0x09070B;
    public static final int PANEL      = 0x211A20;
    public static final int PANEL_ALT  = 0x2A2022;
    public static final int CREAM      = 0xF1E5B5;
    public static final int GOLD       = 0xB59E09;
    public static final int ORANGE     = 0xC45E16;
    public static final int RED        = 0xAD1F1F;
    public static final int BLUE       = 0x217B91;
    public static final int SKY_BLUE   = 0x66CCFF;
    public static final int PURPLE     = 0x6A4484;
    public static final int GREEN      = 0x388044;
    public static final int GREY_LINE  = 0x51464D;
    private static final String HEALTH_PIP = "interfaces/health_pip.png";

    // 血量格子尺寸
    private static final int PIP_W = 3;
    private static final int PIP_H = 3;
    private static final int PIP_GAP = 1;
    private static final int PIPS_PER_ROW = 10;
    private static final int PIP_PER_HP = 10; // 每格代表10点血

    public static boolean active() {
        return UITheme.isDiceMage();
    }

    public static int itemLineColor(Item item, boolean equipped) {
        if (item == null) {
            return GREY_LINE;
        } else if (item.cursed && item.cursedKnown) {
            return RED;
        } else if (!item.isIdentified()) {
            if ((item instanceof EquipableItem || item instanceof Wand) && item.cursedKnown) {
                return BLUE;
            } else {
                return PURPLE;
            }
        } else if (equipped) {
            return GOLD;
        } else {
            return GREY_LINE;
        }
    }

    public static int optionLineColor(int index) {
        switch (index % 4) {
            case 0: return BLUE;
            case 1: return PURPLE;
            case 2: return GOLD;
            default: return RED;
        }
    }

    // 计算需要的格子数
    public static int pipCount(int max) {
        return (max + PIP_PER_HP - 1) / PIP_PER_HP;
    }

    public static int pipWidth(int count) {
        int columns = Math.min(Math.max(count, 0), PIPS_PER_ROW);
        if (columns == 0) return 0;
        return columns * PIP_W + (columns - 1) * PIP_GAP;
    }

    public static int pipHeight(int count) {
        if (count <= 0) return 0;
        int rows = (count + PIPS_PER_ROW - 1) / PIPS_PER_ROW;
        return rows * PIP_H + (rows - 1) * PIP_GAP;
    }

    public static class HealthPips extends Component {

        private Image[] pips;
        private int lastHp = -1, lastShield = -1, lastMax = -1;
        private float maxWidth = pipWidth(PIPS_PER_ROW);
        private float maxHeight = Float.POSITIVE_INFINITY;

        public void fit(float width, float height) {
            if (maxWidth == width && maxHeight == height) return;
            maxWidth = width;
            maxHeight = height;
            layout();
        }

        public void level(int hp, int shield, int max) {
            if (hp == lastHp && shield == lastShield && max == lastMax && pips != null) {
                return; // 无变化跳过重绘
            }
            lastHp = hp; lastShield = shield; lastMax = max;
            int filled = pipCount(hp);
            int shldPips = pipCount(shield);
            int count = Math.max(pipCount(max), filled + shldPips);
            if (pips == null || pips.length != count) {
                if (pips != null) {
                    for (Image p : pips) remove(p);
                }
                pips = new Image[count];
                for (int i = 0; i < count; i++) {
                    pips[i] = new Image(HEALTH_PIP);
                    pips[i].hardlight(BLACK);
                    add(pips[i]);
                }
            }

            for (int i = 0; i < count; i++) {
                if (i < filled) {
                    pips[i].hardlight(RED);
                } else if (i < filled + shldPips) {
                    pips[i].hardlight(BLUE);
                } else {
                    pips[i].hardlight(GREY_LINE);
                }
            }
            layout();
        }

        @Override
        protected void layout() {
            if (pips == null || pips.length == 0) {
                width = height = 0;
                return;
            }
            int columns = Math.max(1, (int)((maxWidth + PIP_GAP) / (PIP_W + PIP_GAP)));
            int rows = (pips.length + columns - 1) / columns;
            if (rows * (PIP_H + PIP_GAP) - PIP_GAP > maxHeight) {
                // 生命格和护盾格超出状态栏时，按可用区域的宽高比重新分行再等比缩放。
                columns = Math.min(pips.length, (int)Math.ceil(Math.sqrt(pips.length * maxWidth / maxHeight)));
                rows = (pips.length + columns - 1) / columns;
            }
            width = Math.min(pips.length, columns) * (PIP_W + PIP_GAP) - PIP_GAP;
            height = rows * (PIP_H + PIP_GAP) - PIP_GAP;
            float scale = Math.min(1f, Math.min(maxWidth / width, maxHeight / height));
            width *= scale;
            height *= scale;
            for (int i = 0; i < pips.length; i++) {
                pips[i].scale.set(scale);
                pips[i].x = x + i % columns * (PIP_W + PIP_GAP) * scale;
                pips[i].y = y + i / columns * (PIP_H + PIP_GAP) * scale;
            }
        }

        public void alpha(float value) {
            if (pips == null) return;
            for (Image pip : pips) {
                pip.alpha(value);
            }
        }
        public void level(com.shatteredpixel.shatteredpixeldungeon.actors.Char c) {
            level(c.HP, c.shielding(), c.HT);
        }
    }

    /** @deprecated Use {@link RoundedFrame}; retained for incremental migration. */
    @Deprecated
    public static class Frame extends RoundedFrame {
        public Frame(int fillColor, int lineColor) {
            super(fillColor, lineColor);
        }
    }

    // Slice&Dice 风格按钮：黑色底 + 1px 边框 + 居中文字
    public static class DiceButton extends Button {

        private Frame bg;
        private RenderedTextBlock text;

        public DiceButton(String label) {
            super();
            text.text(label);
        }

        public void text(String value) {
            text.text(value);
            layout();
        }

        public void textColor(int value) {
            text.hardlight(value);
        }

        @Override
        protected void createChildren() {
            bg = new Frame(BLACK, GREY_LINE);
            add(bg);

            text = PixelScene.renderTextBlock(8);
            text.hardlight(CREAM);
            add(text);

            super.createChildren();
        }

        @Override
        protected void layout() {
            bg.setRect(x, y, width, height);

            text.setPos(
                x + (width - text.width()) / 2f,
                y + (height - text.height()) / 2f
            );
            PixelScene.align(text);

            super.layout();
        }

        @Override
        protected void onPointerDown() {
            bg.setLineColor(GOLD);
        }

        @Override
        protected void onPointerUp() {
            bg.setLineColor(GREY_LINE);
        }
    }
}
