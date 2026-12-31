package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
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
		hero.heal(Challenges.limitsHealing(hero) ? 1 : Math.round(hero.HT / 4f));
		Buff.affect(hero, FireImbue.class).ensureDuration(10f);
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(1f);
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
