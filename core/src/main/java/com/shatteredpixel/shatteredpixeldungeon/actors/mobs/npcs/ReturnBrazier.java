package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ReturnFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class ReturnBrazier extends RoomDevice.Mechanism {

	private boolean lit;
	private boolean taken;

	{ spriteClass = BowlSprite.class; }

	public boolean hasGivenFlame() {
		return taken;
	}

	public int landing(Hero hero) {
		return safeLanding(hero, pos);
	}

	@Override
	public String description() {
		return Messages.get(this, taken ? "spent" : lit ? "lit" : "desc");
	}

	@Override
	protected String[] choices() {
		String leave = Messages.get(this, "leave");
		return lit && !taken ? new String[]{Messages.get(this, "take"), leave} : new String[]{leave};
	}

	@Override
	protected float operate(Hero hero, int index) {
		if (lit && !taken && hero.buff(ReturnFlame.class) == null && new ReturnFlame().take(hero, pos)) {
			taken = true;
			GLog.p(Messages.get(this, "ready"));
		}
		return 0;
	}

	@Override public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("lit", lit);
		bundle.put("taken", taken);
	}

	@Override public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		lit = bundle.getBoolean("lit");
		taken = bundle.getBoolean("taken");
	}

	public static class Cord extends RoomDevice.Mechanism {

		public int brazier;

		{ spriteClass = CordSprite.class; }

		private ReturnBrazier bowl() {
			Mob mob = Dungeon.level.findMob(brazier);
			return mob instanceof ReturnBrazier ? (ReturnBrazier)mob : null;
		}

		@Override
		protected String[] choices() {
			ReturnBrazier bowl = bowl();
			String leave = Messages.get(this, "leave");
			return bowl != null && !bowl.lit ? new String[]{Messages.get(this, "pull"), leave} : new String[]{leave};
		}

		@Override
		protected float operate(Hero hero, int index) {
			ReturnBrazier bowl = bowl();
			if (bowl != null && !bowl.lit) {
				bowl.lit = true;
				GLog.i(Messages.get(this, "lit"));
			}
			return 0;
		}

		@Override public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("brazier", brazier);
		}

		@Override public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			brazier = bundle.getInt("brazier");
		}
	}

	public static class BowlSprite extends DeviceSprite {
		public BowlSprite() { super(ItemSpriteSheet.EMBER); }
	}

	public static class CordSprite extends DeviceSprite {
		public CordSprite() { super(ItemSpriteSheet.SOUL_THREAD); }
	}
}
