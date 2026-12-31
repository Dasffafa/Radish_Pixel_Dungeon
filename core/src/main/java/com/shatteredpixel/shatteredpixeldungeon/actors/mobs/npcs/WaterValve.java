package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

public class WaterValve extends RoomDevice.Mechanism {

	public static final int LENGTH = 5;
	public int dir;
	private int dry = LENGTH;
	private int fed = (1 << LENGTH) - 1;
	private boolean open;

	{ spriteClass = ValveSprite.class; }

	@Override
	public String description() {
		return Messages.get(this, dry == 0 ? "empty" : open ? "running" : "desc");
	}

	@Override
	protected String[] choices() {
		String leave = Messages.get(this, "leave");
		if (dry == 0) return new String[]{leave};
		return new String[]{Messages.get(this, open ? "close" : "open"), leave};
	}

	@Override
	protected float operate(Hero hero, int index) {
		if (dry == 0) return 0;
		open = !open;
		timeToNow();
		postpone(TICK);
		return TICK;
	}

	@Override
	protected boolean act() {
		Level level = Dungeon.level;
		int near = pos + level.width() + dir;
		if (open) {
			int cell = near + --dry * dir;
			level.setCellToWater(false, cell);
			Fire.extinguish(cell);
			if (dry == 0) open = false;
		}

		// 只给原火带续火。玩家自行浇灭的格子不再加燃料。
		Fire fire = (Fire)level.blobs.get(Fire.class);
		for (int i = 0; i < dry; i++) {
			if ((fed & (1 << i)) == 0) continue;
			int cell = near + i * dir;
			if (level.water[cell]) Fire.extinguish(cell);
			if (fire == null || fire.volume == 0 || fire.cur[cell] == 0) fed &= ~(1 << i);
			else if (fire.cur[cell] < 3) fire.seed(level, cell, 3 - fire.cur[cell]);
		}
		spend(TICK);
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("dir", dir);
		bundle.put("dry", dry);
		bundle.put("fed", fed);
		bundle.put("open", open);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		dir = bundle.getInt("dir");
		dry = bundle.getInt("dry");
		fed = bundle.getInt("fed");
		open = bundle.getBoolean("open");
	}

	public static class ValveSprite extends DeviceSprite {
		public ValveSprite() { super(ItemSpriteSheet.AQUA_BLAST); }
	}
}
