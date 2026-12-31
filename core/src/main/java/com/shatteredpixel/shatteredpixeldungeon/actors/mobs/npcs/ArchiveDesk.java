package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class ArchiveDesk extends RoomDevice {

	{
		spriteClass = DeskSprite.class;
	}

	private Scroll scroll;

	public void fill() {
		ArrayList<Class<? extends Scroll>> unknown = new ArrayList<>(Scroll.getUnknown());
		unknown.remove(ScrollOfUpgrade.class);
		Random.pushGenerator(Dungeon.seed + 0x4445534BL);
		try {
			scroll = unknown.isEmpty() ? (Scroll)Generator.randomUsingDefaults(Generator.Category.SCROLL)
					: Reflection.newInstance(Random.element(unknown));
		} finally {
			Random.popGenerator();
		}
	}

	@Override
	public String description() {
		return Messages.get(this, scroll.isKnown() ? "known" : "desc", scroll.name());
	}

	@Override
	protected String[] choices() {
		String take = Messages.get(this, "take");
		String leave = Messages.get(this, "leave");
		return scroll.isKnown() ? new String[]{take, leave} : new String[]{take, Messages.get(this, "study"), leave};
	}

	@Override
	protected float select(Hero hero, int index) {
		if (index == 0) return take(hero, scroll);
		if (scroll.isKnown()) return 0;
		if (hero.buff(Blindness.class) != null) {
			GLog.w(Messages.get(Scroll.class, "blinded"));
			return 0;
		}
		// 对照卷宗辨认符文，不施放卷轴，也不触发读卷天赋。
		scroll.setKnown();
		GLog.p(Messages.get(this, "identified", scroll.name()));
		return 2 * TICK;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("scroll", scroll);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		scroll = (Scroll)bundle.get("scroll");
	}

	public static class DeskSprite extends DeviceSprite {
		public DeskSprite() { super(ItemSpriteSheet.ARTIFACT_SPELLBOOK); }
	}
}
