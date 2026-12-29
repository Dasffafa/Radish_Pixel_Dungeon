package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;


/*
    Class Name  : Lamprey
    Description : Weapon enchantment 4 Radish Dungeon
    Created by DoggingDog on 2024_10_06
*/
public class Lamprey extends Weapon.Enchantment {
    private static ItemSprite.Glowing LAMPREY = new ItemSprite.Glowing( 0x0000FF );
    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        if (!(attacker instanceof Hero) || damage <= 0 || damage < defender.HP || !defender.isAlive()) return damage;

        Hero hero = (Hero) attacker;
        if (hero.belongings == null) return damage;

        // 优先给随身法杖充能。灌注在魔杖中的法杖不单独列在背包里。
        for (Wand wand : hero.belongings.getAllItems(Wand.class)) {
            if (recharge(weapon, hero, wand)) return damage;
        }
        for (MagesStaff staff : hero.belongings.getAllItems(MagesStaff.class)) {
            if (staff.wand != null && recharge(weapon, hero, staff.wand)) return damage;
        }
        return damage;
    }

    private boolean recharge(Weapon weapon, Hero hero, Wand wand) {
        float missing = wand.maxCharges - wand.curCharges - wand.partialCharge;
        if (missing <= 0) return false;
        wand.gainCharge(Math.min(missing, procChanceMultiplier(weapon, hero)));
        return true;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return LAMPREY;
    }
}
