package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.TrollGodEffects;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.ArrayList;

// 18×15 的内场上方留出悬空部件的绘制与点选范围。旧战斗仍按原图定位。
public class TrollGodLevel extends HallsBossLevel {

	public static final int WIDTH = 20, FIELD_HEIGHT = 15, PART_HEIGHT = 10;
	public static final int HEIGHT = FIELD_HEIGHT + PART_HEIGHT + 2;
	private static final int PART_WIDTH = (WIDTH - 2) / 3;
	public static final int BODY = 0, LEFT = 1, RIGHT = 2;
	private static final int[] OLD_ANCHORS = { 5*WIDTH+10, 5*WIDTH+4, 5*WIDTH+15 };

	private int broken;
	private TrollRitual ritual;
	private final ArrayList<Repair> repairs = new ArrayList<>();
	private TrollGodEffects.Remains[] remains;
	private volatile int coverRevision;

	public int coverRevision() {
		return coverRevision;
	}

	// 造水、长草和烧毁书架都经过 Level.set，不能让这些效果放开部件的占位。
	void terrainChanged(int cell, int previous) {
		if (previous == Terrain.BOOKSHELF || map[cell] == Terrain.BOOKSHELF) coverRevision++;
		if (cell < (partBottom()+3)*WIDTH && (suspended() || broken != 7)) reserveParts();
	}

	{
		if (!Dungeon.isChallenged(Challenges.DARKNESS)) viewDistance = 18;
	}

	@Override
	protected boolean build() {
		setSize(WIDTH, HEIGHT);
		Painter.fill(this, 0, 0, WIDTH, HEIGHT, Terrain.WALL);
		Painter.fill(this, 1, 0, WIDTH-2, fieldTop(), Terrain.CHASM);
		Painter.fill(this, 1, fieldTop(), WIDTH-2, FIELD_HEIGHT, Terrain.EMPTY);
		int in = (HEIGHT-2)*WIDTH + 10;
		map[in] = Terrain.ENTRANCE;
		transitions.add(new LevelTransition(this, in, LevelTransition.Type.REGULAR_ENTRANCE));
		transitions.add(new LevelTransition(this, fieldTop()*WIDTH+10, LevelTransition.Type.REGULAR_EXIT));
		return true;
	}

	@Override
	protected void createItems() {
		super.createItems();
		// 无祝福复活会带回背包和地上的物品，和龙窟一样不重复补给。
		if (InterlevelScene.mode != InterlevelScene.Mode.RESURRECT) {
			// 古神场地的遗骸也可能生成在入口左侧。补给始终单独放在地上。
			int supply = heaps.get(entrance()-1) == null ? entrance()-1 : entrance()+1;
			drop(new BookshelfBlock().quantity(48), supply);
		}
	}

	public boolean suspended() {
		return height() == HEIGHT;
	}

	public int fieldTop() {
		return height() - 1 - FIELD_HEIGHT;
	}

	private int partBottom() {
		return suspended() ? PART_HEIGHT : 5;
	}

	private int partWidth() {
		return suspended() ? PART_WIDTH : 3;
	}

	public int anchor(int slot) {
		if (!suspended()) return OLD_ANCHORS[slot];
		int column = slot == LEFT ? 0 : slot == BODY ? 1 : 2;
		return PART_HEIGHT*WIDTH + 1 + column*PART_WIDTH + PART_WIDTH/2;
	}

	/** 场外的深渊只是背景。允许点选部件和气体扩散，但不能向这里传送或挤开角色。 */
	public static boolean outsideField(Level level, int cell) {
		return level instanceof TrollGodLevel && ((TrollGodLevel)level).suspended() && cell < WIDTH*(PART_HEIGHT+1);
	}

	// 从场外回到对应列前排，绕开书架。角色还须避开已被占据的位置。
	private int fieldLanding(int cell, Char actor) {
		int best = Integer.MAX_VALUE;
		int landing = -1;
		for (int p = fieldTop()*WIDTH+1; p < (height()-1)*WIDTH; p++) {
			if (!passable[p] || pit[p]) continue;
			if (actor != null && (Actor.findChar(p) != null
					|| Char.hasProp(actor, Char.Property.LARGE) && !openSpace[p])) continue;
			int distance = Math.abs(p%WIDTH - cell%WIDTH) + p/WIDTH - fieldTop();
			if (distance < best) {
				landing = p;
				best = distance;
				if (best == 0) break;
			}
		}
		return landing;
	}

	@Override
	public Heap drop(Item item, int cell) {
		// 投武未命中、目标死亡或插身物脱落时不送往下一层。
		if (outsideField(this, cell)) {
			int landing = fieldLanding(cell, null);
			cell = landing == -1 ? entrance() : landing;
		}
		return super.drop(item, cell);
	}

	public boolean intact(int slot) {
		return (broken & (1 << slot)) == 0;
	}

	int brokenParts() {
		return broken;
	}

	public int handsLost() {
		return Integer.bitCount(broken & 6);
	}

	/** 同一部件只有一个 Actor。按角色遍历的范围伤害不会对同一部件重复结算。 */
	private int footprint(int cell) {
		if (cell < WIDTH || cell >= (partBottom()+1)*WIDTH || broken == 7) return -1;
		for (int slot = 0; slot < 3; slot++) {
			int left = anchor(slot)%WIDTH - partWidth()/2;
			if (intact(slot) && cell%WIDTH >= left && cell%WIDTH < left + partWidth()) return anchor(slot);
		}
		return -1;
	}

	public int partAnchor(int cell) {
		return locked ? footprint(cell) : -1;
	}

	@Override
	public int targetCell(int cell) {
		int target = partAnchor(cell);
		return target == -1 ? cell : target;
	}

	@Override
	public Mob findMob(int pos) {
		return super.findMob(targetCell(pos));
	}

	@Override
	public int distance(int a, int b) {
		if (locked && a != b) {
			if (partAnchor(a) == a && a >= 0) return distanceToPart(b, a);
			if (partAnchor(b) == b && b >= 0) return distanceToPart(a, b);
		}
		return super.distance(a, b);
	}

	private int distanceToPart(int cell, int anchor) {
		int left = anchor%WIDTH - partWidth()/2;
		int right = left + partWidth() - 1;
		int dx = Math.max(left - cell%WIDTH, cell%WIDTH - right);
		return Math.max(Math.max(0, dx), Math.max(1-cell/WIDTH, cell/WIDTH-partBottom()));
	}

	@Override
	public void buildFlagMaps() {
		super.buildFlagMaps();
		reserveParts();
	}

	private void reserveParts() {
		for (int cell = WIDTH+1; cell < (partBottom()+1)*WIDTH; cell++) {
			if (cell%WIDTH == 0 || cell%WIDTH == WIDTH-1) continue;
			if (!suspended() && footprint(cell) == -1) continue;
			// 部件破坏后，场外仍不是可走或可飞入的格子。
			passable[cell] = avoid[cell] = false;
			// 保留场外深渊的召唤限制，仅让已出现的部件锚点接受正常的投掷命中。
			if (suspended()) pit[cell] = partAnchor(cell) != cell;
			for (int offset : PathFinder.NEIGHBOURS9) openSpace[cell+offset] = false;
		}
	}

	@Override
	public void updateFieldOfView(Char ch, boolean[] fov) {
		super.updateFieldOfView(ch, fov);
		if (locked) {
			for (int cell = WIDTH+1; cell < (partBottom()+1)*WIDTH; cell++) {
				int anchor = footprint(cell);
				if (anchor != -1 && fov[cell]) fov[anchor] = true;
			}
			// 每块躯体是一整个可见目标。仅补齐悬在场外的部分，不揭开内场或旧地图的迷雾。
			if (suspended() && ch == Dungeon.hero) {
				for (int cell = WIDTH+1; cell < fieldTop()*WIDTH; cell++) {
					int anchor = footprint(cell);
					if (anchor != -1 && fov[anchor]) fov[cell] = true;
				}
			}
		}
	}

	public TrollGod part(int slot) {
		if (!intact(slot)) return null;
		Mob m = super.findMob(anchor(slot));
		return m instanceof TrollGod && m.isAlive() ? (TrollGod) m : null;
	}

	@Override
	protected void spawnBoss() {
		if (ritual != null || broken == 7) return;
		// 兼容战前旧档或直接在场外生成的召唤物，不能与刚出现的部件重叠。
		for (Mob mob : mobs.toArray(new Mob[0])) {
			if (footprint(mob.pos) == -1) continue;
			int to = fieldLanding(mob.pos, mob);
			if (to != -1) {
				mob.pos = to;
				if (mob.sprite != null) mob.sprite.place(to);
			} else {
				mob.banish();
			}
		}
		reserveParts();
		for (TrollGod part : new TrollGod[]{new TrollGod(), new TrollGod.LeftHand(), new TrollGod.RightHand()}) {
			part.pos = anchor(part.slot());
			GameScene.add(part);
			BossHealthBar.assignBoss(part);
		}
		ritual = new TrollRitual();
		Actor.addDelayed(ritual, 1);
		part(BODY).yell(Messages.get(TrollGod.class, "notice"));
		Dungeon.observe();
	}

	@Override
	public Actor addRespawner() {
		// 首次封门才开始计时。读档时恢复本轮的剩余时间，不另外生成怪物。
		if (locked && ritual != null) Actor.add(ritual);
		for (Repair repair : repairs) Actor.add(repair);
		return ritual;
	}

	@Override
	public Group addVisuals() {
		Group layer = super.addVisuals();
		remains = broken == 7 ? null : TrollGodEffects.addRemains(this, layer);
		if (locked && ritual != null) ritual.restoreWarnings(this);
		return layer;
	}

	public void invokeRemains(int slot) {
		if (remains != null) remains[slot].invoke();
	}

	public Group warningLayer() {
		return visuals;
	}

	public boolean beamCharging() {
		return locked && ritual != null && ritual.beamCharging();
	}

	public boolean away(int slot) {
		return ritual != null && ritual.away(slot);
	}

	public void wounded(TrollGod body) {
		if (locked && ritual != null) ritual.wounded(this, body);
	}

	public int broodStage() {
		return ritual == null ? 0 : ritual.broodStage();
	}

	public void partLost(TrollGod part) {
		if (!locked || !intact(part.slot())) return;
		broken |= 1 << part.slot();
		BossHealthBar.removeBoss(part);
		buildFlagMaps();
		if (broken != 7) {
			// 处决可能先把生命清零，跳过普通伤害回调。血线按已触发的阶段去重。
			if (part.slot() == BODY) ritual.wounded(this, part);
			ritual.onLoss(broken, part.slot());
			coverRevision++;
			GLog.w(Messages.get(TrollGod.class, part.slot() == BODY ? "empty" : "faster"));
			Dungeon.observe();
			return;
		}
		Actor.remove(ritual);
		ritual = null;
		for (Mob other : mobs.toArray(new Mob[0])) {
			if (other instanceof DemonEgg || other instanceof DemonWind || DemonEgg.hatchling(other)) {
				other.banish();
			}
		}
		if (blobs.get(Sewage.class) != null) blobs.get(Sewage.class).fullyClear();
		// 清掉残留掩体，避免胜利后楼梯或玩家仍被书架封死。
		for (int cell = 0; cell < length(); cell++) breakShelf(cell);
		GameScene.bossSlain();
		if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4) {
			Badges.validateBossChallengeCompleted();
		} else {
			Statistics.qualifiedForBossChallengeBadge = false;
		}
		Statistics.bossScores[4] += 5000 + 1250 * Statistics.spawnersAlive;
		unseal();
		GLog.p(Messages.get(TrollGod.class, "defeated"));
	}

	@Override
	public boolean activateTransition(Hero hero, LevelTransition transition) {
		if (locked || (transition.type == LevelTransition.Type.REGULAR_EXIT && broken != 7)) return false;
		return super.activateTransition(hero, transition);
	}

	public boolean canBuildAt(int cell) {
		if (broken == 7 || !insideMap(cell) || !passable[cell] || cell == entrance() || cell == exit()
				|| footprint(cell) != -1 || Actor.findChar(cell) != null || heaps.get(cell) != null
				|| plants.get(cell) != null || traps.get(cell) != null) return false;
		if (!locked && !canEnterAfter(cell)) return false;
		return map[cell] == Terrain.EMPTY || map[cell] == Terrain.EMPTY_SP || map[cell] == Terrain.EMBERS
				|| map[cell] == Terrain.GRASS || map[cell] == Terrain.EMPTY_DECO || map[cell] == Terrain.WATER;
	}

	// 开战前只需检查入口九宫格能否通往封门触发线，防止免费布置把玩家困死。
	private boolean canEnterAfter(int blocked) {
		boolean[] seen = new boolean[length()];
		int[] queue = new int[9];
		int head = 0, end = 0;
		queue[end++] = Dungeon.hero.pos;
		seen[Dungeon.hero.pos] = true;
		while (head < end) {
			int cell = queue[head++];
			if (distance(cell, entrance()) >= 2) return true;
			for (int offset : PathFinder.NEIGHBOURS8) {
				int next = cell + offset;
				if (next == blocked || !insideMap(next) || seen[next] || !passable[next]) continue;
				if (distance(next, entrance()) >= 2) return true;
				seen[next] = true;
				queue[end++] = next;
			}
		}
		return false;
	}

	public boolean placeShelf(int cell) {
		if (!canBuildAt(cell)) return false;
		Level.set(cell, Terrain.BOOKSHELF);
		GameScene.updateMap(cell);
		Dungeon.observe();
		return true;
	}

	public void breakShelf(int cell) {
		if (map[cell] != Terrain.BOOKSHELF) return;
		Level.set(cell, Terrain.EMPTY);
		GameScene.updateMap(cell);
	}

	// 地形恢复独立于首领的技能时钟。打完后不再出招，未到期的缺口仍按原时刻复原。
	public static class Repair extends Actor {
		private int[] cells, terrain;

		{
			actPriority = HERO_PRIO + 1;
		}

		@Override
		protected boolean act() {
			Actor.remove(this);
			if (!(Dungeon.level instanceof TrollGodLevel)) return true;
			TrollGodLevel arena = (TrollGodLevel) Dungeon.level;
			if (!arena.repairs.remove(this)) return true;
			for (int i = 0; i < cells.length; i++) {
				int cell = cells[i];
				// 开门后的楼梯和后来改造的地形不可用旧地板覆盖。
				if (arena.map[cell] == Terrain.CHASM) arena.setFracture(cell, terrain[i]);
			}
			GameScene.updateMap();
			Dungeon.observe();
			return true;
		}

		@Override
		public void storeInBundle(Bundle b) {
			super.storeInBundle(b);
			b.put("cells", cells);
			b.put("terrain", terrain);
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			super.restoreFromBundle(b);
			cells = b.getIntArray("cells");
			terrain = b.getIntArray("terrain");
		}
	}

	private void setFracture(int cell, int terrain) {
		if (insideMap(cell)) {
			Level.set(cell, terrain, this);
		} else {
			// 最外圈只能改变外观和缺口判定，仍须符合 Level.buildFlagMaps 的地图边界。
			map[cell] = terrain;
			pit[cell] = terrain == Terrain.CHASM;
		}
	}

	void shatter(ArrayList<Integer> area, boolean palm) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c : area) {
			if (map[c] == Terrain.CHASM || outsideField(this, c)) continue;
			if (insideMap(c) ? !passable[c] : map[c] != Terrain.WALL) continue;
			cells.add(c);
		}
		if (cells.isEmpty()) return;
		Repair repair = new Repair();
		repair.cells = new int[cells.size()];
		repair.terrain = new int[cells.size()];
		for (int i = 0; i < cells.size(); i++) {
			int cell = cells.get(i);
			repair.cells[i] = cell;
			repair.terrain[i] = map[cell];
			setFracture(cell, Terrain.CHASM);
		}
		repairs.add(repair);
		Actor.addDelayed(repair, 30);
		GameScene.updateMap();

		// 先让整片区域塌完，再为坠落者挑选落点。掌击已结算抛起和落地伤害。
		for (int cell : cells) {
			if (!insideMap(cell)) continue;
			Char ch = Actor.findChar(cell);
			if (ch == null || ch.flying || !ch.isAlive()) continue;
			TrollRitual.dropThrough(this, ch, palm);
		}
	}

	public void returnFromPit(boolean land) {
		Hero hero = Dungeon.hero;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = fieldTop()*WIDTH+1; c < length()-WIDTH; c++) {
			if (passable[c] && !pit[c] && Actor.findChar(c) == null
					&& (!Char.hasProp(hero, Char.Property.LARGE) || openSpace[c])) cells.add(c);
		}
		if (cells.isEmpty()) return;
		int to = Random.element(cells);
		hero.interrupt();
		hero.pos = to;
		GLog.w(Messages.get(TrollGodLevel.class, "no_escape"));
		occupyCell(hero);
		if (hero.isAlive() && hero.pos == to) {
			if (hero.sprite != null) Actor.add(Pushing.toss(hero, to - WIDTH * Math.min(4, to / WIDTH - 1), to));
			if (land) Chasm.heroLand(false);
		}
		Dungeon.observe();
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("troll_broken", broken);
		if (ritual != null) b.put("troll_ritual", ritual);
		if (!repairs.isEmpty()) b.put("troll_repairs", repairs);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		broken = b.getInt("troll_broken");
		super.restoreFromBundle(b);
		ritual = (TrollRitual)b.get("troll_ritual");
		if (locked && ritual == null) ritual = new TrollRitual();
		if (ritual != null) ritual.resume(this);
		repairs.clear();
		if (b.contains("troll_repairs")) {
			for (Bundlable item : b.getCollection("troll_repairs")) {
				if (item instanceof Repair) repairs.add((Repair)item);
			}
		}
	}
}
