package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.effects.ImpactBurst;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

// 潜伏是本层的计时事件。鳄鱼不再占据原格，清除英雄的负面效果也不能把首领一并清掉。
public class CrocodileAmbush extends Actor {

	{
		actPriority = HERO_PRIO + 1;
	}

	private SewerCrocodile crocodile;
	private int turns;

	boolean start(SewerBossLevel.Crocodile level, SewerCrocodile boss) {
		crocodile = boss;
		if (!inPool(pool(level))) return false;
		boss.dive();
		splash(boss.pos);
		Dungeon.hero.interrupt();
		GLog.w(Messages.get(boss, "dive"));
		spendConstant(TICK);
		Actor.add(this);
		return true;
	}

	// 水面会被冰冻或抽干，每次按下潜点重算。局部广搜不覆盖当前寻路缓存。
	private boolean[] pool(Level level) {
		boolean[] water = new boolean[level.length()];
		int origin = crocodile.pos;
		if (!level.water[origin]) return water;
		int[] queue = new int[level.length()];
		int count = 0;
		queue[count++] = origin;
		water[origin] = true;
		for (int i = 0; i < count; i++) {
			for (int offset : PathFinder.NEIGHBOURS8) {
				int cell = queue[i] + offset;
				if (level.insideMap(cell) && level.water[cell] && !water[cell]) {
					water[cell] = true;
					queue[count++] = cell;
				}
			}
		}
		return water;
	}

	private boolean inPool(boolean[] water) {
		return !Dungeon.hero.flying && water[Dungeon.hero.pos];
	}

	void checkExit(SewerBossLevel.Crocodile level) {
		boolean[] water = pool(level);
		if (!inPool(water)) surface(level, water, false);
	}

	@Override
	protected boolean act() {
		if (!(Dungeon.level instanceof SewerBossLevel.Crocodile)
				|| ((SewerBossLevel.Crocodile) Dungeon.level).ambush != this) {
			Actor.remove(this);
			return true;
		}
		SewerBossLevel.Crocodile level = (SewerBossLevel.Crocodile) Dungeon.level;
		boolean[] water = pool(level);
		boolean inside = inPool(water);
		if (!inside || ++turns > 3) {
			surface(level, water, inside);
		} else {
			GameScene.ripple(Dungeon.hero.pos);
			Dungeon.hero.sprite.showStatus(CharSprite.WARNING, String.valueOf(4 - turns));
			if (turns == 3) {
				Dungeon.hero.interrupt();
				GLog.n(Messages.get(crocodile, "last_turn"));
			}
		}
		if (level.ambush == this) spendConstant(TICK);
		return true;
	}

	private void surface(SewerBossLevel.Crocodile level, boolean[] water, boolean bite) {
		int target = Dungeon.hero.pos;
		int spot = landing(level, water, target, bite);
		if (spot == -1) return;
		// 先结束潜伏再触发落点上的地形，防止连锁位移重复出水。
		level.ambush = null;
		Actor.remove(this);
		if (!bite && !level.water[target]) level.setCellToWater(false, target);
		if (level.water[spot]) splash(spot);
		Dungeon.hero.interrupt();
		crocodile.surface(spot, bite && level.adjacent(spot, target));
		Dungeon.observe();
	}

	private static int landing(Level level, boolean[] water, int target, boolean bite) {
		int best = -1;
		int priority = Integer.MAX_VALUE;
		float distance = Float.MAX_VALUE;
		for (int cell = 0; cell < water.length; cell++) {
			if (!level.insideMap(cell) || !level.passable[cell] || cell == target || level.pit[cell]) continue;
			boolean edge = false;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int near = cell + offset;
				if (level.passable[near] && water[near] != water[cell]) {
					edge = true;
					break;
				}
			}
			// 离水优先岸边。伏击优先相邻水格，水面被占满时从相邻空地咬住。
			// 水域消失时就近找可站立的格子，不能覆盖其他单位。
			int rank = bite ? (level.adjacent(cell, target) ? (water[cell] ? 0 : 1) : 2)
					: water[cell] ? (edge ? 0 : 1) : edge ? 2 : 3;
			if (rank > priority) continue;
			float d = level.trueDistance(cell, target);
			if ((rank < priority || d < distance) && Actor.findChar(cell) == null) {
				priority = rank;
				distance = d;
				best = cell;
			}
		}
		return best;
	}

	private static void splash(int cell) {
		if (Dungeon.level.heroFOV[cell]) {
			GameScene.ripple(cell);
			ImpactBurst.water(cell, true);
			Sample.INSTANCE.play(Assets.Sounds.WATER);
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("crocodile", crocodile);
		bundle.put("turns", turns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		crocodile = (SewerCrocodile) bundle.get("crocodile");
		turns = bundle.getInt("turns");
	}
}
