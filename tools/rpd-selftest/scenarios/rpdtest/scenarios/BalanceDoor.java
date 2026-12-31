package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.SmallRation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.PressureDoor;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.SpecialDoors;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BalanceRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class BalanceDoor implements Scenario {

	public String describe() { return "跷板牢门踩板、放物、投掷、占门保护和永久解锁"; }

	private static PressureDoor gate() {
		return (PressureDoor)Dungeon.level.specialDoors.values().stream().filter(PressureDoor.class::isInstance)
				.findFirst().orElse(null);
	}

	private static boolean open() {
		return Dungeon.level.passable[gate().cell] && Dungeon.level.map[gate().cell] == Terrain.OPEN_DOOR;
	}

	public void run(H h) {
		SideRooms.visitFloor(h, 1, BalanceRoom::onThisFloor);
		h.require(h.get(() -> gate() != null), "注册特殊门");
		int cell = h.get(() -> gate().cell);
		int out = h.get(() -> gate().outside);
		int in = h.get(() -> gate().inside);
		int dir = in-cell;
		int bars = out+dir;
		h.check(h.get(() -> !Dungeon.level.passable[bars] && !Dungeon.level.avoid[bars]
				&& !Dungeon.level.pit[bars] && Dungeon.level.solid[bars] && !Dungeon.level.losBlocking[bars]),
				"铁栅挡路但透视，不能坠落");
		h.placeHero(cell-dir);
		SideRooms.overview(h, "closed");
		float before = h.now();
		h.tryTap(cell);
		h.check(h.get(() -> gate().locked() && !Dungeon.level.passable[cell] && Dungeon.hero.pos == cell-dir)
				&& h.now() == before, "无法强行开门，不扣时间");
		h.check(h.get(() -> SpecialDoors.examineMessage(gate(), Dungeon.level, cell).contains("踏板")), "检视给出踏板提示");
		h.placeHero(out-dir);
		h.walkTo(out);
		h.check(h.get(BalanceDoor::open), "踩外踏板开门");
		h.walkTo(out-dir);
		h.check(h.get(() -> gate().locked() && !Dungeon.level.passable[cell]), "离开空踏板关门");
		h.walkTo(out);
		h.useAndWait(h.give(new SmallRation()), Item.AC_DROP);
		h.walkTo(out-dir);
		h.saveAndReload();
		h.check(h.get(() -> open() && Dungeon.level.heaps.get(out) != null && !gate().latched),
				"放下物品后离开，读档保留临时开门");
		h.walkTo(out);
		if (h.get(() -> Dungeon.level.heaps.get(out) != null)) h.tap(out);
		h.require(h.get(() -> Dungeon.hero.belongings.getItem(SmallRation.class) != null), "拿回口粮");
		h.walkTo(out-dir);
		h.check(h.get(() -> gate().locked() && Dungeon.level.heaps.get(out) == null), "拿走物品关门");
		h.placeHero(cell-2*dir);
		h.world("瞄准隔栏踏板", Dungeon::observe);
		h.check(h.get(() -> !Dungeon.level.pit[bars] && Dungeon.level.heroFOV[out]), "重载后铁栅外踏板可见");
		h.world("铁栅只允许弹道通过", () -> {
			int from = Dungeon.hero.pos, w = Dungeon.level.width();
			h.check(new Ballistica(from,bars,Ballistica.PROJECTILE).collisionPos == from, "直接瞄准栅栏时不会落在栏杆上");
			h.check(new Ballistica(from,out,Ballistica.PROJECTILE).collisionPos == out, "栏杆对面的踏板可投掷");
			h.check(new Ballistica(out-w,bars+w,Ballistica.PROJECTILE).collisionPos == out-w, "斜穿铁栅后撞上石像，物品退回栏前");
			h.check(new Ballistica(from+w,out+w,Ballistica.PROJECTILE).collisionPos == from+w, "旁边石像仍拦截投掷");
		});
		h.throwAt(h.get(() -> Dungeon.hero.belongings.getItem(SmallRation.class)), out);
		h.check(h.get(() -> open() && Dungeon.level.heaps.get(out) != null), "隔铁栅投物开门");
		SideRooms.overview(h, "weighted");
		h.walkTo(cell);
		h.world("移走外部配重", () -> Dungeon.level.heaps.get(out).pickUp());
		h.rest(1);
		h.check(h.get(() -> open() && Dungeon.hero.pos == cell), "门内有人时不落锁、不挤人");
		h.walkTo(in);
		h.check(h.get(() -> open() && gate().latched), "踩内板永久固定");
		h.walkTo(cell-dir);
		h.saveAndReload();
		h.check(h.get(() -> open() && gate().latched && Dungeon.level.heaps.get(out) == null), "空板和空门读档后仍可通行");
		SideRooms.overview(h, "latched");

		h.placeHero(bars+2*dir);
		h.world("从栏前两格投掷", Dungeon::observe);
		BreakBall ball = h.give(new BreakBall());
		h.world("破坏球按力量截短射程", () -> {
			ball.baseStrReq = Dungeon.hero.STR() - 3;
			h.check(ball.throwPos(Dungeon.hero, out) == out, "够远时破坏球能越过铁栅");
			ball.baseStrReq = Dungeon.hero.STR() - 2;
			h.check(ball.throwPos(Dungeon.hero, out) == bars+dir, "射程刚到铁栅时回落在近侧");
		});
		h.throwAt(ball, out);
		h.check(h.get(() -> Dungeon.level.heaps.get(bars) == null && Dungeon.level.heaps.get(bars+dir) != null
				&& Dungeon.level.heaps.get(bars+dir).peek() instanceof BreakBall), "破坏球落在可捡回的地面");
		Arena.dummy(h, out);
		h.throwAt(h.give(new StoneOfBlink()), out);
		h.check(h.get(() -> Dungeon.hero.pos == bars+dir && Dungeon.level.heaps.get(bars) == null),
				"闪现瞄准紧贴铁栅另一侧的敌人时，落在栏前空格");
	}
}
