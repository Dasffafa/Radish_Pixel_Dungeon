package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Healing;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WardenSungrass implements Scenario {
	public String describe() { return "守望者踩阳春草能带走治疗，伤痛难愈只缩减总量"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		h.world("检查两种治疗在挑战内外的剩余总量", () -> {
			Hero hero = Dungeon.hero;
			hero.HT = 103;
			hero.HP = 1;
			Sungrass grass = new Sungrass();
			grass.pos = hero.pos;
			for (boolean warden : new boolean[]{false, true}) {
				hero.subClass = warden ? HeroSubClasses.WARDEN : HeroSubClasses.NONE;
				for (boolean challenge : new boolean[]{false, true}) {
					Buff.detach(hero, Healing.class);
					Buff.detach(hero, Sungrass.Health.class);
					Dungeon.challenges = challenge ? Challenges.DAMAGE_NO : 0;
					grass.activate(hero);
					int expected = challenge ? 20 : 103;
					Healing mobile = hero.buff(Healing.class);
					Sungrass.Health rooted = hero.buff(Sungrass.Health.class);
					h.check(warden ? mobile != null && rooted == null : mobile == null && rooted != null,
							"守望者 " + warden + "，伤痛难愈 " + challenge + "，治疗类型正确");
					int amount = mobile != null ? Reflect.get(mobile, "healingLeft") : Reflect.get(rooted, "level");
					h.check(amount == expected, "剩余治疗量 " + expected);
				}
			}
		});
		h.walkTo(Arena.c(11, 10));
		h.saveAndReload();
		h.world("离开植株并重新读档", () -> {
			Hero hero = Dungeon.hero;
			Healing healing = hero.buff(Healing.class);
			h.check(healing != null && hero.buff(Sungrass.Health.class) == null, "随身治疗还在");
			if (healing != null) {
				int left = Reflect.get(healing, "healingLeft");
				int hp = hero.HP;
				h.check(left > 0 && left < 20, "行走时已结算部分治疗");
				healing.act();
				h.check(hero.HP == hp+1 && Reflect.<Integer>get(healing, "healingLeft") == left-1,
						"每次消耗和实际回复均为 1");
			}
		});
		h.frames(28);
		h.screenshot("mobile-healing");
	}
}
