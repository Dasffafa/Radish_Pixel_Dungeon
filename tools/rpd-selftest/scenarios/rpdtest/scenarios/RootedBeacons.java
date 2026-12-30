package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon.WarpBeaconTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.MagneticCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MageArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.LloydsBeacon;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WarpingTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RootedBeacons implements Scenario {
	public String describe() { return "传送不能挤走缠绕者，返回晶柱和法师信标均改落邻格"; }

	public static class LandingTrap extends WarpingTrap {
		boolean moved;
		public void activate() {
			if (Dungeon.hero.pos == pos) {
				moved = ScrollOfTeleportation.teleportToLocation(Dungeon.hero, Arena.c(8, 10));
			}
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		Hero hero = Dungeon.hero;
		int cell = Arena.c(13, 10);
		Rat blocker = Arena.dummy(h, cell);
		h.affect(blocker, Roots.class, 15f);
		BeaconOfReturning crystal = h.give(new BeaconOfReturning());
		h.world("返回晶柱", () -> {
			Item.curUser = hero;
			Item.curItem = crystal;
			crystal.returnBranchId = Dungeon.branchId;
			crystal.returnDepth = Dungeon.depth;
			crystal.returnPos = cell;
			Reflect.call(crystal, "returnBeacon", new Class<?>[]{Hero.class}, hero);
		});
		h.waitReady();
		h.check(h.get(() -> blocker.pos == cell && blocker.rooted && Dungeon.level.adjacent(cell, hero.pos)),
				"晶柱改落邻格，不挤走缠绕者");
		h.check(h.get(() -> !hero.belongings.contains(crystal)), "返回成功消耗晶柱");
		h.world("清空返回点旁边的格子", () -> {
			hero.pos = Arena.c(10, 10);
			hero.sprite.place(hero.pos);
		});
		h.fillTerrain(12, 9, 14, 11, Terrain.WALL);
		h.setTerrain(cell, Terrain.EMPTY);
		h.setTerrain(cell - 1, Terrain.EMPTY);
		LandingTrap trap = h.placeTrap(new LandingTrap(), cell - 1);
		MageArmor armor = new MageArmor();
		h.world("另一枚信标", () -> {
			armor.charge = 100;
			WarpBeaconTracker tracker = new WarpBeaconTracker();
			Bundle data = new Bundle();
			data.put(WarpBeaconTracker.DEPTH, Dungeon.depth);
			data.put(WarpBeaconTracker.BRANCH, Dungeon.branchId);
			data.put(WarpBeaconTracker.POS, cell);
			tracker.restoreFromBundle(data);
			h.require(tracker.attachTo(hero), "信标已放置");
			new WarpBeacon().use(armor, hero);
		});
		h.frames(4);
		WndOptions dialog = h.findWindow(WndOptions.class);
		h.require(dialog != null, "出现返回菜单");
		h.world("选择返回", () -> {
			dialog.hide();
			Reflect.call(dialog, "onSelect", new Class<?>[]{int.class}, 0);
		});
		h.waitReady();
		h.frames(40);
		h.check(h.get(() -> blocker.pos == cell && blocker.rooted && trap.moved && hero.pos == Arena.c(8, 10)),
				"法师信标改落邻格触发陷阱，不挤走缠绕者");
		h.check(h.get(() -> H.spriteOnCell(hero.sprite, hero.pos)), "推开动画结束仍在陷阱的传送落点");
		h.check(h.get(() -> armor.charge == 65), "成功只消耗一次充能");

		LloydsBeacon old = h.give(new LloydsBeacon());
		old.returnPos = cell;
		old.returnDepth = Dungeon.depth;
		h.setTerrain(cell - 1, Terrain.WALL);
		int from = h.heroPos();
		h.use(old, LloydsBeacon.AC_RETURN);
		h.waitReady();
		h.check(h.get(() -> blocker.pos == cell && hero.pos == from), "旧道标没有空位时不重叠");
		h.world("回到走廊", () -> {
			hero.pos = from;
			hero.sprite.place(from);
			blocker.pos = cell;
			blocker.sprite.place(cell);
		});
		h.setTerrain(cell - 1, Terrain.EMPTY);
		h.useAndWait(old, LloydsBeacon.AC_RETURN);
		h.check(h.get(() -> blocker.pos == cell && hero.pos == cell - 1), "旧道标不挤走缠绕者");

		MagneticCrown crown = h.give(new MagneticCrown());
		h.useAndWait(crown, EquipableItem.AC_EQUIP);
		LandingTrap second = h.placeTrap(new LandingTrap(), Arena.c(10, 10));
		h.useOn(crown, MagneticCrown.AC_ACTIVATE, Arena.c(10, 10));
		h.frames(35);
		h.check(h.get(() -> second.moved && hero.pos == Arena.c(8, 10)), "王冠落点的陷阱确实传走英雄");
		h.check(h.get(() -> H.spriteOnCell(hero.sprite, hero.pos)),
				"王冠拖动后踩陷阱，图像随真实位置传走");
	}
}
