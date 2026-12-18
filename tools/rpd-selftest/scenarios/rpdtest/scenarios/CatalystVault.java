package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import rpdtest.H;
import rpdtest.Scenario;

public class CatalystVault implements Scenario {
	public String describe() { return "宝库旧档的手环收益随主线物品封存，返回后只补发一次"; }

	public void run(H h) {
		ImpVault.enter(h, "RPDTEST");
		h.world("还原没有余量字段的旧水晶", () -> {
			EscapeCrystal crystal = Dungeon.hero.belongings.getItem(EscapeCrystal.class);
			h.require(crystal.storedItems.remove("catalyst_balance"), "新档已写入独立余量");
			crystal.storedItems.put(EscapeCrystal.ENERGY, 20);
			Dungeon.hero.alchemyEnergy = 3.6f;
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.energy == 0 && Dungeon.hero.alchemyEnergy == 0),
				"封存的主线收益不能在宝库花掉");
		h.world("宝库内临时能量", () -> {
			Dungeon.energy = 7;
			Dungeon.hero.alchemyEnergy = 0.4f;
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.energy == 7 && Dungeon.hero.alchemyEnergy == 0.4f),
				"新档仅恢复宝库内余额，不重复封存");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.check(h.get(() -> Dungeon.energy == 23 && Dungeon.hero.alchemyEnergy == 0.6f),
				"返回主线兑付原有 3.6 点");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.energy == 23 && Dungeon.hero.alchemyEnergy == 0.6f),
				"离开宝库后再次读取不重复补发");
	}
}
