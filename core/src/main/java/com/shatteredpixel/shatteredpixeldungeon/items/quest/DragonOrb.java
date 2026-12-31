package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class DragonOrb extends Item {

	public static final String AC_USE = "USE";

	{
		image = ItemSpriteSheet.DRAGON_ORB;
		defaultAction = "CHOOSE";
		unique = true;
		stackable = true;
		bones = false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public String desc() {
		boolean limited = Dungeon.hero != null && Challenges.limitsHealing(Dungeon.hero);
		return super.desc() + "\n\n" + Messages.get(this, limited ? "limited" : "absorb");
	}

	@Override
	public void execute(Hero hero, String action) {
		if (defaultAction().equals(action)) {
			if (hero.belongings.contains(this) && quantity() > 0) GameScene.show(new WndUseItem(null, this));
			return;
		}
		if (!AC_USE.equals(action)) {
			super.execute(hero, action);
			return;
		}
		// 只有确认自用时才执行默认动作的转身检查，选择和投掷不耗转身回合。
		if (!hero.belongings.contains(this) || quantity() <= 0 || !executeItemAction(hero, defaultAction())) return;
		consumeOne(hero);
		int amount = Math.round(hero.HT / 4f);
		if (Challenges.limitsHealing(hero)) Buff.affect(hero, Recovery.class).add(amount);
		else hero.heal(amount);
		Buff.affect(hero, FireImbue.class).ensureDuration(10f);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(1f);
	}

	// 独立累计，避免覆盖药剂的剩余治疗，连续吸收也不会同时跳多次。
	public static class Recovery extends Buff {
		private int left;

		{
			actPriority = HERO_PRIO - 1;
			type = buffType.POSITIVE;
		}

		private void add(int amount) {
			left += amount;
		}

		@Override
		public boolean act() {
			if (left > 0 && !HealingBlocked.isBlocked(target)) {
				// 与直接吸收共用固定治疗量，不再套用持续治疗的戒指和玩具倍率。
				left--;
				target.heal(1);
				if (left == 0 || target.HP == target.HT) ((Hero) target).resting = false;
			}
			spend(TICK);
			if (left <= 0) detach();
			return true;
		}

		@Override
		public String icon() { return BuffIndicator.HEALING; }

		@Override
		public String iconTextDisplay() { return Integer.toString(left); }

		@Override
		public String desc() { return Messages.get(this, "desc", left); }

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("left", left);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			left = bundle.getInt("left");
		}
	}

	@Override
	protected void onThrow(int cell) {
		Char target = Actor.findChar(cell);
		if (target instanceof DragonCore && target.isActive()) {
			target.lastAttacker = curUser;
			target.die(this);
		} else if (target instanceof CaveDragon && ((CaveDragon) target).disrupt()) {
			GLog.p(Messages.get(this, "used"));
		} else {
			super.onThrow(cell);
			return;
		}
		ItemUseEvent.consumed(curUser, this);
	}
}
