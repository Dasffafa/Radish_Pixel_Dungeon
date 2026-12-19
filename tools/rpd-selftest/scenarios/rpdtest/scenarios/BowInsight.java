package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfTenacity;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.Radish;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Insight.MindEyeTracker;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BowInsight implements Scenario {
	public String describe() { return "心眼灵能弓射击、跨回合与读档、主手隔离和暴击消耗"; }

	private boolean bonus(int n) {
		MindEyeTracker tracker = Dungeon.hero.buff(MindEyeTracker.class);
		return tracker != null && tracker.stacks == n && tracker.critChance == 5 * n
				&& Math.abs(tracker.critDamage - 0.1f * n) < 0.0001f;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.HUNTRESS);
		SpiritBow second = h.give(new SpiritBow());
		Rat rat = Arena.dummy(h, Arena.c(14, 10));
		h.world("坚韧之戒保证不暴击", () -> {
			Hero hero = Dungeon.hero;
			SpiritBow bow = second;
			h.check(hero.belongings.getAllItems(SpiritBow.class).size() == 2
					&& hero.belongings.getItem(SpiritBow.class) != bow, "开局弓未附魔，第二把短弓附有心眼");
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			hero.belongings.ring = new RingOfTenacity();
			hero.belongings.ring.activate(hero);
			bow.enchant(new Insight());
			h.check(hero.shoot(rat, bow.knockArrow()) && bonus(1), "普通箭未暴击积一层心眼");
			h.check(hero.shoot(rat, bow.altknockArrow()) && bonus(2), "另一种箭与普通箭共用同一把弓的心眼");
			Buff.affect(hero, MagicImmune.class, 3f);
			h.check(hero.shoot(rat, bow.knockArrow()) && bonus(2), "魔免时不会积累或消耗心眼");
			Buff.detach(hero, MagicImmune.class);
			AttackBundle.rollCritical(hero, rat, 10);
			h.check(bonus(2), "普通主手不动短弓层数");
		});
		h.rest(1);
		h.check(h.get(() -> bonus(2)), "射击恢复主手后仍保留两层心眼");
		h.saveAndReload();
		h.rest(1);
		h.world("读取射击积累的层数", () -> {
			h.require(bonus(2), "存读档并推进回合后仍保留两层");
			GameScene.show(new WndInfoBuff(Dungeon.hero.buff(MindEyeTracker.class)));
		});
		h.frames(24);
		h.screenshot("insight");
		h.closeWindows();
		Rat next = Arena.dummy(h, Arena.c(13, 11));
		h.world("主手与灵能弓不能互相转移层数", () -> {
			Hero hero = Dungeon.hero;
			SpiritBow first = hero.belongings.getItem(SpiritBow.class);
			SpiritBow bow = hero.belongings.getAllItems(SpiritBow.class).get(1);
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			h.check(hero.shoot(next, bow.knockArrow()) && bonus(3), "读档后继续积累心眼");
			first.enchant(new Insight());
			h.check(hero.shoot(next, first.knockArrow()) && bonus(1), "另一把心眼短弓重新积累");
			h.check(hero.shoot(next, bow.knockArrow()) && bonus(1), "原短弓不借用另一把弓的加成");
			Sword sword = new Sword();
			sword.enchant(new Insight());
			hero.belongings.weapon = sword;
			AttackBundle.rollCritical(hero, next, 10);
			h.check(bonus(1), "主手心眼不借用短弓加成");
			h.check(hero.shoot(next, bow.knockArrow()) && bonus(1), "短弓不借用主手加成");
			hero.belongings.ring.onLoss(hero);
			hero.belongings.ring = null;
			Buff.affect(hero, Radish.GlobalCritChance.class).critChance = 100;
			h.check(hero.shoot(next, bow.knockArrow()) && hero.buff(MindEyeTracker.class) == null, "短弓暴击后清空层数");
		});
	}
}
