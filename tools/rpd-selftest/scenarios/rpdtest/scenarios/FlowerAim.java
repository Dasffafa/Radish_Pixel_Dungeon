package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.FireCrystalFlower;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.HitCheckEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.watabou.utils.Random;
import rpdtest.H;
import rpdtest.Scenario;

public class FlowerAim implements Scenario {
	@Override public String describe() { return "烙印改向、等距随机、多次反击、命中与精英的近战范围"; }

	private static Char aim;
	private static int shots;
	private static boolean miss, physical;
	private static void observe(HitCheckEvent event) {
		if (!(event.getAttacker() instanceof FireCrystalFlower)) return;
		aim = event.getDefender();
		physical = !event.isMagic() && event.getAccuracy() == event.getAttacker().attackSkill(aim);
		shots++;
		if (miss) event.forceMiss();
		else event.forceHit();
	}

	private void shoot(FireCrystalFlower flower) {
		aim = null;
		flower.damage(DamageInfo.physical(1, Dungeon.hero, new Dart()));
	}

	@Override public void run(H h) {
		Arena.start(h);
		FireCrystalFlower flower = h.spawn(new FireCrystalFlower(), Arena.c(15, 10));
		Char up = Arena.dummy(h, Arena.c(15, 7));
		Char down = Arena.dummy(h, Arena.c(15, 13));
		Char diagonal = Arena.dummy(h, Arena.c(18, 13));
		h.world("多目标弹道", () -> {
			flower.state = flower.PASSIVE;
			shots = 0;
			miss = true;
			EventManager.registerSubscriber(HitCheckEvent.class, FlowerAim.class, "observe", 0);
			Random.pushGenerator(7319);
			try {
				int hp = Dungeon.hero.HP;
				shoot(flower);
				h.check(aim == Dungeon.hero && physical && shots == 1 && Dungeon.hero.HP == hp
						&& Dungeon.hero.buff(Burning.class) == null, "普通近战精准，闪避时不受伤也不点燃");
				miss = false;
				Buff.prolong(up, Deminion.Sigil.class, 5);
				Buff.prolong(diagonal, Deminion.Sigil.class, 5);
				shoot(flower);
				h.check(aim == up && up.HP < up.HT && up.buff(Burning.class) != null, "同行列差三格，比对角三格近");
				Level.set(Arena.c(15, 9), Terrain.WALL);
				shoot(flower);
				h.check(aim == diagonal, "最近烙印被墙挡住，选下一个");
				Buff.detach(diagonal, Deminion.Sigil.class);
				shoot(flower);
				h.check(aim == Dungeon.hero, "没有可达的烙印时射向实际攻击者");
				Level.set(Arena.c(15, 9), Terrain.EMPTY);
				Buff.prolong(down, Deminion.Sigil.class, 5);
				int seen = 0;
				for (int i = 0; i < 24; i++) {
					shoot(flower);
					seen |= aim == up ? 1 : aim == down ? 2 : 4;
				}
				h.check(seen == 3 && shots == 28, "同回合每击都反击，等距离两边都有机会");
				Buff.detach(up, Deminion.Sigil.class);
				Buff.detach(down, Deminion.Sigil.class);
				flower.damage(DamageInfo.of(1, DamageType.BURNING_STATUS, Dungeon.hero, new Burning()));
				flower.damage(DamageInfo.of(1, DamageType.FIRE, Dungeon.hero, new FireCrystalFlower.ReflectedFireball()));
				h.check(shots == 28, "持续伤害和另一枚反击不递归");
				up.alignment = Char.Alignment.ALLY;
				Buff.affect(flower, ChampionEnemy.Giant.class);
				shoot(flower);
				h.check(flower.viewDistance == 2 && aim == Dungeon.hero, "巨型看两格，第三格不影响反击");
				Buff.detach(flower, ChampionEnemy.Giant.class);
				Buff.affect(flower, ChampionEnemy.Projecting.class);
				shoot(flower);
				h.check(flower.viewDistance == 4 && aim == null, "索敌能近战第三格，不再反击远处");
			} finally {
				Random.popGenerator();
				EventManager.unregister(FlowerAim.class);
			}
		});
		h.saveAndReload();
		h.world("精英读档", () -> {
			FireCrystalFlower saved = (FireCrystalFlower) Actor.findChar(flower.pos);
			h.check(saved.viewDistance == 4, "读档保留索敌视野");
			Buff.detach(saved, ChampionEnemy.Projecting.class);
			h.check(saved.viewDistance == 1, "词缀移除恢复一格");
		});
	}
}
