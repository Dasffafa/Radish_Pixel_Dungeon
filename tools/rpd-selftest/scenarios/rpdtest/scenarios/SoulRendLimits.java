package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CausticSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pylon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Slime;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.SoulRend;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import rpdtest.H;
import rpdtest.Scenario;

public class SoulRendLimits implements Scenario {
	public String describe() { return "夺灵附伤绕过单次限伤，保留主伤害、其他真伤和未激活电塔的规则"; }

	public void run(H h) {
		Arena.start(h);
		Pylon pylon = new Pylon();
		Mob[] targets = { new Slime(), new CausticSlime(), new DemonSpawner(), pylon };
		for (int i = 0; i < targets.length; i++) {
			Mob mob = targets[i];
			mob.HT = mob.HP = 500;
			mob.state = mob.PASSIVE;
			h.spawn(mob, Arena.c(9+i, 12));
		}
		h.world("核对主伤害与夺灵附伤", () -> {
			SoulRend rend = new SoulRend();
			Sword sword = new Sword();
			sword.enchant(rend);
			rend.proc(sword, Dungeon.hero, pylon, 400);
			h.check(pylon.HP == 500, "未激活的电塔仍然无敌");
			pylon.alignment = Char.Alignment.ENEMY;
			for (Mob mob : targets) {
				String name = mob.getClass().getSimpleName();
				mob.damage(new DamageInfo(40, DamageType.TRUE, Dungeon.hero, sword, sword));
				int taken = 500 - mob.HP;
				h.check(taken > 0 && taken < 40, name + " 普通真伤仍被限制，实际 " + taken);
				AttackBundle bundle = new AttackBundle(Dungeon.hero, mob,
						new DamageInfo(400, DamageType.PHYSICAL_NO_ARMOR, Dungeon.hero, sword, Dungeon.hero),
						sword, null, null, null);
				AttackBundle previous = AttackBundle.begin(bundle);
				try {
					sword.proc(Dungeon.hero, mob, 400);
				} finally {
					AttackBundle.end(previous);
				}
				h.require(bundle.getExtraDamages().size() == 1 && mob.HP == 500 - taken, name + " 夺灵只排队一次");
				int total = bundle.applyToTarget();
				int primary = bundle.getPrimaryDealt();
				h.check(primary > 0 && primary < 400, name + " 主伤害正常限制，实际 " + primary);
				h.check(total - primary == 40, name + " 夺灵应追加40，实际 " + (total-primary));
			}
			Mob slime = targets[0];
			Buff.affect(slime, Barrier.class).setShield(100);
			int before = slime.HP;
			rend.proc(sword, Dungeon.hero, slime, 0);
			h.check(slime.HP == before, "零伤害不触发夺灵");
			rend.proc(sword, Dungeon.hero, slime, 1);
			rend.proc(sword, Dungeon.hero, slime, 95);
			h.check(slime.HP == before - 11 && slime.shielding() == 100, "最少1点，10%四舍五入且不消耗护盾");
		});
	}
}
