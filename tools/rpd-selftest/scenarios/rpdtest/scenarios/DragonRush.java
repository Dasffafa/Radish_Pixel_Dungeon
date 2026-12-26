package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic;
import com.shatteredpixel.shatteredpixeldungeon.effects.DungeonMusic.Theme;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonRush implements Scenario {
	public String describe() { return "巨龙苏醒与转阶段只追击一次，阻挡、束缚与连续石雨限制"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONRSH");
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.check(h.get(() -> DungeonMusic.current() == Theme.CAVES), "巨龙沉睡时播放洞穴探索曲");
		int c = h.get(() -> dragon().pos);
		int w = h.get(() -> Dungeon.level.width());
		h.fillTerrain(c % w-6, c / w-6, c % w+6, c / w+6, Terrain.EMPTY);
		h.world("拆核后远程唤醒", () -> {
			while (dragon().cores() > 0) find(DragonCore.class).banish();
		});
		move(h, c+5);
		h.input("远程攻击", () -> {
			hit(dragon(), 5);
			Dungeon.hero.spendAndNext(1f);
		});
		h.waitReady();
		advance(h, 2);
		h.check(h.get(() -> dragon().pos == c && marks() == 0 && pending(dragon()).equals("null")), "苏醒当回合不立刻前扑");
		h.check(h.get(() -> DungeonMusic.current() == Theme.DRAGON), "巨龙苏醒后改用战斗曲");
		h.saveAndReload();
		h.check(h.get(() -> DungeonMusic.current() == Theme.DRAGON), "读档恢复巨龙战斗曲");
		advance(h, 1);
		h.check(h.get(() -> dragon().pos == c+4 && Dungeon.hero.HP == 1000 && pending(dragon()).equals("null")),
				"读档后扑到相邻格，未免费攻击");
		move(h, c);
		advance(h, 1);
		h.check(h.get(() -> dragon().pos != c+1 && dragon().pos != c && Dungeon.hero.HP == 1000), "后撤时不会连续扑击");

		DragonPowers.prime(h, "METEORS", 0);
		h.world("蓄力中破防", () -> {
			Reflect.call(dragon(), "alertCore", new Class[]{Char.class, int.class}, Dungeon.hero, c);
			h.check((int)Reflect.get(dragon(), "coreAlert") == -1, "陨石蓄力中打龙核不追加下一轮石雨");
			hit(dragon(), 55);
			h.check(dragon().buff(CaveDragon.Stunned.class) != null && pending(dragon()).equals("null"), "保留阶段麻痹并取消陨石雨");
		});
		int stand = h.get(() -> dragon().pos);
		move(h, stand-4);
		advance(h, 3);
		h.check(h.get(() -> dragon().pos == stand && marks() == 0), "麻痹期间不能追击");
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> dragon().pos == stand-3 && Dungeon.hero.HP == 1000), "脱离麻痹后追击，不额外结算伤害");
		h.world("打断、读档、追击后下一次选择", () -> {
			CaveDragon d = dragon();
			h.check((boolean)Reflect.get(d, "lastRain"), "保留上次石雨记录");
			Buff.detach(d, CaveDragon.Recovery.class);
			Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
			h.check(pending(d).equals("THROW") || pending(d).equals("BREATH"), "不连续蓄力两次易伤石雨");
			Reflect.call(d, "interruptSkill", new Class[0]);
		});
		int start = h.get(() -> dragon().pos);
		move(h, start+4);
		h.setTerrain(start+2, Terrain.WALL);
		h.world("隔墙重新追击", () -> checkBlocked(h, start, "不能穿墙"));
		h.setTerrain(start+2, Terrain.EMPTY);
		h.world("束缚与失力", () -> {
			dragon().rooted = true;
			checkBlocked(h, start, "束缚期间不能前扑");
			dragon().rooted = false;
			Buff.prolong(dragon(), CaveDragon.Drained.class, 5f);
			checkBlocked(h, start, "失力期间不能前扑");
		});
	}

	private static void checkBlocked(H h, int cell, String message) {
		CaveDragon d = dragon();
		Reflect.set(d, "pursue", true);
		Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
		h.check(d.pos == cell, message);
		Reflect.call(d, "interruptSkill", new Class[0]);
	}
}
