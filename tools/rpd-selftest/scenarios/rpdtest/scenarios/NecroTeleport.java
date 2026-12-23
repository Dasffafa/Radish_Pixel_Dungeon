package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.DisintegrationTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class NecroTeleport implements Scenario {
	public String describe() { return "死灵法师把骷髅传到已骇入的解离陷阱上，施法正常结束"; }

	public static class Mage extends Necromancer {
		int completions, resumes;
		boolean hidden;
		@Override protected boolean act() {
			if (hidden) sprite.visible = false;
			return super.act();
		}
		@Override public void onZapComplete() {
			completions++;
			super.onZapComplete();
		}
		@Override public void next() {
			resumes++;
			super.next();
		}
	}

	public void run(H h) {
		Arena.start(h);
		int landing = Arena.c(11, 10);
		h.fillTerrain(6, 7, 6, 13, Terrain.WALL);
		DisintegrationTrap trap = h.placeTrap(new DisintegrationTrap(), landing);
		Mage mage = h.spawn(new Mage(), Arena.c(13, 10));
		Necromancer.NecroSkeleton skeleton = h.spawn(new Necromancer.NecroSkeleton(), Arena.c(3, 10));
		h.world("迫使法师传送视野外的骷髅", () -> {
			TrapHack.hack(trap);
			mage.aggro(Dungeon.hero);
			mage.state = mage.HUNTING;
			skeleton.state = skeleton.PASSIVE;
			skeleton.HP = 1;
			Reflect.set(mage, "mySkeleton", skeleton);
			h.require(mage.sprite.visible && Dungeon.level.passable[landing] && TrapHack.isHacked(trap),
					"法师可见，陷阱已骇入且可通行");
		});
		h.readyTimeoutMs = 12000;
		h.rest(1);
		h.check(skeleton.pos == landing && !skeleton.isAlive(), "骷髅传送后被陷阱击杀");
		h.check(mage.completions == 1 && mage.resumes == 1 && Dungeon.hero.ready, "可见施法只恢复一次回合");
		h.screenshot("after-zap");
		Necromancer.NecroSkeleton other = h.spawn(new Necromancer.NecroSkeleton(), Arena.c(13, 9));
		h.world("切到不可见的同步施法", () -> {
			mage.hidden = true;
			other.HP = 3;
			other.state = other.PASSIVE;
			Reflect.set(mage, "mySkeleton", other);
		});
		h.rest(1);
		h.check(Dungeon.hero.ready && Dungeon.hero.isAlive(), "英雄仍可操作");
		h.check(other.HP > 3 && mage.completions == 1 && mage.resumes == 1, "不可见施法仍能治疗且不额外恢复回合");
	}
}
