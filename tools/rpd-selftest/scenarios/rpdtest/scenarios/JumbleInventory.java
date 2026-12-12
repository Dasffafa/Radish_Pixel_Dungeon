package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipmentTransmuter;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Artifact;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.HornOfPlenty;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class JumbleInventory implements Scenario {
	@Override
	public String describe() {
		return "杂散变身遵守双神器限制、保留副武器和快捷栏，处理合堆、失去背包及装满后的掉落";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		HornOfPlenty horn = h.give(new HornOfPlenty());
		TalismanOfForesight talisman = h.give(new TalismanOfForesight());
		h.useAndWait(horn, EquipableItem.AC_EQUIP);
		h.useAndWait(talisman, EquipableItem.AC_EQUIP);
		Dagger secondary = new Dagger();
		h.world("准备副武器与快捷键", () -> {
			hero.belongings.secondWep = secondary;
			secondary.activate(hero);
			Dungeon.quickslot.setSlot(6, secondary);
		});
		h.checkFatal(h.get(() -> hero.belongings.artifact == horn && hero.belongings.misc == talisman),
				"按正常流程佩戴两件神器");
		h.world("失去背包时变身", () -> {
			Buff.affect(hero, LostInventory.class);
			EquipmentTransmuter.transmuteAll(hero);
		});
		h.check(h.get(() -> hero.belongings.artifact == horn && hero.belongings.misc == talisman
				&& hero.belongings.secondWep == secondary && Dungeon.quickslot.getItem(6) == secondary),
				"失去背包不拆换装备");
		h.world("恢复背包并重复变身", () -> {
			Buff.detach(hero, LostInventory.class);
			int conflicts = 0;
			int stale = 0;
			Random.pushGenerator(113);
			try {
				for (int step = 0; step < 96; step++) {
					Artifact a = hero.belongings.artifact;
					Artifact b = (Artifact) hero.belongings.misc;
					Buff first = rpdtest.Reflect.get(a, "passiveBuff");
					Buff second = rpdtest.Reflect.get(b, "passiveBuff");
					EquipmentTransmuter.transmuteAll(hero);
					if (hero.belongings.artifact.getClass() == hero.belongings.misc.getClass()) conflicts++;
					if (hero.buffs().contains(first) || hero.buffs().contains(second)) stale++;
				}
			} finally {
				Random.popGenerator();
			}
			h.note("96 次变换，同名神器 " + conflicts + " 次，旧效果残留 " + stale + " 次");
			h.check(conflicts == 0, "不得同时装备两件同名神器");
			h.check(stale == 0, "旧神器被动完整卸除");
		});
		h.check(h.get(() -> hero.belongings.secondWep != null && hero.belongings.secondWep != secondary
				&& Dungeon.quickslot.getItem(6) == hero.belongings.secondWep), "副武器与快捷键交接");
		h.world("同级投掷物合堆", () -> {
			ThrowingStone existing = new ThrowingStone();
			ThrowingKnife old = new ThrowingKnife();
			existing.level(8);
			old.level(8);
			existing.quantity(3).collect();
			old.quantity(2).collect();
			Dungeon.quickslot.setSlot(7, old, Item.AC_THROW);
			ThrowingStone result = new ThrowingStone();
			result.level(8);
			result.copyStackFrom(old);
			EquipmentTransmuter.replaceEquipped(hero, old, result);
			h.check(existing.quantity() == 5 && Dungeon.quickslot.getItem(7) == existing, "合堆后快捷栏指向实际持有的一组");
		});
		h.world("背包满时主武器转为非装备物品", () -> {
			Bag pack = hero.belongings.backpack;
			while (pack.items.size() < pack.capacity()) pack.items.add(new Dagger());
			Item equipped = hero.belongings.weapon;
			Dungeon.quickslot.setSlot(8, equipped);
			WandOfMagicMissile result = new WandOfMagicMissile();
			EquipmentTransmuter.replaceEquipped(hero, equipped, result);
			h.check(hero.belongings.weapon == null && !hero.belongings.contains(result)
					&& Dungeon.level.heaps.get(hero.pos).items.contains(result)
					&& Dungeon.quickslot.getItem(8) == null, "满包时新物品留在脚下且不保留失效绑定");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.quickslot.getItem(6) == Dungeon.hero.belongings.secondWep
				&& Dungeon.quickslot.getItem(7) instanceof ThrowingStone && Dungeon.quickslot.getItem(7).quantity() == 5
				&& Dungeon.level.heaps.get(Dungeon.hero.pos).items.stream().anyMatch(i -> i instanceof WandOfMagicMissile)),
				"副武器、合堆和地面替换物读档一致");
	}
}
