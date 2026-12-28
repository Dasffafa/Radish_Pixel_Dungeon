package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroActEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroMoveEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class FirmFooting extends FlavourBuff {
	{ type = buffType.POSITIVE; }

	private int pos;
	private String floor;

	public void stand() {
		pos = target.pos;
		floor = Dungeon.levelKey(Dungeon.branchId, Dungeon.depth);
	}

	public static boolean braced(Char ch) {
		if (!(ch instanceof Hero)) return false;
		FirmFooting footing = ch.buff(FirmFooting.class);
		if (footing == null) return false;
		if (!ch.flying && ch.pos == footing.pos && Dungeon.levelKey(Dungeon.branchId, Dungeon.depth).equals(footing.floor)) {
			return true;
		}
		footing.detach();
		return false;
	}

	@SubscribeEvent(event = HeroMoveEvent.class)
	public static void moved(HeroMoveEvent event) {
		if (event.getFromCell() == event.getToCell()) return;
		FirmFooting footing = event.getHero().buff(FirmFooting.class);
		if (footing != null) footing.detach();
	}

	// 传送和换层直接修改位置，不会发布移动事件。
	@SubscribeEvent(event = HeroActEvent.class)
	public static void checkPosition(HeroActEvent event) {
		braced(event.getHero());
	}

	@Override public String icon() { return BuffIndicator.ROOTS; }
	@Override public void tintIcon(Image icon) { icon.hardlight(0xEAC58F); }

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("pos", pos);
		bundle.put("floor", floor);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		pos = bundle.getInt("pos");
		floor = bundle.getString("floor");
	}
}
