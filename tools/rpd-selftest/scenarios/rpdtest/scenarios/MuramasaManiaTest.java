package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AnkhInvulnerability;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa.MuramasaMania;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.Arena.c;

public class MuramasaManiaTest implements Scenario {

	public String describe() { return "村正只在能挥刀时限制行动，旧档和受控状态能解除"; }

	public void run(H h) {
		Arena.start(h);
		Muramasa blade = h.give(new Muramasa());
		PotionOfHealing potion = h.give(new PotionOfHealing());
		Food ration = h.give(new Food());
		h.world("装备与诅咒", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.setWeapon(new Sword());
			hero.belongings.weapon.cursed = true;
			h.check(!blade.doEquip(hero) && hero.buff(MuramasaMania.class) == null, "装备失败不发狂");
			hero.belongings.weapon.cursed = false;
			h.require(blade.doEquip(hero), "装备村正");
		});
		h.waitReady();
		h.world("空房", () -> {
			Hero hero = Dungeon.hero;
			h.check(hero.buff(MuramasaMania.class) == null, "没有近敌时不发狂");
			Rat crossing = new Rat() {
				@Override public boolean occupiesCell() { return false; }
			};
			crossing.pos = c(11, 10);
			Dungeon.level.mobs.add(crossing);
			Actor.add(crossing);
			try {
				h.check(hero.canAttack(crossing) && !Muramasa.refresh(hero), "不占格的近敌无法点选，不强制攻击");
			} finally {
				Actor.remove(crossing);
				Dungeon.level.mobs.remove(crossing);
			}
			h.require(blade.doUnequip(hero, true), "空房里可以卸刀");
		});
		h.waitReady();
		h.world("重新装备", () -> h.require(blade.doEquip(Dungeon.hero), "重新持刀"));
		h.waitReady();
		Rat rat = Arena.dummy(h, c(11, 10));
		h.world("近敌和无法攻击的目标", () -> {
			Hero hero = Dungeon.hero;
			Dungeon.observe();
			hero.ready();
			h.check(hero.buff(MuramasaMania.class) != null && !blade.doUnequip(hero, true), "近敌在场时不能卸刀");
			potion.execute(hero, Potion.AC_DRINK);
			h.check(hero.belongings.contains(potion), "不能喝药");
			int count = ration.quantity();
			h.check(!ration.executeFromUI(hero, null) && !ration.executeFromUI(hero, Food.AC_EAT)
					&& ration.quantity() == count, "背包和快捷动作都不能偷吃口粮");
			float before = hero.cooldown();
			hero.rest(false);
			h.check(hero.cooldown() == before && !hero.search(true), "不能等待或主动搜索");
			h.check(!hero.handle(c(9, 10)) && hero.curAction == null, "不能改点空地走开");
			Charm charm = Buff.affect(hero, Charm.class, 8f);
			charm.object = rat.id();
			h.check(!Muramasa.refresh(hero), "魅惑自己的敌人不触发疯狂");
			charm.detach();
			Terror fear = Buff.affect(hero, Terror.class, 8f);
			h.check(!Muramasa.refresh(hero), "恐惧时不强制近战");
			fear.detach();
			rat.invisible++;
			h.check(!Muramasa.refresh(hero), "隐形敌人不触发");
			rat.invisible--;
			rat.alignment = Char.Alignment.ALLY;
			h.check(!Muramasa.refresh(hero), "不攻击友军");
			rat.alignment = Char.Alignment.ENEMY;
			Buff.prolong(rat, AnkhInvulnerability.class, 3f);
			h.check(!Muramasa.refresh(hero), "无敌敌人不触发");
			Buff.detach(rat, AnkhInvulnerability.class);
			h.check(Muramasa.refresh(hero), "敌人重新可以攻击");
			h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "村正实际命中");
			Amok amok = rat.buff(Amok.class);
			h.check(amok != null && amok.cooldown() == 5, "命中施加五回合狂乱");
		});
		h.attack(rat.pos);
		h.world("刀下已无敌人", () -> {
			rat.destroy();
			Dungeon.hero.ready();
			h.check(Dungeon.hero.buff(MuramasaMania.class) == null, "目标消失后解除疯狂");
			Buff.affect(Dungeon.hero, MuramasaMania.class);
		});
		h.saveAndReload();
		h.check(h.get(() -> Dungeon.hero.buff(MuramasaMania.class) == null), "旧档在空房不残留疯狂");
		Rat ahead = Arena.dummy(h, c(13, 11));
		h.rest(1);
		h.check(h.get(() -> Dungeon.hero.buff(MuramasaMania.class) == null), "视野内的远敌不触发");
		h.tap(c(16, 10));
		h.check(h.get(() -> Dungeon.level.adjacent(Dungeon.hero.pos, ahead.pos)
				&& Dungeon.hero.buff(MuramasaMania.class) != null && Dungeon.hero.curAction == null),
				"连续移动经过敌人身边时停下");
		h.world("敌人隐形后重新选择行动", () -> {
			ahead.invisible++;
			h.check(Dungeon.hero.handle(c(10, 10)) && Dungeon.hero.buff(MuramasaMania.class) == null,
					"失去目标就能走开");
			Dungeon.hero.interrupt();
			ahead.destroy();
		});
		h.world("旧档卸刀", () -> h.check(Dungeon.hero.belongings.weapon.doUnequip(Dungeon.hero, true),
				"读档后能卸刀"));
		h.waitReady();
	}
}
