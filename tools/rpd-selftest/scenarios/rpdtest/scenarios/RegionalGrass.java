package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class RegionalGrass implements Scenario {
	@Override public String describe() {
		return "女猎手踩高草掉落魔法根系时，同格的二次触发不能让木灵成长两次";
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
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
					h.check(tree.HP == 70 && tree.baseStats()[0].equals((7+i) + "-" + (17+i)),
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
