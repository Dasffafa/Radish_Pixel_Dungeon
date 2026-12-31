package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PrisonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WardenBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

// 用原布局的首领层作区段键；实际楼层仍由本局布局决定。传闻开战后会消失，选路要保留到重建关卡时。
public enum BossRoute {
	GOO(5, "goo", SewerBossLevel.class),
	SERPENT(5, "serpent", SewerBossLevel.Serpent.class),
	CROCODILE(5, "crocodile", SewerBossLevel.Crocodile.class),
	TENGU(10, "tengu", PrisonBossLevel.class),
	WARDEN(10, "warden", WardenBossLevel.class),
	MACHINE(15, "machine", CavesBossLevel.class),
	GNOLLS(15, "gnolls", GnollKingBossLevel.class),
	DRAGON(15, "dragon", DragonBossLevel.class),
	KING(20, "king", CityBossLevel.class),
	MECH(20, "mech", CityBossLevel.Mech.class);

	public static final int FAVOR = 500;
	private static final String KEY = "guided_boss_";
	private static final Map<Integer, BossRoute> selected = new HashMap<>();

	public final int boss;
	final String clue;
	private final Class<? extends Level> levelClass;

	BossRoute(int boss, String clue, Class<? extends Level> levelClass) {
		this.boss = boss;
		this.clue = clue;
		this.levelClass = levelClass;
	}

	public String title() {
		return Messages.get(BossRoute.class, clue);
	}

	private boolean supported() {
		return Dungeon.layout == FloorLayout.EXPANDED || (this != CROCODILE && this != DRAGON && this != MECH);
	}

	private static boolean forced(int boss) {
		return boss == 5 && Statistics.bigsnake_zikk
				|| boss == 15 && (Statistics.DM300MustBoss || Statistics.gnollMustBoss);
	}

	public static BossRoute chosen(int boss) {
		return selected.get(boss);
	}

	public static List<BossRoute> options(int boss) {
		List<BossRoute> routes = new ArrayList<>();
		if (boss < 5 || boss > 20 || boss % 5 != 0 || selected.containsKey(boss)
				|| forced(boss) || Dungeon.forcedLevelClass != null
				|| Dungeon.layout.region(Dungeon.depth) != boss / 5 - 1
				|| !BossHint.upcoming(Dungeon.layout.at(boss))) return routes;
		for (BossRoute route : values()) {
			if (route.boss == boss && route.supported()) routes.add(route);
		}
		if (routes.size() < 2) routes.clear();
		return routes;
	}

	public boolean hasTool() {
		return this != DRAGON || Dungeon.hero.belongings.getItem(Pickaxe.class) != null;
	}

	public boolean choose(BooleanSupplier pay) {
		if (!options(boss).contains(this) || !hasTool() || !pay.getAsBoolean()) return false;
		selected.put(boss, this);
		BossHint.updateRoute(boss);
		return true;
	}

	public static Class<? extends Level> forLevel(Level base) {
		if (!Branches.MAIN.equals(Dungeon.branchId) || !Dungeon.layout.boss(Dungeon.depth)
				|| Dungeon.forcedLevelClass != null) return null;
		int boss = Dungeon.ruleDepth();
		BossRoute route = chosen(boss);
		if (route == null || !route.supported()) return null;
		// 测试场等特殊关卡不参与主线选路。
		if (!(base instanceof SewerBossLevel || base instanceof PrisonBossLevel
				|| base instanceof CavesBossLevel || base instanceof CityBossLevel)) return null;
		if (!Dungeon.levelHasBeenGenerated(Dungeon.depth, Branches.MAIN)) {
			if (forced(boss) || !route.hasTool()) {
				selected.remove(boss);
				if (boss == 15) {
					Blacksmith.Quest.favor += FAVOR;
					if (Blacksmith.Quest.entranceDepth() > 0) Notes.add(Notes.Landmark.TROLL, Blacksmith.Quest.entranceDepth());
					GLog.w(Messages.get(BossRoute.class, "refund", FAVOR));
				} else {
					BossHint.updateRoute(boss);
				}
				return null;
			}
		}
		if (route == MACHINE) Statistics.DM300MustBoss = true;
		if (route == GNOLLS) Statistics.gnollMustBoss = true;
		// 经典下水道在绘制时决定首领，用原房间保留这一次取随机数。
		if (Dungeon.layout == FloorLayout.CLASSIC && route == SERPENT) return SewerBossLevel.class;
		return route.levelClass;
	}

	public static void reset() {
		selected.clear();
	}

	public static void store(Bundle quests) {
		for (BossRoute route : selected.values()) quests.put(KEY + route.boss, route.clue);
	}

	public static void restore(Bundle quests) {
		reset();
		if (quests.isNull()) return;
		for (BossRoute route : values()) {
			if (route.supported() && route.clue.equals(quests.getString(KEY + route.boss))) {
				selected.put(route.boss, route);
			}
		}
	}
}
