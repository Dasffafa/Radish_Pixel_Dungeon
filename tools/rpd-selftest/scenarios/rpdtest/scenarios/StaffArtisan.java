package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import rpdtest.H;
import rpdtest.Scenario;

public class StaffArtisan implements Scenario {
	public String describe() { return "魔杖匠人四级额外两格、旧存档、秘典与回收换芯"; }

	private void checkCaps(H h, int artisan, int book, String label) {
		h.world(label, () -> {
			Hero hero = Dungeon.hero;
			int count = 0;
			for (MagesStaff staff : hero.belongings.getAllItems(MagesStaff.class)) {
				int base = staff.wand instanceof WandOfMagicMissile ? 4 : 10;
				int cap = base + artisan + book;
				int before = staff.wand.maxCharges;
				String status = staff.status();
				h.check(before == cap && status.endsWith("/" + cap) && staff.wand.maxCharges == cap,
						label + "，基础 " + base + "，查看前 " + before + "，显示 " + status);
				count++;
			}
			h.check(count == 2, label + "，两把老魔杖均在");
			Wand loose = hero.belongings.getItem(WandOfFrost.class);
			h.check(loose.maxCharges == loose.initialCharges() + book, label + "，普通法杖不享受天赋");
		});
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		MagesStaff staff = h.give(new MagesStaff(new WandOfFireblast()));
		h.give(new WandOfFrost());
		Morello book = h.give(new Morello());
		h.world("战斗法师的高等级老魔杖", () -> {
			Hero hero = Dungeon.hero;
			hero.lvl = 24;
			hero.STR = 30;
			hero.subClass = HeroSubClasses.BATTLEMAGE;
			Talent.initSubclassTalents(hero);
			hero.powerOfImp = true;
			Talent.initT4Talents(hero);
			staff.level(15);
			staff.updateWand(false);
			staff.wand.curCharges = 9;
			book.level(4);
			book.cursed = false;
			for (int i = 0; i < 3; i++) hero.upgradeTalent(Talent.MAGIC_WORKMAN);
			h.require(hero.pointsInTalent(Talent.MAGIC_WORKMAN) == 3, "确实点到三级");
		});
		checkCaps(h, 0, 0, "三级");
		h.world("点满", () -> {
			Dungeon.hero.upgradeTalent(Talent.MAGIC_WORKMAN);
			h.check(staff.wand.maxCharges == 12 && staff.wand.curCharges == 9, "点满立即变为9/12，无免费充能");
			staff.gainCharge(3);
			h.check(staff.wand.curCharges == 12, "额外两格可实际充入");
			staff.upgrade();
			h.check(staff.wand.curCharges == 12 && staff.wand.maxCharges == 12, "升级不吞充能或重复叠加");
			Dungeon.hero.talents.get(3).put(Talent.MAGIC_WORKMAN, 3);
			h.check(staff.status().equals("10/10"), "重置天赋后移除额外容量");
			Dungeon.hero.upgradeTalent(Talent.MAGIC_WORKMAN);
			staff.gainCharge(2);
			h.check(staff.status().equals("12/12"), "重新点满后充能正常");
		});
		checkCaps(h, 2, 0, "四级");
		h.useAndWait(book, EquipableItem.AC_EQUIP);
		checkCaps(h, 2, 4, "同时装备秘典");
		h.saveAndReload();
		checkCaps(h, 2, 4, "读档");
		Morello restored = h.get(() -> Dungeon.hero.belongings.getItem(Morello.class));
		h.useAndWait(restored, EquipableItem.AC_UNEQUIP);
		checkCaps(h, 2, 0, "卸下秘典");
		h.world("回收原杖并换芯", () -> {
			Hero hero = Dungeon.hero;
			hero.talents.get(1).put(Talent.WAND_PRESERVATION, 2);
			for (MagesStaff held : hero.belongings.getAllItems(MagesStaff.class)) {
				if (!(held.wand instanceof WandOfFireblast)) continue;
				Wand old = held.wand;
				h.check(old.curCharges == 12, "读档和卸下秘典后保留十二格");
				held.imbueWand(new WandOfFrost(), hero);
				h.check(held.wand.maxCharges == 12 && held.wand.curCharges == 12, "重新灌注可接收十二格");
				h.check(hero.belongings.contains(old) && old.maxCharges == old.initialCharges()
						&& old.curCharges <= old.maxCharges, "回收出的法杖不带老魔杖加成");
				return;
			}
			h.require(false, "高等级老魔杖仍在背包");
		});
	}
}
