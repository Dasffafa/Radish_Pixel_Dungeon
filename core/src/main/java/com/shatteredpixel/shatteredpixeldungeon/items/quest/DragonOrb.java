package com.shatteredpixel.shatteredpixeldungeon.items.quest;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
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
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (!AC_USE.equals(action) || !hero.belongings.contains(this)) return;
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob instanceof CaveDragon && ((CaveDragon) mob).disrupt()) {
				detach(hero.belongings.backpack);
				GLog.p(Messages.get(this, "used"));
				hero.sprite.operate(hero.pos);
				hero.spendAndNext(1f);
				return;
			}
		}
		GLog.w(Messages.get(this, "sleeping"));
	}
}
