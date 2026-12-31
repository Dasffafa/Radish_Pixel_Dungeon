package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.IncomingDamageModifier;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 水晶附魔：命中时有概率使目标结晶，基础易伤为 15%，按施加时的附魔强度保存。
 */
public class Crystal extends Weapon.Enchantment {

    private static final ItemSprite.Glowing CRYSTAL = new ItemSprite.Glowing( 0xAFEEEE );

    private static final float PROC_CHANCE = 0.20f;
    private static final float VULNERABILITY = 0.15f;

    @Override
    protected String describeWeapon(Weapon weapon) {
        return bonusDesc(weapon, VULNERABILITY);
    }

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        if (defender != null && defender.isAlive()
                && Random.Float() < PROC_CHANCE * procChanceMultiplier(weapon, attacker)) {
            Crystallized crystal = Buff.prolong(defender, Crystallized.class, 3f);
            float power = damagePower(weapon, attacker, false);
            crystal.setBonus(VULNERABILITY * power, power != damagePower(weapon, attacker, true));
        }
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return CRYSTAL;
    }

    /** 结晶：受到的伤害提高。 */
    public static class Crystallized extends FlavourBuff implements IncomingDamageModifier {

        private float bonus = VULNERABILITY;
        private boolean unknown;

        public float bonus() { return bonus; }
        public boolean hiddenBonus() { return unknown; }

        public void setBonus(float bonus, boolean hidden) {
            this.bonus = bonus;
            this.unknown = hidden;
        }

        {
            type = buffType.NEGATIVE;
            announced = true;
        }

        @Override
        public float finalMultiply(int dmg, DamageInfo info) {
            return 1f + bonus;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("vulnerability", bonus);
            bundle.put("unknown", unknown);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            unknown = bundle.getBoolean("unknown");
            if (bundle.contains("vulnerability")) bonus = bundle.getFloat("vulnerability");
        }

        @Override
        public String desc() {
            if (unknown) return Messages.get(this, "unknown_desc", dispTurns());
            return bonus == VULNERABILITY ? super.desc()
                    : Messages.get(this, "active_desc", percent(bonus), dispTurns());
        }

        @Override
        public String icon() {
            return BuffIndicator.CRYSTALLIZED;
        }
    }
}
