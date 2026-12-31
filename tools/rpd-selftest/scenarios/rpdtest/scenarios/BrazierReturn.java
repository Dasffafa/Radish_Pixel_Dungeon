package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ReturnFlame;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.ReturnBrazier;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BrazierRoom;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

public class BrazierReturn implements Scenario {

	public String describe() { return "归途火盆的引火、取火、返回、存档与离层"; }

	private static ReturnFlame flame() {
		return Dungeon.hero.buff(ReturnFlame.class);
	}

	private static void press(H h) {
		h.require(h.get(() -> flame() != null && ActionIndicator.action == flame()), "归途操作可用");
		h.input("返回火盆", () -> ActionIndicator.action.doAction());
		h.waitReady();
	}

	private static void light(H h, int cord, int bowl) {
		h.placeHero(cord + Integer.signum(bowl - cord));
		SideRooms.operate(h, cord);
		h.placeHero(bowl - Integer.signum(bowl - cord));
		SideRooms.operate(h, bowl);
		h.require(h.get(() -> flame() != null), "成功取火");
	}

	public void run(H h) {
		int bowl = SideRooms.visit(h, 4, BrazierRoom::onThisFloor, ReturnBrazier.class);
		int cord = h.get(() -> SideRooms.device(ReturnBrazier.Cord.class).pos);
		int dir = Integer.signum(bowl - cord), from = cord-dir;
		h.placeHero(bowl-dir);
		h.world("观察火盆", () -> {
			Buff.affect(Dungeon.hero, Light.class, 200f);
			Dungeon.observe();
		});
		SideRooms.operate(h, bowl);
		h.check(h.get(() -> flame() == null), "未拉绳不能取火");
		h.placeHero(cord+dir);
		SideRooms.open(h, cord);
		h.chooseOption(1);
		h.waitReady();
		h.placeHero(bowl-dir);
		SideRooms.operate(h, bowl);
		h.check(h.get(() -> flame() == null), "取消拉绳仍不能取火");
		h.placeHero(cord+dir);
		SideRooms.operate(h, cord);
		h.check(h.get(() -> flame() == null), "拉绳不会隔空取火");
		h.saveAndReload();
		h.placeHero(bowl-dir);
		SideRooms.open(h, bowl);
		h.screenshot("take");
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> flame() == null), "读档后可取火，取消时不消耗");
		SideRooms.operate(h, bowl);
		h.require(h.get(() -> flame() != null), "取火得到返回操作");
		h.saveAndReload();
		h.placeHero(from);
		SideRooms.overview(h, "ready", bowl-2*dir);
		h.world("暂时封层", () -> Dungeon.level.locked = true);
		press(h);
		h.check(h.get(() -> Dungeon.hero.pos == from && flame() != null), "封门时保留火种");
		h.world("站在水上", () -> {
			Dungeon.level.locked = false;
			Level.set(from, Terrain.WATER);
		});
		press(h);
		h.check(h.get(() -> Dungeon.hero.pos == from && flame() != null), "水面不是普通地面");
		h.world("挡住全部落点", () -> {
			Level.set(from, Terrain.EMPTY);
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(bowl+offset, Terrain.WALL);
		});
		press(h);
		h.check(h.get(() -> Dungeon.hero.pos == from && flame() != null), "无安全落点不耗火种");
		h.world("只保留左侧或右侧一个安全格", () -> Level.set(bowl-dir, Terrain.EMPTY));
		ReturnFlame used = h.get(BrazierReturn::flame);
		press(h);
		h.check(h.get(() -> Dungeon.hero.pos == bowl-dir && flame() == null
				&& ActionIndicator.action != used), "普通地面返回唯一安全邻格，移除火种和操作");
		h.placeHero(from);
		h.input("重复触发旧按钮", used::doAction);
		h.check(h.get(() -> Dungeon.hero.pos == from), "旧回调不可再次使用");

		int floor = h.get(() -> Dungeon.depth);
		h.gotoLevel(floor, null);
		int next = h.get(() -> SideRooms.device(ReturnBrazier.class).pos);
		light(h, h.get(() -> SideRooms.device(ReturnBrazier.Cord.class).pos), next);
		h.gotoLevel(floor, null);
		h.check(h.get(() -> flame() == null && !(ActionIndicator.action instanceof ReturnFlame)), "同层重建后原火种失效");
		light(h, h.get(() -> SideRooms.device(ReturnBrazier.Cord.class).pos),
				h.get(() -> SideRooms.device(ReturnBrazier.class).pos));
		h.gotoLevel(1, null);
		h.check(h.get(() -> flame() == null && !(ActionIndicator.action instanceof ReturnFlame)), "离层熄灭");
	}
}
