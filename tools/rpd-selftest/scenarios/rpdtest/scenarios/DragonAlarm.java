package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import java.util.Arrays;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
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
		h.setHeroHP(1000, 1000);
		h.give(new Pickaxe());
		h.gotoLevel(18, DragonBossLevel.class);
		int origin = h.heroPos();
		h.world("远程击碎龙核", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			h.require(!Dungeon.level.heroFOV[dragon.pos] && dragon.isDormant(), "隔墙沉睡");
			DragonCore core = find(DragonCore.class);
			hit(core, 80);
			h.check(core.HP == 15 && dragon.isDormant(), "龙核前 25 点全额，超出的 55 点折为 10 点");
			hit(core, 14);
			h.check(core.HP == 1 && !Dungeon.level.locked && dragon.isDormant(), "仅击伤龙核不惊动巨龙");
			Buff.prolong(dragon, Paralysis.class, 8f);
			h.check(dragon.paralysed == 1 && dragon.isDormant(), "沉睡时预先施加麻痹");
			hit(core, 1);
			h.check(dragon.cores() == 7 && Dungeon.level.locked && pending(dragon).equals("AWAKEN"), "龙核死亡才苏醒封门");
			h.check(dragon.paralysed == 0 && dragon.buff(Paralysis.class) == null, "先前的麻痹不拖延苏醒蓄力");
			Buff.prolong(dragon, Paralysis.class, 8f);
			h.check(dragon.paralysed == 0, "苏醒预警期间免疫后续的麻痹");
			// 模拟旧存档中同时存在的苏醒预警与先前的冰冻。
			Object skill = Reflect.get(dragon, "pending");
			Reflect.set(dragon, "pending", null);
			Buff.prolong(dragon, Frost.class, 8f);
			Reflect.set(dragon, "pending", skill);
			h.require(dragon.buff(Frost.class) != null, "旧档同时有冰冻与苏醒预警");
		});
		h.saveAndReload();
		advance(h, 1);
		h.check(h.get(() -> find(CaveDragon.class).paralysed == 0), "读档后的苏醒轮次不受原冰冻拖延");
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("AWAKEN")), "保留两回合苏醒预警");
		advance(h, 1);
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("ROCKS") && marks() > 0
				&& (int)Reflect.get(find(CaveDragon.class), "windup") == 2),
				"隔墙反击有两回合落石预警 " + h.get(() -> pending(find(CaveDragon.class)) + " / " + marks()));
		h.screenshot("core-rocks");
		h.world("落石预警期间连击龙核", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			DragonLimits.breakCore(find(DragonCore.class));
			h.require(dragon.cores() == 6, "落石预警期间又击碎了一枚龙核");
			h.check((int) Reflect.get(dragon, "coreAlert") == -1
					&& (int) Reflect.get(dragon, "aim") == origin, "同一轮连击不追加整轮石雨，也不改变已标出的落点");
		});
		// 其余落点每次随机。若躲进另一处预警，麻痹会跳过之后用来验证追击的回合。
		int safe = h.get(() -> Arrays.stream(PathFinder.NEIGHBOURS8).map(offset -> origin + offset)
				.filter(pos -> Dungeon.level.passable[pos] && !Dungeon.level.pit[pos])
				.filter(pos -> Arrays.stream((int[])Reflect.get(find(CaveDragon.class), "area")).noneMatch(cell -> cell == pos))
				.findFirst().orElseThrow());
		move(h, safe);
		h.check(h.get(() -> (int) Reflect.get(find(CaveDragon.class), "aim") == origin), "落石不跟随玩家");
		advance(h, 2);
		h.require(h.get(() -> pending(find(CaveDragon.class)).equals("null") && Dungeon.hero.HP == Dungeon.hero.HT),
				"第二回合落石已结束，避开整轮且未损失生命");
		int far = h.get(() -> Dungeon.level.exit() + Dungeon.level.width());
		move(h, far);
		h.world("已经失去目标时，另一枚龙核受击", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			h.require(!Dungeon.level.heroFOV[dragon.pos], "巨龙看不见另一端的袭击者");
			dragon.clearEnemy();
			Reflect.set(dragon, "target", origin);
			DragonLimits.breakCore(find(DragonCore.class));
			h.check((int) Reflect.get(dragon, "target") == far, "巨龙改追第二次敲击的地点");
		});
		h.saveAndReload();
		move(h, origin);
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("ROCKS")
				&& (int) Reflect.get(find(CaveDragon.class), "aim") == far), "读档后只对受击时的位置预警");
		int initial = h.get(() -> Dungeon.level.distance(find(CaveDragon.class).pos, far));
		advance(h, 2);
		h.saveAndReload();
		for (int i = 0; i < 6 && h.get(() -> pending(find(CaveDragon.class)).equals("null")); i++) advance(h, 1);
		h.check(h.get(() -> Dungeon.level.distance(find(CaveDragon.class).pos, far) < initial
				&& (int) Reflect.get(find(CaveDragon.class), "target") == far),
				"落石后向受击地点追击，不追踪视野外已经折返的玩家");
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("BURROW")
				&& (int) Reflect.get(find(CaveDragon.class), "aim") == far),
				"冷却结束时预警冲刺，目标仍是之前的声源");
		int landing = h.get(() -> {
			Level l = Dungeon.level;
			Ballistica path = new Ballistica(find(CaveDragon.class).pos, far, Ballistica.STOP_TARGET);
			for (int i = 1; i < path.dist; i++) {
				int cell = path.path.get(i);
				if (((DragonBossLevel)l).rock(cell)) return cell;
				if (!l.passable[cell] || Actor.findChar(cell) != null) return path.path.get(i-1);
			}
			return path.path.get(path.dist-1);
		});
		advance(h, 1);
		h.check(h.get(() -> find(CaveDragon.class).pos == landing && Dungeon.level.passable[landing]
				&& Dungeon.hero.pos == origin), "冲向声源时撞停在首个障碍，不追踪玩家");
		int other = h.get(() -> Dungeon.level.mobs.stream().filter(DragonCore.class::isInstance)
				.mapToInt(m -> m.pos).max().orElseThrow());
		h.world("持续伤害没有直接攻击者", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			dragon.clearEnemy();
			for (int i = 0; i < 2; i++)
				Dungeon.level.findMob(other).damage(DamageInfo.of(25, DamageType.PHYSICAL_NO_ARMOR, Bleeding.class));
			h.check(Dungeon.level.findMob(other) == null, "两次无直接攻击者的伤害确实击碎龙核");
			h.check((int) Reflect.get(dragon, "target") == other, "无人现身时以破碎龙核为声源");
		});
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("ROCKS")
				&& (int) Reflect.get(find(CaveDragon.class), "aim") == other), "没有攻击者时预警仍对准龙核");
		int before = h.get(() -> Dungeon.level.distance(find(CaveDragon.class).pos, other));
		advance(h, 2);
		h.saveAndReload();
		advance(h, 4);
		h.check(h.get(() -> Dungeon.level.distance(find(CaveDragon.class).pos, other) < before
				&& (int) Reflect.get(find(CaveDragon.class), "target") == other
				&& !find(CaveDragon.class).isTargeting(Dungeon.hero)), "没有攻击者时仍调查声源，不把玩家设为目标");
		Rat ally = Arena.dummy(h, origin + 1);
		h.world("友军攻击后在落石前离场", () -> {
			CaveDragon dragon = find(CaveDragon.class);
			ally.alignment = Char.Alignment.ALLY;
			Buff.prolong(dragon, CaveDragon.Recovery.class, 3f);
			DragonCore core = find(DragonCore.class);
			for (int i = 0; i < 2; i++) core.damage(DamageInfo.of(25, DamageType.PHYSICAL_NO_ARMOR, ally));
			h.check(!core.isActive(), "友军两击摧毁龙核");
			h.check(dragon.isTargeting(ally), "声源属于友军时不锁定英雄");
		});
		advance(h, 1);
		h.check(h.get(() -> pending(find(CaveDragon.class)).equals("ROCKS")
				&& (int) Reflect.get(find(CaveDragon.class), "aim") == origin + 1), "预警对准友军站位");
		h.world("友军消失", ally::banish);
		advance(h, 2);
		h.saveAndReload();
		advance(h, 4);
		h.check(h.get(() -> (int) Reflect.get(find(CaveDragon.class), "target") == origin + 1
				&& !find(CaveDragon.class).isTargeting(Dungeon.hero)), "离场后读档仍调查原来的友军位置");
	}
}
