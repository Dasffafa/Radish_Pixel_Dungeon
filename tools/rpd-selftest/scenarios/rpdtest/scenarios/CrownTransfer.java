package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipableItem;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ColdIronCoat;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.EnergyArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.WarriorArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Turtleir;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndChooseAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Gizmo;

import java.util.List;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CrownTransfer implements Scenario {
	public String describe() { return "皇冠窗口加冕、储能读档、转移确认与取消、换甲不叠加"; }

	static void choose(H h, KingsCrown crown) {
		h.use(crown, "WEAR");
		h.frames(5);
		WndChooseAbility panel = h.findWindow(WndChooseAbility.class);
		h.require(panel != null, "技能选择窗口");
		h.input("选择第一项技能", () -> {
			for (Gizmo child : Reflect.<List<Gizmo>>get(panel, "members")) {
				if (child instanceof RedButton) {
					Reflect.call(child, "onClick", new Class<?>[]{});
					return;
				}
			}
		});
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "确认加冕");
		h.chooseOption(0);
		h.waitReady();
	}

	private void transfer(H h, ClassArmor suit, Armor donor, boolean cancel) {
		h.use(suit, ClassArmor.AC_TRANSFER);
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "确认转移");
		h.chooseOption(0);
		h.frames(4);
		WndBag bag = h.findWindow(WndBag.class);
		h.require(bag != null, "打开背包选择要套用的护甲");
		h.input(cancel ? "取消转移" : "选择护甲", () -> {
			WndBag.ItemSelector selector = Reflect.get(bag,"selector");
			h.require(selector.itemSelectable(donor), "护甲可选");
			bag.hide();
			selector.onSelect(cancel ? null : donor);
		});
		h.frames(5);
		h.waitReady();
	}

	public void run(H h) {
		Arena.start(h);
		h.world("提高力量", () -> Dungeon.hero.STR = 28);
		EnergyArmor energy = h.give(new EnergyArmor());
		h.useAndWait(energy, EquipableItem.AC_EQUIP);
		KingsCrown crown = h.give(new KingsCrown());
		h.world("留下不到一轮的能源", () -> {
			energy.level(3);
			energy.energyLeft = 7;
			Reflect.set(energy, "chargeCount", 28);
			Buff.affect(Dungeon.hero, EnergyArmor.myShield.class).setShield(12);
		});
		choose(h, crown);
		h.check(h.get(() -> Dungeon.hero.armorAbility != null && !Dungeon.hero.belongings.contains(crown)
				&& Dungeon.hero.belongings.armor instanceof WarriorArmor), "获得英雄技能且消耗皇冠");
		h.check(h.get(() -> Dungeon.hero.buff(EnergyArmor.myShield.class) != null), "加冕不抹掉正在生效的能源盾");
		int left = h.get(() -> ((EnergyArmor)Armor.baseOf(Dungeon.hero.belongings.armor)).energyLeft);
		h.require(left == 6, "加冕只结算一轮能量，剩 " + left);
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		ClassArmor suit = (ClassArmor) hero.belongings.armor;
		EnergyArmor base = (EnergyArmor) Armor.baseOf(suit);
		h.check(base.energyLeft == left && hero.buff(EnergyArmor.chargeShield.class) != null,
				"读档保留剩余能源且没有白扣回合");
		h.check(h.get(() -> hero.buffs(ClassArmor.Charger.class).size() == 1
				&& hero.buffs(EnergyArmor.chargeShield.class).size() == 1), "充能与原甲效果各一个");
		h.rest(1);
		h.check(h.get(() -> base.energyLeft == left - 1 && hero.shielding() >= 20),
				"原甲计数接续到 30 回合并正常充盾，盾量 " + hero.shielding());
		h.world("检查等级变化", () -> {
			int before = base.energyLeft;
			suit.upgrade();
			h.check(base.energyLeft == before + 200, "升级补充一次能源");
			suit.degrade();
			h.check(base.energyLeft == before, "降级扣除一次能源");
			suit.level(5);
			h.check(base.energyLeft == before + 400, "设置等级按差值计算");
			GameScene.show(new WndInfoItem(suit));
		});
		h.frames(5);
		h.screenshot("crowned");
		h.closeWindows();
		h.useAndWait(suit, EquipableItem.AC_UNEQUIP);
		h.check(h.get(() -> hero.buff(EnergyArmor.myShield.class) == null && hero.buff(EnergyArmor.chargeShield.class) == null
				&& hero.buff(ClassArmor.Charger.class) == null), "卸下移除护盾及两类充能");
		ColdIronCoat coat = h.give(new ColdIronCoat());
		coat.level(2);
		float before = h.now(), charge = suit.charge;
		transfer(h, suit, coat, true);
		h.check(h.now() == before && h.get(() -> hero.belongings.contains(coat) && Armor.baseOf(suit) == base),
				"取消不耗时且双方都不变");
		transfer(h, suit, coat, false);
		h.check(h.now() == before + 1 && suit.charge == charge && !hero.belongings.contains(coat),
				"转移仅耗一回合，保留技能充能，消耗新原甲");
		h.useAndWait(suit, EquipableItem.AC_EQUIP);
		h.check(h.get(() -> hero.isImmune(Frost.class) && hero.buff(EnergyArmor.chargeShield.class) == null
				&& Armor.baseOf(suit) instanceof ColdIronCoat && suit.trueLevel() == 2),
				"只继承冷铁外套特性，不残留旧原甲");
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.armorAbility != null && Dungeon.hero.isImmune(Frost.class)
				&& Dungeon.hero.buff(EnergyArmor.chargeShield.class) == null), "重载不叠加旧原甲");

		// 保持职业甲穿在身上，从转移菜单直接换原甲。
		ClassArmor worn = (ClassArmor) Dungeon.hero.belongings.armor;
		h.require(h.get(() -> worn.actions(Dungeon.hero).contains(ClassArmor.AC_TRANSFER)), "穿在身上也允许转移");
		EnergyArmor battery = h.give(new EnergyArmor());
		h.world("准备耗尽的能源", () -> {
			battery.level(3);
			battery.energyLeft = 8;
			Reflect.set(battery, "chargeCount", 28);
		});
		float saved = worn.charge;
		transfer(h, worn, battery, false);
		h.check(h.get(() -> !Dungeon.hero.isImmune(Frost.class)
				&& Dungeon.hero.buffs(EnergyArmor.chargeShield.class).size() == 1
				&& Dungeon.hero.buffs(ClassArmor.Charger.class).size() == 1
				&& Math.abs(worn.charge - saved - .2f) < .001f), "穿着转移立即切换被动，充能只增加一回合");
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.buff(EnergyArmor.myShield.class) != null), "穿着转入能量胸甲能接着充盾");
		ColdIronCoat second = h.give(new ColdIronCoat());
		transfer(h, worn, second, true);
		h.check(h.get(() -> !Dungeon.hero.isImmune(Frost.class) && Dungeon.hero.buff(EnergyArmor.myShield.class) != null),
				"穿着取消转移不会摘除原有护盾");
		transfer(h, worn, second, false);
		h.check(h.get(() -> Dungeon.hero.buff(EnergyArmor.myShield.class) == null && Dungeon.hero.isImmune(Frost.class)
				&& Dungeon.hero.buff(EnergyArmor.chargeShield.class) == null), "穿着转出能量胸甲会立刻失去盾并获得免疫");
		Turtleir plate = h.give(new Turtleir());
		transfer(h, worn, plate, false);
		h.require(h.get(() -> Dungeon.hero.buff(Turtleir.Mass_Energy.class) != null), "穿着转入玄冥时重压已生效");
		h.world("转入玄冥后承伤", () -> {
			worn.proc(null, Dungeon.hero, 200);
			h.check(Dungeon.hero.buff(Turtleir.Mass_Energy.class).getLvl() == 1, "受击叠加重压");
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(Turtleir.Mass_Energy.class).getLvl() == 1
				&& !Dungeon.hero.isImmune(Frost.class)), "玄冥读档保持层数和当前被动");
	}
}
