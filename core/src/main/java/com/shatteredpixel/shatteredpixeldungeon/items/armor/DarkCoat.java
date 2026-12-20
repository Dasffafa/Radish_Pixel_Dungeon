package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DarkCoat extends Armor {

    {
        image = ItemSpriteSheet.ARMOR_BLACKCOAT;
    }

    public DarkCoat() {
        super( 4 );
    }
    @Override
    protected ArmorBuff buff( ) {
        return new DarkCoat.myPace();
    }
    @Override
    public int DRMax(int lvl){
        return 6 + 4 * lvl + augment.defenseFactor(lvl);
    }
    @Override
    public int DRMin(int lvl, MeleeWeapon weapon, int weaponLevel){
        return 2 + lvl;
    }
    public class myPace extends ArmorBuff {

    }
}
