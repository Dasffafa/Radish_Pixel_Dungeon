package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PlateArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Fluctuation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Refined;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CircleSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.utils.Bundle;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CollectorCards implements Scenario {
	public String describe() { return "收藏家收录装备、复制与存读档、显示加成和实际护盾"; }

	private Card collect(H h, Item gear) {
		Hero hero = Dungeon.hero;
		Card card = new Card(CardType.BLANK);
		h.world("持有空白卡", () -> hero.cardDeck.held = card);
		CardDrawer drawer = h.get(() -> hero.belongings.getItem(CardDrawer.class));
		h.require(drawer != null && h.get(() -> drawer.actions(hero).contains(CardDrawer.AC_TRANSFORM)), "收藏家有收录装备入口");
		if (gear instanceof PlateArmor) {
			float cooldown = h.get(hero::cooldown);
			h.use(drawer, CardDrawer.AC_TRANSFORM);
			h.frames(4);
			WndBag cancel = h.findWindow(WndBag.class);
			h.require(cancel != null, "抽卡器也能打开收录面板");
			h.input("取消收录", cancel::onBackPressed);
			h.frames(4);
			h.check(h.get(() -> hero.cardDeck.held == card && card.type == CardType.BLANK
					&& hero.belongings.contains(gear) && hero.cooldown() == cooldown), "取消保留手牌和装备，不消耗回合");
			h.use(drawer, CardDrawer.AC_TRANSFORM);
		} else {
			h.input("对自己使用空白卡", () -> CardEffects.play(hero, card, hero.pos));
		}
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开收录面板");
		h.world("收录装备", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(gear), "可收录已鉴定的装备");
			bag.hide();
			selector.onSelect(gear);
			h.check(!hero.belongings.contains(gear) && hero.cardDeck.held == card, "装备消耗一次，转换原卡");
		});
		h.waitReady();
		h.use(drawer, CardDrawer.AC_TRANSFORM);
		h.frames(4);
		h.check(h.findWindow(WndBag.class) == null && hero.cardDeck.held == card, "非空白卡不能重复收录");
		return card;
	}

	private void show(H h, Card card, String tag) {
		h.world("查看卡牌详情", () -> {
			WndTitledMessage wnd = new WndTitledMessage(new ItemSprite(card.type.image), card.name(), card.desc());
			GameScene.show(wnd);
			h.check(wnd.camera.height <= PixelScene.uiCamera.height && wnd.camera.width <= PixelScene.uiCamera.width,
					"卡牌详情完整显示 " + tag);
		});
		h.frames(8);
		h.screenshot(tag);
		h.closeWindows();
	}

	private void checkProjectiles(H h, String hint) {
		for (CardType type : new CardType[]{CardType.BLANK, CardType.ATTACK, CardType.GRAND_FINALE}) {
			h.check(h.get(() -> new Card(type).desc().contains(hint)), "卡面说明投空也算出牌 " + type);
		}
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Greatsword sword = h.give(new Greatsword());
		h.world("收藏家", () -> {
			Messages.setup(Languages.CHINESE);
			Dungeon.hero.subClass = HeroSubClasses.ILLUSIONIST;
			Dungeon.hero.lvl = 18;
			sword.level(2);
			sword.enchant(new Refined());
			h.require(sword.info().contains("0~0") && sword.displayDamage(false) == 11 && sword.displayDamage(true) == 63,
					"随身携带抽卡器时近战贡献为零，收录仍取原数值");
		});
		Card attack = collect(h, sword);
		h.world("核对收录数值", () -> {
			String text = attack.desc();
			h.check(text.contains("精制巨剑 +2") && text.contains("11-63") && text.contains("尚未学习"), "巨剑原面板，未加点时无额外伤害");
			h.check(new Card(CardType.ATTACK).desc().equals(CardType.ATTACK.desc()), "随机生成的攻击卡没有虚构的装备");
			for (int i = 1; i <= 3; i++) {
				Dungeon.hero.talents.get(2).put(Talent.CARD_ENCHANT, i);
				int bonus = new int[]{0, 6, 8, 12}[i];
				h.check(attack.desc().contains("伤害_+" + bonus + "_"), "精选藏品等级 " + i + " 按当前点数计算");
			}
			h.check(attack.desc().equals(attack.copy().desc()), "复制时保留装备数据");
			Dungeon.hero.cardDeck.playDone(attack);
		});
		show(h, attack, "sword");
		checkProjectiles(h, "投空");
		show(h, new Card(CardType.BLANK), "blank");
		PlateArmor armor = h.give(new PlateArmor());
		h.world("强化护甲", () -> {
			armor.level(1);
			armor.inscribe(new Swiftness());
		});
		Card defense = collect(h, armor);
		h.world("确认护甲数值", () -> {
			String text = defense.desc();
			h.check(text.contains("迅捷板甲 +1") && text.contains("收录时防御：_1-15_") && text.contains("护盾_+8_"), "板甲防御与额外护盾");
			Messages.setup(Languages.ENGLISH);
			h.check(attack.desc().contains("greatsword +2") && attack.desc().contains("+12 damage")
					&& defense.desc().contains("+8 shielding"), "英文装备名称与加成");
		});
		checkProjectiles(h, "empty tile");
		show(h, attack, "sword-en");
		show(h, new Card(CardType.BLANK), "blank-en");
		show(h, defense, "armor-en");
		h.world("恢复中文", () -> Messages.setup(Languages.CHINESE));
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		Card restored = hero.cardDeck.held;
		h.check(h.get(() -> restored != null && restored.desc().equals(defense.desc())
				&& hero.cardDeck.drawPile.get(0).desc().equals(attack.desc())), "手牌和抽牌堆读档后保留来源和加成");
		h.input("打出收录护甲的防御卡", () -> CardEffects.play(hero, restored, null));
		h.waitReady();
		h.check(h.get(() -> hero.buff(Barrier.class) != null && hero.buff(Barrier.class).shielding() == 11),
				"3点基础和8点额外护盾实际结算");
		Bundle old = new Bundle();
		old.put("type", "ATTACK");
		old.put("power", 1);
		old.put("gear_tier", 5);
		old.put("gear_level", 2);
		Card legacy = new Card();
		legacy.restoreFromBundle(old);
		h.check(h.get(() -> legacy.desc().contains("旧存档") && !legacy.desc().contains("巨剑")
				&& legacy.desc().contains("伤害_+12_")), "旧卡只显示已知阶数、等级和加成");
		show(h, legacy, "old");
		MagesStaff staff = h.give(new MagesStaff(new WandOfFrost()));
		String name = h.get(staff::name);
		Card magic = collect(h, staff);
		h.check(h.get(() -> magic.desc().contains(name) && !magic.desc().contains(Messages.NO_TEXT_FOUND)), "保留灌注魔杖的专属名称");
		Greatsword named = h.give(new Greatsword());
		h.world("自定义名称", () -> {
			hero.cardDeck.playDone(magic);
			named.customName = "星芒";
			named.level(2);
			named.enchant(new Fluctuation());
			h.require(named.info().contains("0~0") && named.displayDamage(false) == 4 && named.displayDamage(true) == 67, "波动巨剑 +2 的装备面板");
		});
		Card renamed = collect(h, named);
		h.check(h.get(() -> renamed.desc().contains("4-67") && renamed.desc().contains("伤害_+12_")), "波动影响记录的伤害范围，不改变加成");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.cardDeck.held.desc().contains("星芒")
				&& renamed.copy().desc().equals(Dungeon.hero.cardDeck.held.desc())), "保留自定义名称");

		CircleSword circle = new CircleSword();
		PlateArmor equipped = new PlateArmor();
		h.world("轮刃将已穿戴的护甲防御转成攻击", () -> {
			circle.identify();
			circle.augment = Weapon.Augment.DAMAGE;
			equipped.identify();
			equipped.level(1);
			Dungeon.hero.talents.get(2).put(Talent.SWORD_SHIELD_KNIGHT, 1);
			Dungeon.hero.belongings.weapon = circle;
			Dungeon.hero.belongings.armor = equipped;
			h.require(circle.info().contains("0~0") && circle.displayDamage(false) == 20
					&& circle.displayDamage(true) == 45 && equipped.info().contains("0~0"), "装备联动的面板");
		});
		Card converted = collect(h, circle);
		h.check(h.get(() -> converted.desc().contains("20-45") && Dungeon.hero.belongings.weapon == null
				&& equipped.info().contains("1~15")), "收录轮刃使用卸装前的面板");
		h.world("重新装备轮刃", () -> Dungeon.hero.belongings.weapon = new CircleSword());
		Card suppressed = collect(h, equipped);
		h.check(h.get(() -> suppressed.desc().contains("收录时防御：_0-0_") && suppressed.desc().contains("护盾_+8_")
				&& Dungeon.hero.belongings.armor == null), "转为攻击的防御按收录时面板显示，加成仍按永久等级");
	}
}
