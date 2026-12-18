package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.Greaves;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SnakeSpear;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class SpearSlots implements Scenario {
	public String describe() { return "灵蛇之矛的实伤和面板同步计入次要护甲"; }

	private int roll(SnakeSpear spear, int seed) {
		Random.pushGenerator(seed);
		try {
			return spear.damageRoll(Dungeon.hero);
		} finally {
			Random.popGenerator();
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("只切换次要护甲，使用相同种子比较伤害", () -> {
			Belongings slots = Dungeon.hero.belongings;
			SnakeSpear spear = new SnakeSpear();
			spear.identify().upgrade(2);
			slots.weapon = spear;
			slots.armor = null;
			slots.ring = null;
			slots.artifact = null;
			slots.misc = null;
			slots.secondaryArmor = null;
			String empty = spear.statsInfo();
			h.check(empty.contains("25"), "五个空栏的额外伤害上限为 25，实际 " + empty);
			Greaves greaves = new Greaves();
			slots.secondaryArmor = greaves;
			h.check(spear.statsInfo().contains("20"), "穿副甲后剩余四栏，上限为 20");
			boolean differs = false;
			for (int seed = 0; seed < 64; seed++) {
				slots.secondaryArmor = null;
				int without = roll(spear, seed);
				slots.secondaryArmor = greaves;
				int with = roll(spear, seed);
				differs |= without != with;
			}
			h.check(differs, "副甲改变实际掷伤");
			slots.secondaryArmor = null;
			h.check(spear.statsInfo().equals(empty), "卸下副甲恢复面板");
		});
	}
}
