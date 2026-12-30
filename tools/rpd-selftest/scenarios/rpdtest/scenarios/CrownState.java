package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterGlow;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AfterImage;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BlueWhiteBowl;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.RatArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulMix;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Turtleir;
import com.watabou.utils.Bundle;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CrownState implements Scenario {
	public String describe() { return "保留各原甲独有计数、混灵加成与过期时机，旧存档不猜原甲"; }

	private Armor throughCrown(Hero hero, Armor armor) {
		ClassArmor suit = ClassArmor.upgrade(hero, armor);
		Bundle data = new Bundle();
		data.put("promoted", suit);
		return Armor.baseOf((Armor)data.get("promoted"));
	}

	public void run(H h) {
		Arena.start(h);
		h.world("旧档与原甲计数", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 25;
			WarriorArmor old = new WarriorArmor();
			old.level(4);
			old.tier = 3;
			old.charge = 53;
			Bundle legacy = new Bundle();
			old.storeInBundle(legacy);
			WarriorArmor restored = new WarriorArmor();
			restored.restoreFromBundle(legacy);
			h.check(Armor.baseOf(restored) == restored && old.tier == restored.tier
					&& old.DRMax() == restored.DRMax() && restored.charge == 53, "无原甲字段时沿用原存档");
			for (HeroClass kind : new HeroClass[]{HeroClasses.WARRIOR, HeroClasses.MAGE, HeroClasses.ROGUE,
					HeroClasses.HUNTRESS, HeroClasses.RECTOR, HeroClasses.ENGINEER, HeroClasses.CARDTRICKSTER,
					HeroClasses.MOONLIGHT, HeroClasses.JUMBLE}) {
				hero.heroClass = kind;
				AfterImage image = new AfterImage();
				image.dodges = 2;
				h.check(((AfterImage)throughCrown(hero, image)).dodges == 2, "职业 " + kind.name() + " 保留残影次数");
			}
			hero.heroClass = HeroClasses.WARRIOR;
			RatArmor rat = new RatArmor();
			Reflect.set(rat, "debuffCount", 27);
			h.check(Reflect.<Integer>get(throughCrown(hero, rat), "debuffCount") == 27, "鼠皮甲倒计时");
			BlueWhiteBowl bowl = new BlueWhiteBowl();
			Reflect.set(bowl, "cd", 127);
			h.check(Reflect.<Integer>get(throughCrown(hero, bowl), "cd") == 127, "魅惑冷却");
			hero.belongings.armor.removeFromWearer(hero);
			SoulMix suit = new SoulMix();
			suit.level(3);
			hero.belongings.armor = suit;
			suit.activate(hero);
		});
		Rat one = Arena.dummy(h, Arena.c(11,10));
		int weapon = h.get(() -> Dungeon.hero.belongings.weapon().buffedLvl());
		h.world("混灵首次击杀", () -> one.damage(DamageInfo.of(900, DamageType.TRUE, Dungeon.hero, Dungeon.hero)));
		h.rest(1);
		h.require(h.get(() -> Dungeon.hero.belongings.armor().buffedLvl() == 4), "原混灵实际取得一层");
		CrownTransfer.choose(h, h.give(new KingsCrown()));
		h.check(h.get(() -> Dungeon.hero.belongings.armor().buffedLvl() == 4
				&& Dungeon.hero.belongings.weapon().buffedLvl() == weapon + 1), "加冕不丢层也不重复加成");
		h.saveAndReload();
		Rat two = Arena.dummy(h, Arena.c(10,11));
		h.world("加冕后再击杀", () -> two.damage(DamageInfo.of(900, DamageType.TRUE, Dungeon.hero, Dungeon.hero)));
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.belongings.armor().buffedLvl() == 5
				&& Dungeon.hero.belongings.weapon().buffedLvl() == weapon + 2), "读档后武器和护甲都能叠满");
		h.rest(10);
		h.check(h.get(() -> Dungeon.hero.belongings.armor().buffedLvl() == 3
				&& Dungeon.hero.belongings.weapon().buffedLvl() == weapon), "计时结束同步失去加成");
		h.world("检查未满一点的余温", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor.removeFromWearer(hero);
			AfterGlow armor = new AfterGlow();
			armor.level(3);
			hero.belongings.armor = armor;
			armor.activate(hero);
			hero.buff(AfterGlow.Warmth.class).getWarmth();
			hero.HP = hero.HT - 12;
		});
		CrownTransfer.choose(h, h.give(new KingsCrown()));
		h.check(h.get(() -> Math.abs(Reflect.<Float>get(Armor.baseOf(Dungeon.hero.belongings.armor),
				"storeHealth") - .6f) < .001f), "余温结算后保留小数");
		CrownTransfer.choose(h, h.give(new KingsCrown()));
		h.check(h.get(() -> Dungeon.hero.buffs(ClassArmor.Charger.class).size() == 1
				&& Dungeon.hero.buffs(AfterGlow.Warmth.class).size() == 1), "重复加冕不叠加充能或被动");
		h.saveAndReload();
		h.world("余温读档", () -> {
			Hero hero = Dungeon.hero;
			h.check(Math.abs(Reflect.<Float>get(Armor.baseOf(hero.belongings.armor),
					"storeHealth") - .6f) < .001f, "余温小数可以读回");
			hero.buff(AfterGlow.Warmth.class).getWarmth();
		});
		int hp = h.get(() -> Dungeon.hero.HP);
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.HP == hp + 3), "上次的余温和新获得的一起治疗");
		h.world("玄冥重压三层", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.armor.removeFromWearer(hero);
			hero.belongings.armor = new Turtleir();
			hero.belongings.armor.activate(hero);
			hero.buff(Turtleir.Mass_Energy.class).add(3);
		});
		CrownTransfer.choose(h, h.give(new KingsCrown()));
		h.check(h.get(() -> Dungeon.hero.buff(Turtleir.Mass_Energy.class).getLvl() == 3),
				"加冕继承三层重压");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(Turtleir.Mass_Energy.class).getLvl() == 3),
				"读档保留三层重压");
	}
}
