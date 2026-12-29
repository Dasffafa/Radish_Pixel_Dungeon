package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Random;

public class Combos extends Weapon.Enchantment {

    private static ItemSprite.Glowing COMBOS = new ItemSprite.Glowing( 0xD8BFD8 );
    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        float chance = baseChance(weapon) * procChanceMultiplier(weapon, attacker);
        float firstBonus = 0.25f * procOverflow(chance);
        float procChance = Math.min(1f, chance);

        while (attacker.isActive() && defender.isActive() && Random.Float() < procChance) {
            int roll = attacker.damageRoll();
            int followUp = firstBonus > 0 ? (int)(roll * (0.5f + firstBonus)) : roll / 2;
            defender.damage(DamageInfo.of(followUp, DamageType.PHYSICAL, attacker, weapon));
            firstBonus = 0f;
            procChance /= 2;
        }

        return damage;
    }
    private static float baseChance(Weapon weapon) {
        return 0.4f + 0.04f * Math.max(0, weapon.buffedLvl());
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        return weapon == null ? desc() : overflowDesc(baseChance(weapon) * descriptionPower(weapon));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return COMBOS;
    }

}
