package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class SkyWalker extends Glyph {

    private static final ItemSprite.Glowing SKYWALKER = new ItemSprite.Glowing( 0xFFFFFF );

    @Override
    public int proc(Armor armor, Char attacker, Char defender, int damage) {
        return damage;
    }

    public static float fallScale(Char wearer) {
        return scale(ModEffects.glyphPower(wearer) * wearer.sealGlyphMultiplier(SkyWalker.class));
    }

    // 基础减免约四分之三。强化只作用于剩余的冲击和流血，五倍强度时完全消除。
    private static float scale(float power) {
        return Math.max(0f, 1f - (power - 1f) / 4f);
    }

    @Override
    public String desc() {
        float scale = scale(descriptionPower());
        if (scale == 0) return Messages.get(this, "immune_desc");
        return scale == 1f ? super.desc()
                : Messages.get(this, "active_desc", Messages.decimalFormat("0.##", 100f - 25f * scale));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return SKYWALKER;
    }

}
