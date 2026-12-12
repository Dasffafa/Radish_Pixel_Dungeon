package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerServants implements Scenario {
	@Override
	public String describe() {
		return "忠诚仆从真实上下楼，大批友军找空位、首次进入、读档与旧层去重";
	}

	private static int emptyCell() {
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (Dungeon.level.passable[cell] && !Dungeon.level.avoid[cell] && !Dungeon.level.secret[cell]
					&& cell != Dungeon.level.entrance() && cell != Dungeon.level.exit()
					&& Actor.findChar(cell) == null) return cell;
		}
		return -1;
	}

	private static int count() {
		int n = 0;
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof Rat && mob.buff(ScrollOfSirensSong.Enthralled.class) != null) n++;
		}
		return n;
	}

	private static boolean separate() {
		HashSet<Integer> cells = new HashSet<>();
		cells.add(Dungeon.hero.pos);
		for (Mob mob : Dungeon.level.mobs) {
			if (mob.alignment == Char.Alignment.ALLY && (!cells.add(mob.pos) || !Dungeon.level.passable[mob.pos])) return false;
		}
		return true;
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
		h.world("设置骇客满级忠诚仆从", () -> {
			Hero hero = Dungeon.hero;
			hero.HP = hero.HT = 500;
			hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			hero.talents.get(3).put(Talent.LOYAL_SERVANTS, 4);
		});
		for (int i = 0; i < 10; i++) {
			Rat rat = h.spawn(new Rat(), h.get(EngineerServants::emptyCell));
			h.world("沉沦并留在上一层远处", () -> {
				Buff.affect(rat, ScrollOfSirensSong.Enthralled.class);
				rat.state = rat.PASSIVE;
			});
		}
		h.checkFatal(h.get(() -> Dungeon.depth == 1 && count() == 10), "一层有十名沉沦随从");
		stairs(h, true);
		h.checkFatal(h.get(() -> Dungeon.depth == 2), "通过正常楼梯到达二层");
		h.check(h.get(() -> count() == 10 && separate()), "全员到达，十名随从与英雄互不重叠");
		h.saveAndReload();
		h.check(h.get(() -> count() == 10 && separate() && Dungeon.hero.pointsInTalent(Talent.LOYAL_SERVANTS) == 4),
				"读档后随从、位置与天赋保留");
		stairs(h, false);
		h.check(h.get(() -> Dungeon.depth == 1 && count() == 0), "返回已探索的一层不复制或重新携带");
		stairs(h, true);
		h.check(h.get(() -> Dungeon.depth == 2 && count() == 10 && separate()), "再次下楼时只有原来的十名随从");
	}
}
