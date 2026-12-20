package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import rpdtest.H;
import rpdtest.Scenario;

public class BatLeech implements Scenario {
	public String describe() { return "吸血蝙蝠只按本次主攻击实际扣血减四治疗"; }

	public static class TestBat extends Bat {
		int extra;
		@Override public int damageRoll() { return 16; }
		@Override public float baseCritSkill() { return 0; }
		@Override public int attackSkill(Char target) { return INFINITE_ACCURACY; }

		@Override
		public int attackProc(Char target, int damage) {
			if (extra > 0) AttackBundle.enqueue(target, DamageInfo.of(extra, DamageType.TRUE, this, this));
			return super.attackProc(target, damage);
		}
	}

	private void strike(H h, TestBat bat, Char target, int shield, int loss, int heal, String label) {
		Buff.detach(target, Barrier.class);
		if (shield > 0) Buff.affect(target, Barrier.class).setShield(shield);
		int before = target.HP;
		int hp = bat.HP;
		h.require(bat.attack(target) && before - target.HP == loss, label + " 实扣 " + (before - target.HP));
		h.check(bat.HP - hp == heal, label + " 回复 " + (bat.HP - hp) + "，预期 " + heal);
	}

	public void run(H h) {
		Arena.start(h);
		TestBat bat = h.spawn(new TestBat(), Arena.c(11, 10));
		Rat rat = Arena.dummy(h, Arena.c(11, 11));
		h.world("固定16点突刺，逐次结算", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 30;
			hero.belongings.armor = null;
			hero.belongings.weapon = null;
			bat.state = bat.PASSIVE;
			bat.HT = 200;
			bat.HP = 10;
			strike(h, bat, hero, 0, 16, 12, "无减免");
			strike(h, bat, hero, 18, 0, 0, "护盾完全吸收");
			strike(h, bat, hero, 12, 4, 0, "只扣四点");
			strike(h, bat, hero, 11, 5, 1, "扣五点开始吸血");
			hero.belongings.armor = new PlateArmor() {
				@Override public int DRMin(int level) { return 4; }
				@Override public int DRMax(int level) { return 4; }
			};
			strike(h, bat, hero, 3, 6, 2, "先减四点护甲，突刺抗性后九点，再扣三点护盾");
			bat.extra = 7;
			strike(h, bat, hero, 9, 7, 0, "附带伤害不吸血");
			bat.extra = 0;
			rat.HP = 6;
			strike(h, bat, rat, 0, 6, 2, "击杀不计溢出伤害");
			bat.HP = bat.HT - 1;
			strike(h, bat, hero, 0, 9, 1, "不超过生命上限");
			strike(h, bat, hero, 0, 9, 0, "满血");
		});
	}
}
