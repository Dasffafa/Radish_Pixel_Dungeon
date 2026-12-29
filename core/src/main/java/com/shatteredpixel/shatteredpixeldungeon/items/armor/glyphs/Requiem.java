package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Wraith;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

public class Requiem extends UndeadWard {

    private static final ItemSprite.Glowing PALE = new ItemSprite.Glowing( 0xBFD8E6 );

    @Override
    public int proc(Armor armor, Char attacker, Char defender, int damage) {
        return attacker instanceof Wraith ? 0 : super.proc(armor, attacker, defender, damage);
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return PALE;
    }
}
