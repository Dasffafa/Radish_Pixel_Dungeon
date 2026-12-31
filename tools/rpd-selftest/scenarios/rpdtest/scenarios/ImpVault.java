package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.ImpStatue;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.AmbitiousImpRoom;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.Carpet;
import com.watabou.noosa.Game;
import com.watabou.noosa.Tilemap;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVault implements Scenario {
	public String describe() { return "宝库实走、存读档、原有装备恢复与雕像选择"; }

	static Imp imp() {
		for (Mob m : Dungeon.level.mobs) if (m instanceof Imp) return (Imp)m;
		return null;
	}

	static void enter(H h, String seed) {
		enter(h, seed, 23);
	}

	static void enter(H h, String seed, int depth) {
		h.newGame(HeroClasses.WARRIOR, seed);
		enterFromMain(h, depth);
	}

	static void enterFromMain(H h, int depth) {
		openEntrance(h, depth);
		confirmEntrance(h);
	}

	static void openEntrance(H h, int depth) {
		h.gotoLevel(depth, CityLevel.class);
		while (depth < 23 && !h.get(() -> imp() != null)) h.gotoLevel(++depth, CityLevel.class);
		final int entrance = depth;
		h.require(h.get(() -> imp() != null), "主线生成委托房间");
		h.note("宝库入口楼层 " + entrance);
		h.saveAndReload();
		h.check(h.get(() -> imp().sprite.alpha() == 1f), "读档后小恶魔正常显示，不再半透明");
		h.check(h.get(() -> Imp.Quest.rewardOptions.size() == 6), "读档保留六件候选奖励");
		h.world("检查主线传送阵最暗帧和地毯层次", () -> {
			Tilemap portal = null;
			int carpet = -1;
			for (CustomTilemap tile : Dungeon.level.customTiles) {
				Tilemap view = Reflect.get(tile, "vis");
				if (tile instanceof AmbitiousImpRoom.EntranceBarrier) portal = view;
				if (tile instanceof Carpet) carpet = Math.max(carpet, view.parent.indexOf(view));
			}
			h.require(portal != null && carpet >= 0, "地毯与传送阵均已创建");
			float time = Game.timeTotal;
			try {
				Game.timeTotal = (float)(Math.PI * 1.5);
				portal.update();
				h.check(portal.alpha() > 0.2f, "传送阵最暗时仍可见");
				h.check(portal.parent.indexOf(portal) > carpet, "传送阵位于地毯上方");
			} finally {
				Game.timeTotal = time;
				portal.update();
			}
		});
		h.world("接受委托", () -> imp().interact(Dungeon.hero));
		h.frames(5);
		h.closeWindows();
		h.frames(5);
		h.closeWindows();
		h.require(h.get(Imp.Quest::given), "对话后可进入");
		h.world("携带副甲和货币进入宝库", () -> {
			Dungeon.hero.belongings.secondaryArmor = new BlackBelt();
			Dungeon.gold = 108;
			Dungeon.quickslot.setSlot(1, Dungeon.hero.belongings.weapon, "EQUIP");
			Dungeon.energy = 23;
			Dungeon.level.activateTransition(Dungeon.hero, Dungeon.level.requireTransition("vault:main-" + entrance));
		});
		h.frames(5);
	}

	static void confirmEntrance(H h) {
		int entrance = h.get(() -> Dungeon.depth);
		h.chooseOption(0);
		h.waitReady();
		h.require(h.get(() -> Dungeon.level instanceof VaultLevel), "抵达宝库");
		h.check(h.get(() -> Dungeon.depth == 1 && Dungeon.scalingDepth() == Dungeon.layout.rules(entrance)
				&& Dungeon.challengeRegion() == 4), "宝库层号保持为 1，强度对应主线第 " + entrance + " 层");
		h.closeWindows();
		h.check(h.get(() -> Dungeon.hero.belongings.secondaryArmor == null && Dungeon.gold == 0 && Dungeon.energy == 0), "副甲与货币封存");
		h.check(h.get(() -> ((VaultLevel)Dungeon.level).finalRoom() != null), "生成最终房间");
	}

	static void leave(H h) {
		leave(h, h.give(new PotionOfHealing()));
	}

	static void leave(H h, Item loot) {
		EscapeCrystal crystal = h.get(() -> Dungeon.hero.belongings.getItem(EscapeCrystal.class));
		h.use(crystal, EscapeCrystal.AC_USE);
		h.frames(3);
		h.chooseOption(0);
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "选择带回的物品");
		h.get(() -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.check(!selector.itemSelectable(crystal), "不能带走水晶");
			h.check(selector.itemSelectable(loot), "可以带走选中的物品");
			bag.hide();
			selector.onSelect(loot);
			return true;
		});
		h.frames(3);
		h.chooseOption(0);
		h.waitReady();
		h.closeWindows();
		h.check(h.get(() -> Branches.MAIN.equals(Dungeon.branchId) && Dungeon.depth == Imp.Quest.entranceDepth), "返回原层");
		h.check(h.get(() -> Dungeon.quickslot.getItem(1) == Dungeon.hero.belongings.weapon
				&& "EQUIP".equals(Dungeon.quickslot.getAction(1))), "恢复武器快捷栏及操作");
		h.check(h.get(() -> Dungeon.hero.belongings.secondaryArmor instanceof BlackBelt
				&& Dungeon.gold == 108 && Dungeon.energy == 23), "副甲与货币恢复");
	}

	static void takeStatue(H h) {
		h.world("领取宝库中生成的雕像", () -> {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.peek() instanceof ImpStatue) {
					h.require(heap.pickUp().collect(), "取得黑曜石雕像");
					return;
				}
			}
			h.require(false, "未生成雕像");
		});
	}

	static void decide(H h, int choice) {
		h.world("带回雕像后与小恶魔对话", () -> imp().interact(Dungeon.hero));
		h.frames(4);
		h.require(h.findWindow(WndOptions.class) != null, "显示剧情选择");
		h.chooseOption(choice);
		h.waitReady();
	}

	static void verifyShop(H h, boolean expected) {
		h.gotoLevel(24, CityBossLevel.class);
		h.world("解除王座层封锁", () -> Dungeon.level.unseal());
		h.frames(5);
		h.check(h.get(() -> Reflect.<ImpShopRoom>get(Dungeon.level, "impShop").shopSpawned() == expected),
				"王座层商店生成状态 " + expected);
		h.saveAndReload();
		h.check(h.get(() -> Reflect.<ImpShopRoom>get(Dungeon.level, "impShop").shopSpawned() == expected),
				"读档后王座层商店生成状态 " + expected);
	}

	public void run(H h) {
		enter(h, "RPDTEST");
		h.check(h.get(() -> !ImpVaultTools.hasKit()), "普通委托入口不出现测试包");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(EscapeCrystal.class).storedItems != null), "水晶保管的原物品可读档");
		takeStatue(h);
		leave(h);
		h.saveAndReload();
		h.check(h.get(() -> Imp.Quest.pendingStatue && !Imp.Quest.earnedShop()), "剧情待选时无商店");
		decide(h, 1);
		h.check(h.get(() -> !Dungeon.hero.powerOfImp && Imp.Quest.pendingStatue), "未专精不能杀死小恶魔");
		h.world("已专精且已用皇冠", () -> {
			Dungeon.hero.subClass = HeroSubClasses.BERSERKER;
			Dungeon.hero.armorAbility = new Ratmogrify();
		});
		decide(h, 1);
		h.check(h.get(() -> !Dungeon.hero.powerOfImp && Imp.Quest.pendingStatue), "皇冠技能与恶魔之力互斥");
		h.world("已专精未使用皇冠", () -> Dungeon.hero.armorAbility = null);
		float time = h.now();
		decide(h, 1);
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "首次选择杀死小恶魔需再次确认");
		h.screenshot("imp-confirm");
		h.chooseOption(1);
		h.frames(3);
		h.check(h.get(() -> !Dungeon.hero.powerOfImp && Imp.Quest.pendingStatue && Imp.Quest.reward != null
				&& imp() != null) && h.now() == time, "取消后保留雕像和奖励，不消耗回合");
		decide(h, 1);
		h.frames(4);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.powerOfImp && !Imp.Quest.earnedShop()
				&& imp() == null && Imp.Quest.reward == null), "恶魔之力与奖励、商店互斥");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.powerOfImp && !Imp.Quest.earnedShop()), "读档后不可重领");
		verifyShop(h, false);
	}
}
