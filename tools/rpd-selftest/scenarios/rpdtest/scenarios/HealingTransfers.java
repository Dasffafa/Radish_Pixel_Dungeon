package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Peddler;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.PeddlerCatalog;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Metabolism;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Signal;
import java.util.ArrayList;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class HealingTransfers implements Scenario {
	public String describe() { return "游商收费与提示、代谢、灵魂标记、天赋、太阳花和狂信徒联动"; }

	private void service() {
		Reflect.call(new Peddler(5), "buyService", new Class<?>[]{int.class}, 5);
	}

	public void run(H h) {
		Arena.start(h);
		Hero a = Dungeon.hero;
		Rat rat = Arena.dummy(h, Arena.c(11,10));
		h.world("灰羽治疗和净化按实际结果收费", () -> {
			Buff.detach(a, Regeneration.class);
			a.HP = 50;
			Dungeon.gold = 17;
			int cost = PeddlerCatalog.profile(5).servicePrice;
			int wallet = cost * 3;
			ArrayList<String> lines = new ArrayList<>();
			Signal.Listener<String> receiver = line -> { lines.add(line); return false; };
			GLog.update.add(receiver);
			try {
				service();
				h.check(Dungeon.gold == 17 && a.HP == 50
						&& lines.contains(GLog.WARNING + Messages.get(Peddler.class, "service_poor", 17, cost)),
						"钱不足时显示玩家实际持有的十七金 " + lines);
				Dungeon.gold = wallet;
				HealingBlocked.block(a, 10);
				service();
				h.check(Dungeon.gold == wallet && a.HP == 50, "仅有伤势且禁疗，服务未生效不收费");
				Buff.affect(a, Poison.class).set(3);
				service();
				h.check(Dungeon.gold == wallet-cost && a.HP == 50 && a.buff(Poison.class) == null
						&& HealingBlocked.isBlocked(a)
						&& lines.contains(GLog.POSITIVE + Messages.get(Peddler.class, "service_cleanse", cost)), "解毒仍然有用，只收一次，不解除禁疗");
				Buff.detach(a, HealingBlocked.class);
				service();
				h.check(Dungeon.gold == wallet-2*cost && a.HP == a.HT, "正常治疗仍收费");
				service();
				h.check(Dungeon.gold == wallet-2*cost && a.HP == a.HT, "已经健康不重复收费");
			} finally {
				GLog.update.remove(receiver);
			}
		});
		h.world("禁疗不扣代谢的饱食，也不吞嗜血之刃的冷却", () -> {
			a.HP = 50;
			Hunger hunger = a.buff(Hunger.class);
			Reflect.set(hunger,"level",150f);
			int fed = (int)hunger.satiety();
			HealingBlocked.block(a, 10);
			Metabolism curse = new Metabolism();
			for (int i = 0; i < 2; i++) {
				Random.pushGenerator(391405);
				try {
					for (int n = 0; n < 100 && a.HP == 50; n++) curse.proc(a.belongings.armor(),rat,a,1);
				} finally {
					Random.popGenerator();
				}
				if (i == 0) {
					h.check(hunger.satiety() == fed && a.HP == 50, "代谢没有消耗饱食");
					Buff.detach(a, HealingBlocked.class);
					Reflect.set(hunger,"level",150f);
					a.HP = 50;
				} else {
					h.check(hunger.satiety() == fed-40 && a.HP == 54, "同一串随机数正常消耗四十饱食换四点生命");
				}
			}
			a.HP = 50;
			HealingBlocked.block(a, 10);
			a.talents.get(0).put(Talent.THIRSTY_BLADE, 2);
			Talent.onAttackProc(a, rat, 100);
			h.check(a.HP == 50 && a.buff(Talent.ThirstyBladeCooldown.class) == null, "禁疗不空转天赋冷却");
			Buff.detach(a, HealingBlocked.class);
			Talent.onAttackProc(a, rat, 100);
			h.check(a.HP == 54 && a.buff(Talent.ThirstyBladeCooldown.class) != null, "正常触发嗜血之刃");
			a.HP = 50;
			a.talents.get(0).put(Talent.SOUL_EATER, 3);
			Buff.affect(rat, SoulMark.class, 5f);
			HealingBlocked.block(a, 10);
			float before = hunger.satiety();
			rat.defenseProc(a,10);
			h.check(a.HP == 50 && hunger.satiety() > before, "灵魂标记保留独立的饱食收益");
			Buff.detach(a, HealingBlocked.class);
			rat.defenseProc(a,10);
			h.check(a.HP == 54, "灵魂标记解禁后恢复四点");
		});

		GnollZealot witness = h.spawn(new GnollZealot(),Arena.c(10,13));
		DruidSunflower plant = new DruidSunflower();
		plant.HT = 20;
		plant.HP = 17;
		h.spawn(plant,Arena.c(9,10));
		Rat ally = Arena.dummy(h,Arena.c(8,10));
		h.world("治疗按实际值传递", () -> {
			plant.state = plant.PASSIVE;
			witness.state = witness.PASSIVE;
			witness.HP = 5;
			ally.alignment = Char.Alignment.ALLY;
			ally.HP = 100;
			a.HP = 50;
			HealingBlocked.block(a, 12);
			HealingBlocked.block(plant, 12);
			plant.attackProc(rat, 10);
			h.check(a.HP == 50 && witness.HP == 5 && plant.HP == 17 && ally.HP == 107,
					"自己缺三点，十点吸血只把七点真正溢出量给能治疗的友军");
			HealingBlocked.block(ally, 12);
			plant.attackProc(rat,10);
			h.check(ally.HP == 107 && (int)Reflect.get(plant,"allyHealing") == 7, "全部禁疗时分配结束，不消耗共享上限");
			a.talents.get(0).put(Talent.HEARTY_MEAL, 2);
			Talent.onFoodEaten(a, 300, new Food());
			h.check(a.HP == 50 && witness.HP == 5, "禁疗没有向狂信徒转发的治疗");
			Buff.detach(a, HealingBlocked.class);
			Talent.onFoodEaten(a, 300, new Food());
			h.check(a.HP == 55 && witness.HP == 10, "狂信徒能看见丰盛一餐的实际治疗量");
			HealingBlocked.block(witness, 12);
			a.heal(5);
			h.check(a.HP == 60 && witness.HP == 10, "狂信徒自己被禁疗时无法共享");
		});
	}
}
