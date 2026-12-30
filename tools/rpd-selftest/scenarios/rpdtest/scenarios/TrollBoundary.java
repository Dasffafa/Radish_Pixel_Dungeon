package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PinCushion;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.mage.WarpBeacon.WarpBeaconTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.MageArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

/** 实际投武掉落和传送挤压都只能发生在内场。 */
public class TrollBoundary implements Scenario {
	public String describe() { return "巨魔神场外掉落、前排近战与浮空信标"; }

	public void run(H h) {
		TrollArena.start(h);
		TrollGodLevel m = TrollArena.arena();
		int corner = TrollArena.c(1,1);
		h.placeHero(corner);
		h.world("贴边攻击与飞刀掉落", () -> {
			TrollArena.hold();
			TrollGod hand = m.part(1);
			h.check(Dungeon.hero.canAttack(hand), "最外侧可以近战攻击左手");
			ThrowingKnife knife = new ThrowingKnife();
			Reflect.call(knife, "rangedMiss", new Class<?>[]{int.class}, hand.pos);
			Heap heap = m.heaps.get(hand.pos + m.width());
			h.check(heap != null && heap.peek() == knife, "未命中投武落回内场");
			h.require(m.placeShelf(TrollArena.c(16,1)), "右手正下方有书架");
			Buff.affect(m.part(2), PinCushion.class).stick(new ThrowingKnife());
			TrollBrood.hit(m.part(2), 2000);
			h.check(Dungeon.droppedItems.get(31) == null && m.heaps.valueList().stream().anyMatch(other ->
					other != heap && other.peek() instanceof ThrowingKnife && m.passable[other.pos]
							&& other.pos/m.width() >= m.fieldTop()), "击杀掉落绕过书架，插身飞刀不掉到下层");
		});
		h.placeHero(TrollArena.c(8,8));
		Rat blocker = Arena.dummy(h, corner);
		h.world("堵住信标周围", () -> {
			blocker.rooted = true;
			Dungeon.hero.flying = true;
			for (int d : new int[]{1,20,21}) h.require(m.placeShelf(corner+d), "封住内场邻格 " + d);
		});
		tryWarp(h, corner);
		tryWarp(h, 67);
		BeaconOfReturning crystal = h.give(new BeaconOfReturning());
		int from = h.heroPos();
		h.world("被封住的返回晶柱", () -> {
			Item.curUser = Dungeon.hero;
			Item.curItem = crystal;
			crystal.returnBranchId = Dungeon.branchId;
			crystal.returnDepth = Dungeon.depth;
			crystal.returnPos = corner;
			Reflect.call(crystal, "returnBeacon", new Class<?>[]{Hero.class}, Dungeon.hero);
		});
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.pos == from && Dungeon.hero.belongings.contains(crystal)),
				"返回晶柱不消耗，也不把使用者挤到场外");
	}

	private void tryWarp(H h, int cell) {
		int from = h.heroPos();
		MageArmor armor = new MageArmor();
		h.world("设置传送信标", () -> {
			Buff.detach(Dungeon.hero, WarpBeaconTracker.class);
			armor.charge = 100;
			WarpBeaconTracker tracker = new WarpBeaconTracker();
			Bundle data = new Bundle();
			data.put(WarpBeaconTracker.DEPTH, Dungeon.depth);
			data.put(WarpBeaconTracker.BRANCH, Dungeon.branchId);
			data.put(WarpBeaconTracker.POS, cell);
			tracker.restoreFromBundle(data);
			h.require(tracker.attachTo(Dungeon.hero), "载入信标");
			new WarpBeacon().use(armor, Dungeon.hero);
		});
		h.frames(4);
		WndOptions dialog = h.findWindow(WndOptions.class);
		h.require(dialog != null, "返回菜单");
		h.world("返回信标", () -> {
			dialog.hide();
			Reflect.call(dialog, "onSelect", new Class<?>[]{int.class}, 0);
		});
		h.waitReady();
		h.frames(35);
		h.check(h.get(() -> Dungeon.hero.pos == from && armor.charge == 100), "浮空也不能回到场外或被挤到那里 " + cell);
	}
}
