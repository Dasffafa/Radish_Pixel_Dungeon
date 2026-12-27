package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.WaterOfHealth;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HealingBlocked;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SoulMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.CursedWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;

public class HealingResults implements Scenario {
	public String describe() { return "实际治疗量影响祷告、泉水、生命转移、魅魔和腐化"; }

	// 固定这次祷告的随机结果，仍执行完整的治疗、祝福和提示逻辑。
	private static void pray() {
		for (long seed = 0; seed < 1000000; seed += 7919) {
			Random.pushGenerator(seed);
			int choice = Random.Int(4);
			Random.popGenerator();
			if (choice != 3) continue;
			Random.pushGenerator(seed);
			try {
				Reflect.call(new Belief(), "grantPrayer", new Class<?>[0]);
			} finally {
				Random.popGenerator();
			}
			return;
		}
		throw new IllegalStateException("未能选中治疗祷告");
	}

	private static void drink(Hero hero) {
		Reflect.call(new WaterOfHealth(), "normalEffect", new Class<?>[]{Hero.class}, hero);
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		Succubus demon = h.spawn(new Succubus(), Arena.c(9, 10));
		h.world("治疗失败不误报，混合效果照常生效", () -> {
			int old = Dungeon.challenges;
			ArrayList<String> logs = new ArrayList<>();
			Signal.Listener<String> monitor = line -> { logs.add(line); return false; };
			GLog.update.add(monitor);
			try {
				hero.HP = hero.HT;
				hero.talents.get(0).put(Talent.THIRSTY_BLADE, 2);
				Talent.onAttackProc(hero, rat, 100);
				h.check(hero.buff(Talent.ThirstyBladeCooldown.class) == null, "满血时嗜血之刃不进入冷却");
				String success = GLog.POSITIVE + Messages.get(Belief.class, "heal_success");
				String complete = GLog.POSITIVE + Messages.get(WaterOfHealth.class, "procced");
				pray();
				h.check(hero.buff(Bless.class) == null && !logs.contains(success), "满血祷告没有虚假提示和祝福");
				hero.HP -= 7;
				HealingBlocked.block(hero, 10);
				pray();
				h.check(hero.HP == hero.HT - 7 && hero.buff(Bless.class) == null && !logs.contains(success),
						"禁疗没有虚假提示和祝福");
				int before = rat.HP;
				new CursedWand.HealthTransfer().effect(new WandOfMagicMissile(), hero,
						new Ballistica(hero.pos, rat.pos, Ballistica.MAGIC_BOLT), true);
				h.check(rat.HP < before && hero.HP == hero.HT - 7, "生命转移仍对目标造成伤害");
				Buff.affect(hero, Poison.class).set(10);
				drink(hero);
				h.check(hero.HP == hero.HT - 7 && hero.buff(Poison.class) == null && !logs.contains(complete),
						"禁疗时生命之泉解毒，不宣称痊愈");
				Buff.detach(hero, HealingBlocked.class);
				Dungeon.challenges |= Challenges.DAMAGE_NO;
				drink(hero);
				h.check(hero.HP == hero.HT - 6 && !logs.contains(complete), "伤痛难愈只恢复一点，不宣称痊愈");
				Dungeon.challenges = old;
				pray();
				h.check(hero.HP == hero.HT && hero.buff(Bless.class) != null
						&& hero.buff(Bless.class).cooldown() == 6 && logs.contains(success), "六点实疗对应六回合祝福");
				hero.HP -= 5;
				drink(hero);
				h.check(hero.HP == hero.HT && logs.contains(complete), "正常泉水恢复与提示");
			} finally {
				Dungeon.challenges = old;
				GLog.update.remove(monitor);
			}
		});
		h.world("检查吸血的溢出护盾和腐化净化顺序", () -> {
			Buff.affect(hero, Charm.class, 10f).object = demon.id();
			demon.HP = demon.HT - 8;
			HealingBlocked.block(demon, 10);
			demon.attackProc(hero, 6);
			h.check(demon.HP == demon.HT - 8 && demon.shielding() == 3, "十一点吸血只溢出三点护盾");
			Buff.affect(demon, Barrier.class).setShield(12);
			demon.attackProc(hero, 6);
			h.check(demon.shielding() == 12, "保留更高的现有护盾");
			Buff.detach(demon, HealingBlocked.class);
			demon.attackProc(hero, 6);
			h.check(demon.HP == demon.HT && demon.shielding() == 12, "解除禁疗后吸血恢复");
			rat.HP = 20;
			HealingBlocked.block(rat, 10);
			Buff.affect(rat, SoulMark.class, 10f);
			Corruption.corruptionHeal(rat);
			h.check(rat.HP == rat.HT && !HealingBlocked.isBlocked(rat) && rat.buff(SoulMark.class) != null,
					"腐化先清除禁疗，再恢复生命，保留灵魂标记");
		});
	}
}
