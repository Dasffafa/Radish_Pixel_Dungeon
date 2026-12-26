package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultPackedChair implements Scenario {
	public String describe() { return "月华背包里的轮椅在宝库蜕变或读档时按需取回，返程还到背包"; }

	public void run(H h) {
		h.newGame(HeroClasses.MOONLIGHT, "RPDTEST");
		h.world("可以独自行走的月华", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 10;
			hero.upgradeTalent(Talent.STRONG_BODY);
			hero.HP = hero.HT;
		});
		Wheelchair packed = h.get(() -> Wheelchair.equippedOn(Dungeon.hero));
		h.use(packed, Wheelchair.AC_UNEQUIP);
		h.waitReady();
		h.world("把轮椅留在主背包", () -> {
			h.require(Dungeon.hero.belongings.backpack.contains(packed), "已卸下");
			packed.level(2);
			Reflect.set(packed, "moveDistance", 117);
			Reflect.set(packed, "charge", 1);
			Dungeon.quickslot.setSlot(0, packed, Wheelchair.AC_EQUIP);
		});
		ImpVault.enterFromMain(h, 23);
		h.world("宝库内保留已用的快捷栏", () ->
				Dungeon.quickslot.setSlot(0, Dungeon.hero.belongings.getItem(EscapeCrystal.class)));
		h.saveAndReload();
		h.check(h.get(() -> !Wheelchair.needsWheelchair(Dungeon.hero)
				&& Dungeon.hero.belongings.getItem(Wheelchair.class) == null), "能走时不动封存的轮椅");
		MetamorphGrowth.replaceStrongBody(h);
		h.require(h.get(() -> Wheelchair.needsWheelchair(Dungeon.hero)), "换掉强壮肉体");
		for (int i = 0; i < 2; i++) {
			if (i == 1) {
				h.world("模拟旧档入库时连同轮椅一起封存", () -> {
					Wheelchair chair = Wheelchair.equippedOn(Dungeon.hero);
					if (chair != null) chair.onLoss(Dungeon.hero);
					Dungeon.hero.belongings.artifact = null;
				});
				h.saveAndReload();
			}
			Wheelchair chair = h.get(() -> Wheelchair.equippedOn(Dungeon.hero));
			h.check(h.get(() -> chair != null && chair.level() == 2 && (int)Reflect.get(chair, "moveDistance") == 117
					&& (int)Reflect.get(chair, "charge") == 1 && Dungeon.hero.buffs(Wheelchair.wheelchairCharge.class).size() == 1),
					i == 0 ? "失去天赋后当场取回轮椅" : "旧宝库档取回原轮椅");
			h.check(h.get(() -> Dungeon.quickslot.getItem(0) instanceof EscapeCrystal
					&& Dungeon.hero.belongings.weapon == null && Dungeon.hero.belongings.secondaryArmor == null),
					"不覆盖宝库快捷栏或提前恢复其他装备");
		}
		int dest = h.get(() -> Dungeon.hero.pos + Dungeon.level.width());
		h.tryTap(dest);
		h.check(h.get(() -> Dungeon.hero.pos == dest), "实走一格");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.getAllItems(Wheelchair.class).size() == 1
				&& Dungeon.hero.buffs(Wheelchair.wheelchairCharge.class).size() == 1), "重载不重复");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
		h.saveAndReload();
		h.world("物归原位", () -> {
			Hero hero = Dungeon.hero;
			Wheelchair chair = hero.belongings.getItem(Wheelchair.class);
			h.check(chair != null && hero.belongings.backpack.contains(chair) && Wheelchair.equippedOn(hero) == null
					&& hero.buffs(Wheelchair.wheelchairCharge.class).isEmpty()
					&& hero.belongings.getAllItems(Wheelchair.class).size() == 1 && (int)Reflect.get(chair, "moveDistance") == 118,
					"保留新行程，返程回主背包且不保留穿戴效果");
			h.check(Dungeon.quickslot.getItem(0) == chair && Wheelchair.AC_EQUIP.equals(Dungeon.quickslot.getAction(0)),
					"主线快捷栏绑定到归还的轮椅");
		});
	}
}
