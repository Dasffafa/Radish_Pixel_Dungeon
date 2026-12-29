package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.Scroll;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfBlessGoTend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reaping;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndResurrect;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ReviveBonuses implements Scenario {
	public String describe() { return "实际读赐福卷轴、叠收割，用两种十字架复活再读档，核对赐福到期与收割上限"; }

	private void read(H h, int remaining) {
		h.input("阅读赐福卷轴", () -> {
			Hero hero = Dungeon.hero;
			ScrollOfBlessGoTend scroll = hero.belongings.getItem(ScrollOfBlessGoTend.class);
			h.require(scroll != null && scroll.quantity() == remaining + 1, "背包里有待使用的卷轴");
			scroll.execute(hero, Scroll.AC_READ);
		});
		h.frames(6);
		h.checkFatal(h.findWindow(WndOptions.class) == null, "读卷轴后直接赐福两件装备");
		h.waitReady();
		h.world("每次只消耗一张", () -> {
			ScrollOfBlessGoTend scroll = Dungeon.hero.belongings.getItem(ScrollOfBlessGoTend.class);
			h.check((scroll == null ? 0 : scroll.quantity()) == remaining, "剩余赐福卷轴 " + remaining);
		});
	}

	private void bonuses(H h, String label, int bless, int reaping) {
		h.world(label, () -> {
			Hero hero = Dungeon.hero;
			Weapon weapon = (Weapon) hero.belongings.weapon();
			h.require(weapon != null && hero.belongings.armor() != null, label + " 两件装备均在");
			h.check((hero.buff(BlessAWP.WeaponGetReady.class) != null) == (bless > 0)
					&& weapon.buffedLvl() == weapon.trueLevel() + bless, label + " 主手等级");
			h.check((hero.buff(BlessAWP.ArmorGetReady.class) != null) == (bless > 0)
					&& hero.belongings.armor().buffedLvl() == hero.belongings.armor().trueLevel() + bless, label + " 护甲等级");
			h.check(weapon.enchantment.panelFlatBonus(weapon, hero) == reaping
					&& weapon.enchantment.proc(weapon, hero, new Rat(), 5) == 5 + reaping, label + " 收割面板与附魔加伤一致");
		});
	}

	@Override public void run(H h) {
		Arena.start(h);
		h.world("收割三层", () -> {
			Hero hero = Dungeon.hero;
			Weapon sword = new WornShortsword().enchant(new Reaping());
			hero.belongings.setWeapon(sword);
			hero.belongings.armor = new ClothArmor();
			Rat rat = new Rat();
			rat.HP = 1;
			for (int n = 1; n <= 3; n++) {
				h.check(sword.enchantment.proc(sword, hero, rat, 5) == 5 + n, "新收割层数 " + n);
			}
		});
		h.give(new ScrollOfBlessGoTend().quantity(2));
		read(h, 1);
		bonuses(h, "一张同时赐福", 1, 3);
		read(h, 0);
		bonuses(h, "复活前", 1, 3);
		h.world("祝福十字架立即复活", () -> {
			Ankh ankh = new Ankh();
			ankh.bless();
			h.require(ankh.collect(), "携带祝福十字架");
			Hero hero = Dungeon.hero;
			hero.damage(DamageInfo.trueDamage(1000, hero));
			h.check(hero.isAlive() && hero.belongings.getItem(Ankh.class) == null, "祝福十字架已消耗");
		});
		h.rest(6);
		bonuses(h, "原地复活", 1, 3);
		h.world("普通十字架", () -> {
			h.require(new Ankh().collect(), "携带普通十字架");
			Dungeon.hero.damage(DamageInfo.trueDamage(1000, Dungeon.hero));
		});
		h.frames(8);
		WndResurrect wnd = h.findWindow(WndResurrect.class);
		h.require(wnd != null, "打开保留物品窗口");
		h.screenshot("ankh");
		// 死亡时不能走英雄的普通输入，在渲染线程点击复活窗口的确认按钮。
		h.get(() -> {
			Reflect.call(Reflect.get(wnd, "btnContinue"), "onClick", new Class<?>[0]);
			return null;
		});
		h.waitReady();
		h.frames(5);
		h.require(h.get(() -> Dungeon.hero.buff(LostInventory.class) != null), "丢失背包阶段");
		bonuses(h, "普通复活", 1, 3);
		h.saveAndReload();
		bonuses(h, "复活读档", 1, 3);
		h.world("非首领层胜利", GameScene::bossSlain);
		bonuses(h, "主线首领前", 1, 3);
		h.world("主线首领", () -> {
			int depth = Dungeon.depth;
			try {
				Dungeon.depth = 6;
				GameScene.bossSlain();
			} finally {
				Dungeon.depth = depth;
			}
		});
		bonuses(h, "首领战后", 0, 3);
		h.world("满层、换武器、投武合堆和移除收割", () -> {
			Hero hero = Dungeon.hero;
			Weapon weapon = (Weapon) hero.belongings.weapon();
			Rat rat = new Rat();
			rat.HP = 1;
			for (int n = 0; n < 12; n++) weapon.enchantment.proc(weapon, hero, rat, 5);
			h.check(weapon.enchantment.panelFlatBonus(weapon, hero) == 10, "收割仍上限十层");
			SpiritBow bow = new SpiritBow();
			bow.enchant(new Reaping());
			h.check(bow.info().contains("0/10") && bow.knockArrow().proc(hero, rat, 5) == 6
					&& bow.info().contains("1/10") && weapon.info().contains("10/10"),
					"箭的收割记在弓上，不共用近战层数");
			Shuriken star = new Shuriken();
			star.enchant(new Reaping());
			star.quantity(2);
			Shuriken split = (Shuriken) star.split(1);
			h.check(star.isSimilar(split), "同层投武能合堆");
			split.enchantment.proc(split, hero, rat, 5);
			h.check(!star.isSimilar(split) && split.info().contains("1/10") && star.info().contains("0/10"),
					"投武各自收割，异层不能合堆");
			weapon.enchant(null);
			weapon.enchant(new Reaping());
			h.check(weapon.info().contains("0/10") && bow.info().contains("1/10")
					&& hero.buff(Reaping.ReapingTracker.class) == null, "重附只重置这一把，英雄没有增益");
		});
	}
}
