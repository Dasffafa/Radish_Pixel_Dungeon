package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.EquipmentTransmuter;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFrost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Slippery;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Morello;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.WornShortsword;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisarmingTrap;
import rpdtest.H;
import rpdtest.Scenario;

public class Extra_MorelloSwap implements Scenario {

	public String describe() { return "秘典随主手变身、存读档、主副手切换、缴械和滑落及时增减容量"; }

	private void check(H h, int extra, String label) {
		Hero hero = Dungeon.hero;
		WandOfFrost wand = hero.belongings.getItem(WandOfFrost.class);
		Morello.MorelloCabala buff = hero.buff(Morello.MorelloCabala.class);
		h.check(extra == 0 ? buff == null : buff != null && buff.buffCharge() == extra, label + "，秘典被动状态");
		int expected = wand.initialCharges() + extra;
		h.check(wand.maxCharges == expected, label + "，查看前上限 " + wand.maxCharges + "，期望 " + expected);
	}

	private void change(Hero hero) {
		Morello tome = new Morello();
		tome.level(3);
		tome.levelKnown = false;
		EquipmentTransmuter.replaceEquipped(hero, hero.belongings.weapon, tome);
	}

	public void run(H h) {
		Arena.start(h);
		h.give(new WandOfFrost());
		h.world("杂散主手变身", () -> {
			Hero hero = Dungeon.hero;
			check(h, 0, "变身前");
			float start = hero.time;
			change(hero);
			h.require(hero.belongings.weapon instanceof Morello, "换成未鉴定的秘典");
			check(h, 4, "变为秘典");
			h.check(!hero.belongings.weapon.levelKnown && hero.time == start, "变身不鉴定，也不额外消耗时间");
			Buff.detach(hero, Morello.MorelloCabala.class);
		});
		h.saveAndReload();
		h.world("兼容旧档和反向变身", () -> {
			Hero hero = Dungeon.hero;
			check(h, 4, "修复缺少秘典被动的旧档");
			Buff.affect(hero, Morello.MorelloCabala.class);
			Morello.refreshWands(hero);
			WandOfFrost wand = hero.belongings.getItem(WandOfFrost.class);
			wand.curCharges = wand.maxCharges;
			EquipmentTransmuter.replaceEquipped(hero, hero.belongings.weapon, new WornShortsword());
			check(h, 0, "变回短剑");
			h.check(wand.curCharges == wand.initialCharges(), "移除额外容量时扣除多出的充能");
			Buff.affect(hero, Morello.MorelloCabala.class);
		});
		h.saveAndReload();
		h.world("清理旧档残留以及主副手切换", () -> {
			Hero hero = Dungeon.hero;
			check(h, 0, "移除残留被动");
			hero.subClass = HeroSubClasses.CHAMPION;
			hero.belongings.secondWep = new Morello();
			MeleeWeapon.Charger swap = Buff.affect(hero, MeleeWeapon.Charger.class);
			swap.doAction();
			h.require(hero.belongings.weapon instanceof Morello, "秘典切到主手");
			check(h, 2, "切入主手");
			swap.doAction();
			check(h, 0, "切回副手");
			change(hero);
			hero.belongings.secondWep.doUnequip(hero, true, false);
			check(h, 4, "卸下副手不会移除主手的加成");
		});
		h.waitReady();
		h.placeHero(Arena.c(9, 10));
		h.world("缴械和滑落", () -> {
			Hero hero = Dungeon.hero;
			DisarmingTrap trap = new DisarmingTrap();
			trap.set(hero.pos);
			trap.activate();
			h.require(hero.belongings.weapon == null, "确实被缴械");
			check(h, 0, "缴械后");
			hero.belongings.weapon = new WornShortsword();
			change(hero);
			EscapeCrystal crystal = new EscapeCrystal();
			crystal.storeHeroBelongings(hero);
			h.check(hero.buff(Morello.MorelloCabala.class) == null, "装备寄存期间无残留");
			crystal.restoreHeroBelongings(hero, null);
			check(h, 4, "宝库归还主手");
			((Morello)hero.belongings.weapon).enchant(new Slippery());
			check(h, 4, "滑落前");
			Buff.affect(hero, Slippery.SlipperyDrop.class).act();
			h.require(hero.belongings.weapon == null, "确实滑落");
			check(h, 0, "滑落后");
		});
		h.world("遗失与拾回", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.weapon = new WornShortsword();
			change(hero);
			WandOfFrost wand = hero.belongings.getItem(WandOfFrost.class);
			wand.keptThoughLostInvent = true;
			hero.resurrect();
			h.check(hero.buff(Morello.MorelloCabala.class) == null && wand.maxCharges == wand.initialCharges(),
					"遗失主手后，无额外容量");
		});
		h.saveAndReload();
		h.world("遗失主手期间读档", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.buff(Morello.MorelloCabala.class) == null, "未找回秘典时不补被动");
			KindOfWeapon lost = hero.belongings.weapon;
			h.require(lost instanceof Morello && hero.belongings.equippedWeapon() == null, "秘典确实还在遗失的背包中");
			DisarmingTrap trap = new DisarmingTrap();
			trap.set(hero.pos);
			trap.activate();
			h.check(hero.belongings.weapon == lost, "缴械不能移走遗失主手");
			((Morello)lost).enchant(new Slippery());
			Buff.affect(hero, Slippery.SlipperyDrop.class).act();
			h.check(hero.belongings.weapon == lost, "滑落不能移走遗失主手");
			new LostBackpack().doPickUp(hero, hero.pos);
		});
		h.waitReady();
		h.world("拾回背包", () -> check(h, 4, "找回主手与法杖"));
	}
}
