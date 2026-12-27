package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Combo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LethalDefense;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import rpdtest.H;
import rpdtest.Scenario;

public class ComboDamage implements Scenario {
	public String describe() { return "震击的主目标与溅射使用同一倍率并无视护甲，易伤只生效一次"; }

	public static class Sword extends Shortsword {
		@Override public int damageRoll(Char owner) { return recordWeaponRoll(1, 39, 20); }
	}

	// 固定在武器触发阶段反噬，避免依赖诅咒的随机概率。
	public static class Backlash extends Sword {
		@Override public int proc(Char attacker, Char defender, int damage) {
			attacker.HP = 0;
			attacker.die(this);
			return damage;
		}
	}

	public static class Target extends Rat {
		int rolls;
		boolean pierced;
		@Override public int drRoll() { return ++rolls % 2 == 1 ? 7 : 1; }
		@Override public int defenseSkill(Char enemy) { return 0; }
		@Override public void damage(DamageInfo info) {
			pierced = info.ignoresArmor();
			super.damage(info);
		}
	}

	private Target target(H h, int x, int y) {
		Target rat = new Target();
		rat.HT = rat.HP = 500;
		rat.state = rat.PASSIVE;
		return h.spawn(rat, Arena.c(x, y));
	}

	private void loss(H h, Target rat, int expected, String label) {
		int damage = 500 - rat.HP;
		h.check(damage == expected && rat.rolls == 0 && (expected == 0 || rat.pierced),
				label + " 预期 " + expected + " 实扣 " + damage + " 掷防 " + rat.rolls);
	}

	public void run(H h) {
		Arena.start(h);
		Target main = target(h, 11, 10);
		Target near = target(h, 12, 10);
		Target weak = target(h, 11, 11);
		Target far = target(h, 14, 10);
		Target ally = target(h, 11, 9);
		Hero hero = h.get(() -> Dungeon.hero);
		Combo combo = h.get(() -> {
			hero.subClass = HeroSubClasses.GLADIATOR;
			hero.belongings.weapon = new Sword();
			hero.belongings.weapon.identify();
			ally.alignment = Char.Alignment.ALLY;
			Buff.affect(weak, Vulnerable.class, 12f);
			Combo value = Buff.affect(hero, Combo.class);
			value.hit();
			return value;
		});
		h.input("普通震击", () -> combo.useMove(Combo.ComboMove.CRUSH));
		h.selectCell(main.pos);
		h.world("一连击震击", () -> {
			loss(h, main, 12, "主目标");
			loss(h, near, 12, "相邻目标");
			loss(h, weak, Math.round(12 * 1.33f), "脆弱");
			loss(h, far, 0, "远处");
			loss(h, ally, 0, "友方");
			h.check(combo.getComboCount() == 2 && combo.couldUseTime == 0, "正常消耗和计数");
			combo.resetCombo();
			combo.setComboCount(7);
			combo.couldUseTime = 1;
			for (Target rat : new Target[]{main, near, weak, far, ally}) {
				rat.HP = rat.HT;
				rat.rolls = 0;
			}
		});
		h.input("切换到终结技", () -> combo.useMove(Combo.ComboMove.FINISH));
		h.closeWindows();
		h.input("终结震击", () -> combo.useMove(Combo.ComboMove.CRUSH));
		h.selectCell(main.pos);
		h.world("七连击震击", () -> {
			loss(h, main, 21, "主目标");
			loss(h, near, 21, "相邻目标");
			loss(h, weak, Math.round(21 * 1.33f), "脆弱");
			loss(h, far, 21, "三格内目标");
			loss(h, ally, 0, "友方");
			h.check(hero.buff(Combo.class) == null, "终结后清空连击");
			hero.attack(main, 1, 0, Char.INFINITE_ACCURACY);
			h.check(main.rolls == 1 && !main.pierced, "下一次普攻照常掷防");
		});
		Combo last = h.get(() -> {
			hero.talents.get(2).put(Talent.LETHAL_DEFENSE, 1);
			hero.belongings.weapon = new Backlash();
			hero.belongings.weapon.identify();
			return hero.buff(Combo.class);
		});
		h.require(last != null && last.getComboCount() == 1, "上一击普攻已积累一点连击");
		int before = near.HP;
		h.input("反噬致死的震击", () -> last.useMove(Combo.ComboMove.CRUSH));
		h.check(h.selectCell(main.pos) == H.Status.DEAD, "主攻击中角色死亡");
		h.check(h.get(() -> hero.buff(Combo.class) == null && hero.buff(LethalDefense.class) == null),
				"死亡不重新附加连击和以战养战");
		h.check(last.getComboCount() == 1 && near.HP == before, "死亡不追加溅射或增加原连击数");
	}
}
