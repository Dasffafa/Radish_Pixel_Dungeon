package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Tornado;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class RegionalGrass implements Scenario {
	@Override public String describe() {
		return "木灵经过时保留草，其他角色踩草仍使木灵成长，根系落地不重复触发";
	}

	private void spiritMovement(H h) {
		int walk = Arena.c(12, 10), pull = Arena.c(12, 9), push = Arena.c(11, 9);
		WoodSpirit spirit = h.spawn(new WoodSpirit(), walk + 1);
		h.world("木灵走上高草，再被龙卷风吸走", () -> {
			spirit.HP = 60;
			spirit.state = spirit.PASSIVE;
			Level.set(walk, Terrain.HIGH_GRASS);
			spirit.move(walk);
			spirit.sprite.place(walk);
			h.check(spirit.pos == walk && Dungeon.level.map[walk] == Terrain.HIGH_GRASS
					&& spirit.HP == 60 && spirit.baseStats()[0].equals("4-12"),
					"木灵经过后保留高草，生命 " + spirit.HP + "，攻击 " + spirit.baseStats()[0]);
			Level.set(pull, Terrain.HIGH_GRASS);
			GameScene.add(Blob.seed(pull, 1, Tornado.class));
		});
		h.rest(1);
		h.world("击退落在另一丛高草", () -> {
			h.require(spirit.pos == pull, "龙卷风已把木灵拖到高草上");
			h.check(Dungeon.level.map[pull] == Terrain.HIGH_GRASS, "被风拖动不践踏");
			Level.set(push, Terrain.HIGH_GRASS);
			WandOfBlastWave.throwChar(spirit, new Ballistica(pull, push, Ballistica.PROJECTILE),
					1, false, false, Dungeon.hero);
		});
		h.rest(1);
		h.world("物品落地与角色占格分开判定", () -> {
			h.require(spirit.pos == push, "击退已落地");
			h.check(Dungeon.level.map[push] == Terrain.HIGH_GRASS && spirit.HP == 60
					&& spirit.baseStats()[0].equals("4-12"), "击退落地也不踩草或成长");
			Level.set(push, Terrain.HIGH_GRASS);
			spirit.HP = 60;
		});
		h.throwAt(h.give(new Food()), push);
		Rat rat = Arena.dummy(h, pull - Arena.W);
		h.world("投掷物和其他生物仍能压倒高草", () -> {
			h.check(spirit.pos == push && Dungeon.level.heaps.get(push) != null
					&& Dungeon.level.map[push] == Terrain.GRASS && spirit.HP == 70, "物品落在木灵脚下仍触发一次成长");
			Level.set(pull, Terrain.HIGH_GRASS);
			rat.move(pull);
			h.check(Dungeon.level.map[pull] == Terrain.GRASS && spirit.HP == 80, "其他怪物踩草仍触发一次成长");
		});
		int step = push + Arena.W;
		h.setTerrain(step, Terrain.HIGH_GRASS);
		h.walkTo(step);
		h.check(h.get(() -> Dungeon.level.map[step] == Terrain.FURROWED_GRASS && spirit.HP == 90),
				"女猎手踩出枯草，木灵仍成长一次");
		int trap = push - Arena.W;
		h.placeTrap(new GrippingTrap(), trap);
		h.world("只跳过踩草，陷阱和植株照常触发", () -> {
			spirit.move(trap);
			h.check(spirit.buff(Cripple.class) != null, "木灵仍触发可见陷阱");
			Level.set(trap - 1, Terrain.FURROWED_GRASS);
			spirit.move(trap - 1);
			h.check(Dungeon.level.map[trap - 1] == Terrain.FURROWED_GRASS, "木灵也保留原有枯草");
			Dungeon.level.plant(new Stormvine.Seed(), trap - 2);
			Level.set(trap - 2, Terrain.HIGH_GRASS);
			spirit.move(trap - 2);
			h.check(spirit.buff(Vertigo.class) != null, "草丛里的风暴藤仍生效");
			h.check(Dungeon.level.map[trap - 2] == Terrain.HIGH_GRASS, "触发植物仍保留高草");
		});
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		spiritMovement(h);
		WoodSpirit tree = h.spawn(new WoodSpirit(), Arena.c(9, 10));
		h.world("让竹头木屑掉落魔法根系", () -> {
			Dungeon.hero.talents.get(0).put(Talent.UNDERESTIMATED, 1);
			int pos = Dungeon.hero.pos;
			Random.pushGenerator(932);
			try {
				for (int i = 1; i <= 100; i++) {
					tree.HP = 60;
					Level.set(pos, Terrain.HIGH_GRASS);
					HighGrass.trample(Dungeon.level, pos);
					Talent.MagicRootDropped root = Dungeon.hero.buff(Talent.MagicRootDropped.class);
					if (root == null || root.count() == 0) continue;
					h.require(Dungeon.level.heaps.get(pos) != null && Dungeon.level.map[pos] == Terrain.FURROWED_GRASS,
							"掉落与女猎手留草均生效");
					h.check(root.count() == 1, "同格掉落不再触发竹头木屑");
					h.check(tree.HP == 70 && tree.baseStats()[0].equals((4+i) + "-" + (12+i)),
							"第 " + i + " 次踩踏仅成长一次，生命 " + tree.HP + "，攻击 " + tree.baseStats()[0]);
					return;
				}
				h.require(false, "固定种子应当出现魔法根系");
			} finally {
				Random.popGenerator();
			}
		});
	}
}
