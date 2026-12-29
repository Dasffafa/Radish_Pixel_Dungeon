package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class Seeking extends Weapon.Enchantment {

    @Override
    public boolean canEnchant(Weapon weapon) {
        return !(weapon instanceof MissileWeapon);
    }

    private static final ItemSprite.Glowing SEEKING = new ItemSprite.Glowing( 0xF0FFF0 );

    private static final int BASE_DURATION = 20;
    public static final float MAX_DURATION = 30f;

    private static int duration(float power) {
        return Math.min((int) MAX_DURATION, Math.round(BASE_DURATION + 5f * (power - 1f)));
    }

    @Override
    protected String describeWeapon(Weapon weapon) {
        int turns = duration(descriptionPower(weapon));
        return turns == BASE_DURATION ? desc() : Messages.get(this, "active_desc", turns);
    }

    @Override
    public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {
        // 联动附魔传入的是投掷物，标记要绑定射击时的主手，不能绑定离手的弹药。
        int turns = duration(damagePower(weapon, attacker, false));
        if ((weapon instanceof SpiritBow || weapon instanceof MissileWeapon) && attacker instanceof Hero) {
            KindOfWeapon held = ((Hero) attacker).belongings.equippedWeapon();
            if (!(held instanceof Weapon) || held instanceof SpiritBow || held instanceof MissileWeapon) return damage;
            weapon = (Weapon) held;
        }
        SeekingBuff buff = Buff.affect( defender, SeekingBuff.class );
        buff.bind(attacker, weapon, turns);
        return damage;
    }

    public static boolean canPursue(Hero hero, Char enemy) {
        SeekingBuff mark = enemy.buff(SeekingBuff.class);
        if (mark == null || mark.attackerID != hero.id() || !enemy.isAlive()) return false;
        KindOfWeapon weapon = hero.belongings.equippedWeapon();
        return weapon != null && weapon == hero.belongings.attackingWeapon() && mark.isBoundWeapon(weapon);
    }

    @Override
    public ItemSprite.Glowing glowing() {
        return SEEKING;
    }

    public static class SeekingBuff extends Buff {

        {
            type = buffType.NEGATIVE;
            announced = true;
        }

        public int attackerID = -1;

        private transient Weapon weapon;
        private String weaponKey;
        private String savedWeaponClass;
        public float left = 0;
        private float limit = BASE_DURATION;

        @Override
        public void extendDuration(int turns) {
            left = Math.min(limit, left + turns);
        }

        private static final String ATTACKER_ID = "attacker_id";
        private static final String LEFT = "left";
        private static final String WEAPON_KEY = "weapon_key";
        private static final String WEAPON_CLASS = "weapon_class";

        /** 标记始终绑定命中的主手。延长和读档不再按当前戒指重算上限。 */
        private void bind(Char attacker, Weapon weapon, int duration) {
            this.attackerID = attacker.id();
            this.weapon = weapon;
            this.weaponKey = weapon.seekingKey();
            this.savedWeaponClass = null;
            this.left = limit = duration;
        }

        public boolean isBoundWeapon( KindOfWeapon w ) {
            if (!(w instanceof Weapon)) return false;
            if (weapon == null) {
                // 旧档只存了类名，首次匹配后改用实例标识。
                boolean matches = weaponKey != null ? weaponKey.equals(((Weapon) w).seekingKey())
                        : w.getClass().getName().equals(savedWeaponClass);
                if (!matches) return false;
                weapon = (Weapon) w;
                weaponKey = weapon.seekingKey();
                savedWeaponClass = null;
            }
            return weapon == w;
        }

        @Override
        public void storeInBundle( Bundle bundle ) {
            super.storeInBundle( bundle );
            bundle.put( ATTACKER_ID, attackerID );
            bundle.put( LEFT, left );
            bundle.put("limit", limit);
            if (weaponKey != null) {
                bundle.put( WEAPON_KEY, weaponKey );
            } else if (savedWeaponClass != null) {
                //读档后还没来得及重新绑定就又存档
                bundle.put( WEAPON_CLASS, savedWeaponClass );
            }
        }

        @Override
        public void restoreFromBundle( Bundle bundle ) {
            super.restoreFromBundle( bundle );
            attackerID = bundle.getInt( ATTACKER_ID );
            limit = bundle.contains("limit") ? Math.min(MAX_DURATION, bundle.getFloat("limit")) : BASE_DURATION;
            left = Math.min(limit, bundle.getFloat(LEFT));
            weapon = null;
            weaponKey = bundle.contains(WEAPON_KEY) ? bundle.getString(WEAPON_KEY) : null;
            savedWeaponClass = bundle.contains( WEAPON_CLASS ) ? bundle.getString( WEAPON_CLASS ) : null;
        }

        @Override
        public boolean act() {
            Char attacker = (Char) Actor.findById( attackerID );
            if (attacker == null || !attacker.isAlive() || !target.isAlive()) {
                detach();
                return true;
            }

            //只有英雄的标记与武器绑定：换下这把武器则标记消失
            if (attacker instanceof Hero) {
                KindOfWeapon current = ((Hero) attacker).belongings.equippedWeapon();
                if (current == null || !isBoundWeapon( current )) {
                    detach();
                    return true;
                }
            }

            left -= 1f;
            if (left <= 0) {
                detach();
                return true;
            }

            spend( TICK );
            return true;
        }

        @Override
        public String icon() {
            return BuffIndicator.FORESIGHT;
        }

        @Override
        public String desc() {
            return Messages.get(this, "desc", dispTurns(left));
        }
    }
}
