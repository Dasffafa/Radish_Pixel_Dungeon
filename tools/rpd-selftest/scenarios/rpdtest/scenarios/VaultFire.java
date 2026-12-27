package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import rpdtest.H;
import rpdtest.Scenario;

public class VaultFire implements Scenario {
	public String describe() { return "宝库内的三种燃烧都不烧毁背包物品"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CAVERN");
		ImpVault.openEntrance(h, 20);
		ImpVault.confirmEntrance(h);
		h.setHeroHP(200, 200);
		ScrollOfIdentify scroll = h.give(new ScrollOfIdentify());
		h.world("在宝库中连续受火焰伤害", () -> {
			scroll.quantity(4);
			h.require(Dungeon.level instanceof VaultLevel && Dungeon.hero.belongings.backpack.items.contains(scroll),
					"卷轴在宝库的主背包内");
			for (int i = 0; i < 3; i++) {
				int count = scroll.quantity(), health = Dungeon.hero.HP;
				LawFire.burn(Dungeon.hero, i);
				h.check(Dungeon.hero.HP < health && scroll.quantity() == count, "火焰 " + i + " 仍伤害英雄但不烧主背包");
			}
		});
	}
}
