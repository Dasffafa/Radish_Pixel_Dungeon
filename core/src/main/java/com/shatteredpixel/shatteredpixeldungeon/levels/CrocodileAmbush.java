package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Goo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

// 由当前楼层保存潜伏中的原对象。行动和状态仍由鳄鱼本身计时，不另排一个跟随英雄的行动。
public class CrocodileAmbush implements Bundlable {

	SewerCrocodile crocodile;
	volatile int turns;
	private boolean unseen;
	private boolean opening;
	private boolean waitForPrey;
	private int lastSeen = -1;
	private int pendingStep = -1;
	private double stepTime;
	private volatile boolean blockInput;

	static CrocodileAmbush opening(int cell) {
		CrocodileAmbush first = new CrocodileAmbush();
		first.crocodile = new SewerCrocodile();
		first.crocodile.pos = cell;
		first.lastSeen = cell;
		first.opening = true;
		return first;
	}

	boolean isOpening() {
		return opening;
	}

	// 日志逐帧查询，只在移动、读档或下一次潜伏行动时重新核对连通水域。
	private int checkedHero = -1;
	private boolean samePool;

	boolean warningActive(Level level) {
		if (!opening || turns == 0 || Dungeon.hero.flying) return false;
		int cell = Dungeon.hero.pos;
		if (!level.water[cell]) return false;
		if (cell != checkedHero) {
			samePool = inWater(level, cell);
			checkedHero = cell;
		}
		return samePool;
	}

	boolean consumeInput() {
		if (!blockInput) return false;
		blockInput = false;
		return true;
	}

	static CrocodileAmbush begin(SewerBossLevel.Crocodile level, SewerCrocodile boss, Char prey, boolean reactive) {
		CrocodileAmbush next = new CrocodileAmbush();
		next.crocodile = boss;
		boolean[] water = next.pool(level);
		if (reactive && !canApproach(level, water, boss.pos, prey.pos)) return null;
		next.waitForPrey = !inside(water, prey);
		if (!reactive && next.waitForPrey) return null;
		next.lastSeen = prey.pos;
		next.unseen = !level.heroFOV[boss.pos];
		return next;
	}

	// 水面会被冰冻或抽干，每次按下潜点重算。局部广搜不覆盖当前寻路缓存。
	// 只看这片水域能否缩短八向步数，入水条件不受水中角色占格影响。
	private static boolean canApproach(Level level, boolean[] water, int start, int target) {
		int distance = level.distance(start, target);
		for (int cell = 0; cell < water.length; cell++) {
			if (water[cell] && level.distance(cell, target) < distance) return true;
		}
		return false;
	}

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

	private static boolean inside(boolean[] water, Char prey) {
		return prey != null && !prey.flying && water[prey.pos];
	}

	boolean inWater(Level level, int cell) {
		return level.water[cell] && pool(level)[cell];
	}

	void observeStep(Level level, Char ch) {
		if (!crocodile.isTargeting(ch) || !level.insideMap(ch.pos)) return;
		if (ch == Dungeon.hero) settleHeroStep();
		if (!onWaterOrBank(level, pool(level), ch.pos)) return;
		if (ch == Dungeon.hero) {
			// 普通走路先落脚、后扣时间。等本次行动结算，时停和瞬移不能留下新位置。
			pendingStep = ch.pos;
			stepTime = heroTime();
		} else {
			lastSeen = ch.pos;
		}
	}

	private static double heroTime() {
		// 存档时 Actor.fixTime 会把整回合从角色时钟转入已用时间。
		return (double)Statistics.duration + Dungeon.hero.time;
	}

	private int confirmedStep() {
		return pendingStep >= 0 && heroTime() > stepTime ? pendingStep : lastSeen;
	}

	void settleHeroStep() {
		if (pendingStep < 0) return;
		lastSeen = confirmedStep();
		pendingStep = -1;
	}

	private static boolean onWaterOrBank(Level level, boolean[] water, int cell) {
		if (water[cell]) return true;
		if (level.water[cell]) return false;
		for (int step : PathFinder.NEIGHBOURS8) {
			if (water[cell + step]) return true;
		}
		return false;
	}

	boolean advance(SewerBossLevel.Crocodile level, Char prey, boolean force) {
		boolean[] water = pool(level);
		boolean bite = !force && inside(water, prey);
		if (opening) {
			samePool = water[Dungeon.hero.pos];
			checkedHero = Dungeon.hero.pos;
		}
		settleHeroStep();
		if (prey != null && level.insideMap(prey.pos) && (!level.insideMap(lastSeen)
				|| prey != Dungeon.hero && onWaterOrBank(level, water, prey.pos))) lastSeen = prey.pos;
		if (unseen) {
			unseen = false;
			if (inside(water, Dungeon.hero)) {
				Dungeon.hero.interrupt();
				GLog.w(Messages.get(crocodile, "unseen"));
			}
		}
		if (waitForPrey) {
			// 远程命中后先在水下行动一次，给岸上的目标留下踏入水域的机会。
			waitForPrey = false;
			if (!bite && !force) return false;
		}
		if (bite && ++turns < 3) {
			if (opening && turns == 1 && inside(water, Dungeon.hero)) {
				// 踩水即退不经过这一轮。警示保留到第一次出水，按一次只解除操作限制。
				Dungeon.hero.interrupt();
				GameScene.resetKeyHold();
				blockInput = true;
				Dungeon.hero.sprite.showStatus(CharSprite.WARNING, Messages.get(Goo.class, "!!!"));
				Sample.INSTANCE.play(Assets.Sounds.READ);
			}
			if (turns == 2) GLog.n(Messages.get(crocodile, "last_turn"));
			return false;
		}

		int target = prey == null ? crocodile.pos : prey.pos;
		boolean missed = !force && !bite && prey != null && level.insideMap(lastSeen) && level.water[lastSeen];
		int hole = !force && !bite && !missed && prey != null ? bank(level, water, lastSeen) : -1;
		int spot = -1;
		if (hole != -1) {
			if (Actor.findChar(hole) == null) {
				if (flood(level, hole, false)) spot = hole;
				hole = -1;
			} else {
				// 坑位被占时只从坑旁同水域挥击，候选间比较从下潜点出发的距离。
				spot = landing(level, water, crocodile.pos, true, hole);
				if (spot == -1) hole = -1;
			}
		}
		// 坑旁没有空水格时只在远处出水，不挖坑。伏击仍以猎物实际所在的水格为准。
		if (spot == -1 && !force && prey != null) spot = landing(level, water, bite ? target : lastSeen, true);
		if (spot == -1 && vacant(level, crocodile.pos)) spot = crocodile.pos;
		if (spot == -1) spot = landing(level, water, crocodile.pos, false);
		if (spot == -1) return false;

		level.endDive(crocodile, true);
		crocodile.surface(spot, prey, bite && level.adjacent(spot, target), hole, opening, missed);
		return true;
	}

	// 只扩开紧贴这片水域的一格，不跨墙、淹楼梯或破坏带条件的门。
	private static int bank(Level level, boolean[] water, int target) {
		int best = -1;
		float distance = Float.MAX_VALUE;
		for (int cell = 0; cell < water.length; cell++) {
			if (!water[cell]) continue;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int near = cell + offset;
				if (!level.insideMap(near) || water[near] || !diggable(level, near)) continue;
				float d = level.trueDistance(near, target);
				if (d < distance) {
					distance = d;
					best = near;
				}
			}
		}
		return best;
	}

	private static boolean diggable(Level level, int cell) {
		switch (level.map[cell]) {
			case Terrain.DOOR:
			case Terrain.OPEN_DOOR:
				return SpecialDoors.get(level, cell) == null;
			case Terrain.EMPTY:
			case Terrain.GRASS:
			case Terrain.EMPTY_SP:
			case Terrain.EMBERS:
			case Terrain.EMPTY_DECO:
			case Terrain.HIGH_GRASS:
			case Terrain.FURROWED_GRASS:
				return true;
			default:
				return false;
		}
	}

	public static void openDoorsToWater(Level level, boolean[] path) {
		// 关闭的普通门带有实体标志，要在计算水爆范围之前纳入。
		for (int cell = 0; cell < path.length; cell++) {
			if (level.map[cell] == Terrain.DOOR && diggable(level, cell)) path[cell] = true;
		}
	}

	public static boolean flood(Level level, int cell, boolean traps) {
		if ((level.map[cell] == Terrain.DOOR || level.map[cell] == Terrain.OPEN_DOOR)
				&& diggable(level, cell)) {
			Level.set(cell, Terrain.WATER);
			GameScene.updateMap(cell);
			return true;
		}
		return level.setCellToWater(traps, cell);
	}

	private static boolean vacant(Level level, int cell) {
		return level.insideMap(cell) && level.passable[cell] && !level.pit[cell] && Actor.findChar(cell) == null;
	}

	// 优先从目标旁的水格现身。水面干涸或全被占住时允许改用最近的安全位置。
	private static int landing(Level level, boolean[] water, int target, boolean waterOnly) {
		return landing(level, water, target, waterOnly, -1);
	}

	private static int landing(Level level, boolean[] water, int target, boolean waterOnly, int hole) {
		int best = -1;
		int steps = Integer.MAX_VALUE;
		float distance = Float.MAX_VALUE;
		for (int cell = 0; cell < water.length; cell++) {
			if (!level.insideMap(cell) || !level.passable[cell] || level.pit[cell]) continue;
			if (hole >= 0 && !level.adjacent(hole, cell)) continue;
			if (!water[cell] && waterOnly) continue;
			// 水面被占满只能上相邻岸边。整个水潭干涸时仍保留原有的安全退路。
			if (!waterOnly && water[target] && !onWaterOrBank(level, water, cell)) continue;
			// 退路只在同片水域没有空位时启用。水格之间先比八向步数，再比直线距离。
			int n = level.distance(cell, target) + (water[cell] ? 0 : level.length());
			if (n > steps) continue;
			float d = level.trueDistance(cell, target);
			if ((n < steps || d < distance) && vacant(level, cell)) {
				steps = n;
				distance = d;
				best = cell;
			}
		}
		return best;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		bundle.put("crocodile", crocodile);
		bundle.put("turns", turns);
		bundle.put("unseen", unseen);
		int last = confirmedStep();
		if (last >= 0) bundle.put("last_shore", last);
		if (opening) bundle.put("opening", true);
		if (waitForPrey) bundle.put("wait_for_prey", true);
		if (blockInput) bundle.put("block_input", true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		crocodile = (SewerCrocodile) bundle.get("crocodile");
		turns = bundle.getInt("turns");
		unseen = bundle.getBoolean("unseen");
		lastSeen = bundle.contains("last_shore") ? bundle.getInt("last_shore") : -1;
		opening = bundle.getBoolean("opening");
		waitForPrey = bundle.getBoolean("wait_for_prey");
		blockInput = bundle.getBoolean("block_input");
		// 旧档把下一次行动时间存在潜伏事件上，原首领的时间戳早已脱离队列。
		if (bundle.contains("time") && crocodile != null) crocodile.time = bundle.getFloat("time");
	}
}
