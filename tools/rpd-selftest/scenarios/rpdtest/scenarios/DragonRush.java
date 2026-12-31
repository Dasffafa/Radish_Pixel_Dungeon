package rpdtest.scenarios;

import java.util.Arrays;
import java.util.stream.IntStream;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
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
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class DragonRush implements Scenario {
	private static boolean warns(int cell) {
		return Reflect.call(dragon(), "tunnelWarning", new Class[]{int.class}, cell);
	}

	public String describe() { return "巨龙凿岩追击、撞墙自伤、途中拦截和转阶段"; }

	private static CaveDragon dragon() { return find(CaveDragon.class); }

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "DRAGONRSH");
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		h.check(h.get(() -> dragon().speed() == 1f), "巨龙无变速效果时移速为一");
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
		h.setTerrain(c+2, Terrain.WALL_DECO);
		h.setTerrain(c+w+2, Terrain.MINE_BOULDER);
		advance(h, 1);
		h.check(h.get(() -> dragon().pos == c+1 && Dungeon.hero.HP == 1000 && pending(dragon()).equals("null")
				&& Dungeon.level.passable[c+2] && Dungeon.level.passable[c+w+2] && items(DarkGold.class) == 1),
				"近距离只走一步，开凿三格宽的通道并留下暗金");
		int[] falling = h.get(() -> Reflect.get(dragon().buff(CaveDragon.StepRocks.class), "rocks"));
		h.check(h.get(() -> {
			boolean[] visible = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(dragon(), visible);
			Dungeon.level.occupyCell(dragon());
			return dragon().buffs(CaveDragon.StepRocks.class).size() == 1 && falling.length == 3
					&& Arrays.stream(falling).distinct().count() == 3 && Arrays.stream(falling).allMatch(cell -> visible[cell]);
		}), "一步仅在巨龙视野内预告三块不同的落石");
		h.saveAndReload();
		h.frames(6);
		h.check(h.get(() -> Arrays.equals(falling, (int[])Reflect.get(dragon().buff(CaveDragon.StepRocks.class), "rocks"))
				&& pending(dragon()).equals("null")), "移动落石读档保留且不占用主动蓄力");
		h.screenshot("step-rocks");
		h.world("暂时阻止巨龙继续行动", () -> Buff.prolong(dragon(), CaveDragon.Stunned.class, 3));
		advance(h, 1);
		h.check(h.get(() -> dragon().buff(CaveDragon.StepRocks.class) == null
				&& Arrays.stream(falling).anyMatch(cell -> Dungeon.level.map[cell] == Terrain.MINE_BOULDER)),
				"下一回合独立落石，巨龙受控也不取消");
		h.world("布置冲刺路径", () -> {
			Buff.detach(dragon(), CaveDragon.Stunned.class);
			float saved = Dungeon.hero.time;
			try {
				Dungeon.hero.time = Actor.now() + 4;
				dragon().move(c-3, false);
				h.check(dragon().buff(CaveDragon.StepRocks.class).cooldown() >= 4,
						"英雄长动作中移动，落石至少等到玩家能再次操作");
			} finally {
				Dungeon.hero.time = saved;
				Buff.detach(dragon(), CaveDragon.StepRocks.class);
			}
			dragon().sprite.place(c-3);
			Buff.detach(dragon(), CaveDragon.Recovery.class);
		});
		h.setTerrain(c-1, Terrain.WALL);
		h.setTerrain(c-1+2*w, Terrain.WALL_DECO);
		h.setTerrain(c-2-w, Terrain.MINE_BOULDER);
		h.setTerrain(c-1+3*w, Terrain.WALL);
		DragonPowers.prime(h,"BURROW",0);
		h.check(h.get(() -> warns(c-2) && warns(c-1) && !warns(c)), "撞墙路径只预警到将被撞开的岩壁");
		h.screenshot("charge-rock");
		h.saveAndReload();
		int hp = h.get(() -> dragon().HP);
		advance(h, 1);
		h.world("冲刺撞停", () -> {
			int lost = hp-dragon().HP;
			h.check(dragon().buff(CaveDragon.StepRocks.class) != null, "突进落地也会预告三石");
			h.check(dragon().pos == c-1 && lost >= 10 && lost <= 20, "停在原岩壁位置并自伤 " + lost);
			h.check(Dungeon.level.passable[c-1+2*w] && Dungeon.level.passable[c-2-w] && !Dungeon.level.passable[c-1+3*w]
					&& items(DarkGold.class) == 2 && Dungeon.level.openSpace[dragon().pos], "只打穿五格见方，矿石掉在地上");
		});
		h.screenshot("charge-crash");
		h.setTerrain(c+1, Terrain.MINE_BOULDER);
		DragonPowers.prime(h, "BURROW", 0);
		h.setTerrain(c+1, Terrain.EMPTY);
		h.check(h.get(() -> warns(c+4) && !warns(c+5)), "挖开岩壁后的预警止于目标前一格");
		advance(h, 1);
		h.check(h.get(() -> dragon().pos == c+4 && Dungeon.hero.HP == 1000), "预警后挖通时抵达目标身边，不额外攻击");
		move(h, c-4);
		DragonPowers.prime(h, "BURROW", 0);
		Arena.dummy(h, c);
		advance(h, 1);
		h.check(h.get(() -> dragon().pos == c+1 && Dungeon.level.findMob(c) != null), "途中有单位加入时停在单位前");
		h.world("控制和冲刺距离", () -> {
			CaveDragon d = dragon();
			Buff.detach(d, CaveDragon.Recovery.class);
			Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
			h.check(!"BURROW".equals(pending(d)), "恰好五格不会冲刺");
			Reflect.call(d, "interruptSkill", new Class[0]);
			Buff.prolong(d, Roots.class, 5f);
			h.check(!(boolean)Reflect.call(d, "getCloser", new Class[]{int.class}, c+3) && d.pos == c+1,
					"束缚时不凿岩移动");
			Buff.detach(d, Roots.class);
		});
		DragonPowers.prime(h, "ROCKS", 0);
		h.world("转阶段打断易伤石雨", () -> {
			CaveDragon d = dragon();
			// 排除先前随机撞墙自伤。75 × 1.33 取整为 100，无核时实扣 75 + 6。
			h.require(d.cores() == 0 && d.HP > 300, "首阶段已拆除全部龙核");
			d.HP = 380;
			hit(d, 75);
			h.require(d.HP == 299 && d.paralysed == 0 && pending(d).equals("PHASE") && (int)Reflect.get(d, "windup") == 2
					&& d.cores() == 0 && d.buff(CaveDragon.Heartbeat.class) == null, "转阶段取代普通石雨，补核前心跳仍然停止");
			h.check((boolean)Reflect.get(d, "lastRain"), "保留上次石雨记录");
		});
		// 避开转阶段的随机落点，防止麻痹跳过下一次选招。
		int safe = h.get(() -> {
			CaveDragon d = dragon();
			int[] area = Reflect.get(d, "area");
			return IntStream.range(0, Dungeon.level.length())
					.filter(cell -> Dungeon.level.distance(d.pos, cell) == 5 && Dungeon.level.passable[cell]
							&& !Dungeon.level.pit[cell] && (Actor.findChar(cell) == null || cell == Dungeon.hero.pos))
					.filter(cell -> Arrays.stream(area).noneMatch(p -> p == cell)).findFirst().orElseThrow();
		});
		move(h, safe);
		advance(h, 1);
		advance(h, 2);
		h.world("转阶段恢复心跳并保留选招记录", () -> {
			CaveDragon d = dragon();
			h.check(pending(d).equals("null") && d.cores() == 2 && d.buff(CaveDragon.Heartbeat.class) != null
					&& d.properties.contains(Char.Property.ACIDIC) && d.paralysed == 0, "释放完毕，两颗新核恢复心跳");
			h.check((boolean)Reflect.get(d, "lastRain"), "转阶段不会抹去被打断的石雨记录");
			Buff.detach(d, CaveDragon.Recovery.class);
			Reflect.set(d, "pursue", false);
			Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
			h.check(pending(d).equals("THROW") || pending(d).equals("BREATH"), "不会连续蓄力两次易伤石雨");
			Reflect.call(d, "interruptSkill", new Class[0]);
			d.fieldOfView = new boolean[Dungeon.level.length()];
			d.fieldOfView[Dungeon.hero.pos] = true;
			// 此种子首先抽中投石，旧逻辑无石可投时会再抽到龙息。
			Random.pushGenerator(3);
			try {
				Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
				h.check(pending(d).equals("ROCKS"), "无石可投改为预警落石");
				Reflect.call(d, "interruptSkill", new Class[0]);
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(3);
			try {
				Reflect.call(d, "prepare", new Class[]{Char.class}, Dungeon.hero);
				h.check(pending(d).equals("BREATH"), "上次已是落石时不连续落石");
			} finally {
				Random.popGenerator();
			}
		});
	}
}
