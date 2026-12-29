package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.CharUnprocedDamageEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

/**
 * 流星附魔：从高处坠落后，攻击伤害提高 50%，奥术只延长持续时间。
 */
public class Meteor extends Weapon.Enchantment {

    @Override
    public boolean canEnchant(Weapon weapon) {
        return !isRangedWeapon(weapon);
    }

    private static final ItemSprite.Glowing ORANGE_RED = new ItemSprite.Glowing( 0xFF4500 );

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        return damage;
    }

    /** 浮空结束（落地）时也触发，不再只依赖坠落伤害。 */
    public static void onLanding( Char ch ) {
        if (!(ch instanceof Hero)) {
            return;
        }
        Hero hero = (Hero) ch;
        if (!(hero.belongings.weapon() instanceof Weapon)) {
            return;
        }
        Weapon weapon = (Weapon) hero.belongings.weapon();
        if (weapon.hasEnchant(Meteor.class, hero)) {
            Buff.prolong(hero, MeteorBuff.class, turns(damagePower(weapon, hero, false)));
        }
    }

    @SubscribeEvent(event = CharUnprocedDamageEvent.class, priority = 0)
    public static void onFallDamage(CharUnprocedDamageEvent event) {
        if (event.getType() == DamageType.FALL) onLanding(event.getTarget());
    }

    private static float turns(float power) {
        return Math.round(50f * limitedPower(power)) / 10f;
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        float duration = turns(descriptionPower(weapon));
        return duration == 5f ? desc() : Messages.get(this, "active_desc", Messages.decimalFormat("0.#", duration));
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return ORANGE_RED;
    }

    /** 坠落后的爆发期：攻击伤害提高 50%。 */
    public static class MeteorBuff extends FlavourBuff {

        {
            type = buffType.POSITIVE;
            announced = false;
        }

        @Override
        public void modifyOutgoingAttackDamage( Char attacker, Char defender, DamageInfo info ) {
            info.addFinalMultModifier( 1.5f, "meteor" );
        }

        @Override
        public String icon() {
            return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.UPGRADE;
        }
    }
}
