package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Andromeda;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Shelter;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SecondaryArmorWaiting implements Scenario {
	public String describe() { return "庇护的等待护盾和仙女座的围攻预警"; }

	private float remaining(H h) {
		return h.get(() -> Math.max(0, Reflect.<Float>get(Dungeon.hero, "andromedaReadyAt")
				- (Statistics.duration + Actor.now())));
	}

	public void run(H h) {
		Arena.start(h);
		h.world("穿上庇护", () -> {
			Dungeon.hero.STR = 30;
			Dungeon.hero.belongings.secondaryArmor = new Shelter();
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.shielding() == 3), "庇护等待获得护盾");
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.shielding() == 3), "重复等待不叠加");
		h.world("穿上仙女座", () -> Dungeon.hero.belongings.secondaryArmor = new Andromeda());
		Arena.dummy(h, Arena.c(13, 10));
		Arena.dummy(h, Arena.c(14, 11));
		h.rest(1);
		h.check(remaining(h) == 0, "两敌不预警");
		Arena.dummy(h, Arena.c(14, 9));
		h.rest(1);
		h.check(remaining(h) == 30, "从两敌变三敌触发预警");
		h.rest(4);
		h.check(remaining(h) == 26, "等待四回合扣四回合冷却");
		h.saveAndReload();
		h.check(remaining(h) == 26, "读档不重置冷却");
		h.rest(26);
		h.saveAndReload();
		h.check(remaining(h) == 0, "冷却结束后读档不对同一批敌人重复预警");
		Mob third = h.get(() -> Dungeon.level.mobs.iterator().next());
		h.world("一个敌人变为中立", () -> third.alignment = Char.Alignment.NEUTRAL);
		h.rest(1);
		h.world("恢复敌对", () -> third.alignment = Char.Alignment.ENEMY);
		h.rest(1);
		h.check(remaining(h) == 30, "再次达到三敌时恢复预警");
	}
}
