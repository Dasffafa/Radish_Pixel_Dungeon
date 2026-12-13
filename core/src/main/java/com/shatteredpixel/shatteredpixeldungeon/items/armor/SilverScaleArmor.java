package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SilverScaleArmor extends Armor {

    {
        image = ItemSpriteSheet.ARMOR_SILVERSCALE;
    }

    public SilverScaleArmor() {
        super( 3 );
    }

    @Override
    public int value() {
        return checkSeal() == null ? 5 : 0;
    }

}
