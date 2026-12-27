package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.events.ItemUseEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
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
		defaultAction = AC_USE;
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
		// 默认动作可能只转身，转完以后再检查朝向已经来不及了。
		boolean blocked = AC_USE.equals(action)
				&& (hero.buff(Muramasa.MuramasaMania.class) != null || hero.sphereTurnsToCorrect() > 0f);
		super.execute(hero, action);
		if (!AC_USE.equals(action) || blocked || !hero.belongings.contains(this) || quantity() <= 0) return;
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
