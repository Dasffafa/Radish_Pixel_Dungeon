package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalMimic;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Thief;
import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.TalismanOfForesight;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.ChaliceOfBlood;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis.WndMetamorphChoose;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfMetamorphosis;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTransmutation;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class WheelchairRecovery implements Scenario {
	public String describe() { return "月华保留代步轮椅，旧档只取相邻地面轮椅，强壮肉体不受限"; }

	private boolean transmutable(Wheelchair chair) {
		return Reflect.call(new ScrollOfTransmutation(), "usableOnItem", new Class[]{Item.class}, chair);
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Hero hero = Dungeon.hero;
		int start = hero.pos;
		int cell = start + 1;
		Wheelchair chair = Wheelchair.equippedOn(hero);
		h.world("装备栏和背包都保护代步轮椅", () -> {
			h.require(chair != null && Wheelchair.needsWheelchair(hero), "需要轮椅");
			h.check(!chair.actions(hero).contains(Item.AC_THROW) && !chair.actions(hero).contains(Item.AC_DROP)
					&& !Shopkeeper.canSell(chair) && !transmutable(chair), "隐藏会失去轮椅的操作");
			chair.cast(hero, cell);
			h.check(chair.isEquipped(hero), "投掷快捷方式无效");
		});
		h.useAndWait(chair, Wheelchair.AC_UNEQUIP);
		Food ration = new Food();
		h.world("复现旧版地面轮椅", () -> {
			chair.execute(hero, Item.AC_DROP);
			h.require(hero.belongings.backpack.contains(chair) && !chair.actions(hero).contains(Item.AC_THROW),
					"允许卸下，不能从背包丢失");
			ArrayList<Item> before = new ArrayList<>(hero.belongings.backpack.items);
			hero.belongings.backpack.items.clear();
			hero.belongings.backpack.items.add(chair);
			try {
				Thief thief = new Thief();
				CrystalMimic mimic = new CrystalMimic();
				mimic.items = new ArrayList<>();
				h.require(!chair.unique && chair.level() == 0, "普通未升级轮椅");
				Reflect.call(thief, "steal", new Class[]{Hero.class}, hero);
				Reflect.call(mimic, "steal", new Class[]{Hero.class}, hero);
				h.check(thief.item == null && mimic.items.isEmpty() && hero.belongings.backpack.contains(chair),
						"代步轮椅放在包里也不会被窃贼或宝箱怪偷走");
			} finally {
				hero.belongings.backpack.items.clear();
				hero.belongings.backpack.items.addAll(before);
			}
			chair.level(3);
			chair.detachAll(hero.belongings.backpack);
			Heap heap = Dungeon.level.drop(chair, cell);
			Dungeon.level.drop(ration, cell);
			heap.type = Heap.Type.FOR_SALE;
			h.check(Wheelchair.withinReach(hero, heap) == null, "不取商品");
			heap.type = Heap.Type.HEAP;
			h.check(Wheelchair.withinReach(hero, Dungeon.level.drop(new Wheelchair(), start + 3)) == null,
					"不跨格取轮椅");
		});
		float before = h.now();
		h.tap(cell);
		h.check(h.get(() -> hero.pos == start && hero.belongings.getItem(Wheelchair.class) == chair
				&& chair.level() == 3 && Dungeon.level.heaps.get(cell).size() == 1
				&& Dungeon.level.heaps.get(cell).peek() == ration), "只取回那件轮椅，食物留在原地");
		h.check(h.now() - before == 1, "正常消耗拾取回合");
		h.useAndWait(chair, Wheelchair.AC_EQUIP);
		h.tap(start - 1);
		h.check(h.heroPos() == start - 1, "重新装备后能行走");
		h.world("可自行走动后", () -> {
			hero.lvl = 10;
			hero.upgradeTalent(Talent.STRONG_BODY);
			h.check(!Wheelchair.needsWheelchair(hero) && chair.actions(hero).contains(Item.AC_THROW)
					&& chair.actions(hero).contains(Item.AC_DROP) && Shopkeeper.canSell(chair)
					&& transmutable(chair), "恢复普通操作");
		});
		h.useAndWait(chair, Wheelchair.AC_UNEQUIP);
		h.world("轮椅还在背包里，但未必能换上", () -> {
			h.require(hero.belongings.artifact == null && hero.belongings.misc == null, "两个可用栏位");
			hero.belongings.artifact = new ChaliceOfBlood();
			hero.belongings.misc = new TalismanOfForesight();
			hero.belongings.artifact.cursed = hero.belongings.misc.cursed = true;
			h.check(!Wheelchair.canLoseStrongBody(hero), "两件神器都被诅咒时保留代步能力");
			hero.belongings.misc.cursed = false;
			h.check(Wheelchair.canLoseStrongBody(hero), "能换下其一时允许蜕变");
			hero.belongings.misc = new RingOfMight();
			hero.belongings.misc.cursed = true;
			h.check(Wheelchair.canLoseStrongBody(hero), "诅咒戒指可移至空的戒指栏");
			hero.belongings.artifact = null;
			hero.belongings.misc = null;
		});
		h.useAndWait(chair, Item.AC_DROP);
		h.walkTo(start - 5);
		h.require(h.get(() -> hero.belongings.getItem(Wheelchair.class) == null && hero.pos == start - 5),
				"离开原轮椅四格");
		h.use(h.give(new ScrollOfMetamorphosis()), Scroll.AC_READ);
		WndMetamorphChoose choose = h.findWindow(WndMetamorphChoose.class);
		h.require(choose != null, "可读蜕变秘卷");
		TalentButton current = h.get(() -> MetamorphGrowth.find(Reflect.get(Reflect.get(choose, "pane"), "panes"),
				Talent.STRONG_BODY));
		h.input("没有轮椅时试图蜕变强壮肉体", () -> Reflect.call(current, "onClick", new Class<?>[0]));
		h.frames(5);
		h.check(h.findWindow(WndMessage.class) != null && h.findWindow(WndMetamorphChoose.class) == choose
				&& h.get(() -> hero.hasTalent(Talent.STRONG_BODY)), "保留天赋点数并可改选");
		h.screenshot("keep-mobility");
	}
}
