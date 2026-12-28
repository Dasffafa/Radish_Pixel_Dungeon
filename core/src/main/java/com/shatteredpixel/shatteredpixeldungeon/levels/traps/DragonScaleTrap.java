package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

public class DragonScaleTrap extends Trap {

	{
		color = RED;
		shape = WAVES;
		visible = true;
		canBeHidden = false;
	}

	private int ground = Terrain.EMPTY;

	public static boolean place(int cell) {
		Level level = Dungeon.level;
		int terrain = level.map[cell];
		if (terrain != Terrain.EMPTY && terrain != Terrain.EMPTY_SP && terrain != Terrain.EMPTY_DECO
				&& terrain != Terrain.GRASS && terrain != Terrain.EMBERS) return false;
		if (level.traps.get(cell) != null || level.plants.get(cell) != null) return false;
		DragonScaleTrap trap = new DragonScaleTrap();
		trap.ground = terrain;
		level.setTrap(trap, cell);
		Level.set(cell, Terrain.TRAP);
		GameScene.updateMap(cell);
		return true;
	}

	private Char occupant() {
		Char ch = Actor.findChar(pos);
		return ch != null && ch.isActive() && !ch.flying && ch.alignment == Char.Alignment.ENEMY ? ch : null;
	}

	@Override
	public void trigger(Char source) {
		if (occupant() != null) super.trigger(source);
	}

	@Override
	public void disarm() {
		active = false;
		// 鳞片用过即碎，不留下能被修理或拆解的金属机关。
		if (Dungeon.level.traps.get(pos) == this) {
			Level.set(pos, ground);
			GameScene.updateMap(pos);
		}
	}

	@Override
	public void activate() {
		Char enemy = occupant();
		if (enemy == null || Dungeon.hero == null || Dungeon.hero.pos == pos) return;
		Ballistica line = new Ballistica(Dungeon.hero.pos, pos, Ballistica.WONT_STOP);
		int i = line.path.indexOf(pos);
		if (i < 0 || i+1 >= line.path.size()) return;
		WandOfBlastWave.throwFixed(enemy, new Ballistica(pos, line.path.get(i+1), Ballistica.MAGIC_BOLT), 2);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("ground", ground);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("ground")) ground = bundle.getInt("ground");
	}
}
