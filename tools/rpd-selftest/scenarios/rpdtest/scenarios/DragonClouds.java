package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Brimstone;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfPurity;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;

import java.util.Arrays;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonClouds implements Scenario {
	public static class Probe extends Rat {
		int hits;
		@Override public void damage(DamageInfo info) {
			if (++hits == 1 && HP == 1) HP = 0;
		}
	}

	public String describe() { return "吐息扇面、六核强化、点燃及水爆、暴风骤雨与净化"; }
	private static CaveDragon dragon() { return find(CaveDragon.class); }
	private static int gas(int cell) { return Blob.volumeAt(cell, DragonBreath.class); }
	private static boolean pool(int cell) { return Blob.volumeAt(cell, DragonBreath.FireWater.class) > 0; }

	private static void checkAmount(H h, int amount) {
		DragonPowers.prime(h,"BREATH",0);
		h.world("检查原始总量 " + amount, () -> {
			Reflect.call(dragon(), "breathe", new Class[0]);
			Blob breath = Dungeon.level.blobs.get(DragonBreath.class);
			h.check(breath.volume == amount && Arrays.stream(breath.cur).sum() == amount,
					"扩散前火云总量 " + breath.volume);
			breath.fullyClear();
			Dungeon.level.blobs.get(DragonBreath.FireWater.class).fullyClear();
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
		DragonPowers.prime(h,"BREATH",0);
		h.world("模拟旧版刚开始的三回合吐息", () -> Reflect.set(dragon(), "windup", 3));
		h.saveAndReload();
		h.check(h.get(() -> pending(dragon()).equals("BREATH") && (int)Reflect.get(dragon(), "windup") == 3),
				"旧存档正在蓄力的吐息保留原剩余时间");
		h.setTerrain(target-w,Terrain.WALL);
		h.setTerrain(target+w,Terrain.WATER);
		int trapped = c + 2 * dir;
		h.placeTrap(new GrippingTrap(), trapped);
		DragonPowers.prime(h,"BREATH",0);
		h.check(h.get(() -> {
			int[] area = Reflect.get(dragon(), "area");
			return Arrays.stream(area).allMatch(cell -> (cell%w-c%w)*dir > 0 && cell != target-w)
					&& Arrays.stream(area).anyMatch(cell -> cell == target)
					&& Arrays.stream(area).anyMatch(cell -> cell == target+w)
					&& Arrays.stream(area).anyMatch(cell -> cell == trapped);
		}), "预警避开墙壁，包含落点、水面和陷阱");
		h.screenshot("breath-warning");
		advance(h,1);
		h.check(h.get(() -> gas(target) == 0 && pending(dragon()).equals("BREATH")
				&& (int)Reflect.get(dragon(), "windup") == 1), "第一回合后还可避让");
		h.saveAndReload();
		advance(h,1);
		h.check(h.get(() -> gas(target) > 0 && pool(target) && pool(target+w)
				&& !Dungeon.level.water[target+w] && Dungeon.hero.buff(Burning.class) != null),
				"第二回合引燃目标并用火焰水覆盖原水面");
		h.check(h.get(() -> pool(trapped) && Dungeon.level.traps.get(trapped) == null
				&& Dungeon.level.passable[trapped] && !Dungeon.level.avoid[trapped]
				&& !pool(target-w) && Dungeon.level.map[target-w] == Terrain.WALL),
				"冲掉陷阱并恢复通行，不覆盖墙壁");
		h.screenshot("breath-fire");
		h.world("龙息和岩浆的直接伤害", () -> {
			DragonBreath cloud = (DragonBreath) Dungeon.level.blobs.get(DragonBreath.class);
			Probe probe = new Probe();
			probe.pos = target;
			probe.HP = 1;
			cloud.hit(probe);
			h.check(probe.hits == 1, "第一击致死后不再重复伤害");
			Armor old = Dungeon.hero.belongings.armor;
			Dungeon.hero.belongings.armor = new ClothArmor().inscribe(new Brimstone());
			Buff.detach(Dungeon.hero, Burning.class);
			int hp = Dungeon.hero.HP;
			cloud.hit(Dungeon.hero);
			h.check(Dungeon.hero.HP <= hp - 2 && Dungeon.hero.buff(Burning.class) == null, "狱火挡点燃，不挡两次直伤");
			hp = Dungeon.hero.HP;
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(Dungeon.hero.HP == hp, "喷吐当刻不再叠加岩浆");
			Buff.detach(Dungeon.hero, DragonBreath.LavaCooldown.class);
			Dungeon.level.occupyCell(Dungeon.hero);
			int after = Dungeon.hero.HP;
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(after < hp && Dungeon.hero.HP == after, "岩浆点燃失败只结算一跳");
			Dungeon.hero.belongings.armor = old;
			Buff.detach(Dungeon.hero, DragonBreath.LavaCooldown.class);
			Buff.affect(Dungeon.hero, FireImbue.class).ensureDuration(10f);
			Dungeon.hero.damage(DamageInfo.fire(15, cloud));
			cloud.hit(Dungeon.hero);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(Dungeon.hero.HP == after && Dungeon.hero.buff(Burning.class) == null, "火焰之力同时免疫火伤、龙息和岩浆");
			Buff.detach(Dungeon.hero, FireImbue.class);
		});
		h.world("踩入龙息与净化", () -> {
			Buff.detach(Dungeon.hero, Burning.class);
			Dungeon.level.occupyCell(Dungeon.hero);
			h.check(Dungeon.hero.buff(Burning.class) != null, "触地也会点燃");
			new PotionOfPurity().shatter(target);
			h.check(gas(target) == 0 && gas(target-dir) == 0 && !pool(target) && !pool(trapped)
					&& Dungeon.level.water[target+w] && Dungeon.level.map[trapped] == Terrain.EMPTY
					&& Dungeon.level.traps.get(trapped) == null, "净化清除火云与火焰水，原水面恢复，陷阱不重生");
			Buff.detach(Dungeon.hero, Burning.class);
			Buff.prolong(dragon(), CaveDragon.Stunned.class, 10f);
			GameScene.add(Blob.seed(target, 500, DragonBreath.class));
		});
		h.throwAt(h.give(new AquaBrew()), target);
		h.check(h.get(() -> Dungeon.level.water[target] && gas(target) == 0 && !pool(target)), "实际投掷水爆魔药覆盖火云和火焰水");
		h.check(h.get(() -> Dungeon.level.water[Dungeon.hero.pos] && gas(Dungeon.hero.pos) == 0
				&& !pool(Dungeon.hero.pos) && Dungeon.hero.buff(Burning.class) == null),
				"原地水爆后英雄落到已灭火的格子，不能被推回龙息");
		int wet = c-dir*2;
		h.world("暴风骤雨覆盖", () -> {
			GameScene.add(Blob.seed(wet, 500, DragonBreath.class));
			GameScene.add(Blob.seed(wet, 500, StormCloud.class));
		});
		advance(h, 2);
		h.check(h.get(() -> Dungeon.level.water[wet] && gas(wet) == 0 && gas(target) == 0
				&& !pool(wet) && !pool(target)), "暴风骤雨灭火，不从相邻格渗回");
		h.screenshot("breath-water");

		// 同层再喷一次。巨龙与上一口火云的行动时刻错开半回合，英雄只走一步。
		h.gotoLevel(18, DragonBossLevel.class);
		int center = h.get(() -> dragon().pos);
		int width = h.get(() -> Dungeon.level.width());
		h.fillTerrain(center%width-6, center/width-5, center%width+6, center/width+5, Terrain.EMPTY);
		move(h, center+4);
		h.world("让上一口火云彻底散去", () -> {
			while (dragon().cores() > 0) find(DragonCore.class).banish();
			hit(dragon(), 1);
			Reflect.call(dragon(), "interruptSkill", new Class[0]);
			GameScene.add(Blob.seed(center, 1, DragonBreath.class));
			Dungeon.level.blobs.get(DragonBreath.class).fullyClear();
			Dungeon.level.blobs.get(DragonBreath.FireWater.class).fullyClear();
		});
		DragonPowers.prime(h, "BREATH", 0);
		h.world("释放时旧火云还剩半回合就会行动", () -> {
			Reflect.set(dragon(), "windup", 1);
			dragon().time = Actor.now() + 0.25f;
			Dungeon.level.blobs.get(DragonBreath.class).time = Actor.now() + 0.75f;
		});
		int[] warned = h.get(() -> Reflect.get(dragon(), "area"));
		advance(h, 1);
		h.world("第一回合逐格检查预警边界", () -> {
			int covered = 0;
			for (int cell = 0; cell < Dungeon.level.length(); cell++) {
				if (gas(cell) > 0 || pool(cell)) covered++;
			}
			h.check(covered == warned.length && Arrays.stream(warned).allMatch(cell -> gas(cell) > 0 && pool(cell)),
					"没有额外点燃未预告的格子，预警 " + warned.length + "，实际 " + covered);
		});
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> Arrays.stream(Dungeon.level.blobs.get(DragonBreath.class).cur)
				.filter(n -> n > 0).count() > warned.length), "读档后下一回合正常向外扩散");
	}
}
