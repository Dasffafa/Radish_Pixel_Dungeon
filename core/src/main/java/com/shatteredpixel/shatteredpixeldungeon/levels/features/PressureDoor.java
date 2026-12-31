package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

public class PressureDoor extends SpecialDoor {

	public int outside;
	public int inside;
	public boolean latched;

	public PressureDoor() {}

	public PressureDoor(int cell, int outside, int inside) {
		super(cell);
		this.outside = outside;
		this.inside = inside;
		locked("signal:pressure");
	}

	private boolean standing(int pos) {
		Char ch = Actor.findChar(pos);
		return ch != null && ch.isAlive() && !ch.flying;
	}

	void update(Level level) {
		if (!latched && standing(inside)) latched = true;
		boolean open = latched || standing(outside) || level.heaps.get(outside) != null;
		// 失去配重时不把过门的人或掉在门内的物品挤到墙里。
		if (!open && unlocked && (Actor.findChar(cell) != null || level.heaps.get(cell) != null)) return;
		int terrain = open ? Terrain.OPEN_DOOR : Terrain.DOOR;
		if (unlocked == open && level.map[cell] == terrain) return;
		unlocked = open;
		Level.set(cell, terrain, level);
		SpecialDoors.applyLevelFlags(level);
		if (level == Dungeon.level) {
			GameScene.updateMap(cell);
			Dungeon.observe();
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("outer_plate", outside);
		bundle.put("inner_plate", inside);
		bundle.put("latched", latched);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		outside = bundle.getInt("outer_plate");
		inside = bundle.getInt("inner_plate");
		latched = bundle.getBoolean("latched");
	}
}
