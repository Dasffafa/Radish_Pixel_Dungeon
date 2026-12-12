package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Guard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LegendaryFelon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Prisoner;
import com.watabou.utils.PathFinder;

import java.lang.reflect.Method;

import rpdtest.H;
import rpdtest.Scenario;

public class FelonGuard implements Scenario {
	// 排除低伤害被守卫护甲完全挡下的情况。
	public static class FixedFelon extends LegendaryFelon {
		@Override public int damageRoll() { return 12; }
	}

	@Override
	public String describe() {
		return "传奇重犯落地与地裂波能伤害敌对的监狱守卫，不误伤同阵营囚犯";
	}

	private void resolve(LegendaryFelon boss, String name, int arg) {
		try {
			Method method = LegendaryFelon.class.getDeclaredMethod(name, int.class);
			method.setAccessible(true);
			method.invoke(boss, arg);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		int center = h.heroPos() + 3;
		LegendaryFelon boss = h.spawn(new FixedFelon(), center + 3);
		Guard direct = h.spawn(new Guard(), center);
		h.check(h.get(() -> boss.alignment == direct.alignment), "两个单位均为敌方阵营");
		h.world("大跳命中守卫", () -> resolve(boss, "impact", center));
		h.check(h.get(() -> direct.HP < direct.HT && direct.pos != boss.pos), "落地伤害且不重叠");
		int[] empty = h.get(() -> java.util.Arrays.stream(PathFinder.NEIGHBOURS8)
				.map(i -> boss.pos + i).filter(c -> Actor.findChar(c) == null && Dungeon.level.passable[c]).limit(2).toArray());
		Guard nearby = h.spawn(new Guard(), empty[0]);
		Prisoner prisoner = h.spawn(new Prisoner(), empty[1]);
		h.world("第一圈地裂波", () -> resolve(boss, "doQuake", 1));
		h.check(h.get(() -> nearby.HP < nearby.HT && nearby.buff(Cripple.class) != null), "地裂波伤害与残废");
		h.check(h.get(() -> prisoner.HP == prisoner.HT && prisoner.buff(Cripple.class) == null), "普通囚犯不受影响");
	}
}
