package com.shatteredpixel.shatteredpixeldungeon.levels.features;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.events.HeroMoveEvent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import java.util.Arrays;

public class ShadowDoor extends SpecialDoor {

	public int plate;
	public volatile int shadow = -1;
	private final int[] trail = new int[3];

	public ShadowDoor() {}

	public ShadowDoor(int cell, int plate) {
		super(cell);
		this.plate = plate;
		locked("signal:shadow");
	}

	public void begin(int start) {
		if (unlocked) return;
		Arrays.fill(trail, start);
		shadow = start;
	}

	boolean follow(Level level, HeroMoveEvent step) {
		if (unlocked || shadow < 0 || !step.isTravelling() || step.getHero() != Dungeon.hero
				|| !level.adjacent(step.getFromCell(), step.getToCell())) return false;
		// 先取出三步前的落脚格，再记下这次移动。等待和被阻拦的移动都不会进队列。
		shadow = trail[0];
		System.arraycopy(trail, 1, trail, 0, trail.length - 1);
		trail[trail.length - 1] = step.getToCell();
		if (shadow != plate) return false;

		unlocked = true;
		Level.set(cell, Terrain.OPEN_DOOR, level);
		SpecialDoors.applyLevelFlags(level);
		GameScene.updateMap(cell);
		Dungeon.observe();
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("plate", plate);
		bundle.put("shadow", shadow);
		bundle.put("trail", trail);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		plate = bundle.getInt("plate");
		shadow = bundle.getInt("shadow");
		int[] saved = bundle.getIntArray("trail");
		if (saved != null && saved.length == trail.length) System.arraycopy(saved, 0, trail, 0, trail.length);
		else shadow = -1;
	}
}
