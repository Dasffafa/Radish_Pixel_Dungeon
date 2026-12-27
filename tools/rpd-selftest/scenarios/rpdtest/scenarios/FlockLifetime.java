package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Sheep;
import com.watabou.utils.Bundle;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class FlockLifetime implements Scenario {
	public String describe() { return "魔法羊施放后存读档不续时，挪开魔法羊不触发击杀效果"; }

	public void run(H h) {
		Arena.start(h);
		int cell = Arena.c(12, 11);
		Sheep sheep = new Sheep();
		sheep.lifespan = 8.5f;
		h.spawn(sheep, cell);
		h.rest(1);
		float remaining = h.get(sheep::cooldown);
		h.require(remaining > 4 && remaining < 11, "魔法羊已开始计时");
		h.saveAndReload();
		Sheep loaded = h.get(() -> (Sheep) Actor.findChar(cell));
		h.require(loaded != null, "重读后魔法羊仍在");
		h.check(loaded.lifespan == 8.5f && Math.abs(h.get(loaded::cooldown) - remaining) < 0.01f,
				"保留小数时长和剩余回合");
		h.rest((int) remaining);
		h.check(h.get(() -> Actor.findChar(cell) == loaded), "原倒计时结束前仍在");
		h.rest(2);
		h.check(h.get(() -> Actor.findChar(cell) == null), "到期后消失，不重新计时");
		h.world("兼容旧档，区分尚未行动和已经计时的羊", () -> {
			for (int time : new int[]{0, 5}) {
				Bundle old = new Bundle() {
					@Override public boolean contains(String key) {
						return !key.equals("initialized") && super.contains(key);
					}
				};
				Sheep original = new Sheep();
				original.lifespan = 8;
				original.time = time;
				original.storeInBundle(old);
				old.put("lifespan", 8);
				Sheep restored = new Sheep();
				restored.restoreFromBundle(old);
				h.check(restored.lifespan == 8 && Reflect.<Boolean>get(restored, "initialized") == (time > 0),
						"旧档时间 " + time);
			}
		});
		int other = Arena.c(9, 10);
		Sheep displaced = h.spawn(new Sheep(), other);
		h.world("首领登场移开魔法羊", () -> {
			Dungeon.hero.talents.get(3).put(Talent.STORM_RUSH, 1);
			h.require(Dungeon.hero.hasTalent(Talent.STORM_RUSH), "风暴奔袭生效");
			displaced.die(null);
			h.check(Actor.findChar(other) == null && !Dungeon.level.mobs.contains(displaced)
					&& Dungeon.hero.buff(Haste.class) == null, "魔法羊不计作击杀");
		});
	}
}
