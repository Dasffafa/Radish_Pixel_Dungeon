package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackMissEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class FogSword extends MeleeWeapon {

    {
        image = ItemSpriteSheet.FOGSWORD;
        tier = 5;
    }

    @Override
    public int min(int lvl) {
        return 2 + lvl;
    }
    @Override
    public int max(int lvl) {
        return 20 + lvl * 4;
    }

    @Override
    public int STRReq(int lvl) {
        return (7 + tier * 2) - (int)(Math.sqrt(8 * lvl + 1) - 1)/2;
    }

    public int proc(Char attacker, Char defender, int damage) {
    		// 只有当伤害大于0时（即击中敌人）才触发效果
    		if (damage > 0) {
    			Buff.affect(attacker, ActBless.class, 2 + buffedLvl());
    			if (defender instanceof Mob) {
    				Mob ks = (Mob) defender;
    				if (ks.onlyActDown) {
    					ks.onlyActDown = false;
    				}
    			}
    		}
    		return super.proc(attacker, defender, damage);
    	}


    public static class ActBless extends FlavourBuff {

        public static final float DURATION	= 6f;

        {
            type = buffType.POSITIVE;
            announced = true;
        }

        @Override
        public String icon() {
            return BuffIndicator.FOG_ROAD;
        }

        private boolean showBonus() {
            return hero != null && hero.belongings.weapon() instanceof FogSword
                    && hero.belongings.weapon().levelKnown;
        }

        @Override
        public String desc() {
            if (!showBonus()) return Messages.get(this, "unknown");
            return Messages.get(this, "desc", 20 + hero.belongings.weapon().buffedLvl() * 4, dispTurns());
        }

        @Override
        public String iconTextDisplay() {
            return showBonus() ? super.iconTextDisplay() : "";
        }

        @Override
        public float iconFadePercent() {
            return showBonus() ? Math.max(0, (DURATION - visualcooldown()) / DURATION) : 0;
        }
    }

    /** 未命中时，若防御者手持雾剑则使其获得短暂隐身（由攻击未命中事件驱动）。 */
    @SubscribeEvent(event = AttackMissEvent.class, priority = 0)
    public static void onAttackMiss(AttackMissEvent event) {
        if (event.getDefenderWeapon() instanceof FogSword) {
            Buff.affect(event.getDefender(), Invisibility.class, 1f);
        }
    }

}
