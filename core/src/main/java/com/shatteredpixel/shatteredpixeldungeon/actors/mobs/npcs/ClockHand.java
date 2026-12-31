package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.ClockLight;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class ClockHand extends RoomDevice.Mechanism {

	public int landing;
	private volatile int facing;
	private volatile int markerId;

	{
		spriteClass = DialSprite.class;
		spendConstant(TICK);
	}

	@Override protected String[] choices() { return new String[]{Messages.get(this, "leave")}; }
	@Override protected float operate(Hero hero, int index) { return 0; }

	private int step(int direction) {
		switch (direction) {
			case 0: return -Dungeon.level.width();
			case 1: return 1;
			case 2: return Dungeon.level.width();
			default: return -1;
		}
	}

	private boolean swept(int cell, int direction) {
		int delta = step(direction);
		int length = (direction & 1) == 0 ? 3 : 4;
		for (int i = 1; i <= length; i++) {
			int p = pos + i * delta;
			if (Dungeon.level.solid[p]) break;
			if (p == cell) return true;
		}
		return false;
	}

	@Override
	protected boolean act() {
		// 先结算上一回合留下的刻度，再转向。立柱后的暗格不会受影响。
		Hero hero = Dungeon.hero;
		if (hero.isAlive() && swept(hero.pos, facing)) {
			int cell = safeLanding(hero, landing);
			if (cell >= 0 && ScrollOfTeleportation.teleportToLocation(hero, cell, true)) {
				hero.interrupt();
				GLog.w(Messages.get(this, "return"));
			}
		}
		facing = (facing + 1) % 4;
		spend(TICK);
		return true;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite == null || sprite.parent == null) return;
		Level level = Dungeon.level;
		int id = ++markerId;
		for (int i = 1; i <= 4; i++) {
			int distance = i;
			ClockLight light = new ClockLight() {
				private int last = -1;
				@Override public void update() {
					if (id != markerId || Dungeon.level != level || !ClockHand.this.isActive()) {
						killAndErase();
						return;
					}
					int direction = facing;
					int cell = pos + distance * step(direction);
					if (last != direction) {
						angle = direction * 90;
						point(DungeonTilemap.tileToWorld(cell));
						last = direction;
					}
					visible = level.heroFOV[cell] && swept(cell, direction);
					if (visible) illuminate(cell);
				}
			};
			sprite.parent.addToBack(light);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("landing", landing);
		bundle.put("facing", facing);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		landing = bundle.getInt("landing");
		facing = bundle.getInt("facing");
	}

	public static class DialSprite extends DeviceSprite {
		public DialSprite() { super(ItemSpriteSheet.SUNDIAL); }
	}
}
