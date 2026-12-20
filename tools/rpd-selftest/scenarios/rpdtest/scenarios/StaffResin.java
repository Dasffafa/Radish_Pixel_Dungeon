package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.ArcaneResin;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class StaffResin implements Scenario {
	public String describe() { return "奇械师的老魔杖附魔、三选一、取消、材料不足与三级诅咒保护"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		Hero hero = h.get(() -> Dungeon.hero);
		MagesStaff staff = h.get(() -> hero.belongings.getItem(MagesStaff.class));
		h.world("奇械师", () -> {
			hero.lvl = 24;
			hero.subClass = HeroSubClasses.ARTIFICER;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			h.check(!staff.actions(hero).contains(MagesStaff.AC_UPDATE), "未点时没有附魔按钮");
			hero.upgradeTalent(Talent.MAGIC_WORKMAN);
			h.check(staff.actions(hero).contains(MagesStaff.AC_UPDATE), "一级解锁附魔");
		});
		h.use(staff, MagesStaff.AC_UPDATE);
		h.waitReady();
		h.check(h.get(() -> staff.enchantment == null), "缺聚酯时不附魔");
		ArcaneResin resin = h.give(new ArcaneResin());
		h.world("两份聚酯", () -> resin.quantity(2));
		h.use(staff, MagesStaff.AC_UPDATE);
		h.waitReady();
		Weapon.Enchantment first = h.get(() -> staff.enchantment);
		h.check(first != null && !first.curse() && h.get(() -> resin.quantity() == 1), "一级随机附魔，只消耗一份");
		h.world("二级", () -> hero.upgradeTalent(Talent.MAGIC_WORKMAN));
		h.use(staff, MagesStaff.AC_UPDATE);
		MagesStaff.WndEnchantSelect wnd = h.findWindow(MagesStaff.WndEnchantSelect.class);
		h.require(wnd != null, "二级打开选择窗口");
		Weapon.Enchantment[] choices = Reflect.get(wnd, "enchantments");
		h.check(choices.length == 3 && choices[0].getClass() != choices[1].getClass()
				&& choices[0].getClass() != choices[2].getClass() && choices[1].getClass() != choices[2].getClass(),
				"有三种不同的附魔");
		for (Weapon.Enchantment choice : choices) {
			h.check(choice.canEnchant(staff) && choice.getClass() != first.getClass(), "适用且排除当前附魔");
		}
		h.screenshot("resin");
		h.chooseOption(3);
		h.waitReady();
		h.check(h.get(() -> staff.enchantment == first && resin.quantity() == 1), "取消不扣材料也不换附魔");
		h.use(staff, MagesStaff.AC_UPDATE);
		wnd = h.findWindow(MagesStaff.WndEnchantSelect.class);
		h.require(wnd != null, "取消后仍能重新打开");
		Weapon.Enchantment[] next = Reflect.get(wnd, "enchantments");
		h.chooseOption(1);
		h.waitReady();
		h.check(h.get(() -> staff.enchantment == next[1] && hero.belongings.getItem(ArcaneResin.class) == null),
				"确认才消耗最后一份并赋予所选附魔");
		h.world("诅咒老魔杖", () -> staff.cursed = staff.cursedKnown = true);
		h.use(staff, MagesStaff.AC_ZAP);
		h.check(h.get(() -> staff.wand.cursed && staff.info().contains(Messages.get(MagesStaff.class, "cursed_wand"))),
				"二级仍有诅咒法术");
		h.input("取消选格", () -> GameScene.cancel());
		h.waitReady();
		h.world("三级", () -> hero.upgradeTalent(Talent.MAGIC_WORKMAN));
		h.check(h.get(() -> !staff.info().contains(Messages.get(MagesStaff.class, "cursed_wand"))),
				"三级检查面板不再错误提示诅咒法术");
		h.use(staff, MagesStaff.AC_ZAP);
		h.check(h.get(() -> !staff.wand.cursed && staff.cursed), "免疫诅咒法术但保留装备诅咒");
		h.input("取消选格", () -> GameScene.cancel());
		h.waitReady();
	}
}
