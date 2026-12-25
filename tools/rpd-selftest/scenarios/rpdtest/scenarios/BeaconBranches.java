package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon.WarpBeaconTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MageArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.Branches;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BeaconBranches implements Scenario {
	public String describe() { return "法师跨分支信标、禁传不扣能、返回晶柱不推固定目标"; }

	public static class Fixed extends Rat {
		{ properties.add(Property.IMMOVABLE); }
	}

	private void attempt(H h, int depth, String branch, boolean locked, int talent, float cost) {
		MageArmor armor = new MageArmor();
		armor.charge = 100;
		WarpBeaconTracker beacon = new WarpBeaconTracker();
		h.world("设置信标", () -> {
			Hero hero = Dungeon.hero;
			Dungeon.level.locked = locked;
			hero.talents.get(3).put(Talent.LONGRANGE_WARP, talent);
			Bundle data = new Bundle();
			data.put(WarpBeaconTracker.DEPTH, depth);
			data.put(WarpBeaconTracker.BRANCH, branch);
			data.put(WarpBeaconTracker.POS, Arena.c(12,10));
			beacon.restoreFromBundle(data);
			h.require(beacon.attachTo(hero), "装载已存信标");
			if (!branch.equals(Dungeon.branchId)) {
				beacon.fx(true);
				h.check(Reflect.get(beacon, "e") == null, "异分支不显示本层粒子");
			}
			new WarpBeacon().use(armor, hero);
		});
		h.frames(4);
		WndOptions dialog = h.findWindow(WndOptions.class);
		h.require(dialog != null, "返回菜单");
		h.world("返回信标", () -> {
			int previous = Dungeon.hero.pos;
			dialog.hide();
			Reflect.call(dialog, "onSelect", new Class<?>[]{int.class}, 0);
			h.check(Math.abs(100 - armor.charge - cost) < 0.01f,
					branch + " 层 " + depth + " 实耗 " + (100 - armor.charge) + " 预期 " + cost);
			h.check(Dungeon.hero.pos == (cost == 0 ? previous : Arena.c(12,10)), "位置符合返回状态");
			beacon.detach();
			Dungeon.level.locked = false;
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		int depth = h.get(() -> Dungeon.depth);
		String current = h.get(() -> Dungeon.branchId);
		attempt(h, depth, Branches.MINING, true, 0, 0);
		attempt(h, depth + 1, current, true, 1, 0);
		attempt(h, depth, Branches.MINING, false, 1, 0);
		Rat blocked = Arena.dummy(h, Arena.c(12,10));
		h.fillTerrain(11, 9, 13, 11, Terrain.WALL);
		h.fillTerrain(12, 10, 12, 10, Terrain.EMPTY);
		attempt(h, depth, current, false, 0, 0);
		h.fillTerrain(11, 9, 13, 11, Terrain.EMPTY);
		h.fillTerrain(11, 1, 11, 19, Terrain.WALL);
		BeaconOfReturning isolated = h.give(new BeaconOfReturning());
		h.world("晶柱与英雄隔墙，不能先挪走占位的怪", () -> {
			Item.curUser = Dungeon.hero;
			Item.curItem = isolated;
			isolated.returnBranchId = current;
			isolated.returnDepth = depth;
			isolated.returnPos = blocked.pos;
			Reflect.call(isolated, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
			h.check(blocked.pos == isolated.returnPos && Dungeon.hero.pos == Arena.c(10,10), "双方都留在原地");
			h.check(Dungeon.hero.belongings.contains(isolated), "返回失败不消耗晶柱");
		});
		h.fillTerrain(11, 1, 11, 19, Terrain.EMPTY);
		h.world("再次返回，普通目标让位", () -> {
			Reflect.call(isolated, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
			h.check(Dungeon.hero.pos == Arena.c(12,10) && Dungeon.level.adjacent(blocked.pos, Dungeon.hero.pos),
					"玩家到达原点，普通目标移到旁边");
		});
		h.waitReady();
		h.world("清空信标落点", () -> {
			blocked.destroy();
			Dungeon.hero.pos = Arena.c(10,10);
			Dungeon.hero.sprite.place(Dungeon.hero.pos);
		});
		attempt(h, depth, current, false, 0, 35);
		Fixed mob = h.spawn(new Fixed(), Arena.c(9, 10));
		h.fillTerrain(8, 9, 10, 11, Terrain.CHASM);
		h.fillTerrain(9, 10, 9, 10, Terrain.EMPTY);
		BeaconOfReturning crystal = h.give(new BeaconOfReturning());
		h.world("晶柱被固定目标占据", () -> {
			Item.curUser = Dungeon.hero;
			Item.curItem = crystal;
			crystal.returnBranchId = current;
			crystal.returnDepth = depth;
			crystal.returnPos = mob.pos;
			Reflect.call(crystal, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
			h.check(Dungeon.hero.pos == Arena.c(12,10) && Dungeon.hero.belongings.contains(crystal),
					"只有深渊时不强制坠落，也不消耗晶柱");
		});
		h.fillTerrain(10, 10, 10, 10, Terrain.EMPTY);
		h.world("只有一格平地", () -> {
			int tile = mob.pos;
			Reflect.call(crystal, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
			h.check(mob.pos == tile, "固定目标留在原地");
			h.check(Dungeon.hero.pos == Arena.c(10,10), "玩家改落在唯一的平地");
		});
	}
}
