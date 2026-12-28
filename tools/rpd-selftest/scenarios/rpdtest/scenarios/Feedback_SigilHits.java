package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Gorgon;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion.Sigil;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import rpdtest.Reflect;
import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_SigilHits implements Scenario {

	@Override
	public String describe() {
		return "印刻者的普攻只结算一次，已有烙印才追加一次真伤";
	}

	private static boolean forceHit;

	private static void aim(HitCheckEvent event) {
		if (!(event.getAttacker() instanceof Deminion)) return;
		if (forceHit) event.forceHit();
		else event.forceMiss();
	}

	public static class Target extends Rat {
		final ArrayList<DamageInfo> hits = new ArrayList<>();

		@Override
		public int drRoll() { return 0; }

		@Override
		public void damage(DamageInfo info) {
			hits.add(info);
			super.damage(info);
		}
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		Deminion caster = h.spawn(new Deminion(), Arena.c(8, 10));
		Target target = h.spawn(new Target(), Arena.c(9, 10));
		h.world("记录每个实际结算的伤害包", () -> {
			target.HP = target.HT = 300;
			target.state = target.PASSIVE;
			caster.state = caster.PASSIVE;
			caster.aggro(target);
			EventManager.registerSubscriber(HitCheckEvent.class, Feedback_SigilHits.class, "aim", 0);
			try {
				forceHit = true;
				caster.attack(target);
				checkHits(h, target, DamageType.PHYSICAL, false);
				h.check(target.buff(Sigil.class) == null, "普通近战不凭空施加烙印");
				Reflect.call(caster, "zap", new Class<?>[0]);
				checkHits(h, target, DamageType.MAGICAL, false);
				h.require(target.buff(Sigil.class) != null, "首次远程命中施加烙印");
				Reflect.call(caster, "zap", new Class<?>[0]);
				checkHits(h, target, DamageType.MAGICAL, true);
				Buff.affect(target, Barrier.class).setShield(100);
				int hp = target.HP;
				caster.attack(target);
				checkHits(h, target, DamageType.PHYSICAL, true);
				h.check(hp - target.HP == 8 && target.shielding() == 99, "普通伤害被盾挡下，真伤只扣八点生命");
				forceHit = false;
				caster.attack(target);
				Reflect.call(caster, "zap", new Class<?>[0]);
				h.check(target.hits.isEmpty(), "两种攻击未命中都不消耗生命或护盾");
				Buff.affect(target, Terror.class, 4f).object = caster.id();
				Buff.affect(target, Gorgon.Petrification.class);
				PotionOfHealing.cure(target);
				h.check(target.buff(Sigil.class) != null, "共用净化未扩大到烙印");
				new Mageroyal().activate(target);
				h.check(target.buff(Sigil.class) == null && target.buff(Terror.class) != null
						&& target.buff(Gorgon.Petrification.class) != null, "魔皇草清除烙印，保留恐惧与石化");
				Buff.detach(target, Terror.class);
				Buff.detach(target, Gorgon.Petrification.class);
				Buff.affect(target, Sigil.class, Sigil.DURATION);
				Buff.detach(target, Barrier.class);
				target.HP = 1;
				forceHit = true;
				caster.attack(target);
				h.check(!target.isAlive() && target.hits.size() == 1, "普攻击杀后没有追加伤害");
			} finally {
				EventManager.unregister(Feedback_SigilHits.class);
			}
		});
	}

	private void checkHits(H h, Target target, DamageType type, boolean marked) {
		boolean valid = target.hits.size() == (marked ? 2 : 1) && target.hits.get(0).getType() == type
				&& (!marked || (target.hits.get(1).getType() == DamageType.TRUE && target.hits.get(1).getDamage() == 8));
		h.check(valid, type + " 烙印=" + marked + " 实际段数=" + target.hits.size());
		target.hits.clear();
	}
}
