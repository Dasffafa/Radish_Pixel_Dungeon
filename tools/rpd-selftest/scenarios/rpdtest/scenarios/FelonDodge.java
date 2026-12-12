package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.PathFinder;

import rpdtest.H;
import rpdtest.Scenario;

public class FelonDodge implements Scenario {
	@Override
	public String describe() {
		return "半血重犯预警后不重锁玩家，落地后震源不跟随位移，无可落脚处不在远方产生震波";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		int aimed = h.heroPos();
		FelonRhythm.Boss boss = h.spawn(new FelonRhythm.Boss(), aimed + 5);
		h.world("半血起跳", () -> {
			boss.state = boss.HUNTING;
			boss.HP = boss.HT / 2;
			rpdtest.Reflect.set(boss, "roarCd", 30);
			Dungeon.hero.HT = Dungeon.hero.HP = 300;
		});
		h.rest(1);
		h.tap(aimed - 1);
		h.check(h.get(() -> Dungeon.hero.pos == aimed - 1 && Dungeon.hero.HP == 300 && boss.pos == aimed
				&& (int) rpdtest.Reflect.get(boss, "quakeRing") == 1), "玩家走开后大跳砸向原格，没有追踪或提前震伤");
		h.placeHero(aimed - 5);
		int hp = h.get(() -> boss.HP);
		h.world("将重犯移入第一圈", () -> {
			boss.move(aimed + 1, false);
			boss.sprite.place(boss.pos);
		});
		h.rest(1);
		h.check(h.get(() -> boss.HP == hp && boss.buff(Cripple.class) == null
				&& (int) rpdtest.Reflect.get(boss, "markedCell") == aimed), "重犯不会被自己的震波伤害，震源保持在起跳后的落点");
		h.rest(2);
		h.world("允许再次发动大跳", () -> rpdtest.Reflect.set(boss, "skillCd", 0));
		h.rest(1);
		int from = h.get(() -> boss.pos);
		h.checkFatal(h.get(() -> (int) rpdtest.Reflect.get(boss, "markedCell") == Dungeon.hero.pos),
				"再次标记了玩家所在格");
		h.world("占用目标且封闭周围八格", () -> {
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(Dungeon.hero.pos + offset, Terrain.WALL);
		});
		h.rest(1);
		h.check(h.get(() -> boss.pos == from && (int) rpdtest.Reflect.get(boss, "quakeRing") == 0
				&& (int) rpdtest.Reflect.get(boss, "markedCell") == -1), "无法落在目标附近时取消后续地裂波");
	}
}
