package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Badges.Badge;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBadge;

import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonBadge implements Scenario {
	public String describe() { return "七核与八核击杀的成就边界，独立于原有的躲避挑战"; }

	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, null);
		h.setHeroHP(1000, 1000);
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("击碎一核后击败巨龙", () -> {
			h.require(Dungeon.customSeedText.isEmpty() && Dungeon.challenges == 0, "普通无种子局");
			CaveDragon dragon = find(CaveDragon.class);
			h.require(dragon.cores() == 8 && !Badges.isUnlocked(Badge.DRAGON_CORES), "初始八核不发徽章");
			DragonLimits.breakCore(find(DragonCore.class));
			h.require(dragon.cores() == 7, "击杀前只剩七核");
			Statistics.qualifiedForBossChallengeBadge = true;
			dragon.HP = 1;
			hit(dragon, 1);
			h.check(Badges.isUnlocked(Badge.BOSS_CHALLENGE_3) && !Badges.isUnlocked(Badge.DRAGON_CORES)
					&& !Badges.filterReplacedBadges(false).contains(Badge.DRAGON_CORES), "七核只获原躲避挑战，不追溯开场核数");
			Badges.disown(Badge.BOSS_CHALLENGE_3);
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.saveAndReload();
		h.world("八核时击败巨龙", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			h.require(dragon.cores() == 8 && !Badges.isUnlocked(Badge.DRAGON_CORES), "读档仍有八核且未解锁");
			hit(dragon, 1);
			h.require(Dungeon.level.locked, "先唤醒并封门，再模拟躲避挑战失败");
			Statistics.qualifiedForBossChallengeBadge = false;
			dragon.HP = 1;
			hit(dragon, 1);
			h.check(!Badges.isUnlocked(Badge.BOSS_CHALLENGE_3) && Badges.isUnlocked(Badge.DRAGON_CORES)
					&& Badges.filterReplacedBadges(false).contains(Badge.DRAGON_CORES), "八核获新成就，不要求躲避挑战");
			h.check(Dungeon.level.mobs.stream().noneMatch(m -> m instanceof DragonCore || m instanceof CaveDragon),
					"结算仍然清场");
		});
		h.frames(60);
		h.saveAndReload();
		h.world("成就详情", () -> {
			h.check(Badges.filterReplacedBadges(false).contains(Badge.DRAGON_CORES), "读档保留成就");
			GameScene.show(new WndBadge(Badge.DRAGON_CORES, true));
		});
		h.frames(6);
		h.screenshot("eight-cores");
		h.closeWindows();
	}
}
