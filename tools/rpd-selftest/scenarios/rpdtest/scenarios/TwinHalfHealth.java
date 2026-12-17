package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.GnollShamanKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Kinetic;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Random;
import com.watabou.utils.Signal;
import rpdtest.H;
import rpdtest.Scenario;
import rpdtest.Reflect;

public class TwinHalfHealth implements Scenario {
	public String describe() { return "双王半血停顿与恒动实战"; }

	public void run(H h) {
		Arena.start(h);
		GnollKing king = h.spawn(new GnollKing(), Arena.c(9, 10));
		GnollShamanKing priest = h.spawn(new GnollShamanKing(), Arena.c(11, 10));
		Rat target = Arena.dummy(h, Arena.c(8, 10));
		h.world("半血触发与重复受击", () -> {
			for (Mob boss : new Mob[]{king, priest}) {
				boss.HP = boss.HT / 2;
				float before = boss.cooldown();
				int[] log = {0};
				Signal.Listener<String> monitor = line -> {
					if (line.equals(GLog.WARNING + Messages.get(boss, "half_health"))) log[0]++;
					return false;
				};
				GLog.update.add(monitor);
				try {
					for (int i = 0; i < 2; i++) {
						boss.damage(DamageInfo.of(25, DamageType.PHYSICAL, Dungeon.hero, Dungeon.hero));
						h.check(boss.cooldown() == before + 1f, boss.name() + " 只停一回合 HP=" + boss.HP + " delay=" + (boss.cooldown()-before));
					}
					h.check(log[0] == 1, boss.name() + " 只提示一次");
				} finally {
					GLog.update.remove(monitor);
				}
			}
			h.check(priest.buff(Haste.class) != null, "祭司保留加速");
			h.require(king.buff(Kinetic.ConservedDamage.class).damageBonus() == 30, "酋长储存三十点");
			h.check(!king.attack(target, 1f, 0, 0) && king.buff(Kinetic.ConservedDamage.class) != null, "未命中保留储伤");
			int[] dealt = new int[2];
			for (int i = 0; i < 2; i++) {
				Random.pushGenerator(9382);
				try {
					int before = target.HP;
					king.attack(target, 1f, 0, Char.INFINITE_ACCURACY);
					dealt[i] = before - target.HP;
					h.check(king.buff(Kinetic.ConservedDamage.class) == null, "命中消耗储伤");
				} finally {
					Random.popGenerator();
				}
			}
			h.check(dealt[0] == dealt[1] + 30, "同种子两击只附加一次 " + dealt[0] + "/" + dealt[1]);
		});
		h.frames(8);
		h.screenshot("twin-flare");
		h.world("突刺冷却时绕开挡路单位", () -> {
			king.pos = Arena.c(10, 8);
			king.sprite.place(king.pos);
			target.pos = Arena.c(10, 9);
			target.sprite.place(target.pos);
			king.fieldOfView = new boolean[Dungeon.level.length()];
			Dungeon.level.updateFieldOfView(king, king.fieldOfView);
			king.state = king.HUNTING;
			king.aggro(Dungeon.hero);
			Reflect.set(king, "leapCooldown", 10f);
			king.state.act(true, false);
			h.check(king.pos != Arena.c(10, 8) && king.pos != target.pos, "不能隔人出刀时继续追击");
		});
	}
}
