package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonClouds implements Scenario {
	public String describe() { return "吐息扇面、六核强化、点燃及水爆、暴风骤雨与净化"; }
	private static CaveDragon dragon() { return find(CaveDragon.class); }
	private static int gas(int cell) { return Blob.volumeAt(cell, DragonBreath.class); }

	private static void checkAmount(H h, int amount) {
		DragonPowers.prime(h,"BREATH",0);
		h.world("检查原始总量 " + amount, () -> {
			Reflect.call(dragon(), "breathe", new Class[0]);
			Blob breath = Dungeon.level.blobs.get(DragonBreath.class);
			h.check(breath.volume == amount && Arrays.stream(breath.cur).sum() == amount,
					"扩散前火云总量 " + breath.volume);
			breath.fullyClear();
			Buff.detach(Dungeon.hero, Burning.class);
			Reflect.call(dragon(), "interruptSkill", new Class[0]);
		});
	}

	private static int ignitions() {
		int total = 0;
		Random.pushGenerator(404);
		try {
			for (int i = 0; i < 24; i++) {
				dragon().attackProc(Dungeon.hero, 10);
				if (Dungeon.hero.buff(Burning.class) != null) total++;
				Buff.detach(Dungeon.hero, Burning.class);
			}
		} finally {
			Random.popGenerator();
		}
		return total;
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "BREATH");
		h.setHeroHP(1000,1000);
		h.give(new Pickaxe());
		h.gotoLevel(18,DragonBossLevel.class);
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		int dir = c % w >= 9 ? -1 : 1;
		int lo = dir < 0 ? -7 : -3, hi = dir > 0 ? 7 : 3;
		h.fillTerrain(c%w+lo,c/w-5,c%w+hi,c/w+5,Terrain.EMPTY);
		int target = c+dir*4;
		move(h,target);
		h.world("唤醒巨龙", () -> {
			hit(dragon(), 1);
			while (dragon().cores() > 6) find(DragonCore.class).banish();
			Reflect.call(dragon(), "interruptSkill", new Class[0]);
		});
		checkAmount(h,750);
		h.world("六核强化近战", () -> {
			int burns = ignitions();
			h.check(burns > 0 && burns < 24, "六核时部分近战能点燃 " + burns);
			find(DragonCore.class).banish();
			h.check(ignitions() == 0, "五核近战不点燃");
		});
		checkAmount(h,500);
		h.setTerrain(target-w,Terrain.WALL);
		h.setTerrain(target+w,Terrain.WATER);
		DragonPowers.prime(h,"BREATH",0);
		h.check(h.get(() -> {
			int[] area = Reflect.get(dragon(), "area");
			return Arrays.stream(area).allMatch(cell -> (cell%w-c%w)*dir > 0 && cell != target-w)
					&& Arrays.stream(area).anyMatch(cell -> cell == target)
					&& Arrays.stream(area).anyMatch(cell -> cell == c+2*dir);
		}), "预警在前方，避开墙壁且覆盖瞄准点与近处");
		h.screenshot("breath-warning");
		advance(h,2);
		h.check(h.get(() -> gas(target) == 0 && pending(dragon()).equals("BREATH")), "两回合后还可避让");
		h.saveAndReload();
		advance(h,1);
		h.check(h.get(() -> gas(target) > 0 && gas(target+w) == 0 && Dungeon.hero.buff(Burning.class) != null),
				"第三回合在干地引燃目标，水格不着火");
		h.screenshot("breath-fire");
		h.world("踩入龙息与净化", () -> {
			Buff.detach(Dungeon.hero, Burning.class);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(Dungeon.hero.buff(Burning.class) != null, "触地也会点燃");
			new PotionOfPurity().shatter(target);
			h.check(gas(target) == 0 && gas(target-dir) == 0, "净化药剂清除火云");
			Buff.detach(Dungeon.hero, Burning.class);
			Buff.prolong(dragon(), CaveDragon.Stunned.class, 10f);
			GameScene.add(Blob.seed(target, 500, DragonBreath.class));
		});
		h.throwAt(h.give(new AquaBrew()), target);
		h.check(h.get(() -> Dungeon.level.water[target] && gas(target) == 0), "实际投掷水爆魔药覆盖火云");
		int wet = c-dir*2;
		h.world("暴风骤雨覆盖", () -> {
			GameScene.add(Blob.seed(wet, 500, DragonBreath.class));
			GameScene.add(Blob.seed(wet, 500, StormCloud.class));
		});
		advance(h, 2);
		h.check(h.get(() -> Dungeon.level.water[wet] && gas(wet) == 0 && gas(target) == 0), "暴风骤雨灭火，不从相邻格渗回");
		h.screenshot("breath-water");
	}
}
