package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.ItemArmorAttachable;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Stone;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Swiftness;
import com.shatteredpixel.shatteredpixeldungeon.items.toys.TieredToy;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SealGlyphTransfer implements Scenario {
	public String describe() { return "破损纹章贴附、保留刻印、取消和天赋共存"; }

	private static boolean empty(BrokenSeal seal) {
		return seal != null && Reflect.get(seal, "glyph") == null;
	}

	private static void attach(H h, BrokenSeal seal, Armor armor) {
		h.use(seal, ItemArmorAttachable.AC_ATTACH);
		selectArmor(h, armor);
	}

	private static void selectArmor(H h, Armor armor) {
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开护甲选择窗口");
		h.world("选择护甲", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(armor), "可以选择护甲");
			bag.hide();
			selector.onSelect(armor);
		});
		h.frames(4);
	}

	public void run(H h) {
		Arena.start(h);
		Armor armor = h.get(() -> Dungeon.hero.belongings.armor);
		BrokenSeal seal = h.get(armor::checkSeal);
		h.world("准备带刻印的同款宝库纹章", () -> {
			seal.detachFromArmor(Dungeon.hero);
			seal.setGlyph(new Stone());
			seal.upgrade();
		});
		int level = h.get(armor::trueLevel);
		h.require(h.get(() -> !Dungeon.hero.hasTalent(Talent.RUNIC_TRANSFERENCE) && armor.glyph == null
				&& Dungeon.hero.belongings.backpack.contains(seal)), "未点天赋，纹章在背包，护甲无刻印");
		attach(h, seal, armor);
		h.check(h.get(() -> armor.glyph instanceof Stone && empty(seal)
				&& armor.hasGlyph(Stone.class, Dungeon.hero)), "无天赋时刻印转到护甲且只生效一次");
		h.check(h.get(() -> armor.checkSeal() == seal && armor.trueLevel() == level + 1
				&& !Dungeon.hero.belongings.backpack.contains(seal)), "只贴附一次并传递一级强化");
		h.saveAndReload();
		Armor worn = h.get(() -> Dungeon.hero.belongings.armor);
		BrokenSeal carried = h.get(worn::checkSeal);
		h.check(h.get(() -> worn.glyph instanceof Stone && empty(carried)), "读档后刻印在护甲上");
		h.world("拆下后给纹章另一种刻印", () -> {
			carried.detachFromArmor(Dungeon.hero);
			h.check(worn.glyph instanceof Stone && empty(carried) && worn.trueLevel() == level, "拆下只返还升级，不复制刻印");
			worn.inscribe(new Stone());
			carried.inscribe(new Swiftness());
		});
		attach(h, carried, worn);
		h.require(h.findWindow(WndOptions.class) != null, "不同刻印时可以二选一");
		h.screenshot("seal-choice");
		h.closeWindows();
		h.check(h.get(() -> worn.glyph instanceof Stone && worn.checkSeal() == null && !empty(carried)
				&& Dungeon.hero.belongings.backpack.contains(carried) && worn.trueLevel() == level), "取消不消耗纹章或更改护甲");
		attach(h, carried, worn);
		h.chooseOption(0);
		h.check(h.get(() -> worn.glyph instanceof Stone && worn.checkSeal() == carried && empty(carried)), "保留原护甲刻印");
		h.world("准备已挂满的护甲", () -> {
			carried.detachFromArmor(Dungeon.hero);
			carried.inscribe(new Swiftness());
			worn.attachToy(new TieredToy.SplittingArrows());
			worn.attachToy(new TieredToy.SplittingArrows());
		});
		ItemArmorAttachable first = h.get(() -> worn.getToys().get(0));
		attach(h, carried, worn);
		h.require(h.findWindow(Armor.WndReplaceToy.class) != null, "挂满时先选择替换物品");
		h.chooseOption(0);
		h.frames(3);
		h.require(h.findWindow(WndOptions.class) != null, "替换时也需决定刻印");
		h.closeWindows();
		h.check(h.get(() -> first.attachedTo == worn && worn.toyCount() == 2 && worn.checkSeal() == null
				&& worn.glyph instanceof Stone && !empty(carried) && Dungeon.hero.belongings.backpack.contains(carried)),
				"第二步返回不会提前卸掉玩具或消耗刻印");
		attach(h, carried, worn);
		h.chooseOption(0);
		h.chooseOption(1);
		h.check(h.get(() -> worn.glyph instanceof Swiftness && empty(carried) && worn.checkSeal() == carried
				&& first.attachedTo == null && Dungeon.hero.belongings.backpack.contains(first)
				&& worn.trueLevel() == level + 1), "选纹章刻印后只替换指定玩具并返还原物品");

		LeatherArmor spare = h.give(new LeatherArmor());
		h.world("同种刻印", () -> {
			carried.detachFromArmor(Dungeon.hero);
			carried.inscribe(new Swiftness());
			spare.identify();
			spare.inscribe(new Swiftness());
		});
		attach(h, carried, spare);
		h.check(h.findWindow(WndOptions.class) == null && h.get(() -> spare.glyph instanceof Swiftness
				&& empty(carried) && spare.checkSeal() == carried), "相同刻印不弹重复选项，也不叠加");
		h.world("点出精巧纹章", () -> {
			Hero hero = Dungeon.hero;
			carried.detachFromArmor(hero);
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			carried.inscribe(new Stone());
		});
		attach(h, carried, worn);
		h.check(h.findWindow(WndOptions.class) == null && h.get(() -> worn.glyph instanceof Swiftness
				&& carried.getGlyph() instanceof Stone && worn.hasGlyph(Stone.class, Dungeon.hero)), "点出天赋后两种刻印共存");
		h.saveAndReload();
		Armor a = h.get(() -> Dungeon.hero.belongings.armor);
		BrokenSeal s = h.get(a::checkSeal);
		h.world("有天赋时读档与拆卸", () -> {
			Hero hero = Dungeon.hero;
			h.check(a.glyph instanceof Swiftness && s.getGlyph() instanceof Stone, "读档保留两种刻印");
			s.detachFromArmor(hero);
			h.check(a.glyph instanceof Swiftness && s.getGlyph() instanceof Stone, "拆卸不让护甲刻印覆盖纹章自带刻印");
		});

		attach(h, s, a);
		ClassArmor suit = h.give(new WarriorArmor());
		h.use(suit, ClassArmor.AC_TRANSFER);
		h.chooseOption(0);
		selectArmor(h, a);
		h.waitReady();
		h.world("职业护甲接手来源甲的纹章", () -> {
			h.check(a.checkSeal() == null && suit.checkSeal() == s && s.attachedTo == suit
					&& suit.trueLevel() == level + 1, "来源甲的纹章只转移一次，强化等级不重复计算");
			s.detachFromArmor(Dungeon.hero);
			h.check(suit.trueLevel() == level && suit.glyph instanceof Swiftness && s.getGlyph() instanceof Stone,
					"转移再拆下后，基础等级和两种刻印不变");
		});
	}
}
