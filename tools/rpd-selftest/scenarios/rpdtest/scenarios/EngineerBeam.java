package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.MagicalHolster;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.PulseWand;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.AlarmTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import rpdtest.Reflect;

import rpdtest.H;
import rpdtest.Scenario;

public class EngineerBeam implements Scenario {

	@Override
	public String describe() {
		return "脉冲法杖成长、充能、越过沿途敌人选格及骇客落点范围";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		int pos = h.heroPos(), hit = pos + 2, aim = pos + 4;
		PulseWand wand = h.get(() -> Dungeon.hero.belongings.getItem(PulseWand.class));
		Rat blocker = h.spawn(new Rat(), hit);
		h.affect(blocker, Paralysis.class, 15);
		h.world("法杖成长和路径", () -> {
			Hero hero = Dungeon.hero;
			for (int level : new int[]{1, 4, 5, 14, 15, 29, 30}) {
				hero.lvl = level;
				wand.updateLevel();
				h.check(wand.level() == level / 5 && wand.maxCharges == 1,
						"英雄等级 " + level + " 时每五级成长且容量不变");
			}
			hero.lvl = 1;
			h.check(!wand.isUpgradable() && !new MagicalHolster().canHold(wand), "不可用升级卷轴强化或放入魔法筒袋");
			h.check(Reflect.<Float>get(Reflect.get(wand, "charger"), "scalingFactor") == 0.75f, "充能因数为 0.75");
			for (int trap : new int[]{hit + 1, aim}) {
				Level.set(trap, Terrain.TRAP);
				Dungeon.level.setTrap(new AlarmTrap().reveal(), trap);
			}
			Level.set(pos - 2, Terrain.WALL);
			h.check(wand.targetingPos(hero, pos - 4) != pos - 4, "基础射线不能穿墙");
			h.check(wand.targetingPos(hero, aim) == aim, "基础射线可以瞄准敌人身后的陷阱");
			wand.cursed = true;
			h.check(new Ballistica(pos, aim, wand.collisionProperties(aim)).collisionPos == hit, "诅咒仍按通用魔弹规则");
			wand.cursed = false;
		});
		h.zap(wand, aim);
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(aim))
				&& !TrapHack.isHacked(Dungeon.level.traps.get(hit + 1))
				&& blocker.buff(EngineerTalents.Coordinated.class) == null), "基础电弧只作用于指定落点");
		Rat neighbor = h.spawn(new Rat(), aim + 1);
		h.affect(neighbor, Paralysis.class, 15);
		h.world("骇客改用射弹", () -> {
			Dungeon.hero.subClass = HeroSubClasses.HACKER;
			wand.curCharges = 1;
			h.check(wand.targetingPos(Dungeon.hero, aim) == aim, "骇客预览落在选中的格子");
		});
		h.zap(wand, aim);
		h.check(h.get(() -> TrapHack.isHacked(Dungeon.level.traps.get(hit + 1))
				&& blocker.buff(EngineerTalents.Coordinated.class) == null
				&& neighbor.buff(EngineerTalents.Coordinated.class) != null), "仅影响落点九格的敌人和陷阱");
	}
}
