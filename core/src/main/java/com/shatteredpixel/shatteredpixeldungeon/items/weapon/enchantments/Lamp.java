package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

// 只增加主手持有者的视距，遮挡仍由楼层的普通视野判定处理。
public class Lamp extends Weapon.Enchantment {

    //暂不进灵能弓的附魔池
    @Override
    public boolean canEnchant( Weapon weapon ){
        return !isRangedWeapon( weapon );
    }

    private static final ItemSprite.Glowing WARM = new ItemSprite.Glowing( 0xFFD27F );

    private static int extra(float power) {
        return Math.max(0, Math.min(2, (int) (power - 1f)));
    }

    public static int viewBonus(Weapon weapon, Char owner) {
        return 3 + Math.max(0, weapon.buffedLvl()) / 3 + extra(ModEffects.weaponPower(owner, weapon, false));
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        int tiles = extra(descriptionPower(weapon));
        return tiles == 0 ? desc() : desc() + "\n\n" + Messages.get(this, "extra", tiles);
    }

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return WARM;
    }
}
