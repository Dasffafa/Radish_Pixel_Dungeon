package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBrazier;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ReturnFlame extends Buff implements ActionIndicator.Action {

	private String floor;
	private int brazier;

	public boolean take(Hero hero, int cell) {
		floor = Dungeon.levelKey(Dungeon.branchId, Dungeon.depth);
		brazier = cell;
		return attachTo(hero);
	}

	@Override
	public boolean attachTo(Char ch) {
		if (!super.attachTo(ch)) return false;
		ActionIndicator.setAction(this);
		return true;
	}

	@Override
	public void detach() {
		ActionIndicator.clearAction(this);
		super.detach();
	}

	private ReturnBrazier source() {
		if (!Dungeon.levelKey(Dungeon.branchId, Dungeon.depth).equals(floor)) return null;
		Mob device = Dungeon.level.findMob(brazier);
		// 同层重建后，原坐标上即使又生成了火盆，也没有给过这枚火种。
		if (!(device instanceof ReturnBrazier) || !((ReturnBrazier)device).hasGivenFlame()) return null;
		return (ReturnBrazier)device;
	}

	public void onLevelSwitch() {
		if (source() == null) detach();
	}

	@Override public String icon() { return BuffIndicator.LIGHT; }
	@Override public void tintIcon(Image icon) { icon.hardlight(0xFF9933); }
	@Override public String actionName() { return Messages.get(this, "return"); }
	@Override public String actionIcon() { return HeroIcon.WARP_BEACON; }
	@Override public int indicatorColor() { return 0xFF9933; }

	@Override
	public void doAction() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero != target || hero.buff(ReturnFlame.class) != this
				|| !hero.isAlive() || !hero.ready) return;
		ReturnBrazier bowl = source();
		if (bowl == null) {
			detach();
			return;
		}
		int tile = Dungeon.level.map[hero.pos];
		if (Dungeon.level.locked || (tile != Terrain.EMPTY && tile != Terrain.EMPTY_DECO
				&& tile != Terrain.EMPTY_SP && tile != Terrain.CUSTOM_DECO_EMPTY)) {
			GLog.w(Messages.get(this, "unavailable"));
			return;
		}
		int cell = bowl.landing(hero);
		if (cell < 0) {
			GLog.w(Messages.get(this, "blocked"));
			return;
		}
		if (ScrollOfTeleportation.teleportToLocation(hero, cell, false)) detach();
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("floor", floor);
		bundle.put("brazier", brazier);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		floor = bundle.getString("floor");
		brazier = bundle.getInt("brazier");
	}
}
