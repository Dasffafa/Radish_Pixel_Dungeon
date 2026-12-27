package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Blacksmith;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Bulk;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Shortsword;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.*;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.*;
import com.watabou.noosa.Gizmo;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ArmorHardening implements Scenario {
	public String describe() { return "铁匠硬化、护甲升级预览、读档与职业护甲转移"; }

	private void select(H h, Item item) {
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "进入背包");
		h.input("选择护甲", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(item), "护甲可选");
			bag.hide();
			selector.onSelect(item);
		});
	}

	private String preview(Item gear) {
		WndUpgrade wnd = new WndUpgrade(new ScrollOfUpgrade(), gear, false);
		List<Gizmo> children = Reflect.get(wnd, "members");
		StringBuilder text = new StringBuilder();
		for (Gizmo child : children) {
			if (child instanceof RenderedTextBlock) text.append(((RenderedTextBlock)child).text());
		}
		wnd.destroy();
		return text.toString();
	}

	private String message(String key, Object... args) {
		return Messages.get(WndUpgrade.class, key, args);
	}

	private void checkPreview(H h, Armor armor, int level, int chance) {
		armor.level(level);
		String warn = chance == 100 ? message("harden_lost") : message("harden", chance);
		h.check(preview(armor).contains(warn), "+" + level + " 预览 " + warn);
	}

	private void checkCurse(H h, Item gear) {
		gear.cursedKnown = false;
		gear.cursed = true;
		String unknown = preview(gear);
		h.check(!unknown.contains(message("remove_curse")) && !unknown.contains(message("cursed_weaken"))
				&& !unknown.contains(message("curse_stays")) && !unknown.contains(message("weaken_only")),
				"不泄露未发现的诅咒 " + gear.getClass().getSimpleName());
		gear.identify();
		h.check(preview(gear).contains(message("cursed_weaken")), "已知绑定和诅咒效果");
		gear.cursed = false;
		h.check(preview(gear).contains(message("remove_curse")), "已解绑只提示消除诅咒效果的概率");
		gear.cursed = true;
	}

	private void more(H h) {
		LeatherArmor coat = new LeatherArmor();
		coat.level(10);
		coat.inscribe(new Bulk());
		checkCurse(h, coat);
		coat.glyphHardened = true;
		String text = preview(coat);
		h.check(text.contains(message("weaken_only")) && text.contains(message("harden_lost"))
				&& !text.contains(message("remove_curse")), "硬化时只解除绑定，提示失去硬化");
		coat.upgrade();
		h.check(!coat.glyphHardened && !coat.cursed && coat.glyph instanceof Bulk, "消耗硬化时保留诅咒刻印");
		Shortsword sword = new Shortsword();
		sword.level(10);
		sword.enchant(new Annoying());
		checkCurse(h, sword);
		sword.enchantHardened = true;
		h.check(preview(sword).contains(message("weaken_only")), "诅咒武器适用硬化保护");
		sword.upgrade();
		h.check(!sword.enchantHardened && !sword.cursed && sword.enchantment instanceof Annoying, "消耗硬化时保留诅咒附魔");
		Dungeon.hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
		Dungeon.hero.talents.get(2).put(Talent.WET_ENCHANT, 3);
		sword.cursed = true;
		h.check(preview(sword).contains(message("weaken_only")), "濡湿三级保留诅咒附魔");
		sword.upgrade();
		h.check(!sword.cursed && sword.enchantment instanceof Annoying
				&& preview(sword).contains(message("curse_stays")), "濡湿三级升级后不再绑定，保留诅咒效果");
		sword.enchant(new Blazing());
		h.check(!preview(sword).contains(message("enchant_lost")), "濡湿保护时不误报附魔消失");
		sword.upgrade();
		h.check(sword.enchantment instanceof Blazing, "濡湿三级保留良性附魔");
		Dungeon.hero.talents.get(2).put(Talent.WET_ENCHANT, 2);
		h.check(preview(sword).contains(message("enchant_lost")), "濡湿二级明确提示失去附魔");
		sword.upgrade();
		h.check(sword.enchantment == null, "濡湿二级不保护附魔");
	}

	public void run(H h) {
		Arena.start(h);
		LeatherArmor source = h.give(new LeatherArmor());
		h.world("从铁匠购买硬化", () -> {
			Blacksmith.Quest.favor = 500;
			Blacksmith.Quest.hardens = 0;
			source.identify();
			GameScene.show(new WndBlacksmith(new Blacksmith(), Dungeon.hero));
		});
		WndBlacksmith blacksmith = h.findWindow(WndBlacksmith.class);
		h.input("点击硬化", () -> {
			List<Gizmo> children = Reflect.get(blacksmith, "members");
			for (Gizmo child : children) {
				if (child instanceof RedButton && ((RedButton)child).text().contains("500")
						&& ((RedButton)child).text().contains("硬化")) {
					Reflect.call(child, "onClick", new Class<?>[]{});
					return;
				}
			}
			h.require(false, "找不到硬化选项");
		});
		select(h, source);
		h.waitReady();
		h.world("未刻印时也标明硬化", () -> {
			h.require(source.glyphHardened && Blacksmith.Quest.favor == 0 && Blacksmith.Quest.hardens == 1, "支付500人情");
			h.check(source.info().contains(Messages.get(Armor.class, "hardened_no_glyph")), "已硬化但还没刻印");
			source.level(10);
			source.upgrade();
			h.check(source.glyphHardened, "空白护甲升级不消耗硬化");
			source.inscribe(new Stone());
			h.check(source.info().contains(Messages.get(Armor.class, "glyph_hardened")), "已有刻印时也标明硬化");
			checkPreview(h, source, 6, 10);
			checkPreview(h, source, 9, 80);
			checkPreview(h, source, 10, 100);
		});
		h.saveAndReload();
		LeatherArmor armor = h.get(() -> Dungeon.hero.belongings.getItem(LeatherArmor.class));
		h.require(armor != null && armor != source && armor.glyph instanceof Stone, "读回护甲刻印");
		h.check(armor.glyphHardened, "读档保留铁匠硬化");
		h.world("独立检查职业护甲转换", () -> {
			armor.glyphHardened = true;
			ClassArmor promoted = ClassArmor.upgrade(Dungeon.hero, armor);
			h.check(promoted.glyphHardened && promoted.glyph instanceof Stone, "转职保留硬化和刻印");
		});
		ClassArmor suit = h.give(new WarriorArmor());
		h.use(suit, ClassArmor.AC_TRANSFER);
		WndOptions prompt = h.findWindow(WndOptions.class);
		h.require(prompt != null, "确认转移");
		h.input("打开转移选择", () -> Reflect.call(prompt, "onSelect", new Class<?>[]{int.class}, 0));
		select(h, armor);
		h.waitReady();
		h.check(suit.glyphHardened && suit.glyph instanceof Stone, "转移保留来源护甲的硬化和刻印");
		h.world("确实移除硬化的升级仍必须保住刻印", () -> {
			suit.glyphHardened = true;
			suit.level(10);
			suit.upgrade();
			h.check(suit.level() == 11 && !suit.glyphHardened && suit.glyph instanceof Stone, "首次升级只消耗硬化");
			suit.upgrade();
			h.check(suit.level() == 12 && suit.glyph == null, "未硬化时按原规则失去刻印");
		});
		h.world("诅咒与濡湿", () -> more(h));
	}
}
