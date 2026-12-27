package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bless;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlessAWP;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Heavy;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.Ultralight;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfKing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.GoldRadish;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.RiverCrystal;
import rpdtest.H;
import rpdtest.Scenario;

public class ArmorCurseLevels implements Scenario {
	public String describe() { return "沉重与超轻在地面、背包与身上的临时等级，纹章和装备增益"; }

	private void check(H h, Armor armor, String label, int expected) {
		h.check(armor.buffedLvl() == expected && armor.DRMax() == armor.DRMax(expected)
				&& armor.displayBlock(true) == armor.DRMax(expected),
				label + " 护甲实际等级 " + armor.buffedLvl() + " 预期 " + expected + "，防御 " + armor.DRMax());
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("对照临时等级", () -> {
			Hero hero = Dungeon.hero;
			LeatherArmor coat = new LeatherArmor();
			coat.identify();
			coat.inscribe(new Heavy());
			check(h, coat, "地面沉重", 1);
			h.require(coat.collect(), "取得皮甲");
			check(h, coat, "背包沉重", 1);
			coat.detachAll(hero.belongings.backpack);
			hero.belongings.armor = coat;
			check(h, coat, "身上沉重", 1);
			h.check(coat.STRReq() == coat.STRReq(1) + 2, "沉重按有效等级算力量，再加两点");
			coat.inscribe(new Ultralight());
			h.check(coat.DRMin() == -1 && coat.displayBlock(false) == 0 && coat.displayBlock(true) == 2,
					"超轻皮甲保留原来的掷骰范围，实际格挡最低为零");
			coat.level(3);
			check(h, coat, "身上超轻", 2);
			h.check(coat.STRReq() == coat.STRReq(2) - 2, "超轻按有效等级算力量，再减两点");
			coat.inscribe(null);
			BrokenSeal seal = new BrokenSeal();
			coat.affixSeal(seal);
			seal.setGlyph(new Heavy());
			check(h, coat, "没有精巧纹章时不激活纹章上的沉重", 3);
			hero.talents.get(1).put(Talent.RUNIC_TRANSFERENCE, 1);
			check(h, coat, "学会精巧纹章后应用沉重", 4);
			coat.inscribe(new Ultralight());
			check(h, coat, "护甲优先，两个位置不能重复计入", 2);
			coat.inscribe(null);
			seal.setGlyph(null);
			check(h, coat, "临时效果移除", 3);
			coat.inscribe(new Heavy());
			coat.level(8);
			Buff.affect(hero, Degrade.class, 4f);
			check(h, coat, "先降级后计入沉重", Degrade.reduceLevel(8) + 1);
			Buff.detach(hero, Degrade.class);
			RingOfKing king = new RingOfKing();
			king.level(2);
			hero.belongings.ring = king;
			king.activate(hero);
			check(h, coat, "叠加国王之戒", 12);
			RiverCrystal glass = new RiverCrystal();
			h.require(glass.collect(), "取得塑形玻璃");
			glass.level(2);
			int bonuses = glass.virtualLevel() + RingOfKing.updateMultiplier(hero);
			check(h, coat, "再加塑形玻璃", 9 + bonuses);
			Buff.affect(hero, BlessAWP.ArmorGetReady.class);
			check(h, coat, "再加护甲祝福", 10 + bonuses);
			coat.level(1);
			hero.talents.get(2).put(Talent.GIFT, 4);
			Buff.prolong(hero, Bless.class, 4f);
			check(h, coat, "先计入沉重，再计算神赐保底", 8 + bonuses);
			GoldRadish gold = new GoldRadish();
			h.require(gold.collect(), "取得黄金萝卜");
			check(h, coat, "固定等级只叠加一次诅咒", gold.fixedLevel(gold.buffedLvl()) + 1);
			h.check(coat.level() == 1, "临时等级不写入物品");
		});
	}
}
