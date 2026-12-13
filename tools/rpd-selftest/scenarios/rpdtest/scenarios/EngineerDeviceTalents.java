package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer.Detonator.DetonationMob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.ExplosionEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.watabou.utils.Random;
import java.util.ArrayList;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerDeviceTalents implements Scenario {

	@Override
	public String describe() {
		return "受击诱饵倒计时和全层警报、炼金工学与堆叠装药的概率边界、重复点跨回合存档";
	}

	public static class Listener extends Rat {
		int calls;

		@Override
		public void beckon(int cell) {
			calls++;
		}

		@Override
		protected boolean act() {
			diactivate();
			return true;
		}
	}

	private static int blasts;

	public static void onBlast(ExplosionEvent e) {
		blasts++;
	}

	private static void roll(int sides, int value, Runnable action) {
		for (int seed = 0; seed < 20000; seed++) {
			Random.pushGenerator(seed);
			boolean match = Random.Int(sides) == value && (sides == 20
					|| Random.element(Bomb.EnhanceBomb.validIngredients.values()) == Noisemaker.class);
			Random.popGenerator();
			if (!match) continue;
			Random.pushGenerator(seed);
			try {
				action.run();
			} finally {
				Random.popGenerator();
			}
			return;
		}
		throw new AssertionError("未找到对应随机点");
	}

	private static ArrayList<Integer> queue(DetonationMob device) {
		return Reflect.get(device, "repeats");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), p = pos + 4;
		Listener listener = h.spawn(new Listener(), pos - 8);
		h.world("监听各轮落点和远处敌人收到的警报", () -> {
			Dungeon.hero.armorAbility = new Detonator();
			EventManager.registerSubscriber(ExplosionEvent.class, EngineerDeviceTalents.class, "onBlast", 0);
		});
		for (int rank = 1; rank <= 4; rank++) {
			int level = rank, delay = 1 + 2 * rank;
			DetonationMob device = h.spawn(new DetonationMob(), p);
			h.world("装置受到攻击", () -> {
				listener.calls = blasts = 0;
				Dungeon.hero.talents.get(3).put(Talent.DECOY, level);
				device.damage(new DamageInfo(3, DamageType.PHYSICAL, listener));
			});
			h.check(h.get(() -> listener.calls == 1 && blasts == 0), "受击时立即警报 +" + level);
			h.rest(delay - 1);
			h.check(h.get(() -> listener.calls == 1 + (delay - 1) / 3 && blasts == 0),
					"每三回合再次发声，不提前结算 +" + level);
			h.rest(1);
			h.check(h.get(() -> blasts == 1), "首次爆炸恰在第 " + delay + " 回合");
			h.rest(4);
			h.check(h.get(() -> blasts == 17 && Dungeon.level.findMob(p) == null), "五轮共十七处爆炸 +" + level);
		}

		DetonationMob device = h.spawn(new DetonationMob(), p);
		h.rest(1);
		h.world("逐点检查触发阈值", () -> {
			Reflect.set(device, "explosionProcess", 5);
			Runnable point = () -> Reflect.call(device, "explode", new Class<?>[]{int.class}, p);
			for (int rank = 1; rank <= 4; rank++) {
				Dungeon.hero.talents.get(3).put(Talent.ALCHEMY_CRAFT, rank);
				listener.calls = blasts = 0;
				roll(40, rank - 1, point);
				roll(40, rank, point);
				h.check(listener.calls == 1 && blasts == 2, "炼金鞭炮在四十分之" + rank + "的边界仅触发一次，警报 " + listener.calls + "，爆炸 " + blasts);
				Dungeon.hero.talents.get(3).put(Talent.ALCHEMY_CRAFT, 0);
				Dungeon.hero.talents.get(3).put(Talent.STACKED_CHARGE, rank);
				roll(20, rank - 1, point);
				roll(20, rank, point);
				h.check(queue(device).size() == 1 && queue(device).get(0) == p,
						"重复点在二十分之" + rank + "的边界仅登记一次");
				queue(device).clear();
				Dungeon.hero.talents.get(3).put(Talent.STACKED_CHARGE, 0);
			}
			Dungeon.hero.talents.get(3).put(Talent.STACKED_CHARGE, 4);
			roll(20, 0, point);
		});
		h.saveAndReload();
		h.world("最后一轮后的重复点可继续连锁", () -> {
			DetonationMob restored = (DetonationMob) Dungeon.level.findMob(p);
			h.check(queue(restored).size() == 1 && queue(restored).get(0) == p, "读档保留重复点的坐标");
			blasts = 0;
			Runnable wave = () -> Reflect.call(restored, "processExplode", new Class<?>[0]);
			roll(20, 0, wave);
			h.check(blasts == 1 && queue(restored).size() == 1 && restored.isAlive(), "重复点只进入下一轮，不当轮递归");
			roll(20, 4, wave);
			h.check(blasts == 2 && Dungeon.level.findMob(p) == null, "后继队列为空才移除装置");
		});
	}
}
