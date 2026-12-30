package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlashSeal implements Scenario {
	public String describe() { return "闪晶降级与破损纹章，取消、修复、重载和满包取回"; }

	private static void lower(Armor armor) {
		Reflect.setStatic(Item.class, "curUser", Dungeon.hero);
		Reflect.call(new FlashCrystal(), "downgrade", new Class[]{Item.class}, armor);
	}

	private static void ask(H h, Armor armor) {
		h.use(armor, "DETACH");
		h.frames(3);
		h.chooseOption(h.get(() -> armor.getToys().indexOf(armor.checkSeal())));
		h.frames(3);
		h.require(h.findWindow(WndOptions.class) != null, "摘下前需确认碎甲");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("强化两次，降级两次", () -> {
			Armor armor = Dungeon.hero.belongings.armor;
			armor.identify();
			armor.upgrade(2);
			lower(armor);
			h.check(armor.trueLevel() == 1 && !armor.heldBySeal(), "降到+1仍可正常拆卸");
			lower(armor);
			h.check(armor.trueLevel() == 0 && armor.heldBySeal() && armor.checkSeal().trueLevel() == 1,
					"降到0级时纹章仍有一级，继续支撑护甲");
			h.check(h.gameLogContains(Messages.get(FlashCrystal.class, "down", armor.name(), 0))
					&& !h.gameLogContains(Messages.get(Armor.class, "cracked")), "日志仅报告降级，护甲保留开裂详情");
		});
		h.saveAndReload();
		Hero hero = h.get(() -> Dungeon.hero);
		Armor armor = h.get(() -> hero.belongings.armor);
		BrokenSeal seal = h.get(armor::checkSeal);
		h.check(h.get(() -> armor.heldBySeal() && seal.attachedTo == armor
				&& armor.info().contains(Messages.get(Armor.class, "cracked"))), "读档后仍提醒摘下会碎甲");
		float before = h.get(hero::cooldown);
		ask(h, armor);
		h.chooseOption(0);
		h.frames(3);
		h.check(h.get(() -> armor.isEquipped(hero) && armor.checkSeal() == seal && !hero.belongings.backpack.contains(seal)
				&& before == hero.cooldown()), "保留不改变护甲、纹章与回合");
		h.world("先修复，再摘下", () -> {
			h.check(!armor.tryRemoveToy(hero, seal, new TieredToy.SplittingArrows()), "不能靠更换玩具无损拆下");
			armor.upgrade();
			h.check(armor.trueLevel() == 1 && !armor.heldBySeal() && !armor.info().contains(Messages.get(Armor.class, "cracked")),
					"升级修补裂痕");
			seal.detachFromArmor(hero);
			h.check(armor.trueLevel() == 0 && armor.isEquipped(hero) && hero.belongings.backpack.contains(seal),
					"修复后只扣掉纹章携带的一级");
			armor.requestAttachToy(hero, seal);
			lower(armor);
			armor.cursed = true;
		});
		ask(h, armor);
		h.chooseOption(1);
		h.frames(3);
		h.check(h.get(() -> armor.isEquipped(hero) && armor.checkSeal() == seal && armor.heldBySeal()
				&& hero.buff(BrokenSeal.WarriorShield.class) != null), "后续受诅咒而不能脱甲时保留纹章和效果");
		h.world("祛邪后填满背包，并在迟缓状态下拆卸", () -> {
			Buff.affect(hero, Slow.class, 8f);
			armor.cursed = false;
			Bag pack = hero.belongings.backpack;
			int free = pack.capacity() - pack.items.size();
			for (int n = 0; n < free; n++) h.require(new ClothArmor().collect(), "填满背包");
		});
		ask(h, armor);
		h.chooseOption(1);
		h.frames(5);
		h.check(h.get(() -> hero.belongings.armor == null && !hero.belongings.contains(armor)
				&& hero.buff(BrokenSeal.WarriorShield.class) == null && hero.cooldown() == before),
				"确认后移除穿戴甲和护盾，迟缓时不多扣或倒退回合");
		h.check(h.get(() -> seal.attachedTo == null && seal.trueLevel() == 1 && !hero.belongings.backpack.contains(seal)
				&& Dungeon.level.heaps.get(hero.pos) != null && Dungeon.level.heaps.get(hero.pos).peek() == seal),
				"满包只掉落原有的+1纹章");
	}
}
