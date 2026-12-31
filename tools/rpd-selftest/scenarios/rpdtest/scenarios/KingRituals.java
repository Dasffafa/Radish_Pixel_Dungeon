package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Gnoll;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.BonePile;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class KingRituals implements Scenario {
	public String describe() { return "祭坛选址、优先级、脱骨预警重载、受肉门槛、献祭余数、到期和旧档"; }

	static DwarfKing king() { return find(DwarfKing.class); }
	static KingAltars fire() { return (KingAltars) Dungeon.level.blobs.get(KingAltars.class); }
	static int value(String key) { return Reflect.get(fire(), key); }
	static int count(Class<?> type) {
		return (int) Dungeon.level.mobs.stream().filter(type::isInstance).count();
	}

	static void enter(H h) {
		h.gotoLevel(24, CityBossLevel.class);
		int gate = Reflect.getStatic(CityBossLevel.class, "bottomDoor");
		move(h, gate);
		h.world("封闭王座厅，暂缓原有召唤与传送", () -> {
			Dungeon.hero.move(gate - Dungeon.level.width());
			h.require(Dungeon.level.locked && count(DwarfKing.class) == 1, "矮人王已入场");
			king().state = king().HUNTING;
			Reflect.set(king(), "summonCooldown", 1000f);
			Reflect.set(king(), "abilityCooldown", 1000f);
		});
	}

	static int free(boolean inside) {
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (Dungeon.level.distance(i, CityBossLevel.throne) > 5 || i == CityBossLevel.throne) continue;
			if (Dungeon.level.passable[i] && !Dungeon.level.solid[i] && Actor.findChar(i) == null
					&& (Blob.volumeAt(i, KingAltars.class) > 0) == inside) return i;
		}
		throw new IllegalStateException("王座厅缺少所需的空地");
	}

	static void hold(Mob mob) {
		mob.state = mob.PASSIVE;
		mob.time = Actor.now() + 200;
	}

	static void put(Mob mob, int cell) {
		if (!Dungeon.level.passable[cell] || Actor.findChar(cell) != null) throw new IllegalStateException("占格 " + cell);
		mob.pos = cell;
		GameScene.add(mob);
		hold(mob);
	}

	static void moveMob(Mob mob, int cell) {
		mob.sprite.interruptMotion();
		mob.pos = cell;
		mob.sprite.place(cell);
		hold(mob);
	}

	private static void checkPool(H h) {
		Class<?>[] pool = {KingAltars.Caster.class, KingAltars.Fighter.class, KingAltars.Guard.class,
				KingAltars.Warden.class, KingAltars.Gunner.class};
		int seen = 0;
		for (int seed = 0; seed < 128 && seen != 31; seed++) {
			int roll;
			Random.pushGenerator(seed);
			try { roll = Random.Int(5); } finally { Random.popGenerator(); }
			if ((seen & 1 << roll) != 0) continue;
			Random.pushGenerator(seed);
			try {
				Mob mob = Reflect.call(fire(), "incarnate", new Class<?>[0]);
				h.check(mob.getClass() == pool[roll] && mob.maxLvl == -2 && mob.EXP == 0,
						"等概率分支 " + roll + " 命中 " + mob.getClass().getSimpleName());
				int loot = items(Item.class);
				put(mob, free(false));
				mob.die(Dungeon.hero);
				h.check(items(Item.class) == loot, "祭坛造物不掉落装备、重炮或普通战利品");
				seen |= 1 << roll;
			} finally {
				Random.popGenerator();
			}
		}
		h.check(seen == 31, "五个等概率分支全部可达");
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "KINGRITES");
		h.setHeroHP(3000, 3000);
		enter(h);
		h.world("在王座南北各聚集三个单位", () -> {
			for (int dy : new int[]{-3, 3}) for (int dx = -1; dx <= 1; dx++) {
				put(new Gnoll(), CityBossLevel.throne + dy * Dungeon.level.width() + dx);
			}
		});
		advance(h, 1);
		h.world("三片火焰覆盖南北两群，范围外另有四具骷髅", () -> {
			h.require(fire() != null && fire().volume > 0, "首回合点火");
			h.check(king().description().startsWith(fire().tileDesc()) && !king().journalDesc().contains(fire().tileDesc()),
					"检视先显示当前祭坛进度，图鉴不带本场倒计时");
			h.check(value("turns") == 50 && fire().volume <= 27 && fire().volume > 18,
					"点火当回合保留50回合，三片范围共有 " + fire().volume + " 格地面");
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof Gnoll) {
				h.check(fire().cur[mob.pos] == 1, "密集区单位位于祭坛 " + mob.pos);
			}
			for (int i = 0; i < 4; i++) put(new Skeleton(), free(false));
		});
		advance(h, 1);
		h.check(h.get(() -> value("warning") == 1 && marks() > 0 && count(Gnoll.class) == 6),
				"脱骨优先于受肉，预警期间没有提前变身");
		h.screenshot("strip-warning");
		h.saveAndReload();
		h.frames(8);
		int kills = h.get(() -> Statistics.enemiesSlain);
		h.world("读档后撤走一个目标，留下一个战斗盟友和必要角色", () -> {
			h.check(value("warning") == 1 && marks() > 0 && value("turns") == 49, "重建范围、预警与剩余时间");
			moveMob(find(Gnoll.class), free(false));
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof Gnoll && fire().cur[mob.pos] > 0) {
				mob.alignment = Char.Alignment.ALLY;
				break;
			}
			put(new Ghost(), free(true));
			put(new Rat(), free(true));
		});
		advance(h, 1);
		h.world("五个目标变身，多出一个聚合骷髅名额", () -> {
			h.check(count(KingAltars.Bones.class) == 5 && count(Gnoll.class) == 1 && count(Ghost.class) == 1 && count(Rat.class) == 1
					&& count(DwarfKing.class) == 1 && Dungeon.hero.isAlive(), "撤离者、老鼠、必要角色、英雄和国王均保留");
			h.check(value("sacrifices") == 1 && value("pendingClusters") == 1 && value("pendingBones") == 0
					&& Statistics.enemiesSlain == kills, "变身不触发死亡或额外普通骷髅");
			find(Rat.class).die(Dungeon.hero);
			h.check(value("pendingBones") == 0 && value("sacrifices") == 1, "老鼠死亡不重生也不献祭");
			for (Mob mob : Dungeon.level.mobs) if (mob instanceof Skeleton) hold(mob);
			Reflect.set(fire(), "cooldown", 0);
		});
		h.saveAndReload();
		advance(h, 1);
		h.world("清除全部预警目标，只留一具未被选中的骷髅", () -> {
			h.check(value("warning") == 2 && count(ClusteredSkeleton.class) == 1 && value("sacrifices") == 1,
					"读档后的聚合名额只兑现一次");
			hold(find(ClusteredSkeleton.class));
			int[] locked = Reflect.get(fire(), "fleshTargets");
			boolean kept = false;
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (!(mob instanceof Skeleton || mob instanceof ClusteredSkeleton)) continue;
				if (kept || java.util.Arrays.stream(locked).anyMatch(id -> id == mob.id())) mob.banish();
				else kept = true;
			}
		});
		advance(h, 1);
		h.check(h.get(() -> count(Skeleton.class) + count(ClusteredSkeleton.class) == 1
				&& count(KingAltars.Vessel.class) == 0 && value("warning") == 0), "锁定目标全部消失时不改选");
		advance(h, 1);
		h.require(h.get(() -> value("warning") == 2 && ((int[]) Reflect.get(fire(), "fleshTargets")).length == 1),
				"仅一具骷髅也会受肉");
		advance(h, 1);
		h.world("单目标受肉后重新布置四具骷髅", () -> {
			h.check(count(KingAltars.Vessel.class) == 1, "一具骷髅只转化一名士兵");
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) if (mob instanceof KingAltars.Vessel) mob.banish();
			Reflect.set(fire(), "cooldown", 0);
			for (int i = 0; i < 4; i++) put(new Skeleton(), free(false));
		});
		advance(h, 1);
		h.check(h.get(() -> value("warning") == 2), "恰好四具骷髅时开始受肉");
		int beforeFlesh = h.get(() -> Statistics.enemiesSlain);
		int[] selected = h.get(() -> (int[]) Reflect.get(fire(), "fleshTargets"));
		h.check(selected.length == 3 && java.util.Arrays.stream(selected).distinct().count() == 3, "受肉只选三具不同的骷髅");
		h.saveAndReload();
		h.check(h.get(() -> java.util.Arrays.equals(selected, (int[]) Reflect.get(fire(), "fleshTargets"))), "预警读档不重新选择");
		advance(h, 1);
		h.world("四只里只转化三只，剩下一只保留", () -> {
			h.check(count(Skeleton.class) + count(ClusteredSkeleton.class) == 1
					&& items(BonePile.class) == 0 && Statistics.enemiesSlain == beforeFlesh, "没有骨爆、分裂、掉落和击杀记录");
			int soldiers = 0;
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob instanceof Skeleton || mob instanceof ClusteredSkeleton) {
					h.check(java.util.Arrays.stream(selected).noneMatch(id -> id == mob.id()), "幸存者不在预警中");
					mob.banish();
				} else if (mob instanceof KingAltars.Vessel) {
					hold(mob);
					soldiers++;
				}
			}
			h.check(soldiers == 3, "受肉至多转化三具骷髅");
			king().state = king().PASSIVE;
			find(Gnoll.class).die(Dungeon.hero);
			h.check(value("pendingBones") == 1 && value("sacrifices") == 1, "祭坛外的普通死亡只招骷髅");
			boolean[] open = Dungeon.level.passable;
			try {
				Dungeon.level.passable = new boolean[open.length];
				Reflect.call(fire(), "raiseDead", new Class<?>[0]);
				h.check(value("pendingBones") == 1 && count(Skeleton.class) == 0, "无落点时保留名额");
			} finally {
				Dungeon.level.passable = open;
			}
		});
		h.saveAndReload();
		advance(h, 1);
		h.world("真正击杀祭坛召出的骷髅", () -> {
			h.check(count(KingAltars.Bones.class) == 1 && value("pendingBones") == 0, "重载后补位一次");
			find(KingAltars.Bones.class).die(Dungeon.hero);
			h.check(value("pendingBones") == 0 && value("sacrifices") == 1 && items(BonePile.class) == 0,
					"骷髅死亡不会再生、献祭或掉残骨");
			king().state = king().PASSIVE;
		});
		int left = h.get(() -> value("turns"));
		advance(h, left - 1);
		h.check(h.get(() -> value("turns") == 1 && fire().volume > 0), "最后一个完整回合仍有祭坛");
		advance(h, 1);
		h.check(h.get(() -> value("turns") == 0 && fire().volume == 0), "满50回合火焰熄灭");
		h.saveAndReload();
		h.check(h.get(() -> fire() != null && value("turns") == 0 && value("sacrifices") == 1),
				"熄灭到下次点火之间读档，保留献祭余数");
		h.world("熄灭期间检查所有受肉分支及真实智能装备", () -> {
			int flags = Dungeon.challenges;
			try {
				Dungeon.challenges |= Challenges.REAL_INTELLIGENCE;
				checkPool(h);
			} finally {
				Dungeon.challenges = flags;
			}
			h.check(value("pendingBones") == 0 && value("sacrifices") == 1, "熄灭期间的死亡不再触发祭坛");
			king().state = king().HUNTING;
		});
		advance(h, 1);
		h.check(h.get(() -> value("turns") == 50 && value("sacrifices") == 1), "重放祭坛，保留献祭余数");
		h.world("旧版已开战存档缺少开关", () -> {
			Bundle old = new Bundle();
			king().storeInBundle(old);
			old.remove("king_rituals");
			DwarfKing legacy = new DwarfKing();
			legacy.restoreFromBundle(old);
			Bundle saved = new Bundle();
			legacy.storeInBundle(saved);
			h.check(!saved.getBoolean("king_rituals") && saved.getInt("phase") == 1,
					"旧王存档重存后仍沿用原战斗");
		});
	}
}
