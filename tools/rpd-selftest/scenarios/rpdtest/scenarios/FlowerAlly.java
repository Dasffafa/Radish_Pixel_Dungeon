package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corruption;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.HellFiend;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerAlly implements Scenario {
	@Override public String describe() { return "火晶花被沉沦、腐化与魅惑，重载后无视阵营，反击射程独立于警戒范围"; }

	private void direct(H h, FireCrystalFlower flower, Char attacker, boolean counter, String name) {
		int hp = attacker.HP;
		Buff.detach(attacker, Burning.class);
		flower.damage(DamageInfo.physical(1, attacker, new Dart()));
		int loss = hp - attacker.HP;
		h.check((counter ? loss >= 4 && loss <= 8 : loss == 0)
				&& (attacker.buff(Burning.class) != null) == counter, name + " 反击伤害 " + loss);
		Buff.detach(attacker, Burning.class);
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(12, 10));
		FireCrystalFlower adjacent = h.spawn(new FireCrystalFlower(), Arena.c(9, 10));
		Rat enemy = Arena.dummy(h, Arena.c(12, 13));
		Rat friend = Arena.dummy(h, Arena.c(12, 8));
		h.world("敌对和沉沦", () -> {
			Hero hero = Dungeon.hero;
			flower.state = flower.PASSIVE;
			adjacent.state = adjacent.PASSIVE;
			h.check(flower.viewDistance == 1 && new HellFiend().viewDistance == 6, "火晶花警戒一格，地狱恶鬼六格");
			direct(h, flower, hero, true, "超出主动警戒范围仍可反击");
			AllyBuff.affectAndLoot(flower, hero, ScrollOfSirensSong.Enthralled.class);
			h.require(flower.alignment == Char.Alignment.ALLY && flower.buff(ScrollOfSirensSong.Enthralled.class) != null, "沉沦生效");
			direct(h, flower, hero, true, "沉沦后仍反击英雄");
			friend.alignment = Char.Alignment.ALLY;
			direct(h, flower, friend, true, "友军从远处攻击也会引发反击");
			direct(h, flower, enemy, true, "仍可反击敌人");
			Buff.affect(adjacent, Corruption.class);
			h.require(adjacent.alignment == Char.Alignment.ALLY, "腐化生效");
			h.require(hero.attack(adjacent, 0f, 0f, Char.INFINITE_ACCURACY), "近战确实命中");
			h.check(hero.buff(Burning.class) == null, "腐化友军不烧英雄");
			Buff.detach(hero, Burning.class);
		});
		h.saveAndReload();
		h.world("读档保留阵营", () -> {
			FireCrystalFlower saved = (FireCrystalFlower) Actor.findChar(flower.pos);
			h.require(saved.alignment == Char.Alignment.ALLY, "读档仍为友方");
			direct(h, saved, Dungeon.hero, true, "读档后也会反击英雄");
			direct(h, saved, Actor.findChar(enemy.pos), true, "读档后仍对敌反击");
		});
		FireCrystalFlower charmed = h.spawn(new FireCrystalFlower(), Arena.c(10, 13));
		h.world("临时魅惑与永久沉沦分开", () -> {
			Buff.affect(charmed, Charm.class, 5f).object = Dungeon.hero.id();
			direct(h, charmed, Dungeon.hero, false, "被魅惑时不反击施术者");
			Buff.detach(charmed, Charm.class);
			direct(h, charmed, Dungeon.hero, true, "魅惑结束后恢复");
		});
	}
}
