package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpear;
import com.watabou.utils.Random;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class CollectorThrows implements Scenario {
	public String describe() { return "收藏家保留投武伤害，近战武器与武力之戒仍不加伤"; }

	private static int[] throwSpears(H h, HuntressHits.Target target, int level) {
		Hero hero = Dungeon.hero;
		ThrowingSpear spear = new ThrowingSpear();
		spear.level(level);
		spear.identify();
		int[] rolls = new int[12];
		Random.pushGenerator(171717L);
		try {
			for (int i = 0; i < rolls.length; i++) {
				int hp = target.HP;
				h.require(hero.shoot(target, spear), "无闪避目标应被命中");
				rolls[i] = hp - target.HP;
			}
		} finally {
			Random.popGenerator();
		}
		h.check(hero.belongings.thrownWeapon == null, "投掷后解除临时武器");
		return rolls;
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		HuntressHits.Target target = h.spawn(new HuntressHits.Target(), Arena.c(14, 10));
		h.world("同一种子，转职前后投掷同级投矛", () -> {
			Hero hero = Dungeon.hero;
			hero.STR = 12;
			target.HT = target.HP = 10000;
			int[] normal = throwSpears(h, target, 0);
			int[] upgraded = throwSpears(h, target, 12);
			hero.subClass = HeroSubClasses.ILLUSIONIST;
			h.check(Arrays.equals(normal, throwSpears(h, target, 0)), "普通投矛伤害与转职前相同");
			int[] actual = throwSpears(h, target, 12);
			h.check(Arrays.equals(upgraded, actual) && Arrays.stream(actual).min().getAsInt() > 4,
					"升级投矛伤害与转职前相同 " + Arrays.toString(actual));
			Greatsword sword = new Greatsword();
			sword.level(12);
			hero.belongings.setWeapon(sword);
			RingOfForce ring = new RingOfForce();
			ring.level(12);
			hero.belongings.ring = ring;
			ring.activate(hero);
			h.check(Arrays.equals(upgraded, throwSpears(h, target, 12)), "近战武器和武力之戒不改变投掷伤害");
			h.check(RingOfForce.armedDamageBonus(hero) == 0, "武力之戒无持械加成");
			for (int i = 0; i < 12; i++) {
				int damage = hero.damageRoll();
				h.check(damage >= 1 && damage <= 4, "近战仍使用徒手伤害 " + damage);
			}
			h.require(new RiverCrystal().collect(), "携带塑形玻璃");
			int[] crystalThrows = throwSpears(h, target, 12);
			h.check(Arrays.stream(crystalThrows).min().getAsInt() > 4, "塑形玻璃不影响投掷武器的独立判定");
			h.check(hero.attackProc(target, 3) == 3, "塑形玻璃不能把徒手伤害重掷为巨剑伤害");
			CardDrawer drawer = hero.belongings.getItem(CardDrawer.class);
			drawer.detachAll(hero.belongings.backpack);
			h.check(hero.damageRoll() > 4, "放下抽卡器后恢复巨剑基础伤害");
			h.check(hero.attackProc(target, 3) == 3, "塑形玻璃不再覆盖后续结算");
			h.check(Arrays.equals(crystalThrows, throwSpears(h, target, 12)), "放下抽卡器不改变塑形玻璃投掷结果");
		});
	}
}
