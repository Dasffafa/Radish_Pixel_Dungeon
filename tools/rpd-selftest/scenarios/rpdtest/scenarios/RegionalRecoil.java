package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Phoenix;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Swamp;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ForceCube;
import rpdtest.H;
import rpdtest.Probe;
import rpdtest.Scenario;

public class RegionalRecoil implements Scenario {
	@Override public String describe() {
		return "火系免疫和沼泽同时生效，震爆方石被火晶花反杀只提交一次死亡";
	}

	@Override public void run(H h) {
		FlowerRange.withAccurateShots(() -> exercise(h));
	}

	private void exercise(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(10, 8));
		Phoenix phoenix = h.spawn(new Phoenix(), Arena.c(9, 10));
		h.world("两种引燃免疫同时生效", () -> {
			flower.state = flower.PASSIVE;
			phoenix.state = phoenix.PASSIVE;
			ClothArmor armor = new ClothArmor();
			armor.level(5);
			armor.inscribe(new Swamp());
			Dungeon.hero.belongings.armor = armor;
			Buff.affect(Dungeon.hero, FireImbue.class).set(8f);
			h.require(armor.procLvl() >= 5 && Dungeon.hero.isImmune(Burning.class), "沼泽与火焰之力均已生效");
			phoenix.attack(Dungeon.hero, 0f, 0f, Char.INFINITE_ACCURACY);
			Dungeon.hero.attack(flower, 0f, 0f, Char.INFINITE_ACCURACY);
			h.check(Dungeon.hero.buff(Burning.class) == null, "双重免疫时成功抵御点燃");
			Buff.detach(Dungeon.hero, FireImbue.class);
			Dungeon.hero.belongings.armor = null;
			flower.defenseSkill = 0;
			Dungeon.hero.STR = 30;
			Dungeon.challenges &= ~Challenges.TEST_MODE;
			Rankings.INSTANCE.load();
		});
		int records = h.get(() -> Rankings.INSTANCE.records.size());
		int hp = h.get(() -> flower.HP);
		h.setHeroHP(1, 300);
		// 方石按邻格顺序结算。花在北，英雄在南，才能测到反击致死后跳过自伤。
		H.Status status = h.throwAt(h.give(new ForceCube()), Arena.c(10, 9));
		h.frames(40);
		h.require(status == H.Status.DEAD && !h.heroAlive() && h.get(() -> flower.HP < hp), "方石同时波及花和英雄，被火球反杀");
		h.check(Probe.count(Dungeon.hero, Dungeon.hero, 0) == 0, "反弹致死后不再对已死亡的自己补打一次");
		h.check(h.get(() -> Rankings.INSTANCE.records.size() == records + 1
				&& Rankings.INSTANCE.records.get(Rankings.INSTANCE.lastRecord).cause == FireCrystalFlower.class),
				"火晶花是唯一死因，没有重复记方石误伤");
	}
}
