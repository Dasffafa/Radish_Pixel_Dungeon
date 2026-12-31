package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.SearchlightBeam;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Searchlight extends RoomDevice.Mechanism {

	private static final int LIMIT = 4;
	private volatile int offset;
	private int dir = 1;
	private int left = 2;
	private boolean sounded;
	private volatile int markerId;

	{
		spriteClass = LampSprite.class;
		spendConstant(TICK);
	}

	@Override
	public String description() {
		return Messages.get(this, "desc") + "\n\n" + Messages.get(this, (dir == 1 ? "right" : "left") + (left == 1 ? "_next" : ""));
	}

	@Override protected String[] choices() { return new String[]{Messages.get(this, "leave")}; }
	@Override protected float operate(Hero hero, int index) { return 0; }

	public boolean lit(int cell) {
		Level level = Dungeon.level;
		int start = pos + offset;
		int w = level.width();
		if (cell < start || cell >= start + SearchlightBeam.ROWS * w || (cell - start) % w != 0) return false;
		for (int p = start; p <= cell; p += w) if (level.solid[p]) return false;
		return true;
	}

	@Override
	protected boolean act() {
		// 先按刚走完的光带结算，再移到下一列。站在柱后不会触发警报。
		Hero hero = Dungeon.hero;
		boolean caught = hero.isAlive() && lit(hero.pos);
		if (caught && !sounded) {
			alarm(hero.pos);
			hero.interrupt();
			GLog.w(Messages.get(this, "alarm"));
		}
		sounded = caught;
		if (--left == 0) {
			offset += dir;
			if (Math.abs(offset) == LIMIT) dir = -dir;
			left = 2;
			sounded = false;
		}
		spend(TICK);
		return true;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite == null || sprite.parent == null) return;
		Level level = Dungeon.level;
		int id = ++markerId;
		for (int i = 0; i < SearchlightBeam.ROWS; i++) {
			int row = pos + i * level.width();
			SearchlightBeam beam = new SearchlightBeam(i) {
				private int last = -1;
				@Override public void update() {
					if (id != markerId || Dungeon.level != level || !Searchlight.this.isActive()) {
						killAndErase();
						return;
					}
					int cell = row + offset;
					if (cell != last) {
						point(DungeonTilemap.tileToWorld(cell));
						last = cell;
					}
					visible = level.heroFOV[cell] && lit(cell);
					if (visible) illuminate(cell);
				}
			};
			sprite.parent.addToBack(beam);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("offset", offset);
		bundle.put("dir", dir);
		bundle.put("left", left);
		bundle.put("sounded", sounded);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		offset = bundle.getInt("offset");
		dir = bundle.getInt("dir");
		left = bundle.getInt("left");
		sounded = bundle.getBoolean("sounded");
	}

	public static class LampSprite extends DeviceSprite {
		public LampSprite() { super(ItemSpriteSheet.FLASH_CRYSTAL); }
	}
}
