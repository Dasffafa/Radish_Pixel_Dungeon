package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.utils.Bundle;

/**
 * 心眼附魔：攻击未暴击时积累暴击率与暴击伤害，直到下一次攻击暴击后清空。
 */
public class Insight extends Weapon.Enchantment {

    @Override
    public boolean canEnchant(Weapon weapon) {
        return !(weapon instanceof MissileWeapon);
    }

    private static final ItemSprite.Glowing LIGHT_BLUE = new ItemSprite.Glowing( 0x66CCFF );

    public static final float CRIT_CHANCE_PER_STACK = 5f;
    public static final float CRIT_DAMAGE_PER_STACK = 0.10f;
    public static final float MAX_CRIT_CHANCE = 60f;

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        //实际效果在 AttackBundle.rollCritical 中结算
        return damage;
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return LIGHT_BLUE;
    }

    // 用状态自身的存档编号关联发射弓，避免按背包顺序错认。
    private static final String TRACKER_ID = "tracker_id";
    private int trackerId;

    @Override
    public void storeInBundle(Bundle bundle) {
        if (trackerId > 0) bundle.put(TRACKER_ID, trackerId);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        trackerId = bundle.getInt(TRACKER_ID);
    }

    public static MindEyeTracker trackerFor(Char attacker, Weapon weapon) {
        Weapon source = weapon.activeEnchantmentSource(attacker, Insight.class);
        if (source == null) {
            return null;
        }

        boolean fromBow = source instanceof SpiritBow;
        Insight insight = (Insight) source.enchantment;
        MindEyeTracker tracker = attacker.buff(MindEyeTracker.class);
        if (tracker != null && (tracker.fromBow != fromBow || (fromBow && insight.trackerId != tracker.id()))) {
            tracker.detach();
            tracker = null;
        }
        if (tracker == null) {
            tracker = Buff.affect(attacker, MindEyeTracker.class);
            tracker.fromBow = fromBow;
            if (fromBow) insight.trackerId = tracker.id();
        }
        return tracker;
    }

    /** 未暴击的积累层数。 */
    public static class MindEyeTracker extends Buff {

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        public int stacks = 0;
        public float critChance = 0f;
        public float critDamage = 0f;

        private boolean fromBow;
        private static final String FROM_BOW = "from_bow";
        private static final String STACKS = "stacks";
        private static final String CRIT_CHANCE = "crit_chance";
        private static final String CRIT_DAMAGE = "crit_damage";

        @Override
        public void storeInBundle( Bundle bundle ) {
            super.storeInBundle( bundle );
            bundle.put( FROM_BOW, fromBow );
            bundle.put( STACKS, stacks );
            bundle.put( CRIT_CHANCE, critChance );
            bundle.put( CRIT_DAMAGE, critDamage );
        }

        @Override
        public void restoreFromBundle( Bundle bundle ) {
            super.restoreFromBundle( bundle );
            fromBow = bundle.getBoolean( FROM_BOW );
            stacks = bundle.getInt( STACKS );
            critChance = bundle.getFloat( CRIT_CHANCE );
            critDamage = bundle.getFloat( CRIT_DAMAGE );
        }

        private boolean stillActive(Hero owner) {
            if (fromBow) {
                for (SpiritBow bow : owner.belongings.getAllItems(SpiritBow.class)) {
                    if (bow.enchantment instanceof Insight && ((Insight) bow.enchantment).trackerId == id()) {
                        return true;
                    }
                }
                return false;
            }
            KindOfWeapon w = owner.belongings.weapon();
            return w instanceof Weapon && ((Weapon) w).enchantment instanceof Insight;
        }

        @Override
        public boolean act() {
            if (target instanceof Hero && !stillActive((Hero) target)) {
                detach();
                return true;
            }
            spend( TICK );
            return true;
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", Messages.decimalFormat("#.##", critChance),
                    Messages.decimalFormat("#.##", critDamage));
        }

        @Override
        public String icon() {
            return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.COMBO;
        }
    }
}
