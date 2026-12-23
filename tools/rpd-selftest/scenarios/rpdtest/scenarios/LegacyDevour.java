package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Aberforth;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class LegacyDevour implements Scenario {
	public String describe() { return "魔剑吞噬已装备武器、背包武器、取消、重复回调和负面效果时长存档"; }

	private WndBag.ItemSelector open(H h, Aberforth blade) {
		h.use(blade, Aberforth.AC_ADSORB);
		h.frames(5);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开吞噬背包");
		WndBag.ItemSelector selector = h.get(() -> Reflect.get(bag, "selector"));
		h.input("收起选择窗口", bag::hide);
		h.frames(4);
		return selector;
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		Hero hero = Dungeon.hero;
		Aberforth blade = h.give(new Aberforth());
		Greatsword sword = h.give(new Greatsword());
		int ht = hero.HT;
		float cooldown = hero.cooldown();
		Item equipped = h.get(() -> hero.belongings.weapon);
		WndBag.ItemSelector cancel = open(h, blade);
		h.world("取消后不再接受回调", () -> {
			cancel.onSelect(null);
			cancel.onSelect(sword);
			h.check(hero.HT == ht && hero.cooldown() == cooldown && hero.belongings.contains(sword), "取消不耗时不扣生命");
			equipped.cursed = true;
		});
		WndBag.ItemSelector cursed = open(h, blade);
		h.world("无法卸下的武器", () -> {
			cursed.onSelect(equipped);
			h.check(hero.HT == ht && hero.belongings.weapon == equipped && hero.cooldown() == cooldown, "卸装失败无消耗");
			equipped.cursed = false;
		});
		WndBag.ItemSelector choice = open(h, blade);
		h.input("吞噬已装备的武器", () -> choice.onSelect(equipped));
		h.waitReady();
		h.world("确认原件被消耗", () -> {
			h.check(hero.HT == ht - 8 && hero.belongings.weapon == null && !hero.belongings.contains(equipped)
					&& Reflect.get(blade, "adsorbedWeapon") == equipped, "只扣一次上限并移除主手武器");
			choice.onSelect(sword);
			h.check(hero.HT == ht - 8 && hero.belongings.contains(sword), "重复回调无效");
		});
		WndBag.ItemSelector stale = open(h, blade);
		h.world("过期选择", () -> {
			sword.detachAll(hero.belongings.backpack);
			stale.onSelect(sword);
			h.check(hero.HT == ht - 8, "装备已不在身上不扣生命");
			h.require(sword.collect(), "重拾巨剑");
		});
		WndBag.ItemSelector next = open(h, blade);
		h.input("吞噬背包巨剑", () -> next.onSelect(sword));
		h.waitReady();
		h.check(h.get(() -> hero.HT == ht - 16 && !hero.belongings.contains(sword)
				&& Reflect.get(blade, "adsorbedWeapon") == sword), "背包武器只消耗一次");
		h.saveAndReload();
		h.world("吞噬进度读档", () -> {
			Aberforth loaded = Dungeon.hero.belongings.getItem(Aberforth.class);
			h.check(Reflect.get(loaded, "adsorbedWeapon") instanceof Greatsword && loaded.max() == sword.max()
					&& Reflect.<Float>get(loaded, "aberforthDebuff") == 8f, "保留形态和两次增长的时长");
		});
	}
}
