package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM300;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class DM300Timing implements Scenario {
	public String describe() { return "DM-300 喷毒留出行动机会，远近技能冷却和断电保护按实际回合结算"; }

	public static class Clock extends DM300 {
		final ArrayList<Float> casts = new ArrayList<>();
		@Override public void ventGas(Char target) { casts.add(Statistics.duration + Actor.now()); }
		@Override public void dropRocks(Char target) { casts.add(Statistics.duration + Actor.now()); }
		@Override public int damageRoll() { return 0; }
		void elapse(float turns) { spendConstant(turns); }
		void hunt() {
			state = HUNTING;
			enemy = Dungeon.hero;
			notice();
		}
	}

	private void checkGas(H h, boolean stronger) {
		Hero hero = Dungeon.hero;
		int hp = hero.HP, origin = Arena.c(14, 10);
		int scale = stronger ? 2 : 1;
		DM300 dm = h.spawn(new DM300(), origin);
		h.input("行动中途喷毒", () -> {
			if (stronger) Dungeon.challenges |= Challenges.STRONGER_BOSSES;
			Actor.delayChar(dm, 4);
			Actor.addDelayed(new Actor() {
				{ actPriority = MOB_PRIO; }
				@Override protected boolean act() {
					dm.ventGas(hero);
					dm.pos = Arena.c(15, 11);
					remove(this);
					return true;
				}
			}, 0.25f);
			hero.spendAndNext(1.5f);
		});
		h.waitReady();
		h.world("轮到英雄，毒气已出现但还没结算", () -> {
			h.check(hero.HP == hp, "下次操作前不扣血，实际 " + (hp - hero.HP));
			int end = Blob.volumeAt(hero.pos, ToxicGas.class);
			h.check(end == 120 * scale, "落点毒气浓度 " + end);
			h.check(Blob.volumeAt(origin - 1, ToxicGas.class) == 39 * scale,
					"沿途和扩散以喷射时的位置为准");
			h.check(Blob.volumeAt(Arena.c(16, 11), ToxicGas.class) == 0, "不会跟着移动后的机器扩散");
		});
		h.rest(1);
		h.check(hero.HP < hp, "停留才会中毒");
		h.world("清理毒气", () -> {
			dm.destroy();
			dm.sprite.killAndErase();
			Dungeon.level.blobs.get(ToxicGas.class).fullyClear();
			hero.HP = hero.HT;
			Dungeon.challenges &= ~Challenges.STRONGER_BOSSES;
		});
	}

	private void checkSavedGas(H h) {
		int origin = Arena.c(14, 12), target = Arena.c(10, 12);
		DM300 dm = h.spawn(new DM300(), origin);
		Rat ally = Arena.dummy(h, target);
		h.world("友军比玩家晚行动", () -> {
			ally.alignment = Char.Alignment.ALLY;
			Actor.delayChar(ally, 3 - ally.cooldown());
			Actor.delayChar(dm, 5);
			dm.ventGas(ally);
		});
		h.rest(1);
		h.saveAndReload();
		h.rest(1);
		h.check(h.get(() -> Blob.volumeAt(target, ToxicGas.class)) == 0, "读档后喷毒不会提前结算");
		h.rest(1);
		int gas = h.get(() -> Blob.volumeAt(target, ToxicGas.class));
		h.check(gas == 120, "读档后仍在友军行动前铺毒，浓度 " + gas);
		h.world("清理待测角色", () -> {
			for (int pos : new int[]{origin, target}) {
				Char ch = Dungeon.level.findMob(pos);
				ch.destroy();
				ch.sprite.killAndErase();
			}
			if (Dungeon.level.blobs.containsKey(ToxicGas.class)) Dungeon.level.blobs.get(ToxicGas.class).fullyClear();
		});
	}

	private void checkCooldown(H h, boolean blocked, int delay) {
		float start = h.get(() -> Statistics.duration + Actor.now());
		if (blocked) {
			h.fillTerrain(13, 1, 13, 9, Terrain.WALL);
			h.fillTerrain(13, 11, 13, 19, Terrain.WALL);
		}
		Clock dm = h.spawn(new Clock(), Arena.c(blocked ? 16 : 11, 10));
		h.world("固定技能冷却", () -> {
			Dungeon.observe();
			dm.hunt();
			Reflect.set(dm, "abilityCooldown", delay);
		});
		h.rest(delay + 1);
		String label = (blocked ? "窄口" : "贴身") + delay;
		h.check(dm.casts.size() == 1 && dm.casts.get(0) - start == delay, label + " 第一次施放 " + dm.casts);
		h.world("下次冷却", () -> Reflect.set(dm, "abilityCooldown", delay));
		h.rest(delay);
		h.check(dm.casts.size() == 2 && dm.casts.get(1) - dm.casts.get(0) == delay,
				label + " 两次间隔 " + dm.casts);
		h.world("检查断电和旧存档", () -> {
			Bundle data = new Bundle();
			dm.storeInBundle(data);
			data.put("turns_since_last_ability", delay);
			data.put("supercharged", true);
			Clock copy = new Clock();
			copy.restoreFromBundle(data);
			copy.loseSupercharge();
			Bundle saved = new Bundle();
			copy.storeInBundle(saved);
			h.check(saved.getFloat("turns_since_last_ability") <= 2, "断电后至少留三回合");
			BossHealthBar.clearAllBossData();
			Actor.remove(dm);
			Dungeon.level.mobs.remove(dm);
			dm.sprite.killAndErase();
		});
	}

	private void checkClock(H h) {
		Clock dm = h.spawn(new Clock(), Arena.c(10, 13));
		Clock other = h.spawn(new Clock(), Arena.c(9, 8));
		h.world("同层另一条首领血条已经显示", () -> {
			other.hunt();
			dm.hunt();
			h.check(BossHealthBar.isAssigned(dm), "第二台机器也可以独立进入战斗");
			dm.elapse(0.75f);
			dm.elapse(0);
			dm.elapse(0.75f);
			Bundle data = new Bundle();
			dm.storeInBundle(data);
			h.check(data.getFloat("turns_since_last_ability") == 1.5f, "小数耗时累计，零耗时不推进");
			dm.supercharged = true;
			dm.elapse(3);
			Bundle saved = new Bundle();
			dm.storeInBundle(saved);
			Clock copy = new Clock();
			copy.restoreFromBundle(saved);
			copy.loseSupercharge();
			Bundle loaded = new Bundle();
			copy.storeInBundle(loaded);
			h.check(loaded.getFloat("turns_since_last_ability") == 1.5f, "充能暂停，存读保留小数进度");
		});
	}

	@Override public void run(H h) {
		Arena.start(h);
		checkGas(h, false);
		checkGas(h, true);
		checkSavedGas(h);
		checkCooldown(h, false, 5);
		checkCooldown(h, false, 7);
		checkCooldown(h, true, 5);
		checkClock(h);
	}
}
