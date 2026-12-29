package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/**
 * 协调附魔：武器与护甲的等级、阶级差距越小，伤害加成越高。
 */
public class Harmony extends Weapon.Enchantment {

    private static final ItemSprite.Glowing TEAL = new ItemSprite.Glowing( 0x008080 );

    private static final float MAX_BONUS = 0.30f;
    private static final float PENALTY_PER_GAP = 0.04f;

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        return damage;
    }

    private float bonus(Weapon weapon, Char owner, boolean preview) {
        if (!(owner instanceof Hero)) return 0f;
        Hero hero = (Hero) owner;
        Armor armor = hero.belongings.armor();
        int gap = 6;
        if (armor != null) {
            boolean unknown = preview && !armor.levelKnown;
            gap = Math.abs(weapon.buffedLvl() - (unknown ? 0 : armor.buffedLvl()))
                    + Math.abs(weapon.STRReq() - (unknown ? armor.STRReq(0) : armor.STRReq()));
        }
        return Math.max(0f, MAX_BONUS - PENALTY_PER_GAP * gap);
    }

    @Override
    public void modifyDamageInfo(Weapon weapon, Char attacker, Char defender, DamageInfo info) {
        float bonus = bonus(weapon, attacker, false) * damagePower(weapon, attacker, false);
        if (bonus > 0) info.addFinalMultModifier(1f + bonus, "harmony");
    }

    @Override
    public float panelDamageMultiplier(Weapon weapon, Char owner, boolean max) {
        return 1f + bonus(weapon, owner, true) * damagePower(weapon, owner, true);
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        float power = descriptionPower(weapon);
        return power == 1f ? desc() : Messages.get(this, "active_desc",
                percent(MAX_BONUS * power), percent((MAX_BONUS - 6 * PENALTY_PER_GAP) * power));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return TEAL;
    }
}
