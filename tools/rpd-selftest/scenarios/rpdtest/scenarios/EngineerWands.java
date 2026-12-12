package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfRegrowth;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfTransfusion;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import rpdtest.H;
import rpdtest.Scenario;

public class EngineerWands implements Scenario {
	@Override
	public String describe() {
		return "法杖改装的弹数、充能、施法耗时、伤害、自然回充与熔核耗尽";
	}

	public static class FixedMissile extends WandOfMagicMissile {
		int zaps;

		@Override
		public int damageRoll() {
			return 8;
		}

		@Override
		public void onZap(Ballistica shot) {
			zaps++;
			super.onZap(shot);
		}
	}

	private static ModState.Entry add(Wand wand, ModType type) {
		return ModState.ensure(wand).add(type, type.life, type.parts, type.energy > 0);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos();
		Rat rat = h.spawn(new Rat(), pos + 4);
		h.affect(rat, Paralysis.class, 100);
		FixedMissile wand = h.give(new FixedMissile());
		h.world("装配双牙棱镜", () -> {
			rat.HP = rat.HT = 500;
			add(wand, ModType.TWIN_FANG);
			add(wand, ModType.PRISM);
			wand.curCharges = 3;
		});
		float time = h.now();
		h.useOn(wand, Wand.AC_ZAP, rat.pos);
		h.note(h.get(() -> "弹数 " + wand.zaps + " 余量 " + wand.curCharges + " 目标生命 " + rat.HP));
		h.check(h.get(() -> rat.HP == 480 && wand.zaps == 2 && wand.curCharges == 1), "两发各 10 伤害，扣两点充能");
		h.check(h.now() - time == 1.5f && h.get(() -> ModState.find(wand, ModType.TWIN_FANG).left == 14
				&& ModState.find(wand, ModType.PRISM).left == 14), "只结算一次施法时间和改装耐久");
		h.useOn(wand, Wand.AC_ZAP, rat.pos);
		h.check(h.get(() -> wand.curCharges == 0 && wand.zaps == 3 && rat.HP == 470
				&& ModState.find(wand, ModType.TWIN_FANG).left == 14), "只剩一点充能时不连发，双牙不扣耐久");
		h.world("雀喉最后一次", () -> {
			wand.mods.clear();
			add(wand, ModType.FINCH_THROAT).left = 1;
			wand.curCharges = 1;
		});
		time = h.now();
		h.useOn(wand, Wand.AC_ZAP, rat.pos);
		h.check(h.now() - time == 0.5f && h.get(() -> ModState.of(wand) == null), "雀喉最后一次仍只耗半回合");
		WandOfFrost normal = h.give(new WandOfFrost());
		WandOfFrost boosted = h.give(new WandOfFrost());
		h.world("同型号空法杖同步充能", () -> {
			boosted.curCharges = normal.curCharges = 0;
			boosted.partialCharge = normal.partialCharge = 0;
			add(boosted, ModType.STATIC);
		});
		h.rest(2);
		h.check(h.get(() -> normal.partialCharge > 0
				&& Math.abs(normal.partialCharge * 2 - boosted.partialCharge) < 0.0001f), "静电自然充能速度翻倍");
		h.world("外部充能", () -> boosted.gainCharge(1));
		h.check(h.get(() -> boosted.curCharges == 1 && ModState.find(boosted, ModType.STATIC).left == 15),
				"直接充能不磨损静电");
		h.world("接近一次自然回充", () -> boosted.partialCharge = 0.999f);
		h.rest(1);
		h.check(h.get(() -> boosted.curCharges == 2 && ModState.find(boosted, ModType.STATIC).left == 14),
				"自然回复一点只磨损一次");
		WandOfRegrowth growth = h.give(new WandOfRegrowth());
		h.world("五点充能的再生法杖", () -> {
			growth.level(4);
			growth.curCharges = 5;
			add(growth, ModType.TWIN_FANG);
		});
		h.useOn(growth, Wand.AC_ZAP, pos - 4);
		h.check(h.get(() -> growth.curCharges == 2 && ModState.find(growth, ModType.TWIN_FANG).left == 14),
				"动态费用第一发耗二、第二发耗一");
		Rat ally = h.spawn(new Rat(), pos + 1);
		h.affect(ally, Paralysis.class, 100);
		WandOfTransfusion blood = h.give(new WandOfTransfusion());
		h.world("友方输血目标", () -> {
			ally.alignment = Char.Alignment.ALLY;
			Dungeon.hero.HP = Dungeon.hero.HT = 200;
			add(blood, ModType.PRISM);
		});
		h.useOn(blood, Wand.AC_ZAP, ally.pos);
		h.check(h.get(() -> Dungeon.hero.HP >= 190 && Dungeon.hero.HP < 200), "棱镜不放大输血自损");
		h.world("熔核最后一次", () -> {
			ally.die(Dungeon.hero);
			normal.curCharges = 2;
			add(normal, ModType.FUSION_CORE).left = 1;
		});
		h.check(h.get(() -> !normal.actions(Dungeon.hero).contains(Wand.AC_ZAP)
				&& normal.defaultAction().equals(Item.AC_THROW) && !normal.tryToZap(Dungeon.hero, rat.pos)),
				"熔核关闭施法，并将快捷槽切换为投掷");
		int hp = h.get(() -> rat.HP);
		int cell = h.get(() -> rat.pos);
		h.useOn(normal, Item.AC_THROW, cell);
		h.check(h.get(() -> normal.curCharges == 0 && hp - rat.HP >= 7 && hp - rat.HP <= 25
				&& !Dungeon.hero.belongings.contains(normal)), "熔核按现有充能爆发并移除法杖");
		h.check(h.get(() -> Dungeon.level.heaps.get(cell) != null
				&& Dungeon.level.heaps.get(cell).items.stream().anyMatch(i -> i instanceof ArcaneResin && i.quantity() == 2)
				&& !Dungeon.level.heaps.get(cell).items.contains(normal)), "最后一次留下对应数量的奥术聚酯");
	}
}
