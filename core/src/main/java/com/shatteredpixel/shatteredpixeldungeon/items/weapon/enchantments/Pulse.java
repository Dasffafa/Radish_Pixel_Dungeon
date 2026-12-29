package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/**
 * 脉冲附魔：持有这把武器时，每隔数回合获得一次攻击与精准度强化。
 * 间隔随武器等级缩短（最低 2 回合），强化持续 1 回合。
 */
public class Pulse extends Weapon.Enchantment {

    @Override
    public boolean canEnchant(Weapon weapon) {
        return !isRangedWeapon(weapon);
    }

	@Override
	public void onLoss(Char owner) {
		PulseTracker tracker = owner.buff(PulseTracker.class);
		if (tracker != null && tracker.source != null && tracker.source.enchantment != this) return;
		Buff.detach(owner, PulseTracker.class);
		Buff.detach(owner, PulseBoost.class);
	}

    private static final ItemSprite.Glowing YELLOW = new ItemSprite.Glowing( 0xFFFF66 );

    public static final float DAMAGE_BONUS = 0.25f;
    public static final float ACCURACY_BONUS = 1.25f;

    @Override
    public int proc(Weapon weapon, Char attacker, Char defender, int damage) {
        if (weapon.enchantment == this && (!(attacker instanceof Hero) || held((Hero) attacker) == weapon)) {
            Buff.affect(attacker, PulseTracker.class).bind(weapon);
        }
        return boosted(weapon, attacker)
                ? Math.round(damage * (1f + DAMAGE_BONUS * damagePower(weapon, attacker, false))) : damage;
    }

    public static boolean boosted(Weapon weapon, Char owner) {
        if (owner == null || owner.buff(PulseBoost.class) == null || !weapon.hasEnchant(Pulse.class, owner)) return false;
        if (owner instanceof Hero && held((Hero) owner) != weapon) return false;
        PulseTracker tracker = owner.buff(PulseTracker.class);
        return tracker != null && tracker.matches(weapon);
    }

    @Override
    public float panelDamageMultiplier(Weapon weapon, Char owner, boolean max) {
        return boosted(weapon, owner) ? 1f + DAMAGE_BONUS * damagePower(weapon, owner, true) : 1f;
    }

    @Override
    public String weaponDesc() {
        Weapon weapon = describedWeapon();
        return weapon == null ? desc() : Messages.get(this, "active_desc", interval(weapon),
                percent(DAMAGE_BONUS * descriptionPower()));
    }

    private static int interval(Weapon weapon) {
        return Math.max(2, 5 - Math.max(0, weapon.buffedLvl()) / 2);
    }

    private static Weapon held(Hero hero) {
        KindOfWeapon weapon = hero.belongings.equippedWeapon();
        return weapon instanceof Weapon && ((Weapon) weapon).enchantment instanceof Pulse ? (Weapon) weapon : null;
    }

    public static void onHeroReady(Hero hero) {
        if (hero == null) return;
        Weapon weapon = held(hero);
        if (weapon != null && hero.buff(MagicImmune.class) == null) {
            Buff.affect(hero, PulseTracker.class).bind(weapon);
        }
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return YELLOW;
    }

    /** 常驻计时器，每回合推进，到点授予一次强化。 */
    public static class PulseTracker extends Buff {

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        public int turns = 0;
        public int interval = 5;

        private transient Weapon source;
        private String sourceKey;

        private boolean matches(Weapon weapon) {
            if (source != null) return source == weapon;
            return sourceKey == null || sourceKey.equals(weapon.seekingKey());
        }

        private void bind(Weapon weapon) {
            // 没有武器标识的旧档沿用进度，换手后立刻存退也不能转移强化。
            if (!matches(weapon)) {
                turns = 0;
                Buff.detach(target, PulseBoost.class);
            }
            source = weapon;
            sourceKey = weapon.seekingKey();
            interval = interval(weapon);
        }

        @Override
        public void storeInBundle(Bundle bundle) {
            super.storeInBundle(bundle);
            bundle.put("turns", turns);
            bundle.put("interval", interval);
            if (sourceKey != null) bundle.put("source_key", sourceKey);
        }

        @Override
        public void restoreFromBundle(Bundle bundle) {
            super.restoreFromBundle(bundle);
            turns = bundle.getInt("turns");
            sourceKey = bundle.contains("source_key") ? bundle.getString("source_key") : null;
            if (bundle.contains("interval")) interval = Math.max(2, bundle.getInt("interval"));
        }

        @Override
        public boolean act() {
            if (target instanceof Hero) {
                Weapon weapon = held((Hero) target);
                if (weapon == null) {
                    Buff.detach(target, PulseBoost.class);
                    detach();
                    return true;
                }
                bind(weapon);
            }
            if (target.buff(MagicImmune.class) == null && ++turns >= interval) {
                turns = 0;
                Buff.prolong(target, PulseBoost.class, 1f);
            }
            spend(TICK);
            return true;
        }

        @Override
        public String icon() {
            return BuffIndicator.NONE;
        }
    }

    /** 强化期间：伤害与精准度提高。 */
    public static class PulseBoost extends FlavourBuff {

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        @Override
        public String icon() {
            return BuffIndicator.HASTE;
        }

        @Override
        public String desc() {
            Weapon weapon = target instanceof Hero ? held((Hero) target) : null;
            float power = weapon == null ? 1f : ((Pulse) weapon.enchantment).descriptionPower();
            return power == 1f ? super.desc()
                    : Messages.get(this, "active_desc", percent(DAMAGE_BONUS * power), dispTurns());
        }
    }
}
