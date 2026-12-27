package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfAquaticRejuvenation.AquaHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class HealingTimers implements Scenario {
	public String describe() { return "阳春草、水灵、魔法睡眠、女儿红和露珠在禁疗前后的治疗时机"; }

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		h.setHeroHP(50, 100);
		h.setTerrain(hero.pos, Terrain.WATER);
		Waterskin flask = hero.belongings.getItem(Waterskin.class);
		h.world("留在原地，按治疗储量与固定持续时间分别结算", () -> {
			Buff.detach(hero, Regeneration.class);
			HealingBlocked.block(hero, 12);
			AquaHealing aqua = Buff.affect(hero, AquaHealing.class);
			aqua.set(10);
			aqua.act();
			int left = Reflect.get(aqua, "left");
			h.check(hero.HP == 50 && left == 10, "踏水时禁疗，不消耗水灵的储量");
			hero.HP = 50;
			Sungrass.Health grass = Buff.affect(hero, Sungrass.Health.class);
			grass.boost(10);
			grass.act();
			grass.act();
			h.check(hero.HP == 50 && "10".equals(grass.iconTextDisplay()), "站在草上不消耗储量");
			hero.HP = 50;
			int before = hero.paralysed;
			MagicalSleep sleep = Buff.affect(hero, MagicalSleep.class);
			sleep.act();
			h.check(hero.HP == 50 && hero.paralysed == before + 1, "魔法睡眠不提前解除也不回血");
			hero.HP = 50;
			Buff.detach(hero, HealingBlocked.class);
			sleep.act();
			h.check(hero.HP == 51, "睡眠解除禁疗后正常回复");
			sleep.detach();
			h.check(hero.paralysed == before, "唤醒后不遗留瘫痪");
			aqua.act();
			left = Reflect.get(aqua, "left");
			h.check(hero.HP == 53 && left == 8, "水灵恢复两点，只扣两点");
			aqua.detach();
			grass.act();
			h.check(hero.HP == 53 && "10".equals(grass.iconTextDisplay()), "阳春草从原进度接续");
			hero.HP = 50;
			// 当前进度的下一次结算本可回复一点，离开原格后必须立即结束。
			Reflect.set(grass, "partialHeal", 0.9f);
			Reflect.set(grass, "pos", hero.pos + 1);
			grass.act();
			h.check(hero.buff(Sungrass.Health.class) == null && hero.HP == 50, "离开阳春草不能再多结算一次");
			HealingBlocked.block(hero, 8);
			hero.HP = 50;
			new DaughterWine().apply(hero);
			h.check(hero.HP == 50 && hero.buff(AdrenalineSurge.class).boost() == 2, "女儿红只提供力量");
			hero.HP = 50;
			flask.empty();
		});
		h.input("禁疗时收集露珠", () -> new Dewdrop().doPickUp(hero, hero.pos));
		h.waitReady();
		h.check(hero.HP == 50 && "1/20".equals(flask.status()), "水袋未满时仍可收集");
		h.world("结束禁疗", () -> Buff.detach(hero, HealingBlocked.class));
		float start = h.now();
		h.use(flask, "DRINK");
		h.waitReady();
		h.check(hero.HP == 55 && "0/20".equals(flask.status()) && h.now()-start == 1, "解禁后正常饮用，一滴、五点、一回合");
	}
}
