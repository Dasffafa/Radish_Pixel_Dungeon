package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.BookshelfBlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

/** 巨魔神。场地边框不算入 18×15，部件坐标取各自下缘的中格。 */
public class TrollGodLevel extends HallsBossLevel {

	public static final int WIDTH = 20, HEIGHT = 17;
	public static final int BODY = 0, LEFT = 1, RIGHT = 2;
	private static final int[] ANCHORS = { 5*WIDTH+10, 5*WIDTH+4, 5*WIDTH+15 };

	private int broken;
	private TrollRitual ritual;
	private volatile int coverRevision;

	public int coverRevision() {
		return coverRevision;
	}

	// 造水、长草和烧毁书架都经过 Level.set，不能让这些效果放开部件的占位。
	void terrainChanged(int cell, int previous) {
		if (previous == Terrain.BOOKSHELF || map[cell] == Terrain.BOOKSHELF) coverRevision++;
		if (cell < 8*WIDTH && broken != 7) reserveParts();
	}

	{
		if (!Dungeon.isChallenged(Challenges.DARKNESS)) viewDistance = 18;
	}

	@Override
	protected boolean build() {
		setSize(WIDTH, HEIGHT);
		Painter.fill(this, 0, 0, WIDTH, HEIGHT, Terrain.WALL);
		Painter.fill(this, 1, 1, WIDTH-2, HEIGHT-2, Terrain.EMPTY);
		for (int anchor : ANCHORS) {
			Painter.fill(this, anchor%WIDTH - 1, 1, 3, 5, Terrain.EMPTY_SP);
		}
		int in = (HEIGHT-2)*WIDTH + 10;
		map[in] = Terrain.ENTRANCE;
		transitions.add(new LevelTransition(this, in, LevelTransition.Type.REGULAR_ENTRANCE));
		transitions.add(new LevelTransition(this, WIDTH+10, LevelTransition.Type.REGULAR_EXIT));
		return true;
	}

	@Override
	protected void createItems() {
		super.createItems();
		// 无祝福复活会带回背包和地上的物品，和龙窟一样不重复补给。
		if (InterlevelScene.mode != InterlevelScene.Mode.RESURRECT) {
			// 古神场地的遗骸也可能生成在入口左侧。补给始终单独放在地上。
			int supply = heaps.get(entrance()-1) == null ? entrance()-1 : entrance()+1;
			drop(new BookshelfBlock().quantity(32), supply);
		}
	}

	public static int anchor(int slot) {
		return ANCHORS[slot];
	}

	public boolean intact(int slot) {
		return (broken & (1 << slot)) == 0;
	}

	public int handsLost() {
		return Integer.bitCount(broken & 6);
	}

	/** 同一部件只有一个 Actor。按角色遍历的范围伤害不会对同一部件重复结算。 */
	private int footprint(int cell) {
		if (cell < WIDTH || cell >= 6*WIDTH || broken == 7) return -1;
		for (int slot = 0; slot < ANCHORS.length; slot++) {
			if (intact(slot) && Math.abs(cell%WIDTH - anchor(slot)%WIDTH) <= 1) return anchor(slot);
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
		return Math.max(Math.max(0, Math.abs(cell%WIDTH - anchor%WIDTH)-1),
				Math.max(1-cell/WIDTH, cell/WIDTH-5));
	}

	@Override
	public void buildFlagMaps() {
		super.buildFlagMaps();
		reserveParts();
	}

	private void reserveParts() {
		for (int cell = WIDTH+1; cell < 6*WIDTH; cell++) {
			if (footprint(cell) == -1) continue;
			passable[cell] = avoid[cell] = false;
			for (int offset : PathFinder.NEIGHBOURS9) openSpace[cell+offset] = false;
		}
	}

	@Override
	public void updateFieldOfView(Char ch, boolean[] fov) {
		super.updateFieldOfView(ch, fov);
		if (locked) {
			for (int cell = WIDTH+1; cell < 6*WIDTH; cell++) {
				int anchor = footprint(cell);
				if (anchor != -1 && fov[cell]) fov[anchor] = true;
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
		return ritual;
	}

	@Override
	public Group addVisuals() {
		Group layer = super.addVisuals();
		if (locked && ritual != null) ritual.restoreWarnings(this);
		return layer;
	}

	public Group warningLayer() {
		return visuals;
	}

	public boolean away(int slot) {
		return ritual != null && ritual.away(slot);
	}

	public void wounded(int amount) {
		if (locked && ritual != null && amount > 0) ritual.wounded(this, amount);
	}

	public void partLost(TrollGod part) {
		if (!locked || !intact(part.slot())) return;
		broken |= 1 << part.slot();
		BossHealthBar.removeBoss(part);
		buildFlagMaps();
		if (broken != 7) {
			ritual.onLoss(this, part.slot());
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
				|| map[cell] == Terrain.GRASS || map[cell] == Terrain.EMPTY_DECO;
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

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("troll_broken", broken);
		if (ritual != null) b.put("troll_ritual", ritual);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		broken = b.getInt("troll_broken");
		super.restoreFromBundle(b);
		ritual = (TrollRitual)b.get("troll_ritual");
		if (locked && ritual == null) ritual = new TrollRitual();
	}
}
