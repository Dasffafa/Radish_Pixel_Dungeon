package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Badges.Badge;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.BigSnake_Zikk;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.WardenBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GnollKingBossLevel;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.find;

public class BossBadges implements Scenario {
	public String describe() {
		return "大蛇、典狱长、双王、巨龙和矿机的区域徽章、职业进度和首领得分";
	}

	private void check(H h, String boss, Badge badge) {
		h.check(Badges.isUnlocked(badge), boss + " 获得 " + badge.name());
	}

	private void resetCaves() {
		Badges.disown(Badge.BOSS_SLAIN_3);
		Badges.disown(Badge.BOSS_SLAIN_3_GLADIATOR);
		Badges.disown(Badge.UNLOCK_RECTOR);
	}

	private void caves(H h, String boss, int score) {
		check(h, boss, Badge.BOSS_SLAIN_3);
		check(h, boss, Badge.BOSS_SLAIN_3_GLADIATOR);
		check(h, boss, Badge.UNLOCK_RECTOR);
		h.check(Statistics.bossScores[2] == score + 3000, boss + " 结算一次洞穴得分");
	}

	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, null);
		h.setHeroHP(300, 300);
		h.world("无种子普通局", () -> {
			h.require(Dungeon.customSeedText.isEmpty() && Dungeon.challenges == 0, "满足全局徽章条件");
			for (Badge badge : new Badge[]{Badge.BOSS_SLAIN_1, Badge.BOSS_SLAIN_1_WARRIOR, Badge.BOSS_SLAIN_2}) {
				h.require(!Badges.isUnlocked(badge), "全新档案 " + badge);
			}
		});
		h.gotoLevel(6, SewerBossLevel.Serpent.class);
		h.world("击败大蛇", () -> {
			Dungeon.level.seal();
			find(BigSnake_Zikk.class).die(Dungeon.hero);
			check(h, "大蛇", Badge.BOSS_SLAIN_1);
			check(h, "大蛇", Badge.BOSS_SLAIN_1_WARRIOR);
			h.check(Statistics.bossScores[0] == 1000, "大蛇得分");
			h.check(!Badges.isUnlocked(Badge.BOSS_CHALLENGE_1), "不赠送其他首领专属挑战");
		});
		h.gotoLevel(12, WardenBossLevel.class);
		WardenLab.startFight(h);
		h.world("击败典狱长", () -> {
			h.check(!Badges.isUnlocked(Badge.BOSS_SLAIN_2), "入场不发徽章");
			WardenLab.warden().die(Dungeon.hero);
			check(h, "典狱长", Badge.BOSS_SLAIN_2);
			h.check(!Badges.isUnlocked(Badge.BOSS_CHALLENGE_2), "不赠送天狗挑战");
			h.check(Statistics.bossScores[1] == 2000, "典狱长得分 " + Statistics.bossScores[1]);
		});
		h.saveAndReload();
		h.world("读档保留监狱结算", () -> {
			h.check(Badges.filterReplacedBadges(false).contains(Badge.BOSS_SLAIN_2), "本局监狱徽章");
			h.check(Statistics.bossScores[1] == 2000, "读档不重复计分");
			Dungeon.hero.subClass = HeroSubClasses.GLADIATOR;
		});
		h.gotoLevel(18, GnollKingBossLevel.class);
		h.world("双王先后倒下", () -> {
			resetCaves();
			int score = Statistics.bossScores[2];
			Dungeon.level.seal();
			find(GnollKing.class).die(Dungeon.hero);
			h.check(!Badges.isUnlocked(Badge.BOSS_SLAIN_3) && !Badges.isUnlocked(Badge.UNLOCK_RECTOR)
					&& Statistics.bossScores[2] == score, "第一位倒下不结算");
			find(GnollShamanKing.class).die(Dungeon.hero);
			caves(h, "双王", score);
		});
		h.gotoLevel(18, DragonBossLevel.class);
		h.world("击败巨龙", () -> {
			resetCaves();
			int score = Statistics.bossScores[2];
			find(CaveDragon.class).die(Dungeon.hero);
			caves(h, "巨龙", score);
			Dungeon.layout = FloorLayout.CLASSIC;
		});
		h.gotoLevel(15, CavesBossLevel.class);
		h.world("经典矿机", () -> {
			resetCaves();
			int score = Statistics.bossScores[2];
			Dungeon.level.seal();
			DM300 dm = find(DM300.class);
			for (int i = 0; i < dm.totalPylonsToActivate(); i++) {
				dm.supercharge();
				Mob pylon = Dungeon.level.mobs.stream().filter(m -> m instanceof Pylon
						&& m.alignment == Char.Alignment.ENEMY).findFirst().orElseThrow();
				pylon.die(Dungeon.hero);
			}
			dm.die(Dungeon.hero);
			caves(h, "经典矿机", score);
		});
		h.world("万事通沿用八个可选的经典转职", () -> {
			for (Badge badge : new Badge[]{Badge.BOSS_SLAIN_3_BERSERKER, Badge.BOSS_SLAIN_3_BATTLEMAGE,
					Badge.BOSS_SLAIN_3_WARLOCK, Badge.BOSS_SLAIN_3_FREERUNNER, Badge.BOSS_SLAIN_3_ASSASSIN,
					Badge.BOSS_SLAIN_3_SNIPER}) {
				Badges.unlock(badge);
			}
			h.check(Badges.showCompletionProgress(Badge.BOSS_SLAIN_3_ALL_SUBCLASSES).trim().split("\n").length == 8,
					"万事通面板只列出实际计数的八种转职");
			reloadBadges();
			h.check(!Badges.isUnlocked(Badge.BOSS_SLAIN_3_ALL_SUBCLASSES), "旧档仅有七项不补发");
			Badges.unlock(Badge.BOSS_SLAIN_3_WARDEN);
			reloadBadges();
			check(h, "旧档八项齐全", Badge.BOSS_SLAIN_3_ALL_SUBCLASSES);
		});
	}

	private void reloadBadges() {
		Badges.saveGlobal(true);
		Reflect.setStatic(Badges.class, "global", null);
		Badges.loadGlobal();
	}
}
