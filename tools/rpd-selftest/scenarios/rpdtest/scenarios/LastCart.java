package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.OreCart;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.LastCartRoom;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LastCart implements Scenario {

	public String describe() { return "末班矿车遇阻、换道、两种卸货与撞墙"; }
	private int start, lever, dir, w;

	public static class Stop extends Rat {
		@Override protected boolean act() { spend(TICK); return true; }
	}

	private static OreCart cart() { return SideRooms.device(OreCart.class); }

	private void visit(H h) {
		start = start == 0 ? SideRooms.visit(h, 2, LastCartRoom::onThisFloor, OreCart.class)
				: SideRooms.regenerate(h, OreCart.class);
		dir = h.get(() -> cart().dir);
		w = h.get(() -> Dungeon.level.width());
		lever = h.get(() -> SideRooms.device(OreCart.Turnout.class).pos);
		h.require(lever == start + 3*dir, "扳道杆在岔路旁");
	}

	private void stand(H h, int cell) {
		h.placeHero(cell);
		h.world("看向轨道", Dungeon::observe);
	}

	public void run(H h) {
		visit(h);
		stand(h, start + dir);
		SideRooms.overview(h, "cart");
		SideRooms.open(h, start);
		h.screenshot("push");
		float before = h.now();
		h.chooseOption(1);
		h.frames(4);
		h.check(h.now() == before && h.get(() -> cart().pos == start), "取消不推车");
		SideRooms.operate(h, start);
		h.check(h.get(() -> cart().pos == start && Dungeon.hero.pos == start + dir), "第一格有人则停在原地");
		stand(h, start - dir);
		Stop block = h.spawn(new Stop(), start+2*dir);
		SideRooms.operate(h, start);
		h.check(h.get(() -> cart().pos == start + dir), "第二格有人只走一格");
		h.world("移开阻挡", block::banish);
		h.rest(1);
		h.check(h.get(() -> cart().pos == start + dir), "移开障碍不自动复行");
		stand(h, start);
		SideRooms.operate(h, start + dir);
		h.check(h.get(() -> cart().pos == start + 2*dir - w), "重推后每回合走两格");
		h.saveAndReload();
		h.rest(3);
		int ore = start + 6*dir - 2*w;
		h.require(h.get(() -> cart().pos == ore), "读档后上坡到站");
		stand(h, ore - dir);
		SideRooms.overview(h, "unload");
		SideRooms.operate(h, ore);
		h.check(h.get(() -> cart() == null && Dungeon.hero.belongings.getItem(DarkGold.class).quantity() == 1), "获得一块暗金矿");
		h.saveAndReload();
		h.check(h.get(() -> cart() == null && Dungeon.hero.belongings.getItem(DarkGold.class).quantity() == 1), "卸货后读档不复制");

		visit(h);
		int purse = h.get(() -> cart().coins);
		stand(h, lever - dir);
		SideRooms.overview(h, "switch");
		SideRooms.open(h, lever);
		h.screenshot("route");
		h.chooseOption(0);
		h.waitReady();
		h.saveAndReload();
		stand(h, start - dir);
		SideRooms.operate(h, start);
		h.rest(1);
		h.check(h.get(() -> cart().pos == start + 2*dir + 2*w && cart().coins == purse), "换道读档保留下坡和钱袋数额");
		h.rest(2);
		int bag = start + 7*dir + 2*w;
		h.require(h.get(() -> cart() == null && Dungeon.level.passable[bag-dir] && Dungeon.level.passable[bag]), "撞开薄墙和藏钱凹槽");
		stand(h, bag - 2*dir);
		SideRooms.overview(h, "purse");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.level.heaps.get(bag).peek() instanceof Gold
				&& Dungeon.level.heaps.get(bag).peek().quantity() == purse && cart() == null), "只有一份固定钱袋");

		visit(h);
		stand(h, start - dir);
		SideRooms.operate(h, start);
		h.rest(3);
		h.world("铁匠已经交付", () -> {
			Reflect.setStatic(Blacksmith.Quest.class, "given", true);
			Reflect.setStatic(Blacksmith.Quest.class, "completed", true);
		});
		stand(h, start + 5*dir - 2*w);
		SideRooms.operate(h, start + 6*dir - 2*w);
		h.check(h.get(() -> cart() == null && Dungeon.hero.belongings.getItem(LiquidMetal.class).quantity() == 10
				&& Dungeon.hero.belongings.getItem(DarkGold.class).quantity() == 1), "交付后卸货改给十滴液金");
	}
}
