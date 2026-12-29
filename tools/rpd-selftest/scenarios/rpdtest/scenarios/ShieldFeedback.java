package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarkskinToyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeferredShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.watabou.utils.SparseArray;

import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ShieldFeedback implements Scenario {
	public String describe() { return "护盾实际增量飘字、树肤限制与紧急防护的触发条件"; }

	// 让两次读取同时等在角色锁前，模拟战斗结算与状态栏在护盾变化后一起查询。
	private void checkShieldReaders(H h, Hero hero, int expected) {
		int[] values = {-1, -1};
		Thread[] readers = {
				new Thread(() -> values[0] = hero.shielding()),
				new Thread(() -> values[1] = hero.shielding())
		};
		synchronized (hero) {
			hero.needsShieldUpdate = true;
			for (Thread reader : readers) {
				reader.setDaemon(true);
				reader.start();
			}
			long until = System.nanoTime() + 1_000_000_000L;
			for (Thread reader : readers) {
				while (reader.getState() == Thread.State.RUNNABLE && System.nanoTime() < until) Thread.yield();
				h.require(reader.getState() == Thread.State.BLOCKED, "两个查询都在等待角色锁");
			}
		}
		try {
			for (Thread reader : readers) reader.join(1000);
		} catch (InterruptedException ex) {
			Thread.currentThread().interrupt();
			throw new AssertionError(ex);
		}
		h.require(!readers[0].isAlive() && !readers[1].isAlive(), "护盾查询均已返回");
		h.check(values[0] == expected && values[1] == expected && hero.shielding() == expected,
				"并发读取不重复累计护盾，也不留下错误缓存");
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.timeScale(1f);
		Rat enemy = Arena.dummy(h, Arena.c(12, 10));
		WandOfTransfusion wand = new WandOfTransfusion();
		h.world("佩戴 +12 祝福之戒", () -> {
			Hero hero = Dungeon.hero;
			RingOfBenediction ring = new RingOfBenediction();
			ring.level(12);
			hero.belongings.ring = ring;
			ring.activate(hero);
			wand.level(12);
			zap(enemy, wand);
			h.check(hero.buff(Barrier.class).shielding() == 181, "基础 17 点护盾结算成 181 点");
			checkShieldReaders(h, hero, 181);
		});
		h.frames(3);
		checkText(h, "181");
		h.screenshot("benediction");
		h.world("同强度覆盖不能再次获得护盾", () -> {
			for (FloatingText text : new ArrayList<>(texts())) text.kill();
			zap(enemy, wand);
		});
		h.frames(3);
		h.check(h.get(() -> texts().isEmpty()), "护盾没有增长时不重复飘字");
		h.world("损失 8 点后重新施放", () -> {
			Dungeon.hero.buff(Barrier.class).absorbDamage(8);
			zap(enemy, wand);
			h.check(Dungeon.hero.buff(Barrier.class).shielding() == 181, "再次覆盖恢复至 181，不能叠加");
		});
		h.frames(3);
		checkText(h, "8");
		h.world("可以叠加的护盾按增量显示", () -> {
			Barrier barrier = Dungeon.hero.buff(Barrier.class);
			int gained = barrier.incShieldAndShow(3);
			h.check(gained == 32 && barrier.shielding() == 213, "增量沿用原有四舍五入规则");
		});
		h.frames(3);
		checkText(h, "32");
		h.world("未装备戒指", () -> {
			Hero hero = Dungeon.hero;
			Buff.detach(hero, RingOfBenediction.Benediction.class);
			hero.belongings.ring = null;
			Buff.detach(hero, Barrier.class);
			zap(enemy, wand);
			h.check(hero.buff(Barrier.class).shielding() == 17, "无加成时只获得 17 点");
		});
		h.frames(3);
		checkText(h, "17");
		h.world("装备树肤后保留原盾，禁止新增", () -> {
			Hero hero = Dungeon.hero;
			Buff.affect(hero, BarkskinToyBuff.class);
			Barrier barrier = hero.buff(Barrier.class);
			h.check(hero.shielding() == 17, "既有护盾仍正常显示");
			Reflect.set(barrier, "partialLostShield", 0.5f);
			barrier.setShield(40);
			h.check(barrier.incShieldAndShow(10) == 0 && barrier.shielding() == 17, "禁止覆盖和叠加");
			h.check((float)Reflect.get(barrier, "partialLostShield") == 0.5f, "拒绝加盾不刷新原盾的衰减进度");
			WarriorShield seal = Buff.affect(hero, WarriorShield.class);
			seal.incShield();
			h.check(seal.shielding() == 0 && barrier.absorbDamage(20) == 3 && hero.shielding() == 0,
					"纹章也无法加盾，旧盾正常吸收伤害");
			Buff.detach(hero, BarkskinToyBuff.class);
			seal.incShield();
			h.check(hero.shielding() == 1, "卸下树肤后恢复加盾");
		});
		checkEmergency(h);
	}

	private static void checkEmergency(H h) {
		h.world("紧急防护只响应扣血的物理伤害", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(1).put(Talent.EMERGENCY_PROTECTION, 2);
			int before = hero.HP;
			hero.damage(new DamageInfo(1, DamageType.PHYSICAL));
			h.check(hero.HP == before && hero.buff(DeferredShield.class) == null, "伤害完全被盾吸收");
			Hunger hunger = hero.buff(Hunger.class);
			hunger.affectHunger(-hunger.getMaxHunger() - 10);
			h.check(hero.HP < before && hero.buff(DeferredShield.class) == null, "挨饿损失生命不触发");
			hunger.satisfy(hunger.getMaxHunger());
			hero.damage(new DamageInfo(5, DamageType.FIRE));
			h.check(hero.buff(DeferredShield.class) == null, "火焰不触发");
			hero.damage(new DamageInfo(5, DamageType.PHYSICAL));
			h.check(hero.buff(DeferredShield.class) != null, "物理伤害预备护盾");
			Buff.affect(hero, Barrier.class).setShield(4);
		});
		h.rest(1);
		h.world("区分两种护盾", () -> {
			Barrier normal = Dungeon.hero.buff(Barrier.class);
			Barrier brief = Dungeon.hero.buff(DeferredShield.instantBarrier.class);
			h.check(normal != null && brief != null && brief.shielding() == 4
					&& !brief.name().equals(normal.name()), "短效盾和奥术屏障分别显示");
		});
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.buff(DeferredShield.instantBarrier.class) == null
				&& Dungeon.hero.buff(Barrier.class) != null), "短效盾到期不移除普通护盾");
	}

	private static void zap(Rat enemy, WandOfTransfusion wand) {
		Buff.detach(enemy, Charm.class);
		Item.curUser = Dungeon.hero;
		wand.onZap(new Ballistica(Dungeon.hero.pos, enemy.pos, Ballistica.PROJECTILE));
	}

	private static ArrayList<FloatingText> texts() {
		SparseArray<ArrayList<FloatingText>> stacks = Reflect.getStatic(FloatingText.class, "stacks");
		ArrayList<FloatingText> texts = stacks.get(Dungeon.hero.pos);
		return texts == null ? new ArrayList<>() : texts;
	}

	private static void checkText(H h, String expected) {
		String actual = h.get(() -> {
			ArrayList<FloatingText> texts = texts();
			return texts.isEmpty() ? "" : texts.get(texts.size() - 1).text();
		});
		h.check(expected.equals(actual), "玩家头顶应显示 " + expected + "，实际 " + actual);
	}
}
