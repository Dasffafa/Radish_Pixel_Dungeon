package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.MetalPart;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.RegrowthBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;

import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerWorkshop implements Scenario {
	@Override
	public String describe() {
		return "工程师在背包里实际点选改装、取消、余额变化、爆破手合成、炼制与存档";
	}

	private static void chooseItem(H h, Item target) {
		WndBag initial = h.findWindow(WndBag.class);
		h.checkFatal(initial != null, "选择物品时打开背包");
		h.world("选择实际收纳袋", () -> {
			Bag active = rpdtest.Reflect.getStatic(WndBag.class, "lastBag");
			if (target.isEquipped(Dungeon.hero) || active.items.contains(target)) return;
			List<?> tabs = rpdtest.Reflect.get(initial, "tabs");
			for (Object tab : tabs) {
				Bag container = rpdtest.Reflect.get(tab, "bag");
				if (container.items.contains(target)) {
					rpdtest.Reflect.call(tab, "onClick", new Class<?>[0]);
					return;
				}
			}
		});
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.world("点选背包物品", () -> {
			Object content = rpdtest.Reflect.get(bag, "content");
			List<?> slots = rpdtest.Reflect.get(content, "members");
			for (Object slot : slots) {
				if (slot instanceof InventorySlot && ((InventorySlot) slot).item() == target) {
					h.checkFatal(((InventorySlot) slot).active, "目标格允许选取");
					rpdtest.Reflect.call(slot, "onClick", new Class<?>[0]);
					return;
				}
			}
			throw new AssertionError("背包内没有找到 " + target.name());
		});
		h.frames(3);
	}

	private static void chooseMod(H h, ModType type) {
		MetalPart.WndModify window = h.findWindow(MetalPart.WndModify.class);
		h.checkFatal(window != null, "改装面板打开");
		h.world("选择 " + type.name(), () -> {
			List<?> buttons = rpdtest.Reflect.get(window, "members");
			for (Object obj : buttons) {
				if (obj instanceof RedButton && ((RedButton) obj).text().startsWith(type.title())) {
					rpdtest.Reflect.call(obj, "onClick", new Class<?>[0]);
					return;
				}
			}
			throw new AssertionError("找不到改装选项 " + type.name());
		});
		h.frames(3);
		h.checkFatal(h.findWindow(WndOptions.class) != null, "改装确认框打开");
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		Hero hero = h.get(() -> Dungeon.hero);
		MetalPart parts = h.give(new MetalPart());
		h.world("工匠零件与能量", () -> {
			hero.subClass = HeroSubClasses.CRAFTSMAN;
			hero.talents.get(2).put(Talent.DURABLE_MODIFIES, 3);
			parts.quantity(12);
			Dungeon.energy = 10;
		});
		Item weapon = h.get(() -> hero.belongings.weapon);
		float before = h.now();
		h.use(parts, parts.defaultAction());
		chooseItem(h, weapon);
		h.screenshot("choose-mod");
		chooseMod(h, ModType.WEAPON_CONDUIT);
		h.screenshot("confirm-mod");
		h.chooseOption(1);
		h.check(h.now() == before && h.get(() -> parts.quantity() == 12 && Dungeon.energy == 10
				&& ModState.of(weapon) == null), "取消不消耗材料和时间");
		chooseMod(h, ModType.WEAPON_CONDUIT);
		h.world("确认前能量耗尽", () -> Dungeon.energy = 0);
		h.chooseOption(0);
		h.check(h.now() == before && h.get(() -> parts.quantity() == 12 && Dungeon.energy == 0
				&& ModState.of(weapon) == null), "确认时重新校验余额");
		h.world("补足能量", () -> Dungeon.energy = 10);
		chooseMod(h, ModType.WEAPON_CONDUIT);
		h.chooseOption(0);
		h.waitReady();
		h.check(h.now() == before + 1 && h.get(() -> parts.quantity() == 7 && Dungeon.energy == 8
				&& ModState.has(weapon, ModType.WEAPON_CONDUIT)), "安装只结算一次并耗一回合");
		h.check(h.get(() -> ModState.find(weapon, ModType.WEAPON_CONDUIT).max == 38
				&& ModState.info(weapon).contains("38/38") && !ModState.info(weapon).contains("25")),
				"耐用套件三级的实际耐久与详情一致");
		h.use(parts, parts.defaultAction());
		chooseItem(h, weapon);
		chooseMod(h, ModType.WEAPON_CONDUIT);
		WndOptions duplicate = h.findWindow(WndOptions.class);
		h.check(h.get(() -> !(Boolean) rpdtest.Reflect.call(duplicate, "enabled", new Class<?>[]{int.class}, 0)),
				"重复安装按钮不可用");
		h.closeWindows();
		h.world("爆破手", () -> {
			hero.subClass = HeroSubClasses.GRENADIER;
			hero.talents.get(2).put(Talent.ADDED_POWDER, 3);
		});
		h.use(parts, parts.defaultAction());
		chooseItem(h, parts);
		h.chooseOption(0);
		h.waitReady();
		Bomb made = h.get(() -> hero.belongings.getItem(Bomb.class));
		h.checkFatal(h.get(() -> made != null && made.level() == 1 && parts.quantity() == 4 && Dungeon.energy == 6),
				"选择零件自身制作一枚一级炸弹");
		PotionOfHealing reagent = h.give(new PotionOfHealing());
		h.use(made, Bomb.AC_ENHANCE);
		chooseItem(h, reagent);
		h.screenshot("confirm-recipe");
		h.chooseOption(0);
		h.waitReady();
		h.check(h.get(() -> !hero.belongings.contains(reagent) && !hero.belongings.contains(made)
				&& Dungeon.energy == 3 && hero.belongings.getItem(RegrowthBomb.class).level() == 1), "配方、费用与强化继承一致");
		h.saveAndReload();
		h.check(h.get(() -> ModState.has(Dungeon.hero.belongings.weapon, ModType.WEAPON_CONDUIT)
				&& ModState.info(Dungeon.hero.belongings.weapon).contains("38/38")
				&& Dungeon.hero.belongings.getItem(RegrowthBomb.class).level() == 1
				&& Dungeon.hero.belongings.getItem(MetalPart.class).quantity() == 4 && Dungeon.energy == 3), "读档保留改装、产物和剩余资源");
		h.check(rpdtest.HarnessLogger.missingTextKeys().isEmpty(), "无缺失文本 " + rpdtest.HarnessLogger.missingTextKeys());
	}
}
