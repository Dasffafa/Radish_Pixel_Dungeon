package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;

public class PurityChain implements Scenario {

	public String describe() { return "扩散中触发店主警告或火焰引爆炸弹并炸碎净化药剂"; }

	private void checkShop(H h, Shopkeeper shop, Class<? extends Blob> type) {
		for (int turn = 0; turn < 2; turn++) {
			h.world(type.getSimpleName() + " 警告后 " + turn, () -> {
				Blob blob = Dungeon.level.blobs.get(type);
				h.require(Reflect.<Integer>get(shop, "turnsSinceHarmed") >= 0, "已触发店主警告");
				h.check(Actor.findChar(shop.pos) == shop, "一次误伤不会让店主逃走");
				h.check(blob.volume == 0 && Arrays.stream(blob.cur).allMatch(v -> v == 0),
						"警告后场地为空，总量和格子一致");
			});
			if (turn == 0) h.rest(1);
		}
	}

	public void run(H h) {
		Arena.start(h);
		Shopkeeper east = h.spawn(new Shopkeeper(), Arena.c(12, 10));
		h.throwAt(h.give(new PotionOfToxicGas()), east.pos);
		checkShop(h, east, ToxicGas.class);

		Shopkeeper west = h.spawn(new Shopkeeper(), Arena.c(8, 10));
		h.world("点燃店主脚下的单格火焰", () -> GameScene.add(Blob.seed(west.pos, 5, Fire.class)));
		h.rest(1);
		checkShop(h, west, Fire.class);

		int center = Arena.c(14, 14);
		int outside = Arena.c(7, 14);
		h.world("在爆点之前和之后各留一处火，范围外另留一处", () -> {
			Dungeon.level.drop(new DaughterWine(), center);
			Dungeon.level.drop(new Bomb(), center);
			Dungeon.level.drop(new PotionOfPurity(), center);
			for (int pos : new int[]{center, outside, center - 3, center + 2}) {
				GameScene.add(Blob.seed(pos, 5, Fire.class));
			}
		});
		h.rest(1);
		h.world("爆炸和净化发生在同一次火焰扩散中", () -> {
			Blob fire = Dungeon.level.blobs.get(Fire.class);
			h.require(Dungeon.level.heaps.get(center) == null, "酒坛、炸弹与药水已消耗");
			h.check(fire.cur[outside] == 4 && fire.volume == 4, "范围外的火焰正常衰减");
			for (int i = 0; i < fire.cur.length; i++) {
				h.require(i == outside || fire.cur[i] == 0, "错误的残火格 " + i);
			}
			h.check(Arrays.stream(fire.cur).sum() == fire.volume, "火焰总量与所有格子一致");
		});
	}
}
