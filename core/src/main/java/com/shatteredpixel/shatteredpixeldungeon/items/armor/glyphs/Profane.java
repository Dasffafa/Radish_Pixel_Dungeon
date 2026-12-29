package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Profane extends UndeadWard {

    private static final ItemSprite.Glowing PURPLE = new ItemSprite.Glowing( 0x6A0DAD );

    private static final int NOTICE_RANGE = 2;

    /** 亡灵/恶魔只有在 2 格内才能发现穿戴邪秽刻印的英雄。 */
    public static boolean hides( Mob mob, Hero hero ) {
        if (mob == null || hero == null || !appliesTo(mob)) {
            return false;
        }
        Armor armor = hero.belongings.armor();
        if (armor == null || !armor.hasGlyph( Profane.class, hero )) {
            return false;
        }
        return Dungeon.level.distance( mob.pos, hero.pos ) > NOTICE_RANGE;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return PURPLE;
    }
}
