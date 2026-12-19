package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.SummoningBeacon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBeaconTravel implements Scenario {

	@Override
	public String describe() {
		return "折跃信标与忠诚仆从跨层同行、存读档及原处增援";
	}

	private static int site() {
		Level level = Dungeon.level;
		int w = level.width();
		for (int pos = 2 * w + 2; pos < level.length() - 2 * w; pos++) {
			if (pos % w < 2 || pos % w > w - 4 || level.map[pos] != Terrain.EMPTY) continue;
			if (level.distance(pos, level.entrance()) <= 2 || level.distance(pos, level.exit()) <= 2) continue;
			boolean clear = true;
			for (int offset : PathFinder.NEIGHBOURS9) {
				int cell = pos + offset;
				if (Actor.findChar(cell) != null || level.traps.get(cell) != null
						|| Actor.findChar(cell + 1) != null || level.traps.get(cell + 1) != null) clear = false;
			}
			if (clear) return pos;
		}
		throw new AssertionError("没有可用的信标位置");
	}

	private static Mob ally() {
		for (Mob mob : Dungeon.level.mobs) if (mob.alignment == Char.Alignment.ALLY) return mob;
		return null;
	}

	private static void stairs(H h, boolean down) {
		int stair = h.get(() -> down ? Dungeon.level.exit() : Dungeon.level.entrance());
		h.placeHero(stair);
		h.tap(stair);
		h.waitReady();
		h.closeWindows();
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.ENGINEER, "servant-travel");
		Hero hero = h.get(() -> Dungeon.hero);
		int origin = h.get(EngineerBeaconTravel::site);
		h.placeHero(origin);
		h.world("首层设置一个小型机械位置", () -> {
			hero.HP = hero.HT = 500;
			hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(origin + offset, Terrain.WALL);
			// 机械抵达前还有三个回合，封住窄道另一侧，避免巡逻怪占据唯一落点。
			for (int dy = -1; dy <= 1; dy++) Level.set(origin + 2 + dy * Dungeon.level.width(), Terrain.WALL);
			Level.set(origin + 1, Terrain.EMPTY);
		});
		KingsCrown crown = h.give(new KingsCrown());
		h.input("选择信标", () -> crown.upgradeArmor(hero, hero.belongings.armor, new SummoningBeacon()));
		h.waitReady();
		ClassArmor armor = h.get(() -> (ClassArmor) hero.belongings.armor);
		h.world("设置天网大军与忠诚仆从", () -> {
			hero.talents.get(3).put(Talent.LOYAL_SERVANTS, 4);
			hero.talents.get(3).put(Talent.SKYNET, 3);
			armor.charge = 100;
		});
		h.useAndWait(armor, armor.defaultAction());
		h.rest(2);
		h.checkFatal(h.get(() -> Dungeon.level.mobs.stream().filter(m -> m.alignment == Char.Alignment.ALLY).count() == 1
				&& ally().pos == origin + 1 && !Char.hasProp(ally(), Char.Property.LARGE)), "首批仅一台小型机械");
		stairs(h, true);
		h.checkFatal(h.get(() -> Dungeon.depth == 2 && ally() != null), "首批机械正常跟随进入二层");
		h.saveAndReload();
		h.world("异层机械阵亡", () -> ally().die(Dungeon.hero));
		h.rest(2);
		h.check(h.get(() -> ally() == null && Dungeon.hero.buff(SummoningBeacon.Beacon.class) != null),
				"上一层的信标不在新层补召或消失");
		stairs(h, false);
		h.rest(1);
		h.check(h.get(() -> Dungeon.depth == 1 && ally() != null && Dungeon.level.distance(ally().pos, origin) <= 1
				&& Dungeon.hero.buff(SummoningBeacon.Beacon.class) == null), "返回首层后在原处增援且信标消散");
	}
}
