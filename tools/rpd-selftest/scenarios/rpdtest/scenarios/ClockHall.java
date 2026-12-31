package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ClockHand;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpaceFragment;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.ClockHallRoom;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ClockHall implements Scenario {

	public String describe() { return "钟廊预告、转向、回送和受阻"; }

	private static ClockHand hand() { return SideRooms.device(ClockHand.class); }
	private static int facing() { return Reflect.get(hand(), "facing"); }

	public void run(H h) {
		int center = SideRooms.visit(h, 3, ClockHallRoom::onThisFloor, ClockHand.class);
		int w = h.get(() -> Dungeon.level.width()), mark = h.get(() -> hand().landing);
		int side = Integer.signum(mark % w - center % w);
		h.require(h.get(() -> Dungeon.level.passable[mark] && Dungeon.level.heaps.get(center - 4*side) != null),
				"回送点位于入口一侧，宝箱位于对岸");
		h.placeHero(center - w + 1);
		SideRooms.overview(h, "dial");
		h.require(h.get(ClockHall::facing) == 0, "初始朝北");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.input("走进预警刻度", () -> com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.handleCell(center - w));
		h.waitReady();
		h.frames(12);
		h.check(h.get(() -> Dungeon.hero.pos == mark && Dungeon.hero.HP == hp && facing() == 1),
				"踩中北侧预告无伤退回，指针向东");
		SideRooms.overview(h, "return");
		h.saveAndReload();
		h.check(h.get(() -> hand().landing == mark && facing() == 1), "保存回送点与下一次方向");
		h.placeHero(center + 4);
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.pos == center + 4 && facing() == 2), "石柱遮住外圈");
		h.placeHero(center + w);
		h.world("携带空间碎片", () -> Dungeon.hero.belongings.secondWep = new SpaceFragment());
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.pos == center + w && facing() == 3), "副手空间碎片免疫被动传送");
		h.world("堵住入口", () -> {
			Dungeon.hero.belongings.secondWep = null;
			Dungeon.level.drop(new Gold(1), mark);
		});
		h.placeHero(center - 2);
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.adjacent(mark, Dungeon.hero.pos) && Dungeon.hero.pos != mark
				&& Dungeon.level.heaps.get(mark) != null && facing() == 0), "避开被占用的入口，不移动原物品");
		h.placeHero(center - w*2);
		h.world("堵死所有候补格", () -> {
			for (int n : PathFinder.NEIGHBOURS8) {
				int cell = mark+n;
				if (Dungeon.level.passable[cell]) Dungeon.level.drop(new Gold(1), cell);
			}
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.pos == center - w*2 && facing() == 1), "无安全落点不传送，时钟照常转动");
		h.placeHero(center + 1);
		SideRooms.open(h, center);
		h.screenshot("rules");
		h.chooseOption(0);
	}
}
