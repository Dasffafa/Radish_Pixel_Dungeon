package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBear;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidBoar;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidWolf;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDruidSkills;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class AnimalCosts implements Scenario {
	public String describe() { return "动物伙伴按共存种类扣费，狼群、满额替换、读档和无处召唤"; }

	private long count(Class<? extends Mob> type) {
		return Dungeon.level.mobs.stream().filter(m -> type.isInstance(m) && m.isAlive()).count();
	}

	private void roster(H h, int boars, int wolves, int bears) {
		h.check(count(DruidBoar.class) == boars && count(DruidWolf.class) == wolves
				&& count(DruidBear.class) == bears, "场上野猪、狼、熊分别为 " + boars + "、" + wolves + "、" + bears);
	}

	private void price(H h, int index, int cost) {
		Druid.DruidEnergy pool = h.get(() -> Dungeon.hero.buff(Druid.DruidEnergy.class));
		h.input("打开法术书", pool::doAction);
		WndDruidSkills book = h.findWindow(WndDruidSkills.class);
		h.require(book != null, "动物召唤页已打开");
		h.check(h.get(() -> {
			String desc = Reflect.call(book, "descOf", new Class<?>[]{int.class}, index);
			return desc.contains(Messages.get(book, "cost", cost));
		}), "第 " + index + " 项能量消耗显示为 " + cost);
		h.closeWindows();
	}

	private void points(int n) {
		Dungeon.hero.talents.get(2).put(Talent.ANIMAL_COMPANION, n);
	}

	private void cast(H h, int index, int cost) {
		Hero hero = Dungeon.hero;
		Druid.gainEnergy(hero, 50);
		float before = Druid.energy(hero);
		boolean ok = index == 0 ? Druid.summonBoar(hero)
				: index == 1 ? Druid.summonWolves(hero) : Druid.summonBear(hero);
		h.check(ok && Druid.energy(hero) == before - cost, "第 " + index + " 项实扣 " + cost + "，实测 "
				+ (before - Druid.energy(hero)));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("一级天赋下更换动物", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.lvl = 20;
			points(1);
			cast(h, 2, 20);
			cast(h, 0, 12);
			roster(h, 1, 0, 0);
			points(2);
			cast(h, 0, 12);
			cast(h, 1, 18);
			roster(h, 1, 3, 0);
			cast(h, 2, 20);
			roster(h, 0, 0, 1);
			points(3);
			cast(h, 1, 18);
			roster(h, 0, 3, 1);
			int left = 3;
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m instanceof DruidWolf && left-- > 1) m.die(null);
			}
			roster(h, 0, 1, 1);
		});
		price(h, 0, 16);
		price(h, 1, 18);
		h.saveAndReload();
		price(h, 0, 16);
		h.world("读档不重复收费，缺能量时保留旧伙伴", () -> {
			roster(h, 0, 1, 1);
			Hero hero = Dungeon.hero;
			hero.buff(Druid.DruidEnergy.class).energy = 15;
			h.check(!Druid.summonBoar(hero) && Druid.energy(hero) == 15, "差一点时不扣能量");
			roster(h, 0, 1, 1);
			cast(h, 0, 16);
			cast(h, 1, 20);
			cast(h, 2, 24);
			roster(h, 1, 3, 1);
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) m.banish();
			Druid.gainEnergy(hero, 50);
		});
		price(h, 0, 12);
		for (int x = 8; x <= 12; x++) {
			for (int y = 8; y <= 12; y++) {
				if (x != 10 || y != 10) h.setTerrain(Arena.c(x, y), Terrain.WALL);
			}
		}
		h.world("周围两圈没有空地", () -> {
			float before = Druid.energy(Dungeon.hero);
			h.check(!Druid.summonWolves(Dungeon.hero) && Druid.energy(Dungeon.hero) == before, "没有空地不扣能量");
		});
		h.setTerrain(Arena.c(12, 10), Terrain.EMPTY);
		h.world("隔墙只有一个空位", () -> {
			float before = Druid.energy(Dungeon.hero);
			h.check(!Druid.summonWolves(Dungeon.hero) && Druid.energy(Dungeon.hero) == before,
					"狼群不会落到隔壁房间，未扣能量");
			h.check(!Druid.summonOakSage(Dungeon.hero) && Druid.energy(Dungeon.hero) == before,
					"植物同样不能穿墙");
		});
		h.setTerrain(Arena.c(11, 10), Terrain.DOOR);
		h.world("关门的房间", () -> h.check(!Druid.summonBear(Dungeon.hero), "不能隔着关上的门召唤"));
		h.setTerrain(Arena.c(11, 10), Terrain.EMPTY);
		Rat blocker = Arena.dummy(h, Arena.c(11, 10));
		h.world("通路被其他单位占据", () -> {
			cast(h, 1, 16);
			roster(h, 0, 1, 0);
			for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (m instanceof DruidWolf) {
					h.check(m.pos == Arena.c(12, 10), "第二圈仍可隔着角色落地");
					m.banish();
				}
			}
			blocker.banish();
		});
		h.setTerrain(Arena.c(12, 10), Terrain.WALL);
		h.world("只够一只狼", () -> {
			cast(h, 1, 16);
			roster(h, 0, 1, 0);
			cast(h, 1, 16);
			roster(h, 0, 1, 0);
		});
		price(h, 0, 14);
	}
}
