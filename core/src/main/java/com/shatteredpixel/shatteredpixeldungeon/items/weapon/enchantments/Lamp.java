package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

// 只增加主手持有者的视距，遮挡仍由楼层的普通视野判定处理。
public class Lamp extends Weapon.Enchantment {

    //暂不进灵能弓的附魔池
    @Override
    public boolean canEnchant( Weapon weapon ){
        return !isRangedWeapon( weapon );
    }

    private static final ItemSprite.Glowing WARM = new ItemSprite.Glowing( 0xFFD27F );

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return WARM;
    }
}
