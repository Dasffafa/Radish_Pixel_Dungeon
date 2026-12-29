package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing.KingDamager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Ghoul;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Set;

import static rpdtest.scenarios.KingRituals.*;
import static rpdtest.scenarios.RegionBossSupport.*;

// TIMEOUT-SECONDS: 120
public class KingWaves implements Scenario {
	public String describe() { return "普通与绝命矮人王的尸鬼断链、两次变身、闪晶资格、完整破盾波次与终局清场"; }

	private static int phase() { return Reflect.get(king(), "phase"); }

	private static ArrayList<Mob> marked() {
		ArrayList<Mob> list = new ArrayList<>();
		for (Mob mob : Dungeon.level.mobs) if (mob.buff(KingDamager.class) != null) list.add(mob);
		return list;
	}

	private static void clearExtras() {
		for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
			if (mob instanceof KingAltars.Vessel && mob.buff(KingDamager.class) == null) mob.banish();
		}
	}

	private static void ready() {
		king().state = king().HUNTING;
		king().timeToNow();
		Reflect.set(fire(), "cooldown", 0);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "KINGWAVES");
		h.setHeroHP(5000, 5000);
		fight(h, false);
		fight(h, true);
	}

	private static void fight(H h, boolean challenge) {
		int shield = challenge ? 450 : 300;
		int minions = challenge ? 18 : 12;
		int firstWave = challenge ? 2 : 1;
		h.world("设置绝命头目 " + challenge, () -> {
			if (challenge) Dungeon.challenges |= Challenges.STRONGER_BOSSES;
			else Dungeon.challenges &= ~Challenges.STRONGER_BOSSES;
		});
		enter(h);
		advance(h, 1);
		h.world("尸鬼在祭坛上跪地", () -> {
			h.require(fire() != null && king().HT == shield, "初始生命及祭坛");
			DwarfKing.DKGhoul fallen = new DwarfKing.DKGhoul();
			DwarfKing.DKGhoul host = new DwarfKing.DKGhoul();
			put(fallen, free(true));
			put(host, free(true));
			fallen.HP = 0;
			fallen.die(Dungeon.hero);
			h.check(host.buff(Ghoul.GhoulLifeLink.class) != null && !fallen.isActive() && fallen.isAlive()
					&& value("pendingBones") == 0 && value("sacrifices") == 0, "倒地不能算献祭");
		});
		h.saveAndReload();
		h.world("断链是真死，转阶段清场不计入", () -> {
			int kills = Statistics.enemiesSlain;
			find(DwarfKing.DKGhoul.class).banish();
			h.check(value("pendingBones") == 1 && value("sacrifices") == 1
					&& Statistics.enemiesSlain == kills + 1, "断链只判定一次，放逐不结算");
			put(new DwarfKing.DKMonk(), free(true));
			int before = value("turns");
			hit(king(), 5000);
			h.check(phase() == 2 && king().shielding() == shield && value("turns") == before
					&& value("pendingBones") == 1 && value("sacrifices") == 1, "进入二阶段保留原祭坛与余数");
			king().state = king().PASSIVE;
		});

		// 正常调度原有召唤，挑一名爪牙在存读档两侧分别经历脱骨和受肉。
		for (int i = 0; i < 6 && h.get(() -> marked().isEmpty()); i++) {
			advance(h, 1);
			h.world("移走额外骷髅", KingWaves::clearExtras);
		}
		h.require(h.get(() -> marked().size() == firstWave), "第一批召唤全部入场");
		int cell = h.get(() -> free(true));
		h.world("让第一名爪牙站上祭坛", () -> {
			ArrayList<Mob> wave = marked();
			moveMob(wave.remove(0), cell);
			for (Mob mob : wave) moveMob(mob, free(false));
			ready();
		});
		advance(h, 1);
		h.check(h.get(() -> value("warning") == 1 && king().shielding() == shield), "二阶段脱骨预警不扣盾");
		h.saveAndReload();
		advance(h, 1);
		h.world("骨架继承爪牙的破盾标记", () -> {
			h.checkFatal(Actor.findChar(cell) instanceof KingAltars.Bones, "原地变成骷髅");
			Mob bone = (Mob) Actor.findChar(cell);
			h.check(bone.buff(KingDamager.class) != null && marked().size() == firstWave
					&& king().shielding() == shield && value("sacrifices") == 2 && value("pendingBones") == 0,
					"变身贡献一份祭品，标记不增不减");
			hold(bone);
			for (int i = 0; i < 3; i++) put(new Skeleton(), free(false));
			ready();
		});
		advance(h, 1);
		h.check(h.get(() -> value("warning") == 2), "二阶段受肉预警");
		h.world("固定受肉的三个目标之一为带王盾联结的骷髅", () -> {
			int id = Actor.findChar(cell).id();
			int[] selected = Reflect.get(fire(), "fleshTargets");
			if (java.util.Arrays.stream(selected).noneMatch(v -> v == id)) selected[0] = id;
		});
		advance(h, 1);
		h.saveAndReload();
		h.world("受肉后击杀一次并重复移除旧标记", () -> {
			Mob body = (Mob) Actor.findChar(cell);
			h.checkFatal(body instanceof KingAltars.Vessel && !(body instanceof Skeleton), "骷髅变成矮人士兵");
			KingDamager mark = body.buff(KingDamager.class);
			Set<Integer> claims = Reflect.get(fire(), "crystalClaims");
			h.checkFatal(king().shielding() == shield && mark != null && marked().size() == firstWave
					&& claims.size() == 1 && claims.contains(body.id()), "二次变身及重载仍只有一份资格");
			int kills = Statistics.enemiesSlain;
			int drops = Dungeon.LimitedDrops.FLASH_CRYSTAL_DWARF.count;
			body.die(Dungeon.hero);
			mark.detach();
			int rolled = Dungeon.LimitedDrops.FLASH_CRYSTAL_DWARF.count - drops;
			h.check(king().shielding() == shield - 25 && Statistics.enemiesSlain == kills + 1 && claims.isEmpty()
					&& rolled >= 0 && rolled <= 1 && value("pendingBones") == 1 && value("sacrifices") == 3,
					"死亡扣25点盾，判定一份掉落，召唤和献祭只计一次");
			clearExtras();
			king().state = king().PASSIVE;
		});

		int[] settled = {1};
		for (int i = 0; i < 50 && h.get(() -> phase() == 2); i++) {
			h.world("让本批爪牙真正死亡", () -> {
				clearExtras();
				for (Mob mob : marked()) {
					mob.die(Chasm.class);
					settled[0]++;
				}
				h.check(king().shielding() == shield - 25 * settled[0], "累计结算爪牙 " + settled[0]);
			});
			if (h.get(() -> phase() == 2)) advance(h, 1);
		}
		h.world("最后一名爪牙死亡后进入终局", () -> {
			h.checkFatal(phase() == 3 && settled[0] == minions && king().HP == (challenge ? 100 : 50)
					&& BossHealthBar.isBleeding(king()), "共结算 " + settled[0] + "/" + minions + " 名爪牙，破盾且恢复行动");
			ready();
			put(new Gnoll(), free(true));
		});
		advance(h, 1);
		h.check(h.get(() -> value("warning") == 1), "三阶段仍会蓄力脱骨");
		h.saveAndReload();
		h.world("延迟伤害、强制处决与重复死亡回调", () -> {
			DwarfKing boss = king();
			int hp = boss.HP, crowns = items(KingsCrown.class), score = Statistics.bossScores[3];
			hit(boss, 15);
			h.check(boss.HP == hp && boss.buff(Viscosity.DeferedDamage.class) != null, "保留三阶段延迟伤害");
			boss.forcedExecute(Dungeon.hero);
			boss.die(null);
			h.check(items(KingsCrown.class) == crowns + 1 && Statistics.bossScores[3] == score + 4000
					&& !Dungeon.level.locked && fire() == null && count(KingAltars.Vessel.class) == 0,
					"只结算一顶王冠和一次分数，熄灭祭坛并撤走造物");
		});
		h.frames(10);
		h.closeWindows();
	}
}
