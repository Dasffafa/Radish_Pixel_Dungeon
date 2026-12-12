package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipmentTransmuter;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfHaste;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import java.lang.reflect.Method;
import rpdtest.H;
import rpdtest.Scenario;

public class JumbleGear implements Scenario {
	@Override
	public String describe() {
		return "杂散变身正确交接护甲、纹章、戒指、成组投掷物与多动作快捷栏";
	}

	private static void swapProfessionItems(JumbleChangeBuff shift) {
		try {
			Method m = JumbleChangeBuff.class.getDeclaredMethod("transmuteClassSpecificItems", Dungeon.hero.getClass());
			m.setAccessible(true);
			m.invoke(shift, Dungeon.hero);
		} catch (ReflectiveOperationException ex) {
			throw new AssertionError(ex);
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		RingOfHaste old = h.give(new RingOfHaste());
		h.useAndWait(old, EquipableItem.AC_EQUIP);
		Armor armor = h.get(() -> Dungeon.hero.belongings.armor);
		BrokenSeal seal = h.get(armor::checkSeal);
		TieredToy.SplittingArrows toy = new TieredToy.SplittingArrows();
		h.world("升级纹章并装上玩具与改装", () -> {
			armor.upgrade();
			armor.attachToy(toy);
			ModState.ensure(armor).add(ModType.REINFORCE, 25, 5, false).left = 11;
			Dungeon.quickslot.setSlot(7, old, Item.AC_THROW);
			Dungeon.quickslot.setSlot(8, old, Item.AC_DROP);
		});
		h.checkFatal(h.get(() -> seal != null && seal.level() > 0 && armor.trueLevel() == 1), "已附着强化过的纹章");
		h.world("职业专属物品变身", () -> swapProfessionItems(new JumbleChangeBuff()));
		h.check(h.get(() -> armor.checkSeal() == null && seal.attachedTo == null && armor.trueLevel() == 0
				&& Dungeon.hero.buff(BrokenSeal.WarriorShield.class) == null), "纹章被替换后移除附着、转移等级和护盾");
		int count = h.get(JumbleGear::missiles);
		h.world("装备变身", () -> EquipmentTransmuter.transmuteAll(Dungeon.hero));
		h.check(h.get(() -> toy.attachedTo == Dungeon.hero.belongings.armor
				&& Dungeon.hero.belongings.armor.getToys().contains(toy)), "玩具随护甲交接");
		h.check(h.get(() -> {
			ModState.Entry mod = ModState.find(Dungeon.hero.belongings.armor, ModType.REINFORCE);
			return mod != null && mod.left == 11;
		}), "护甲改装及剩余耐久保留");
		h.check(h.get(() -> Dungeon.hero.buff(RingOfHaste.Haste.class) == null), "旧戒指效果已移除");
		h.check(h.get(() -> Dungeon.quickslot.getItem(7) == Dungeon.hero.belongings.ring
				&& Dungeon.quickslot.getItem(8) == Dungeon.hero.belongings.ring
				&& Item.AC_THROW.equals(Dungeon.quickslot.getAction(7)) && Item.AC_DROP.equals(Dungeon.quickslot.getAction(8))),
				"快捷栏跟随新物品并保留兼容动作");
		h.check(h.get(JumbleGear::missiles) == count && count > 1, "整组投掷物不会缩成一件");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.belongings.armor.hasToy(TieredToy.SplittingArrows.class)
				&& Dungeon.hero.buff(RingOfHaste.Haste.class) == null && missiles() == count), "装备变身后存读档一致");
	}

	private static int missiles() {
		int n = 0;
		for (Item item : Dungeon.hero.belongings) if (item instanceof MissileWeapon) n += item.quantity();
		return n;
	}
}
