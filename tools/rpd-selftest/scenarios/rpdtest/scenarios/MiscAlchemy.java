package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.custom.testmode.generator.SpawnMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial;
import com.shatteredpixel.shatteredpixeldungeon.items.FlashCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.UnstableBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.ElixirOfFeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.Pickaxe;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.talentitem.MagicRoot;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.TrinketCatalyst;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Bundle;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MiscAlchemy implements Scenario {
	public String describe() { return "杂物生成器旧选择、炼金分类、切页和实际取物"; }

	private Class<?> selected(SpawnMisc tool) {
		int index = Reflect.get(tool, "selected");
		return Reflect.call(tool, "idToItem", new Class<?>[]{int.class}, index);
	}

	private void tap(H h, Component button) {
		Feedback_ChallengeTouch.tap(h, h.get(() -> button.camera().cameraToScreen(
				button.left()+button.width()/2, button.top()+button.height()/2)));
		h.frames(3);
	}

	private List<IconButton> buttons(Window win) {
		return Reflect.get(win, "buttonList");
	}

	private void take(H h, SpawnMisc tool, Window win, int index, Class<? extends Item> type) {
		tap(h, buttons(win).get(index));
		h.check(selected(tool) == type, "选中 " + type.getSimpleName());
		tap(h, Reflect.<Component>get(win, "RedButton_create"));
		h.check(h.get(() -> Dungeon.hero.belongings.getItem(type) != null), "背包收到 " + type.getSimpleName());
	}

	public void run(H h) {
		Arena.start(h);
		SpawnMisc tool = new SpawnMisc();
		h.world("兼容旧版", () -> {
			Bundle data = new Bundle();
			data.put("cate_selected", 12);
			data.put("item_quantity", 2);
			for (int index : new int[]{2, 7, 22}) {
				data.put("selected", index);
				SpawnMisc old = new SpawnMisc();
				old.restoreFromBundle(data);
				Class<?> expected = index == 2 ? FlashCrystal.class : index == 7 ? TrinketCatalyst.class : MagicRoot.class;
				h.check(selected(old) == expected, "旧物品 " + index);
			}
			data.put("alchemy_tab", true);
			data.put("cate_selected", 8);
			data.put("selected", 11);
			SpawnMisc old = new SpawnMisc();
			old.restoreFromBundle(data);
			h.check(selected(old) == DaughterWine.class, "新增两种药剂不移动原有的最后一格");
			data.put("cate_selected", 13);
			for (int index : new int[]{6, 7}) {
				data.put("selected", index);
				old.restoreFromBundle(data);
				h.check(selected(old) == (index == 6 ? UnstableBrew.class : UnstableSpell.class),
						"旧催化剂选择映射到对应替代品 " + index);
			}
			tool.execute(Dungeon.hero, "spawn");
		});
		h.frames(4);
		Window win = h.findWindow(Window.class);
		List<IconButton> tabs = Reflect.get(win, "cateButtonList");
		h.require(tabs.size() == 14, "两排分类");
		for (int tab = 0; tab < tabs.size(); tab++) {
			tap(h, tabs.get(tab));
			for (IconButton button : buttons(win)) {
				h.require(button.left() >= 0 && button.right() <= Reflect.<Integer>get(win, "width") && button.bottom() <= Reflect.<Integer>get(win, "height"),
						"物品按钮未越界 " + tab);
			}
		}
		tap(h, tabs.get(8));
		h.checkFatal(buttons(win).size() == 14, "秘药页共十四件");
		take(h, tool, win, 12, AquaBrew.class);
		take(h, tool, win, 13, ElixirOfFeatherFall.class);
		h.screenshot("brews");
		for (int tab : new int[]{13, 12, 13}) {
			tap(h, tabs.get(tab));
			List<IconButton> list = buttons(win);
			h.require(list.size() == (tab == 13 ? 14 : 20), "切换后仅保留当页按钮 " + list.size());
			if (tab == 12) {
				tap(h, list.get(17));
				h.check(selected(tool) == Pickaxe.class, "镐子");
				tap(h, list.get(18));
				h.check(selected(tool) == DarkGold.class, "暗金矿");
				take(h, tool, win, 19, MetalPart.class);
				h.screenshot("misc");
			}
		}
		int index = 6;
		for (Class<?> type : new Class<?>[]{UnstableBrew.class, UnstableSpell.class,
				AlchemyMaterial.LifeDew.class, AlchemyMaterial.SoulThread.class,
				AlchemyMaterial.ChargedCoil.class, AlchemyMaterial.StoneMarrow.class,
				AlchemyMaterial.DragonBlood.class, AlchemyMaterial.EmberHeart.class}) {
			take(h, tool, win, index++, type.asSubclass(Item.class));
		}
		h.screenshot("alchemy");
		h.world("保存选择", () -> {
			Bundle data = new Bundle();
			tool.storeInBundle(data);
			SpawnMisc copy = new SpawnMisc();
			copy.restoreFromBundle(data);
			h.check(selected(copy) == AlchemyMaterial.EmberHeart.class, "重载仍为火晶蕊");
		});
	}
}
