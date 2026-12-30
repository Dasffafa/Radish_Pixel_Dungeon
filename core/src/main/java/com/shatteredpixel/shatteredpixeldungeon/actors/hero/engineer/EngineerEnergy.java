package com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.AlchemistsToolkit;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public final class EngineerEnergy {
	private EngineerEnergy() {}

	private static AlchemistsToolkit toolkit(Hero hero) {
		if (!EngineerRules.isEngineer(hero)) return null;
		AlchemistsToolkit kit = hero.belongings.getItem(AlchemistsToolkit.class);
		return kit != null && kit.readyToBrew(hero) ? kit : null;
	}

	public static int available(Hero hero) {
		AlchemistsToolkit kit = toolkit(hero);
		return Dungeon.energy + (kit == null ? 0 : kit.availableEnergy());
	}

	public static String paymentHint(Hero hero, int energy) {
		AlchemistsToolkit kit = toolkit(hero);
		if (energy <= 0 || kit == null || kit.availableEnergy() <= 0) return "";
		return "\n\n" + Messages.get(MetalPart.class, "toolkit_cost", Math.min(energy, kit.availableEnergy()));
	}

	// 确认时重新检查两种资源。先扣够零件，再按炼金界面的顺序用工具箱抵扣。
	public static boolean pay(Hero hero, int energy, MetalPart parts, int count) {
		if (hero == null || hero != Dungeon.hero || !hero.isAlive() || energy < 0 || count < 0) return false;
		AlchemistsToolkit kit = toolkit(hero);
		int stored = kit == null ? 0 : kit.availableEnergy();
		if (Dungeon.energy + stored < energy) return false;
		if (count > 0 && (parts == null || !parts.spendParts(hero, count))) return false;
		if (energy > 0 && stored > 0) energy = kit.consumeEnergy(energy);
		Dungeon.energy -= energy;
		return true;
	}
}
