package rpdtest.scenarios;

import com.watabou.utils.Random;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath.FireWater;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoCell;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonFireWater implements Scenario {
	public String describe() { return "扩散后留下火焰水，验证地表、扑灭、读档、火免与战后复原"; }

	private static boolean pool(int cell) {
		return Blob.volumeAt(cell, FireWater.class) > 0;
	}

	private static int tile(int cell) {
		int[] frames = Reflect.get(Reflect.get(Dungeon.level, "fireWaterTiles"), "tiles");
		return frames[cell];
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BREATH");
		h.setHeroHP(1000,1000);
		h.give(new Pickaxe());
		h.gotoLevel(18,DragonBossLevel.class);
		int c = h.get(() -> find(CaveDragon.class).pos);
		int w = h.get(() -> Dungeon.level.width());
		int dir = c % w >= 9 ? -1 : 1;
		int origin = c + 4 * dir;
		int water = origin + w, trap = origin - w, item = origin + dir;
		h.fillTerrain(c%w+(dir < 0 ? -7 : -3),c/w-5,c%w+(dir > 0 ? 7 : 3),c/w+5,Terrain.EMPTY);
		move(h, c - dir * 2);
		h.world("隔离龙核，准备水地、隐藏陷阱和地上的物品", () -> {
			while (find(CaveDragon.class).cores() > 0) find(DragonCore.class).banish();
			Level.set(water, Terrain.WATER);
			Level.set(trap, Terrain.SECRET_TRAP);
			Dungeon.level.setTrap(new AlarmTrap(), trap).hide();
			Dungeon.level.drop(new Gold(3), item);
			GameScene.add(Blob.seed(origin, 10, DragonBreath.class));
			h.check(pool(origin) && !pool(water) && !pool(trap), "铺开前只有起点着火");
		});
		move(h, origin - dir);
		h.frames(20);
		int first = h.get(() -> tile(origin));
		h.screenshot("edge-a");
		h.frames(20);
		h.check(h.get(() -> tile(origin) != first && tile(water) == -1), "仅下一回合将扩散的岩浆边缘流动");
		h.screenshot("edge-b");
		move(h, c - dir * 2);
		advance(h, 2);
		h.check(h.get(() -> pool(water) && !Dungeon.level.water[water] && pool(trap)
				&& Dungeon.level.traps.get(trap) == null && !Dungeon.level.secret[trap]
				&& pool(item) && Dungeon.level.heaps.get(item) != null),
				"火云扩散到水面和隐藏陷阱，保留地上物品");
		advance(h, 12);
		h.frames(20);
		h.check(h.get(() -> tile(origin) >= 0 && tile(origin) < 4 && tile(water) < 4), "停止扩散后恢复静态水纹");
		h.check(h.get(() -> Dungeon.level.blobs.get(DragonBreath.class).volume == 0 && pool(origin)),
				"云雾散尽后液面仍在");
		h.saveAndReload();
		move(h, origin - dir);
		h.world("核对地面纹理与检视", () -> {
			h.require(pool(water) && pool(trap), "读档恢复液面");
			Image icon = WndInfoCell.cellImage(water);
			String name = Messages.get(DragonBossLevel.class, "fire_water");
			h.check(!name.startsWith("!!!") && WndInfoCell.cellName(water).equals(name)
					&& icon.rm > icon.gm && icon.gm > icon.bm, "检视的格名和红色水面一致");
			icon.destroy();
			DragonBossLevel level = (DragonBossLevel) Dungeon.level;
			int buried = origin + 2 * w, cooled = origin - 2 * w;
			if (pool(buried)) level.blobs.get(FireWater.class).clear(buried);
			if (pool(cooled)) level.blobs.get(FireWater.class).clear(cooled);
			Level.set(cooled, Terrain.EMPTY);
			GameScene.add(Blob.seed(cooled, 1, DragonBreath.class));
			level.blobs.get(DragonBreath.class).clear(cooled);
			h.require(pool(cooled), "火云散去后，原来的干地上还有火焰水");
			Level.set(buried, Terrain.WATER);
			GameScene.add(Blob.seed(buried, 20, DragonBreath.class));
			h.require(pool(buried) && !level.water[buried], "落石前火焰水已覆盖浅水");
			int wall = origin + w + 2 * dir;
			if (pool(wall)) level.blobs.get(FireWater.class).clear(wall);
			Level.set(wall, Terrain.WALL);
			level.rockfall(new int[]{buried, cooled, item, wall});
			h.check(level.map[wall] == Terrain.MINE_BOULDER, "普通岩壁先凿开再生成可击碎的落石");
			h.check(!pool(cooled) && level.map[cooled] == Terrain.MINE_BOULDER, "岩石也能覆盖单独的火焰水");
			h.check(!pool(buried) && Blob.volumeAt(buried, DragonBreath.class) == 0
					&& level.map[buried] == Terrain.MINE_BOULDER && !level.passable[buried] && !level.water[buried],
					"岩石替换火焰水和浅水，清除落点火云");
			h.check(pool(item) && level.heaps.get(item) != null && level.passable[item],
					"有物品的火焰水仍然保留");
			Buff.detach(Dungeon.hero, Burning.class);
		});
		h.screenshot("fire-water-after-cloud");
		h.walkTo(origin);
		h.check(h.get(() -> Dungeon.hero.buff(Burning.class) != null), "真走入火焰水立即点燃");
		h.world("不把地表当成空中的火云", () -> {
			Buff.detach(Dungeon.hero, Burning.class);
			Dungeon.hero.flying = true;
			Dungeon.level.occupyCell(Dungeon.hero);
			Dungeon.hero.flying = false;
			h.check(Dungeon.hero.buff(Burning.class) == null, "飞行不接触液面");
			Buff.prolong(Dungeon.hero, BlobImmunity.class, 5f);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(Dungeon.hero.buff(Burning.class) == null, "净化保护期间不点燃");
			Buff.detach(Dungeon.hero, BlobImmunity.class);
			new PotionOfPurity().shatter(origin);
			h.check(Dungeon.level.map[origin + 2 * w] == Terrain.MINE_BOULDER && !pool(origin + 2 * w),
					"净化不会将岩石还原成原水面");
			h.check(!pool(origin) && !pool(water) && !pool(trap) && Dungeon.level.water[water]
					&& Dungeon.level.map[trap] == Terrain.EMPTY && Dungeon.level.traps.get(trap) == null,
					"云散后仍能净化，恢复水面，不复活隐藏陷阱");
		});
		h.world("后续龙息和局部铺水", () -> {
			GameScene.add(Blob.seed(water, 200, DragonBreath.class));
			GameScene.add(Blob.seed(origin, 200, DragonBreath.class));
			h.check(pool(water) && Dungeon.level.setCellToWater(true, water) && !pool(water)
					&& Dungeon.level.water[water] && pool(origin), "原水面上的火焰水也能被水爆覆盖");
		});
		h.saveAndReload();
		advance(h, 2);
		h.world("局部灭火跨读档", () -> {
			h.check(!pool(water) && Dungeon.level.water[water] && Blob.volumeAt(water, DragonBreath.class) == 0
					&& pool(origin), "旧云不反灌已经扑灭的水格，其他格子不受影响");
			GameScene.add(Blob.seed(water, 10, DragonBreath.class));
			h.check(pool(water), "新一口吐息仍能覆盖水面");
			int up = Dungeon.level.entrance();
			CaveDragon dragon = find(CaveDragon.class);
			hit(dragon, 1);
			GameScene.add(Blob.seed(up, 10, DragonBreath.class));
			h.check(!pool(up), "入口暂时封闭也不替换楼梯");
			dragon.HP = 1;
			hit(dragon, 1);
			h.check(Dungeon.level.blobs.get(DragonBreath.class).volume == 0
					&& Dungeon.level.blobs.get(FireWater.class).volume == 0 && Dungeon.level.water[water]
					&& Dungeon.level.map[up] == Terrain.ENTRANCE && Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT,
					"战后火云和液面一并清理，原水面及上下楼梯正常");
		});
		// 第二圈只会随机铺水，原地水爆不能把英雄推回残火。
		for (int seed : new int[]{3, 5}) {
			h.placeHero(origin);
			h.world("重铺周围的火焰水", () -> {
				for (int i : PathFinder.NEIGHBOURS8) {
					Level.set(origin + i, Terrain.EMPTY);
					Level.set(origin + 2 * i, Terrain.EMPTY);
					GameScene.add(Blob.seed(origin + 2 * i, 1, DragonBreath.class));
				}
				Dungeon.level.blobs.get(DragonBreath.class).fullyClear();
				Buff.affect(Dungeon.hero, Burning.class).reignite(Dungeon.hero);
				Random.pushGenerator(seed);
				try {
					new AquaBrew().shatter(origin);
				} finally {
					Random.popGenerator();
				}
			});
			advance(h, 1);
			h.frames(20);
			h.world("检查英雄的最终落点", () -> {
				int dest = Dungeon.hero.pos;
				boolean safe = false;
				for (int i : PathFinder.NEIGHBOURS8) if (Dungeon.level.water[origin + i * 2]) safe = true;
				h.check(safe && Dungeon.level.distance(origin, dest) == 2 && Dungeon.level.water[dest]
						&& !pool(dest) && Dungeon.hero.buff(Burning.class) == null,
						"原地水爆仍击退两格，避开残火，种子 " + seed + " 落点 " + (dest - origin) + " 火 " + pool(dest));
				Dungeon.level.blobs.get(FireWater.class).fullyClear();
			});
		}
		h.placeHero(origin);
		h.world("没有能走的安全方向", () -> {
			for (int i : PathFinder.NEIGHBOURS8) Level.set(origin + 2 * i, Terrain.CHASM);
			Buff.affect(Dungeon.hero, Burning.class).reignite(Dungeon.hero);
			new AquaBrew().shatter(origin);
			h.check(Dungeon.hero.buff(Burning.class) == null, "无路可退时仍在原地灭火");
		});
		advance(h, 1);
		h.check(h.heroPos() == origin, "没有安全方向不强推入深渊");
		// 水爆有时不会给第二圈已有的水格重新铺水，旁边的火云仍可能漫回。
		int landing = origin + 2 * dir;
		for (int seed : new int[]{1, 2}) {
			h.placeHero(origin);
			h.world("旧水面是唯一退路", () -> {
				Dungeon.level.blobs.get(DragonBreath.class).fullyClear();
				Dungeon.level.blobs.get(FireWater.class).fullyClear();
				Level.set(origin, Terrain.EMPTY);
				Level.set(origin + dir, Terrain.EMPTY);
				Level.set(landing, Terrain.WATER);
				Level.set(landing + dir, Terrain.EMPTY);
				GameScene.add(Blob.seed(landing + dir, 100, DragonBreath.class));
				GameScene.add(Blob.seed(origin, 100, DragonBreath.class));
				DragonBreath.ignite(Dungeon.hero, 5);
				Random.pushGenerator(seed);
				try {
					new AquaBrew().shatter(origin);
				} finally {
					Random.popGenerator();
				}
			});
			advance(h, 1);
			h.frames(20);
			h.check(h.get(() -> Dungeon.hero.pos == landing && Dungeon.level.water[landing] && !pool(landing)
					&& Blob.volumeAt(landing, DragonBreath.class) == 0 && Dungeon.hero.buff(Burning.class) == null),
					"同一口龙息不回灌水爆选中的旧水面 " + seed);
		}
	}
}
