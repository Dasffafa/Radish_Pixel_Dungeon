package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Random;

public class WetEnchantment extends Enchantment {

    private static final int GREEN = 0x00AA88;

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        int lvl = weapon.buffedLvl();
        if (lvl > 0 && attacker.buff(MagicImmune.class) == null) {
            // 天赋濡湿也能借用未附魔的弩。同一击只结算一次回路。
            if (weapon.mods != null) AttackBundle.recordLauncher(weapon, attacker, defender);
            int magicDmg = Random.IntRange(0, lvl);
            AttackBundle.enqueue(defender, new DamageInfo(magicDmg, DamageType.MAGICAL, attacker, weapon, this));

            // 25%概率虚弱（受奥术加成）
            if (Random.Float() < Math.min(1f, 0.25f * procChanceMultiplier(weapon, attacker))) {
                Buff.prolong(defender, Weakness.class, Weakness.DURATION);
            }
        }
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return new ItemSprite.Glowing(GREEN);
    }
}
