package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Light;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.BridgeSign;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.FrayingBridgeRoom;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FrayingBridge implements Scenario {

	public String describe() { return "薄桥落足、离开计时、追兵与永久石路"; }

	private static int held(int at) {
		BridgeSign sign = SideRooms.device(BridgeSign.class);
		return Reflect.<int[]>get(sign, "foot")[at - sign.first];
	}

	public void run(H h) {
		int sign = SideRooms.visit(h, 4, FrayingBridgeRoom::onThisFloor, BridgeSign.class);
		int w = h.get(() -> Dungeon.level.width()), first = h.get(() -> SideRooms.device(BridgeSign.class).first);
		int dir = sign + w == first ? 1 : -1;
		int entry = sign + w - dir;
		h.world("点亮整座栈道", () -> Buff.affect(Dungeon.hero, Light.class, 200f));
		h.placeHero(entry);
		SideRooms.overview(h, "span", first+3-w);
		h.tap(entry+dir);
		h.require(h.get(() -> Dungeon.hero.pos == entry + dir && held(entry+dir) > 0), "实际踏上桥板");
		h.rest(2);
		h.check(h.get(() -> !Dungeon.level.pit[entry+dir] && held(entry+dir) > 0), "停留不塌");
		h.saveAndReload();
		h.check(h.get(() -> held(entry+dir) == Dungeon.hero.id()), "读档保留落脚者");
		h.world("放下金币，离开尚未过一回合", () -> {
			Dungeon.level.drop(new Gold(137), entry+dir);
			Dungeon.hero.move(entry+2*dir, false);
			Dungeon.hero.sprite.place(Dungeon.hero.pos);
		});
		h.check(h.get(() -> held(entry+dir) == -1 && !Dungeon.level.pit[entry+dir]), "离开后仍有整整一回合");
		SideRooms.overview(h, "crack", first+3-w);
		h.saveAndReload();
		Rat pursuer = h.spawn(new Rat(), entry+dir);
		h.world("追兵跟上", () -> {
			Buff.affect(pursuer, Paralysis.class, 3f);
			Dungeon.level.occupyCell(pursuer);
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.level.pit[entry+dir] && !pursuer.isAlive()), "读档和追兵不刷新坍塌时钟");
		h.check(h.get(() -> Dungeon.level.heaps.get(entry+dir) == null && Dungeon.droppedItems.get(Dungeon.depth + 1) != null
				&& Dungeon.droppedItems.get(Dungeon.depth+1).stream().anyMatch(x -> x instanceof Gold && x.quantity() == 137)),
				"普通物堆落至下层");
		for (int i = 3; i <= 8; i++) {
			h.tap(entry+i*dir);
			h.require(h.heroPos() == entry+i*dir, "桥上能继续通行 " + i);
		}
		h.check(h.get(() -> {
			for (int i = 1; i <= 7; i++) if (!Dungeon.level.pit[entry+i*dir]) return false;
			Heap chest = Dungeon.level.heaps.get(entry+8*dir-w);
			return chest != null && chest.type == Heap.Type.CHEST;
		}), "整座薄桥坍塌，终点宝箱完好");
		SideRooms.overview(h, "crossed", first+3-w);
		h.walkTo(entry+8*dir-3*w);
		h.walkTo(entry+4*dir-3*w);
		SideRooms.overview(h, "stone", first+3-w);
		h.walkTo(entry-3*w);
		h.walkTo(entry);
		h.check(h.heroPos() == entry, "能绕过整座断桥沿上方石路回到原岸");
		h.world("复原一格模拟飞越", () -> {
			com.shatteredpixel.shatteredpixeldungeon.levels.Level.set(entry+dir, Terrain.EMPTY_SP);
			Dungeon.hero.flying = true;
			Dungeon.hero.move(entry+dir, false);
			Dungeon.hero.move(entry, false);
			Dungeon.hero.flying = false;
		});
		h.rest(2);
		h.check(h.get(() -> !Dungeon.level.pit[entry+dir] && held(entry+dir) == 0), "飞越不产生裂纹");
	}
}
