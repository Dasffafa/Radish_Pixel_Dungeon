package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingKnife;
import rpdtest.H;
import rpdtest.Scenario;

public class DegradedGear implements Scenario {
	public String describe() { return "降级保留力量需求，赐福、神赐之礼与玻璃不绕过国王之戒的限制"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MAGE);
		ThrowingKnife knife = h.give(new ThrowingKnife());
		h.world("国王之戒与降级", () -> {
			Hero hero = Dungeon.hero;
			MagesStaff staff = new MagesStaff(new WandOfFireblast());
			staff.level(8);
			staff.updateWand(false);
			hero.belongings.weapon = staff;
			staff.activate(hero);
			ClothArmor coat = new ClothArmor();
			coat.level(8);
			hero.belongings.armor = coat;
			BlackBelt belt = new BlackBelt();
			hero.belongings.secondaryArmor = belt;
			knife.level(8);
			int charges = staff.wand.maxCharges;

			RingOfKing king = new RingOfKing();
			king.level(2);
			king.identify();
			hero.belongings.ring = king;
			king.activate(hero);
			h.require(staff.buffedLvl() == 11 && coat.buffedLvl() == 11 && staff.wand.buffedLvl() == 8,
					"戒指增强主手与护甲，杖芯仍是法杖");
			RiverCrystal crystal = new RiverCrystal();
			for (String extra : new String[]{"普通", "赐福", "神赐", "塑形玻璃", "高阶戒指"}) {
				int extraLevel = 0;
				switch (extra) {
					case "赐福":
						Buff.affect(hero, BlessAWP.WeaponGetReady.class);
						Buff.affect(hero, BlessAWP.ArmorGetReady.class);
						extraLevel = 1;
						break;
					case "神赐":
						hero.talents.get(2).put(Talent.GIFT, 4);
						break;
					case "塑形玻璃":
						h.require(crystal.collect(hero.belongings.backpack), "收好塑形玻璃");
						extraLevel = crystal.virtualLevel();
						break;
					case "高阶戒指":
						king.level(8);
						break;
				}

				int main = staff.STRReq(), armor = coat.STRReq(), sub = belt.STRReq(), missile = knife.STRReq();
				int normal = staff.buffedLvl();
				Buff.prolong(hero, Degrade.class, 30f);
				int expected = Degrade.reduceLevel(8) + extraLevel;
				h.check(staff.buffedLvl() == expected && coat.buffedLvl() == expected,
						extra + "状态下降级只保留独立加成");
				h.check(staff.STRReq() == main && coat.STRReq() == armor && belt.STRReq() == sub,
						extra + "状态下降级不改变已穿戴装备的力量需求");
				h.check(knife.STRReq() == missile, extra + "状态下降级不改变投武的力量需求");
				h.check(staff.wand.trueLevel() == 8 && staff.wand.maxCharges == charges,
						extra + "杖芯真实等级和容量不变");
				if (extra.equals("普通")) {
					h.check(staff.wand.buffedLvl() == 5, "杖芯按自身等级降级");
					h.check(king.statsInfo().contains("_0_") && king.statsInfo().contains("_3_"),
							"已鉴定的在用戒指区分被暂停的等级与保留的力量代价");
				}
				Buff.detach(hero, Degrade.class);
				h.check(staff.buffedLvl() == normal && coat.buffedLvl() == normal,
						extra + "驱散降级后恢复加成");
				Buff.detach(hero, BlessAWP.WeaponGetReady.class);
				Buff.detach(hero, BlessAWP.ArmorGetReady.class);
				hero.talents.get(2).remove(Talent.GIFT);
				if (hero.belongings.contains(crystal)) crystal.detach(hero.belongings.backpack);
			}
			king.level(2);
			Buff.affect(hero, BlessAWP.WeaponGetReady.class);
			Buff.affect(hero, BlessAWP.ArmorGetReady.class);
			Buff.prolong(hero, Degrade.class, 30f);
		});
		h.saveAndReload();
		h.world("降级存读和解除", () -> {
			Hero hero = Dungeon.hero;
			MagesStaff staff = (MagesStaff) hero.belongings.weapon;
			h.require(hero.buff(Degrade.class) != null && staff.wand != null, "保留降级与杖芯");
			h.check(staff.buffedLvl() == 6 && staff.wand.buffedLvl() == 5
					&& hero.belongings.armor.buffedLvl() == 6, "降级读档后赐福仍然只加一级");
			int req = staff.STRReq();
			Buff.detach(hero, Degrade.class);
			h.check(staff.buffedLvl() == 12 && staff.wand.buffedLvl() == 8
					&& hero.belongings.armor.buffedLvl() == 12 && staff.STRReq() == req,
					"驱散降级，保留赐福并恢复戒指，力量需求不变");
		});
	}
}
