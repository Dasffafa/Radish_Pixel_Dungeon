package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.OversizedCrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.SewerRabbit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.WoodSpirit;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Wyvern;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Spear;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.HighGrass;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class RegionalArmed implements Scenario {
	@Override public String describe() {
		return "怪物装备武器后的保底和成长，长柄与弹道反射，隐身卡牌不能对飞龙打伏击";
	}

	public static class Target extends Wyvern {
		int base;

		@Override public void damage(DamageInfo damage) {
			if (damage.getSource() instanceof Card) base = damage.getBaseDamage();
			super.damage(damage);
		}
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		SewerRabbit rabbit = h.spawn(new SewerRabbit(), Arena.c(6, 7));
		Rat bait = Arena.dummy(h, Arena.c(7, 7));
		WoodSpirit tree = h.spawn(new WoodSpirit(), Arena.c(4, 9));
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(16, 14));
		OversizedCrab crab = h.spawn(new OversizedCrab(), Arena.c(16, 12));
		Rat guard = Arena.dummy(h, Arena.c(14, 14));
		Scorpio scorpio = h.spawn(new Scorpio(), Arena.c(19, 14));
		h.world("真实智能发放的武器不能抹掉怪物特性", () -> {
			for (Mob mob : Dungeon.level.mobs) mob.state = mob.PASSIVE;
			Spear spear = new Spear();
			rabbit.mobEquipment.weapon = spear;
			for (int i = 0; i < 10 && !Reflect.<Boolean>get(rabbit, "primed"); i++) {
				rabbit.attack(bait, 1f, 0f, Char.INFINITE_ACCURACY);
			}
			h.require(Reflect.get(rabbit, "primed"), "武器未掷出上限后触发保底");
			for (int i = 0; i < 4; i++) {
				h.check(AttackBundle.rollBaseDamage(rabbit).damage == spear.max() && spear.takeRollEdge() == 1,
						"保底用长矛上限并保留最高掷点提示");
			}
			rabbit.attack(bait, 1f, 0f, Char.INFINITE_ACCURACY);
			h.check(!Reflect.<Boolean>get(rabbit, "primed"), "命中才消耗保底");
			tree.mobEquipment.weapon = new Spear();
			int cell = Arena.c(4, 10);
			Level.set(cell, Terrain.HIGH_GRASS);
			HighGrass.trample(Dungeon.level, cell);
			Random.pushGenerator(56);
			float grown = AttackBundle.rollBaseDamage(tree).damage;
			Random.popGenerator();
			Random.pushGenerator(56);
			int base = tree.mobEquipment.weapon.damageRoll(tree);
			Random.popGenerator();
			h.check(grown == base + 1, "持武器的木灵仍获得一点成长");

			guard.mobEquipment.weapon = new Spear();
			for (Mob mob : new Mob[]{crab, guard, scorpio}) {
				int hp = mob.HP;
				mob.attack(flower, 0f, 0f, Char.INFINITE_ACCURACY);
				int loss = hp - mob.HP;
				h.check(mob.buff(Burning.class) != null && loss >= 4 && loss <= 8,
						mob.getClass().getSimpleName() + " 受反弹伤害 " + loss);
			}
		});
		Target wyvern = h.spawn(new Target(), Arena.c(13, 10));
		h.world("隐身投出带有反击存量的攻击卡", () -> {
			wyvern.HP = wyvern.HT = 2000;
			wyvern.defenseSkill = 0;
			wyvern.state = wyvern.PASSIVE;
			Buff.prolong(Dungeon.hero, Invisibility.class, 10f);
			Buff.affect(Dungeon.hero, CardEffects.Vendetta.class).stored = 1000;
			Dungeon.hero.cardDeck.held = new Card(CardType.ATTACK);
		});
		h.input("攻击卡命中警觉的飞龙", () -> CardEffects.play(Dungeon.hero, Dungeon.hero.cardDeck.held, wyvern.pos));
		h.waitReady();
		h.check(wyvern.base >= 1002 && wyvern.base <= 1010, "命中飞龙不额外乘隐身倍率，伤害 " + wyvern.base);
	}
}
