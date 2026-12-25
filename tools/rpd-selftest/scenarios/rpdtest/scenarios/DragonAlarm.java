package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;
import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonAlarm implements Scenario {
	public String describe() { return "隔墙击碎龙核，读档后保留苏醒与原地落石预警"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "COREALARM");
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int origin = h.heroPos();
		h.world("远程击碎龙核", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			h.require(!Dungeon.level.heroFOV[dragon.pos] && dragon.isDormant(), "隔墙沉睡");
			hit(find(DragonCore.class), 200);
			h.check(dragon.cores() == 7 && Dungeon.level.locked && pending(dragon).equals("AWAKEN"), "一击摧毁也会苏醒封门");
		});
		h.saveAndReload();
		advance(h, 1);
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("AWAKEN")), "保留两回合苏醒预警");
		advance(h, 1);
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("ROCKS") && marks() > 0), "隔墙反击有落石预警 " + h.get(() -> pending(find(CaveDragon.class)) + " / " + marks()));
		h.screenshot("core-rocks");
		move(h, origin+1);
		h.check(h.get(() -> (int) Reflect.get(find(CaveDragon.class), "aim") == origin), "落石不跟随玩家");
	}
}
