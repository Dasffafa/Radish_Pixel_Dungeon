package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.SmallWoodenCross;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultMirrorRector implements Scenario {
	public String describe() { return "羽翼之戒的信仰、餐前祈祷和跨章节临时生命"; }

	private static float faith() { return Dungeon.hero.buff(Belief.class).credibility; }
	private static boolean cross() { return Dungeon.hero.belongings.getItem(SmallWoodenCross.class) != null; }

	private static int vitae() {
		VitaeBuff buff = Dungeon.hero.buff(VitaeBuff.class);
		return buff == null ? 0 : buff.getVitae();
	}

	private static float kill(H h) {
		int next = h.get(() -> {
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = Dungeon.hero.pos + n;
				if (Dungeon.level.passable[c] && Actor.findChar(c) == null) return c;
			}
			throw new AssertionError("英雄旁没有空位");
		});
		Rat rat = Arena.dummy(h, next);
		float before = h.get(ImpVaultMirrorRector::faith);
		h.world("击败同样的普通老鼠", () -> {
			rat.maxLvl = 30;
			rat.EXP = 1;
			rat.die(Dungeon.hero);
		});
		h.frames(5);
		return h.get(ImpVaultMirrorRector::faith) - before;
	}

	public void run(H h) {
		h.newGame(HeroClasses.RECTOR, "VAULT");
		h.check(h.get(ImpVaultMirrorRector::cross), "入库前有羽翼之戒");
		h.world("点一级餐前祈祷", () -> Dungeon.hero.talents.get(0).put(Talent.PRAYER_BEFORE_MEALS, 1));
		ImpVault.enterFromMain(h, 17);
		h.check(!h.get(ImpVaultMirrorRector::cross), "进库后羽翼之戒被封存");
		float first = kill(h);
		h.check(first == 0f, "无戒普通击杀信仰增量 " + first);
		float before = h.get(ImpVaultMirrorRector::faith);
		h.useAndWait(h.give(new Food()), Food.AC_EAT);
		float gain = h.get(ImpVaultMirrorRector::faith) - before;
		h.check(gain == 1f, "不带戒指餐前祈祷进食信仰增量 " + gain);
		ImpVaultMirror.claim(h);
		h.saveAndReload();
		h.check(h.get(ImpVaultMirrorRector::cross), "黑镜领取羽翼之戒后读档");
		float second = kill(h);
		h.check(second > 0f, "同层持戒普通击杀信仰增量 " + second);
		int prior = h.get(ImpVaultMirrorRector::vitae);
		h.world("结算宝库首领", () -> {
			Statistics.RectorGetHP = true;
			GameScene.bossSlain();
			h.check(Statistics.RectorGetHP, "宝库首领不重置主线章节奖励");
		});
		h.rest(1);
		int after = h.get(ImpVaultMirrorRector::vitae);
		h.check(h.get(() -> !Dungeon.smwcLevel()) && after == prior, "宝库第1层不发新章节临时生命 " + prior + " → " + after);
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.check(h.get(() -> cross() && Dungeon.hero.belongings.getItem(SmallWoodenCross.class).quantity() == 1),
				"返程只有主线原戒指");
		h.gotoLevel(20, CityBossLevel.class);
		h.world("结算主线首领", GameScene::bossSlain);
		h.check(h.get(() -> !Statistics.RectorGetHP), "主线首领如常重置奖励");
		int old = h.get(ImpVaultMirrorRector::vitae);
		h.gotoLevel(21, HallsLevel.class);
		h.rest(2);
		h.check(h.get(() -> Dungeon.smwcLevel() && Statistics.RectorGetHP && vitae() == old + 6),
				"主线第21层只发一次六点临时生命");
	}
}
