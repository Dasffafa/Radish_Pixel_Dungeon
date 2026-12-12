package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RoundShield.GuardTracker;
import rpdtest.H;
import rpdtest.Scenario;

public class ShieldGuardSave implements Scenario {
	@Override
	public String describe() {
		return "圆盾成功格挡的标记在保存时不清零，读档后使用魔法或反击仍可结束防守";
	}

	private static GuardTracker guard() {
		return Dungeon.hero.buff(GuardTracker.class);
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		Rat rat = h.spawn(new Rat(), h.heroPos() + 1);
		h.world("还没格挡过的防守", () -> {
			Buff.prolong(Dungeon.hero, GuardTracker.class, 5f);
			Invisibility.dispel(Dungeon.hero);
		});
		h.checkFatal(h.get(() -> guard() != null && !guard().hasBlocked), "尚未格挡时不会被提前解除");
		GuardTracker current = h.get(ShieldGuardSave::guard);
		int before = h.get(() -> Dungeon.hero.HP);
		h.world("防守敌方攻击", () -> rat.attack(Dungeon.hero));
		h.checkFatal(h.get(() -> current.hasBlocked && Dungeon.hero.HP == before), "实际格挡后记录已生效");
		h.saveAndReload();
		h.check(h.get(() -> current.hasBlocked), "保存动作不改变原对象");
		h.check(h.get(() -> guard() != null && guard().hasBlocked), "读档保留格挡记录");
		h.world("进入反击结算", () -> Invisibility.dispel(Dungeon.hero));
		h.check(h.get(() -> guard() == null), "格挡后反击结束防守");
	}
}
