package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VentWheel;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.TwinVentsRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class VentPassage implements Scenario {
	public String describe() { return "两头风井轮流放毒、双阀共用时钟及净化保护"; }

	private int inlet, dir, near, far, w;
	private int gas(int cell) { return Blob.volumeAt(cell, ToxicGas.class); }

	private int total() {
		int sum = 0;
		for (int x = -1; x <= 9; x++) {
			for (int y = -2; y <= 2; y++) sum += gas(inlet + x*dir + y*w);
		}
		return sum;
	}

	public void run(H h) {
		SideRooms.visitFloor(h, 2, TwinVentsRoom::onThisFloor);
		VentWheel valve = h.get(() -> (VentWheel)Dungeon.level.mobs.stream()
				.filter(m -> m instanceof VentWheel && ((VentWheel)m).controllerId == 0).findFirst().orElse(null));
		h.require(valve != null, "两头风井自然生成");
		inlet = valve.pos;
		dir = valve.dir;
		w = h.get(() -> Dungeon.level.width());
		near = inlet + 3*dir;
		far = inlet + 5*dir;
		int outlet = inlet + 8*dir;
		int away = h.get(() -> Dungeon.level.entrance());
		h.placeHero(inlet - w);
		h.world("观察", Dungeon::observe);
		h.rest(10);
		h.check(h.get(() -> gas(inlet) == 0 && gas(outlet) == 0 && total() > 0), "毒气留在过道内，风门前安全");
		int diff = h.get(() -> gas(near) - gas(far));
		h.rest(2);
		h.check(h.get(() -> diff * (gas(near) - gas(far)) < 0), "每两回合轮换一口风井");
		SideRooms.overview(h, "inlet");
		SideRooms.open(h, inlet);
		h.screenshot("wheel");
		float before = h.now();
		h.chooseOption(1);
		h.frames(4);
		h.check(h.now() == before && h.get(() -> total() > 0), "取消保留毒气和时间");
		h.world("其他房间的毒气与过道内的烟雾", () -> {
			GameScene.add(Blob.seed(away, 100, ToxicGas.class));
			GameScene.add(Blob.seed(near, 40, SmokeScreen.class));
		});
		SideRooms.operate(h, inlet);
		h.check(h.get(() -> total() == 0 && gas(away) > 0 && Blob.volumeAt(near, SmokeScreen.class) > 0), "仅抽走本室毒气");
		h.rest(4);
		h.saveAndReload();
		h.rest(10);
		h.check(h.get(() -> total() == 0), "停转十五回合，存读档不中断计时");
		h.rest(1);
		h.check(h.get(() -> total() > 0), "第十六回合重新放毒");
		SideRooms.operate(h, inlet);
		h.walkTo(inlet+2*dir-w);
		h.walkTo(near+w);
		h.walkTo(far+w);
		h.walkTo(inlet+6*dir);
		h.walkTo(outlet-w);
		int chest = outlet + dir-w;
		h.check(h.get(() -> total() == 0 && Dungeon.level.heaps.get(chest).type == Heap.Type.CHEST), "单次排气可通过走廊抵达箱旁");
		SideRooms.overview(h, "outlet");
		h.rest(15);
		h.require(h.get(() -> total() > 0), "回程前再次积毒");
		SideRooms.operate(h, outlet);
		h.saveAndReload();
		h.rest(14);
		h.check(h.get(() -> total() == 0), "出口也能停转两口井");
		h.rest(6);
		h.placeHero(far);
		h.world("查看毒气", Dungeon::observe);
		SideRooms.overview(h, "gas");
		int hp = h.get(() -> Dungeon.hero.HP);
		h.rest(3);
		h.check(h.get(() -> Dungeon.hero.HP) < hp, "未保护时有实际毒气伤害");
		h.useAndWait(h.give(new PotionOfPurity()), Potion.AC_DRINK);
		int safe = h.get(() -> Dungeon.hero.HP);
		h.rest(4);
		h.check(h.get(() -> Dungeon.hero.buff(BlobImmunity.class) != null && Dungeon.hero.HP >= safe && total() > 0),
				"饮用净化药剂可正常防护毒气");
	}
}
