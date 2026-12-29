package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.TestArenaLevel;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfExperience;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.branches.FloorLayout;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import rpdtest.H;
import rpdtest.Scenario;

public class DruidReserve implements Scenario {
	public String describe() {
		return "德鲁伊上楼和返程的能量上限、踩草、普通击杀、转化与药剂";
	}

	private void amount(H h, float expected, String label) {
		float actual = Druid.energy(Dungeon.hero);
		h.check(Math.abs(expected - actual) < 0.001f, label + " 能量 " + actual + "，应为 " + expected);
	}

	private void capacity(H h, int depth) {
		Hero hero = Dungeon.hero;
		float limit = Druid.maxEnergy(hero);
		h.check(limit == hero.lvl + depth + 10 && limit == hero.buff(Druid.DruidEnergy.class).max(),
				"显示和实际可存上限 " + limit + "，应为 " + (hero.lvl + depth + 10));
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("转职", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.DRUID;
			Talent.initSubclassTalents(hero);
			hero.lvl = 20;
		});
		h.gotoLevel(23, null);
		h.world("扩层主线第23层", () -> {
			h.require(Statistics.deepestFloor == 23 && Dungeon.floorScalingDepth() == 19, "最深层及原进度 " + Statistics.deepestFloor + "/" + Dungeon.floorScalingDepth());
			Druid.gainEnergy(Dungeon.hero, 48.5f);
			amount(h, 48.5f, "下行");
			capacity(h, 19);
		});
		h.gotoLevel(3, TestArenaLevel.class);
		h.input("上楼打开法术书", () -> Dungeon.hero.buff(Druid.DruidEnergy.class).doAction());
		h.frames(6);
		h.screenshot("upstairs");
		h.closeWindows();
		h.world("回浅层踩草", () -> {
			Hero hero = Dungeon.hero;
			capacity(h, 19);
			amount(h, 48.5f, "上楼");
			Level.set(hero.pos, Terrain.HIGH_GRASS);
			HighGrass.trample(Dungeon.level, hero.pos);
			amount(h, 49, "踩草不损失已攒的能量");
		});
		h.saveAndReload();
		h.world("读档", () -> {
			amount(h, 49, "读档");
			capacity(h, 19);
			Druid.spendEnergy(Dungeon.hero, Druid.energy(Dungeon.hero));
		});
		Mimic mimic = new Mimic();
		mimic.setLevel(3);
		h.spawn(mimic, Arena.c(15, 10));
		Rat normal = Arena.dummy(h, Arena.c(12, 10));
		Rat returned = Arena.dummy(h, Arena.c(13, 10));
		Rat converted = Arena.dummy(h, Arena.c(14, 10));
		h.world("按击败事件获得能量", () -> {
			Hero hero = Dungeon.hero;
			normal.die(hero);
			amount(h, 1.3f, "平时击败低等级敌人");
			float before = Druid.energy(hero);
			new PotionOfExperience().apply(hero);
			amount(h, before, "经验药剂不算击败敌人");
			Statistics.deepestFloor = Dungeon.layout.last;
			Buff.affect(hero, AscensionChallenge.class);
			capacity(h, 26);
			before = Druid.energy(hero);
			returned.die(hero);
			amount(h, before + 3.5f, "返程击杀");
			before = Druid.energy(hero);
			AllyBuff.affectAndLoot(converted, hero, Corruption.class);
			amount(h, before + 3.5f, "转化敌人计一次");
			before = Druid.energy(hero);
			converted.die(hero);
			amount(h, before, "友军死亡不再重复计入");
			int kills = Statistics.enemiesSlain;
			AllyBuff.affectAndLoot(mimic, hero, Enthralled.class);
			h.require(mimic.buff(Enthralled.class) != null && Statistics.enemiesSlain == kills + 1, "首次转化中立宝箱怪计一次");
			amount(h, before + 3.5f, "收服宝箱怪");
			Corruption.corruptionHeal(mimic);
			AllyBuff.affectAndLoot(mimic, hero, Corruption.class);
			h.require(mimic.buff(Corruption.class) != null, "已收服的宝箱怪改为腐化");
			h.check(Statistics.enemiesSlain == kills + 1, "收服后再腐化不重复计算击杀");
			amount(h, before + 3.5f, "收服后再腐化不重复回能");
			Dungeon.layout = FloorLayout.CLASSIC;
			Statistics.deepestFloor = 26;
			capacity(h, 26);
		});
	}
}
