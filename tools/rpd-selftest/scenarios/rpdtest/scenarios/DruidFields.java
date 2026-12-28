package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid.ThunderField;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.noosa.Image;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.HashSet;
import java.util.List;

import static rpdtest.scenarios.Arena.c;

public class DruidFields implements Scenario {
	public String describe() { return "火风暴分束、遇墙、残火和雷云落点、存读、单目标与消散"; }

	private static Image cloud() {
		return Reflect.get(Dungeon.hero.buff(ThunderField.class), "cloud");
	}

	private void paths(H h) {
		int start = c(5, 10), aim = c(9, 10);
		List<Integer> cells = Druid.firestormCells(start, aim);
		h.check(!cells.contains(start) && cells.size() == new HashSet<>(cells).size(), "不烧起点和重复格");
		for (int x = 6; x <= 17; x++) h.check(cells.contains(c(x, 10)), "主束经过横坐标 " + x);
		h.check(!cells.contains(c(18, 10)), "最远十二格");
		h.check(cells.contains(c(10, 8)) && cells.contains(c(10, 12))
				&& cells.contains(c(11, 7)) && cells.contains(c(11, 13))
				&& !cells.contains(c(10, 9)) && !cells.contains(c(10, 11)), "首段两侧均为 45 度");
		List<Integer> diagonal = Druid.firestormCells(c(5, 5), c(8, 8));
		h.check(diagonal.contains(c(11, 8)) && diagonal.contains(c(8, 11))
				&& diagonal.contains(c(17, 17)), "斜向主束分出横纵两束");
		Level.set(c(7, 10), Terrain.WALL);
		h.check(Druid.firestormCells(start, aim).equals(java.util.Collections.singletonList(c(6, 10))), "遇墙即止");
		Level.set(c(7, 10), Terrain.EMPTY);
		Level.set(c(6, 10), Terrain.WALL);
		Level.set(c(5, 11), Terrain.WALL);
		h.check(Druid.firestormCells(start, c(7, 12)).isEmpty(), "不从两墙夹角穿过");
		Level.set(c(6, 10), Terrain.EMPTY);
		Level.set(c(5, 11), Terrain.EMPTY);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		Rat enemy = Arena.dummy(h, c(16, 10));
		Rat ally = Arena.dummy(h, c(11, 10));
		h.world("检查火束，点燃敌人", () -> {
			paths(h);
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.lvl = 24;
			Druid.gainEnergy(hero, 99);
			ally.alignment = Char.Alignment.ALLY;
			h.require(Druid.castFirestorm(hero, c(13, 10)), "施放成功");
			h.check(enemy.HP == 464 && enemy.buff(Burning.class) != null, "仅受一次初始伤害并点燃");
			h.check(hero.buff(Druid.DruidEnergy.class).energy == 25, "分叉不重复扣能量");
		});
		h.rest(1);
		h.check(h.get(() -> Blob.volumeAt(c(11, 10), Druid.FirestormFire.class) == 2
				&& ally.buff(Burning.class) == null && ally.HP == 500), "施法回合后残火两轮且友军安全");
		h.screenshot("fork");
		h.saveAndReload();
		h.check(h.get(() -> Blob.volumeAt(c(11, 10), Druid.FirestormFire.class) == 2), "重载保留残火");
		h.rest(2);
		h.check(h.get(() -> Blob.volumeAt(c(11, 10), Druid.FirestormFire.class) == 0), "残火按时熄灭");
		int place = c(10, 7);
		h.world("移动雷云", () -> {
			Hero hero = Dungeon.hero;
			Druid.gainEnergy(hero, 99);
			h.require(Druid.castThundercloud(hero, c(7, 10)), "第一次召云");
			Image old = cloud();
			h.require(Druid.castThundercloud(hero, place), "第二次召云");
			h.check(!old.alive && cloud() != old && cloud().visible, "新落点替换旧云");
			h.check(hero.buff(ThunderField.class).turns == 10, "持续十回合");
			Dungeon.level.heroFOV[place] = false;
			cloud().update();
			h.check(!cloud().visible, "云层不暴露视野外位置");
			Dungeon.level.heroFOV[place] = true;
		});
		h.saveAndReload();
		h.frames(6);
		h.require(h.get(() -> cloud() != null && cloud().visible), "重载生成可见雷云");
		h.screenshot("cloud");
		Rat target = Arena.dummy(h, place);
		h.rest(1);
		h.check(h.get(() -> target.HP == 460), "单目标受到一次雷击");
		h.screenshot("bolt");
		h.world("移走目标", () -> target.destroy());
		h.rest(9);
		h.check(h.get(() -> Dungeon.hero.buff(ThunderField.class) == null), "十回合后场地及动作同步结束");
	}
}
