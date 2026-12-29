package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.dict.Dict;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.CustomWeapon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnWeapon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.TestMelee;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon.Enchantment;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class RetiredEnchants implements Scenario {
	public String describe() { return "逆转、求生、嫉妒退出新产出，保留旧武器、旧位序和同名护甲刻印"; }

	private void checkChoices(H h) {
		CustomWeapon all = new CustomWeapon();
		all.setEnchant(-1L);
		String manual = Dict.description("weapon_ench3");
		for (Enchantment e : new Enchantment[]{new Jealousy(), new Survival(), new Reversal()}) {
			Class<? extends Enchantment> type = e.getClass();
			h.check(!Catalog.ENCHANTMENTS.items().contains(type) && !manual.contains(Messages.get(type, "desc"))
					&& !CustomWeapon.enchPrio.containsKey(type) && !all.hasEnchant(type, Dungeon.hero),
					type.getSimpleName() + " 不在图鉴、手册或自定义武器全选中");
			if (e instanceof Jealousy) {
				Bundle state = new Bundle();
				state.put("jealousy", 0.4f);
				e.restoreFromBundle(state);
			}
			Sword sword = new Sword();
			sword.enchant(e);
			h.require(sword.collect(), "保存旧剑");
		}
		Class<?> glyph = com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Survival.class;
		h.check(Catalog.GLYPHS.items().contains(glyph) && Arrays.asList(Armor.Glyph.rare).contains(glyph),
				"求生刻印仍可获得和查看");
	}

	private void checkCustom(H h) {
		CustomWeapon old = new CustomWeapon();
		Bundle mask = new Bundle();
		old.storeInBundle(mask);
		mask.remove("ench_classes");
		long bits = (1L << 7) | (1L << 14) | (1L << 50) | (1L << 51) | (1L << 57);
		mask.put("ench_on", bits);
		old.restoreFromBundle(mask);
		Bundle named = new Bundle();
		old.storeInBundle(named);
		h.check(named.getLong("ench_on") == bits && Arrays.equals(named.getClassArray("ench_classes"),
				new Class<?>[]{Jealousy.class, Survival.class, Reversal.class, Saturation.class, VoidRift.class}),
				"旧位序不因选项删除而移动");
		named.put("ench_on", 0L);
		old.restoreFromBundle(named);
		old.setEnchant(1L);
		h.check(old.hasEnchant(Blazing.class, null) && !old.hasEnchant(VoidRift.class, null)
				&& old.hasEnchant(Jealousy.class, null) && old.hasEnchant(Survival.class, null)
				&& old.hasEnchant(Reversal.class, null), "按类名恢复后，改动可选项不清除旧附魔");
		old.dispelAllEnch();
		old.setEnchant(-1L);
		h.check(!old.hasEnchant(Jealousy.class, null) && !old.hasEnchant(Survival.class, null)
				&& !old.hasEnchant(Reversal.class, null), "主动清空再全选不会重新生成旧附魔");
	}

	private void checkGenerators(H h, Item tool) {
		Bundle old = new Bundle();
		tool.storeInBundle(old);
		old.put("enchant_rarity", 3);
		for (int id : new int[]{5, 6, 7, 8, 9, 13}) {
			old.put("enchant_id", id);
			tool.restoreFromBundle(old);
			Bundle saved = new Bundle();
			tool.storeInBundle(saved);
			tool.restoreFromBundle(saved);
			Bundle again = new Bundle();
			tool.storeInBundle(again);
			Class<?> expected = id == 7 ? Refined.class : id == 9 ? Saturation.class : id == 13 ? VoidRift.class : null;
			h.check(expected == null ? again.getInt("enchant_rarity") == 0
					: again.getInt("enchant_rarity") == 3 && again.getClass("rare_enchantment") == expected,
					tool.getClass().getSimpleName() + " 旧罕见附魔编号 " + id);
		}
	}

	public void run(H h) {
		Arena.start(h);
		h.world("检查新选项和旧存档格式", () -> {
			checkChoices(h);
			checkCustom(h);
			checkGenerators(h, new TestMelee());
			checkGenerators(h, new SpawnWeapon());
		});
		h.saveAndReload();
		h.world("保留物品原有附魔", () -> {
			boolean jealousy = false, survival = false, reversal = false;
			for (Sword sword : Dungeon.hero.belongings.getAllItems(Sword.class)) {
				Enchantment e = sword.enchantment;
				jealousy |= e instanceof Jealousy && ((Jealousy)e).jealousy() == 0.4f;
				survival |= e instanceof Survival;
				reversal |= e instanceof Reversal;
			}
			h.check(jealousy && survival && reversal, "保留三把剑的原附魔及嫉妒进度");
		});
	}
}
