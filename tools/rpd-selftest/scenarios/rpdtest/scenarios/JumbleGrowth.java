package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.JumbleTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Scenario;

public class JumbleGrowth implements Scenario {
	@Override
	public String describe() {
		return "杂散获得和失去强壮肉体时同步最大生命，读档后不残留";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.JUMBLE, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		h.world("设置十级并补满生命", () -> {
			hero.lvl = 10;
			hero.updateHT(true);
			hero.HP = hero.HT;
		});
		int base = h.get(() -> hero.HT);
		h.world("抽取强壮肉体、点出二级并再次变身", () -> {
			Random.pushGenerator(259);
			try {
				for (int i = 0; i < 200 && !hero.talents.get(1).containsKey(Talent.STRONG_BODY); i++) {
					JumbleTalents.metamorph(hero);
				}
				h.checkFatal(hero.talents.get(1).containsKey(Talent.STRONG_BODY), "二阶天赋确实抽到强壮肉体");
				hero.upgradeTalent(Talent.STRONG_BODY);
				hero.upgradeTalent(Talent.STRONG_BODY);
				h.check(hero.HT == base + 9 && hero.HP == hero.HT, "十级时点满天赋立即多九点生命");
				for (int i = 0; i < 20 && hero.hasTalent(Talent.STRONG_BODY); i++) {
					JumbleTalents.metamorph(hero);
				}
			} finally {
				Random.popGenerator();
			}
		});
		h.checkFatal(h.get(() -> !hero.hasTalent(Talent.STRONG_BODY)), "变身后失去强壮肉体");
		h.note(h.get(() -> "基础生命上限 " + base + "，失去天赋后 " + hero.HP + "/" + hero.HT));
		h.check(h.get(() -> hero.HT == base && hero.HP == base), "失去天赋后上限和当前生命同步回落");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.HT == base && Dungeon.hero.HP == base), "保存读档不保留旧天赋加成");
	}
}
