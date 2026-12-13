package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfIdentify;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MultiTool;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingSpike;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerLoadout implements Scenario {

	@Override
	public String describe() {
		return "核对工程师初始装备及军刀面板";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		h.world("开局物品和鉴定", () -> {
			PulseWand wand = Dungeon.hero.belongings.getItem(PulseWand.class);
			ThrowingSpike spike = Dungeon.hero.belongings.getItem(ThrowingSpike.class);
			MultiTool tool = Dungeon.hero.belongings.getItem(MultiTool.class);
			h.checkFatal(tool != null && tool == Dungeon.hero.belongings.weapon, "开局装备多用军刀");
			h.checkFatal(wand != null && wand.curCharges == 1 && wand.maxCharges == 1, "法杖开局一充能");
			h.check(Dungeon.hero.belongings.getItem(Food.class) != null
					&& Dungeon.hero.belongings.getItem(Waterskin.class) != null
					&& Dungeon.hero.belongings.getItem(VelvetPouch.class) != null, "口粮、水袋与绒布袋齐全");
			h.check(new ScrollOfIdentify().isKnown() && new ScrollOfRecharging().isKnown()
					&& new PotionOfParalyticGas().isKnown(), "鉴定、充能卷轴与麻痹药剂已识别");
			h.check(spike != null && spike.quantity() == 2, "两把飞刺");
			h.check(!Shopkeeper.canSell(tool), "多用军刀不可出售");
			h.check(tool.tier == 1 && tool.STRReq(0) == 10, "军刀初始1阶10力");
			for (int level : new int[]{0,1,3,10}) {
				h.check(tool.min(level) == 1+level && tool.max(level) == 7+level*2,
					"军刀+"+level+" 应为 "+(1+level)+" 至 "+(7+level*2));
			}
		});
	}
}
