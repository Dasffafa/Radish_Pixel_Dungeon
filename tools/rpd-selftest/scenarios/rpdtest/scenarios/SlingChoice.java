package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MakeshiftSlingshot;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickSlotButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SlingChoice implements Scenario {
	public String describe() { return "投石索可指定石子，按该颗的强化与附魔命中，取消不消耗"; }

	public static class Target extends Rat {
		ThrowingStone shot;
		@Override public int defenseSkill(Char enemy) { return 0; }
		@Override public int drRoll() { return 0; }
		@Override public int defenseProc(Char enemy, int damage) {
			shot = (ThrowingStone) Dungeon.hero.belongings.thrownWeapon;
			return damage;
		}
	}

	private void choose(H h, MakeshiftSlingshot sling, ThrowingStone stone) {
		h.use(sling, MakeshiftSlingshot.AC_USE);
		h.frames(3);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "多组石子需要选择");
		h.input("选中指定石子", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag, "selector");
			h.require(selector.itemSelectable(stone) && !selector.itemSelectable(sling), "只能选择石子");
			bag.hide();
			selector.onSelect(stone);
		});
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = h.get(() -> Dungeon.hero);
		MakeshiftSlingshot sling = h.give(new MakeshiftSlingshot());
		h.world("三条投石索", () -> sling.quantity(3));
		float start = h.now();
		h.use(sling, MakeshiftSlingshot.AC_USE);
		h.check(h.get(() -> sling.quantity() == 3) && h.now() == start, "无石子时不消耗");
		MagicalHolster holder = h.give(new MagicalHolster());
		ThrowingStone normal = h.give(new ThrowingStone());
		ThrowingStone strong = new ThrowingStone();
		h.world("两组不同等级、不同附魔", () -> {
			normal.quantity(3);
			strong.level(8);
			strong.enchant(new Projecting());
			strong.quantity(2);
			hero.STR = strong.STRReq();
			Reflect.set(hero, "critSkill", 0f);
		});
		h.give(strong);
		h.require(h.get(() -> holder.contains(normal) && holder.contains(strong)), "两组石子均位于魔法枪套");
		h.use(sling, MakeshiftSlingshot.AC_USE);
		h.frames(4);
		h.screenshot("pick");
		h.closeWindows();
		choose(h, sling, strong);
		h.input("取消瞄准", GameScene::cancelCellSelector);
		choose(h, sling, normal);
		h.input("自瞄", () -> GameScene.handleCell(hero.pos));
		h.check(h.get(() -> normal.quantity() == 3 && strong.quantity() == 2 && sling.quantity() == 3)
				&& h.now() == start, "关闭列表、取消选格、自瞄都不消耗");

		Target target = h.spawn(new Target(), hero.pos + 3);
		h.world("高血量目标", () -> {
			target.HP = target.HT = 5000;
			target.state = target.PASSIVE;
		});
		for (int count = 1; count >= 0; count--) {
			int hp = h.get(() -> target.HP);
			choose(h, sling, strong);
			h.selectCell(target.pos);
			h.waitReady();
			int damage = hp - h.get(() -> target.HP);
			int left = count;
			h.check(h.get(() -> target.shot != null && target.shot.trueLevel() == 8
					&& target.shot.enchantment instanceof Projecting && target.shot.quantity() == 1),
					"使用该颗石子本身的等级和附魔");
			h.check(damage >= 40 && damage <= 84 && damage % 4 == 0, "+8 石子四倍伤害，实扣 " + damage);
			h.check(h.get(() -> normal.quantity() == 3 && sling.quantity() == left + 1
					&& (left == 0 ? !holder.contains(strong) : strong.quantity() == left)),
					"只碎一颗选中石子，余 " + count + " 颗，普通石子不变");
		}
		h.world("普通石子", () -> hero.STR = normal.STRReq());
		h.use(sling, MakeshiftSlingshot.AC_USE);
		h.check(h.findWindow(WndBag.class) == null, "只有一组时直接瞄准");
		int hp = h.get(() -> target.HP);
		h.selectCell(target.pos);
		h.waitReady();
		int damage = hp - h.get(() -> target.HP);
		h.check(h.get(() -> normal.quantity() == 2 && !hero.belongings.contains(sling)
				&& target.shot.trueLevel() == 0 && target.shot.enchantment == null),
				"最后一条投石索使用一颗普通石子");
		h.check(damage >= 8 && damage <= 20 && damage % 4 == 0, "普通石子四倍伤害，实扣 " + damage);

		MakeshiftSlingshot quick = h.give(new MakeshiftSlingshot());
		int row = h.get(() -> Dungeon.level.width());
		Target blocker = h.spawn(new Target(), hero.pos + row + 1);
		Target behind = h.spawn(new Target(), hero.pos + row + 2);
		h.world("单组索敌石子，直线中间有其他单位", () -> {
			normal.enchant(new Projecting());
			blocker.state = blocker.PASSIVE;
			behind.state = behind.PASSIVE;
			blocker.HT = blocker.HP = behind.HT = behind.HP = 500;
		});
		h.use(quick, MakeshiftSlingshot.AC_USE);
		int aim = h.get(() -> QuickSlotButton.autoAim(behind, quick));
		h.check(aim == behind.pos, "快捷栏使用所选附魔石子的实际弹道");
		h.selectCell(aim);
		h.waitReady();
		h.check(h.get(() -> behind.HP < 500 && blocker.HP == 500 && normal.quantity() == 1),
				"穿过遮挡命中原目标，只消耗一颗");
	}
}
