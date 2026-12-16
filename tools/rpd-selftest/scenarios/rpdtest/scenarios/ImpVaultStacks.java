package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Chilling;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Tomahawk;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultStacks implements Scenario {
	public String describe() { return "宝库附魔飞斧在暂存、读档和交还后保持整组数量"; }

	private boolean wholeStack(Item item) {
		return item instanceof Tomahawk && item.quantity() == 3 && ((Tomahawk)item).enchantment instanceof Blazing;
	}

	private boolean hasBothStacks() {
		int ordinary = 0;
		int enchanted = 0;
		for (Item item : Dungeon.hero.belongings) {
			if (!(item instanceof Tomahawk)) continue;
			if (wholeStack(item)) enchanted += item.quantity();
			if (((Tomahawk)item).enchantment == null) ordinary += item.quantity();
		}
		return ordinary == 2 && enchanted == 3;
	}

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.give(new Tomahawk().quantity(2));
		ImpVault.enterFromMain(h, 19);
		ImpVault.takeStatue(h);
		Tomahawk axes = new Tomahawk();
		axes.quantity(3);
		axes.enchant(new Blazing());
		Item selected = h.give(axes);
		h.require(h.get(() -> wholeStack(selected)), "选中一组三把烈焰飞斧");
		ImpVault.leave(h, selected);
		h.check(h.get(() -> Imp.Quest.pendingStatue && wholeStack(Imp.Quest.reward)), "离开宝库时三把全部暂存");
		h.saveAndReload();
		h.check(h.get(() -> wholeStack(Imp.Quest.reward)), "读档保留三把飞斧和附魔");
		ImpVault.decide(h, 0);
		h.check(h.get(() -> hasBothStacks()
				&& Imp.Quest.reward == null && Imp.Quest.earnedShop()), "交还雕像获得整组三把烈焰飞斧");
		h.saveAndReload();
		h.check(h.get(this::hasBothStacks), "读档后原有两把普通飞斧与三把附魔飞斧不混堆");
		h.world("验证投掷回收和快捷栏", () -> {
			Tomahawk fire = null;
			for (Item item : Dungeon.hero.belongings) if (wholeStack(item)) fire = (Tomahawk) item;
			h.require(fire != null, "存在烈焰飞斧");
			Tomahawk frost = new Tomahawk();
			frost.enchant(new Chilling());
			h.check(!fire.isSimilar(frost) && !frost.isSimilar(fire), "不同附魔不混堆");
			Item one = fire.detach(Dungeon.hero.belongings.backpack);
			h.check(fire.quantity() == 2 && one.isSimilar(fire) && one.collect() && fire.quantity() == 3, "投出后同组仍能合并");
			Dungeon.quickslot.setSlot(2, fire, Item.AC_THROW);
			Item first = fire.detach(Dungeon.hero.belongings.backpack);
			Item second = fire.detach(Dungeon.hero.belongings.backpack);
			Item last = fire.detach(Dungeon.hero.belongings.backpack);
			h.check(Dungeon.quickslot.isPlaceholder(2), "扔出最后一把留下占位");
			h.require(frost.collect(), "获得寒霜飞斧");
			h.check(Dungeon.quickslot.isPlaceholder(2), "另一种附魔不会抢占原快捷栏");
			h.require(last.collect() && second.collect() && first.collect(), "三把均可收回");
			h.check(wholeStack(Dungeon.quickslot.getItem(2)) && Item.AC_THROW.equals(Dungeon.quickslot.getAction(2)),
					"重新拾取后绑定正确的附魔组和投掷操作");
		});
	}
}
