package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;

// 收割命中时先叠层，再按新层数计算这次攻击的加伤。
public class Reaping extends Weapon.Enchantment {

    private static final ItemSprite.Glowing DARK_RED = new ItemSprite.Glowing( 0x8B0000 );
    private static final int LIMIT = 10;
    private static final String STACKS = "stacks";
    private int stacks;

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        if (!(attacker instanceof Hero) || defender == null) return damage;
        if (stacks < LIMIT && defender.isAlive() && defender.alignment == Char.Alignment.ENEMY
                && defender.HP <= 1) {
            stacks++;
        }
        return damage + bonus(damagePower(weapon, attacker, false));
    }

    private int bonus(float power) {
        return Math.round(stacks * limitedPower(power));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return DARK_RED;
    }

    @Override
    public int panelFlatBonus( Weapon weapon, Char owner ) {
        return bonus(damagePower(weapon, owner, true));
    }

    @Override
    public boolean canStackWith(Weapon.Enchantment other) {
        return other instanceof Reaping && stacks == ((Reaping) other).stacks;
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        float power = descriptionPower(weapon);
        String effect = power == 1f ? desc() : Messages.get(this, "active_desc", bonus(power));
        return effect + "\n\n" + Messages.get(this, "current", stacks, LIMIT);
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        bundle.put(STACKS, stacks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        stacks = Math.max(0, Math.min(LIMIT, bundle.getInt(STACKS)));
    }

    // 旧档只有一份英雄层数。依次找主手、副手和背包，主线物品在宝库封存时等返程再转。
    public static void migrate(Hero hero) {
        ReapingTracker old = hero.buff(ReapingTracker.class);
        if (old == null || EscapeCrystal.holdsBelongings(hero)) return;
        for (Item item : hero.belongings) {
            if (item instanceof Weapon && ((Weapon) item).enchantment instanceof Reaping) {
                Reaping enchantment = (Reaping) ((Weapon) item).enchantment;
                enchantment.stacks = Math.max(enchantment.stacks, Math.min(old.stacks, LIMIT));
                break;
            }
        }
        old.detach();
    }

    public static class ReapingTracker extends Buff {
        private int stacks;

        {
            announced = false;
            revivePersists = true;
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put(STACKS, stacks);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            stacks = bundle.getInt(STACKS);
        }
    }
}
