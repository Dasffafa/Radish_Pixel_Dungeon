package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/**
 * 点金附魔：对敌人造成伤害时获得金币。
 * 比例为 (等级+1)/(等级+3) 乘附魔强度，单次最多获得 50 金币。
 */
public class Midas extends Weapon.Enchantment {

    private static final ItemSprite.Glowing GOLD = new ItemSprite.Glowing( 0xFFCC00 );

    private static final int GOLD_CAP = 50;

    private static float rate(Weapon weapon) {
        int level = Math.max(0, weapon.buffedLvl());
        return (level + 1f) / (level + 3f);
    }

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        AttackBundle hit = AttackBundle.active();
        if (damage > 0 && attacker instanceof Hero && defender != null && defender.alignment == Char.Alignment.ENEMY
                && hit != null && hit.attacker == attacker && hit.defender == defender) {
            // 反击、追击各自结算。未结算就中止的攻击不能给下一击留下金币。
            hit.enableMidas(rate(weapon) * damagePower(weapon, attacker, false));
        }
        return damage;
    }

    // 白帝落剑不走普通攻击链，取发出这一剑的武器，不能借用后来换上的导能回路。
    public static void awardFallingSword(Hero hero, Weapon weapon, int lostHP) {
        award(lostHP, rate(weapon) * ModEffects.weaponPower(hero, weapon, false));
    }

    public static void award(int lostHP, float rate) {
        int gold = Math.min(GOLD_CAP, Math.round(lostHP * rate));
        if (gold <= 0) return;

        Dungeon.gold += gold;
        CountessDress.onGoldChanged();
        Statistics.goldCollected += gold;
    }

    @Override
    public String weaponDesc() {
        Weapon weapon = describedWeapon();
        if (weapon == null) return desc();
        return Messages.get(this, "active_desc", percent(rate(weapon) * descriptionPower()), GOLD_CAP);
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return GOLD;
    }
}
