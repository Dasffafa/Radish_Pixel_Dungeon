package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GoblinRider;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.Gizmo;
import rpdtest.Probe;
import rpdtest.Reflect;
import java.util.List;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_GoblinTurns implements Scenario {

	@Override
	public String describe() {
		return "骑手投矛中途目标离开也能结束回合，三次投掷结束后读档不补矛";
	}

	private int flights;
	private boolean flying;

	@Override
	public void run(H h) {
		Arena.start(h);
		h.fillTerrain(11, 1, 12, 19, Terrain.CHASM);
		GoblinRider rider = h.spawn(new GoblinRider(), Arena.c(15, 10));
		h.world("在第一支矛飞行时离开落点并模拟重复通知", () -> {
			rider.state = rider.HUNTING;
			rider.aggro(Dungeon.hero);
			rider.sprite.parent.add(new Gizmo() {
				@Override public void update() {
					List<Gizmo> members = Reflect.get(rider.sprite.parent, "members");
					boolean present = false;
					for (Gizmo g : members) {
						if (g instanceof MissileSprite && g.alive) present = true;
					}
					if (present && !flying && ++flights == 1) {
						Dungeon.hero.pos = Arena.c(10, 11);
						Dungeon.hero.sprite.place(Dungeon.hero.pos);
						rider.onZapComplete();
					}
					flying = present;
				}
			});
		});
		h.rest(7);
		h.check(h.get(() -> flights == 3 && (int) Reflect.get(rider, "spearRemain") == 0), "只投三支矛且能交还回合");
		h.check(Probe.hits().stream().filter(hit -> hit.attacker == rider).count() == 2, "第一支矛落空，余下各判定一次");
		h.saveAndReload();
		int before = Probe.hitCount();
		h.rest(4);
		h.check(Probe.hitCount() == before, "存读档后隔着深渊不能再投矛");
	}
}
