package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Grudge;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.custom.buffs.SpellVulnerable;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Crystal;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Distortion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Overwrite;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;
import com.watabou.utils.Random;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PulseSpread implements Scenario {
	@Override public String describe() { return "骇客连带传染的同发快照、免疫、位移、阵亡和读档"; }

	public static class Resistant extends Rat {
		{
			resistances.add(Cripple.class);
			immunities.add(Poison.class);
			immunities.add(Paralysis.class);
			immunities.add(Frost.class);
		}
	}

	private static void zap(int cell, int rank) {
		Item.curUser = Dungeon.hero;
		Dungeon.hero.talents.get(2).put(Talent.ELECTRIC_CHARGE, rank);
		Dungeon.hero.belongings.getItem(PulseWand.class)
				.onZap(new Ballistica(Dungeon.hero.pos, cell, Ballistica.STOP_TARGET));
	}

	private static void move(Mob mob, int cell) {
		mob.pos = cell;
		mob.sprite.place(cell);
		Dungeon.level.occupyCell(mob);
	}

	private static boolean sameHeat(Char a, Char b) {
		return (a.buff(Chill.class) != null) == (b.buff(Chill.class) != null)
				&& (a.buff(Burning.class) != null) == (b.buff(Burning.class) != null);
	}

	private static boolean marked(Char ch) {
		return ch.buff(PulseInfection.class) != null;
	}

	@SafeVarargs
	private static void checkEffects(H h, Rat source, Rat target, boolean spreads, Class<? extends Buff>... types) {
		for (Class<? extends Buff> type : types) {
			Buff original = Buff.affect(source, type);
			if (original instanceof FlavourBuff) Buff.prolong(source, type.asSubclass(FlavourBuff.class), 5);
			if (original instanceof Bleeding) ((Bleeding) original).set(5);
			if (original instanceof Burning) ((Burning) original).reignite(source, 5);
			if (original instanceof Corrosion) ((Corrosion) original).set(5, 3);
			if (original instanceof Ooze) ((Ooze) original).set(5);
			if (original instanceof Poison) ((Poison) original).set(5);
			if (original instanceof HolyLowBurinng) ((HolyLowBurinng) original).reignite(source, 5);
			if (original instanceof HalomethaneBurning) ((HalomethaneBurning) original).reignite(source, 5);
			if (original instanceof Crystal.Crystallized) ((Crystal.Crystallized) original).setBonus(0.4f, true);
			h.require(source.buff(type) == original && target.buff(type) == null, "独立附加 " + type.getSimpleName());
			PulseInfection.Burst burst = new PulseInfection.Burst();
			burst.capture(source);
			burst.capture(target);
			burst.resolve(1);
			Buff copy = target.buff(type);
			h.check(source.buff(type) == original && (spreads ? copy != null && copy != original : copy == null),
					(spreads ? "仅复制 " : "不传播 ") + type.getSimpleName());
			if (copy instanceof Crystal.Crystallized) {
				Crystal.Crystallized mark = (Crystal.Crystallized) copy;
				h.check(mark.bonus() == 0.4f && mark.hiddenBonus(), "保留结晶的倍率和隐藏标志");
			}
			original.detach();
			if (copy != null) copy.detach();
		}
	}

	private static void tip(H h, Languages lang) {
		h.input("查看连带传染 " + lang, () -> {
			Messages.setup(lang);
			WndInfoTalent info = new WndInfoTalent(Talent.ELECTRIC_CHARGE, 2,
					new WndInfoTalent.TalentButtonCallback() {
						public String prompt() { return lang == Languages.CHINESE ? "升级天赋" : "Upgrade talent"; }
						public void call() {}
					});
			GameScene.show(info);
			int height = Reflect.get(info, "height");
			h.check(height <= PixelScene.uiCamera.height, lang + " 天赋含按钮 " + height + " / " + PixelScene.uiCamera.height);
		});
		h.frames(6);
		h.screenshot("pulse-" + lang.name());
		h.closeWindows();
	}

	@Override public void run(H h) {
		Arena.start(h, HeroClasses.ENGINEER);
		int a = Arena.c(5, 5);
		Rat left = Arena.dummy(h, a-1);
		Rat right = Arena.dummy(h, a+1);
		Resistant center = h.spawn(new Resistant(), a);
		Rat chilled = Arena.dummy(h, a+Arena.W);
		h.world("一发四目标", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			Talent.initSubclassTalents(Dungeon.hero);
			Buff.prolong(left, Weakness.class, 8);
			Buff.prolong(right, Weakness.class, 3);
			Buff.prolong(right, Cripple.class, 8);
			Buff.prolong(left, Overwrite.OverwriteMark.class, 10);
			Buff.affect(left, Doom.class);
			Buff.affect(left, Poison.class).set(9, Dungeon.hero);
			Buff.affect(right, Poison.class).set(2, left);
			Buff.affect(right, Bleeding.class).inflict(7, Rat.class, Dungeon.hero);
			Buff.affect(right, Frost.class, 4);
			Buff.affect(center, Burning.class).reignite(center, 6);
			Buff.prolong(chilled, Chill.class, 5);
			zap(a, 1);
			h.check(left.buff(Weakness.class).cooldown() == 8 && right.buff(Weakness.class).cooldown() == 8
					&& center.buff(Weakness.class).cooldown() == 8, "同类取长，只附加一次");
			h.check(left.buff(Cripple.class).cooldown() == 8 && center.buff(Cripple.class).cooldown() == 4,
					"反向互传和目标抗性");
			h.check(right.buff(Doom.class) == null && right.buff(Overwrite.OverwriteMark.class) == null,
					"定命和覆写不传播");
			h.check(center.buff(Poison.class) == null && center.buff(Paralysis.class) == null
					&& center.buff(Frost.class) == null && center.buff(Chill.class) != null
					&& center.buff(Burning.class) == null, "免疫挡下中毒、麻痹和冰冻，传入的冻伤照常灭火");
			h.check(left.buff(Frost.class) == null && right.buff(Frost.class) != null
					&& chilled.buff(Frost.class) == null, "冰冻只留在原目标，冻伤不会变成冰冻");
			h.check(left.buff(Poison.class) != right.buff(Poison.class)
					&& "9".equals(right.buff(Poison.class).iconTextDisplay())
					&& right.buff(Poison.class).getCauseChain().contains(Dungeon.hero)
					&& left.buff(Bleeding.class).level() == 7 && left.buff(Bleeding.class).getCauseChain().contains(Dungeon.hero),
					"周期伤害各自计时并保留伤害来源");
			h.check(left.paralysed == 1 && right.paralysed == 2, "只有原冰冻目标同时受麻痹和冰冻");
			Buff.detach(right, Frost.class);
			h.check(right.paralysed == 1, "解冻后麻痹仍在");
			Buff.detach(right, Paralysis.class);
			h.check(right.paralysed == 0, "两项解除后可行动");
			h.check(!marked(left) && !marked(right) && !marked(center), "一级没有后续传播");
		});

		int b = Arena.c(15, 5);
		Rat carrier = Arena.dummy(h, b);
		Rat second = Arena.dummy(h, b-1);
		Rat neighbor = Arena.dummy(h, b+2);
		h.world("二级标记与单体施法", () -> {
			zap(b+3, 2);
			h.check(!marked(neighbor), "只命中一人不标记");
			Buff.prolong(carrier, Hex.class, 12);
			zap(b, 2);
			h.check(marked(carrier) && marked(second) && !marked(neighbor), "仅本次命中者带标记");
			Dungeon.level.occupyCell(carrier);
			move(carrier, b-Arena.W);
			h.check(marked(carrier) && neighbor.buff(Hex.class) == null, "原地和贴着另一名携带者不消耗");
			Buff.prolong(carrier, Slow.class, 7);
			Buff.prolong(carrier, BrokenArmor.class, 7);
			move(carrier, b+1);
			h.check(!marked(carrier) && !marked(neighbor) && neighbor.buff(Hex.class) != null
					&& neighbor.buff(Slow.class) != null && carrier.buff(Hex.class) != null, "接触传当下状态且不复制标记");
			h.check(neighbor.buff(BrokenArmor.class) == null, "接触不传播护甲破损");
			Buff.detach(neighbor, Slow.class);
			Dungeon.level.occupyCell(carrier);
			h.check(neighbor.buff(Slow.class) == null, "重复落地不再传播");
			Buff.prolong(second, Vulnerable.class, 10);
			h.require(carrier.buff(Vulnerable.class) == null && Dungeon.level.distance(second.pos, carrier.pos) == 2,
					"二级携带者死亡时有唯一的有效邻敌");
			second.HP = 0;
			second.die(null);
			h.check(carrier.buff(Vulnerable.class) == null, "二级死亡不传播易伤");
		});

		int c = Arena.c(5, 15);
		Rat doomed = Arena.dummy(h, c);
		Rat peer = Arena.dummy(h, c+1);
		Rat candidate1 = Arena.dummy(h, c+2);
		Rat candidate2 = Arena.dummy(h, c-2*Arena.W-2);
		Rat ally = Arena.dummy(h, c+2*Arena.W);
		Rat outside = Arena.dummy(h, c-3);
		h.world("三级标记", () -> {
			ally.alignment = Char.Alignment.ALLY;
			zap(c, 3);
			Buff.prolong(doomed, Vulnerable.class, 16);
			Buff.prolong(doomed, SpellVulnerable.class, 16);
			h.check(marked(doomed) && marked(peer), "两只原本无异常的敌人均获得标记");
		});

		int d = Arena.c(15, 15);
		Rat normal = Arena.dummy(h, d);
		DM100 robot = h.spawn(new DM100(), d+1);
		h.world("不同脉冲控制和转友", () -> {
			Random.pushGenerator(0);
			try {
				zap(d, 1);
			} finally {
				Random.popGenerator();
			}
			h.require(robot.alignment == Char.Alignment.ENEMY && robot.buff(Amok.class) != null, "机械目标未转友");
			h.check(normal.buff(Paralysis.class) != null && normal.buff(Amok.class) != null
					&& robot.buff(Paralysis.class) != null && !marked(robot) && !marked(normal), "一级在脉冲后互传本次麻痹和狂乱，不附加传染");
			Buff.detach(robot, Amok.class);
			Buff.detach(robot, Paralysis.class);
			Buff.prolong(robot, Daze.class, 10);
			Buff.prolong(normal, Blindness.class, 10);
			PulseInfection.Burst burst = new PulseInfection.Burst();
			Buff.affect(robot, PulseInfection.class);
			h.require(marked(robot), "转友前已有传染标记");
			burst.capture(robot);
			burst.capture(normal);
			EngineerEnthrall.guaranteedRoll(() -> EngineerRules.applyPulse(Dungeon.hero, robot, 0));
			h.check(robot.buff(Amok.class) == null, "先判沉沦，成功时不施加本次狂乱");
			Buff.detach(robot, Daze.class); // 结算前移除，核对传出的是转友前的状态。
			EngineerRules.applyPulse(Dungeon.hero, normal, 0);
			burst.resolve(3);
			h.require(robot.alignment == Char.Alignment.ALLY, "同一发实际沉沦");
			h.check(normal.buff(Daze.class) != null && robot.buff(Blindness.class) == null
					&& robot.buff(Paralysis.class) == null && !marked(robot) && marked(normal), "双目标中一名沉沦，只传出原有异常，只有敌人获得标记");
		});
		for (boolean fireFirst : new boolean[]{true, false}) {
			int cell = Arena.c(fireFirst ? 4 : 16, 10);
			Elemental.FireElemental fire = h.spawn(new Elemental.FireElemental(), cell);
			Rat cold = Arena.dummy(h, cell+1);
			h.world("互传中的提前击杀 " + fireFirst, () -> {
				fire.HP = 1;
				Buff.prolong(fire, Hex.class, 5);
				Buff.prolong(cold, Chill.class, 3);
				PulseInfection.Burst burst = new PulseInfection.Burst();
				burst.capture(fireFirst ? fire : cold);
				burst.capture(fireFirst ? cold : fire);
				burst.resolve(1);
				h.check(!fire.isAlive() && cold.buff(Hex.class) != null, "火元素中途因冻伤死亡仍传出幻惑 " + fireFirst);
			});
		}

		int e = Arena.c(10, 4);
		Arena.dummy(h, e);
		Arena.dummy(h, e-1);
		Arena.dummy(h, e+2);
		h.world("单独保留二级接触标记", () -> {
			zap(e, 2);
			Buff.prolong(Dungeon.level.findMob(e), Daze.class, 10);
			h.require(Dungeon.hero.pointsInTalent(Talent.ELECTRIC_CHARGE) == 2, "存档前实际天赋为二级");
		});
		int one = candidate1.pos, two = candidate2.pos, far = outside.pos;
		h.saveAndReload();
		h.world("重载后的标记与死亡触发", () -> {
			h.check(Dungeon.hero.pointsInTalent(Talent.ELECTRIC_CHARGE) == 2, "保留天赋等级和旧键");
			Mob contact = Dungeon.level.findMob(e);
			Mob near = Dungeon.level.findMob(e+2);
			move(near, e+1);
			Dungeon.level.occupyCell(contact);
			move(contact, e+Arena.W);
			h.check(marked(contact) && near.buff(Daze.class) == null, "重载后原地和仍然相邻都不触发");
			move(contact, e+2*Arena.W);
			move(contact, e+Arena.W);
			h.check(!marked(contact) && near.buff(Daze.class) != null, "重新靠近后才传播");
			Mob source = Dungeon.level.findMob(c);
			Mob other = Dungeon.level.findMob(c+1);
			h.require(marked(source) && marked(other), "读档保留传播资格");
			Dungeon.level.occupyCell(source);
			h.check(marked(source), "重载原地不传染");
			h.require(source.buff(SpellVulnerable.class) != null, "读档后仍有法术易伤可供对照");
			source.HP = 0;
			source.die(null);
			boolean first = Dungeon.level.findMob(one).buff(Vulnerable.class) != null;
			boolean last = Dungeon.level.findMob(two).buff(Vulnerable.class) != null;
			h.check(first != last, "两格内仅传给一名敌人");
			h.check(Dungeon.level.findMob(one).buff(SpellVulnerable.class) == null
					&& Dungeon.level.findMob(two).buff(SpellVulnerable.class) == null, "死亡传播易伤，不传播法术易伤");
			h.check(other.buff(Vulnerable.class) == null && Dungeon.level.findMob(far).buff(Vulnerable.class) == null
					&& Dungeon.level.findMob(c+2*Arena.W).buff(Vulnerable.class) == null, "排除带标记者、范围外敌人和友军");
		});
		int pair = Arena.c(11, 8);
		Rat hot = Arena.dummy(h, pair);
		Rat cold = Arena.dummy(h, pair+1);
		Rat hotRef = Arena.dummy(h, pair+3);
		Rat coldRef = Arena.dummy(h, pair+4);
		h.world("与正常贴状态比较", () -> {
			Buff.affect(hot, Burning.class).reignite(hot, 6);
			Buff.affect(hotRef, Burning.class).reignite(hotRef, 6);
			Buff.prolong(cold, Chill.class, 5);
			Buff.prolong(coldRef, Chill.class, 5);
			Buff.prolong(hotRef, Chill.class, 5);
			Buff.affect(coldRef, Burning.class).reignite(coldRef, 6);
			zap(pair, 1);
			h.check(sameHeat(hot, hotRef) && sameHeat(cold, coldRef), "冰火互传与正常附加相同，两边独立抵消");
		});
		Rat source = Arena.dummy(h, Arena.c(9, 16));
		Rat target = Arena.dummy(h, Arena.c(10, 16));
		h.world("逐个核对连带传染的范围", () -> {
			checkEffects(h, source, target, true, Amok.class, Bleeding.class, Blindness.class, Burning.class,
					Charm.class, Chill.class, Corrosion.class, Cripple.class, Daze.class, Dread.class, Hex.class,
					Ooze.class, Paralysis.class, Poison.class, Roots.class, Slow.class, Terror.class, Vertigo.class,
					Vulnerable.class, Weakness.class, Distortion.Distorted.class, Crystal.Crystallized.class);
			checkEffects(h, source, target, false, BrokenArmor.class, Degrade.class, HealingBlocked.class,
					SoulMark.class, WheelchairCrashBuff.class, MarkDebuff.class, BoundSoul.class, Grudge.Haunted.class,
					Phoenix.Scorch.class, StoneOfAggression.Aggression.class, Frost.class, SpellVulnerable.class,
					HolyLowBurinng.class, HalomethaneBurning.class);
		});
		Languages original = Messages.lang();
		tip(h, Languages.CHINESE);
		tip(h, Languages.ENGLISH);
		h.input("还原语言", () -> Messages.setup(original));
	}
}
