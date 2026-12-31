package com.shatteredpixel.shatteredpixeldungeon.journal;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CountessDress;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public final class BossHint extends Notes.Record {

	private int destination;
	private String clue;

	public BossHint() {}

	private BossHint(int bossDepth) {
		depth = Dungeon.depth;
		destination = bossDepth;
		clue = forecast(bossDepth);
	}

	public static String farewell(String farewell) {
		if (Dungeon.layout.region(Dungeon.depth) != 0) return farewell;
		BossHint hint = learn(5);
		return hint == null ? farewell : hint.desc() + " " + farewell;
	}

	private static int shopBoss() {
		switch (Dungeon.ruleDepth()) {
			case 6:  return 10;
			case 11: return 15;
			case 16: return 20;
			case 20: return 25;
			default: return 0;
		}
	}

	/** 只报价，不提前抽取或记录传闻。负数表示本层没有可打听的消息。 */
	public static int shopPrice() {
		int boss = shopBoss();
		if (boss == 0) return -1;
		int floor = Dungeon.layout.at(boss);
		if (!upcoming(floor)) return -1;
		if (known(floor) != null || Statistics.deepestFloor >= floor - 1
				|| Dungeon.levelHasBeenGenerated(floor - 1, Branches.MAIN)) return 0;
		return 10 * (boss / 5);
	}

	public static BossHint askShopkeeper() {
		int price = shopPrice();
		if (price < 0 || price > Dungeon.gold) return null;
		BossHint hint = learn(shopBoss());
		if (hint != null && price > 0) {
			Dungeon.gold -= price;
			CountessDress.onGoldChanged();
		}
		return hint;
	}

	public static String pickaxeTalk(String text) {
		if (Dungeon.layout.region(Dungeon.depth) != 2) return text;
		BossHint hint = learn(15);
		if (hint == null) return text;
		return text.isEmpty() ? hint.desc() : text + "\n\n" + hint.desc();
	}

	static boolean upcoming(int floor) {
		return Branches.MAIN.equals(Dungeon.branchId) && Dungeon.hero != null
				&& Dungeon.hero.buff(AscensionChallenge.class) == null
				&& Statistics.deepestFloor < floor && !Dungeon.levelHasBeenGenerated(floor, Branches.MAIN);
	}

	private static BossHint known(int floor) {
		for (BossHint hint : Notes.getRecords(BossHint.class)) {
			if (hint.destination == floor) return hint;
		}
		return null;
	}

	// 传闻按目标层编号保存。封门时只清掉当前主线首领的那一条。
	public static void onBattleStarted() {
		if (!Branches.MAIN.equals(Dungeon.branchId) || !Dungeon.bossLevel()) return;
		BossHint hint = known(Dungeon.depth);
		if (hint != null) Notes.remove(hint);
	}

	public static void updateRoute(int boss) {
		int floor = Dungeon.layout.at(boss);
		BossHint hint = known(floor);
		if (hint != null) hint.clue = forecast(floor);
		else if (BossRoute.chosen(boss) != null) learn(boss);
	}

	private static BossHint learn(int boss) {
		int floor = Dungeon.layout.at(boss);
		if (!upcoming(floor)) return null;
		BossHint previous = known(floor);
		if (previous != null) return previous;
		BossHint hint = new BossHint(floor);
		Notes.add(hint);
		GLog.i(Messages.get(BossHint.class, "noted", floor));
		return hint;
	}

	// 与 Dungeon.newLevel 使用相同的独立随机序列。不能预建楼层，也不能写入强制首领标记。
	private static String forecast(int floor) {
		boolean expanded = Dungeon.layout == FloorLayout.EXPANDED;
		int boss = Dungeon.layout.rules(floor);
		BossRoute route = BossRoute.chosen(boss);
		if (route != null) return route.clue;
		synchronized (Random.class) {
			long seed = Dungeon.seedForDepth(floor, Branches.MAIN);
			Random.pushGenerator(seed + (boss == 10 ? 2 : 3));
			try {
				switch (boss) {
					case 5:
						if (Statistics.bigsnake_zikk) return "serpent";
						// 经典下水道在绘制房间时才抽选，这时还不能确定结果。
						if (!expanded) return "sewers";
						int roll = Random.Int(3);
						return roll == 1 ? "serpent" : roll == 2 ? "crocodile" : "goo";
					case 10:
						return Random.Float() < 0.5f ? "warden" : "tengu";
					case 15:
						if (Statistics.DM300MustBoss) return "machine";
						if (Statistics.gnollMustBoss) return "gnolls";
						boolean dragon = expanded && Random.Int(3) == 0;
						Random.pushGenerator(seed + 1);
						try {
							String cave = Random.Float() <= 0.42f ? "gnolls" : "machine";
							return dragon ? cave + "_dragon" : cave;
						} finally {
							Random.popGenerator();
						}
					case 20:
						return expanded && Random.Int(2) == 0 ? "mech" : "king";
					case 25:
						return expanded && Random.Int(2) == 0 ? "troll" : "eye";
					default:
						throw new IllegalArgumentException("Unknown boss floor " + floor);
				}
			} finally {
				Random.popGenerator();
			}
		}
	}

	@Override
	public Image icon() { return Icons.SKULL.get(); }

	@Override
	protected int order() { return Notes.Landmark.values().length; }

	@Override
	public String title() { return Messages.get(this, "title", destination); }

	@Override
	public String desc() { return Messages.get(this, clue); }

	@Override
	public boolean equals(Object obj) {
		return obj instanceof BossHint && ((BossHint) obj).destination == destination;
	}

	@Override
	public int hashCode() { return destination; }

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("destination", destination);
		bundle.put("clue", clue);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		destination = bundle.getInt("destination");
		clue = bundle.getString("clue");
	}
}
