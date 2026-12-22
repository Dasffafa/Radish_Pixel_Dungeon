package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Drake;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class DrakeAllies implements Scenario {
	public String describe() { return "地底亚龙对地面友军、飞行与隐身的感知及倒计时重载"; }

	private static int tick(Drake drake) {
		Reflect.call(drake, "act", new Class<?>[0]);
		return Reflect.get(drake, "ultimatum");
	}

	public void run(H h) {
		Arena.start(h);
		Drake drake = h.spawn(new Drake(), Arena.c(13, 10));
		Rat rat = Arena.dummy(h, Arena.c(14, 11));
		h.world("英雄在三格外，裂缝旁有生物", () -> {
			h.check(tick(drake) == 2, "普通敌人不惊动");
			rat.alignment = Char.Alignment.NEUTRAL;
			h.check(tick(drake) == 2, "中立生物不惊动");
			rat.alignment = Char.Alignment.ALLY;
			rat.flying = true;
			h.check(tick(drake) == 2, "飞行友军不惊动");
			rat.flying = false;
			rat.invisible++;
			h.check(tick(drake) == 2, "隐身友军不惊动");
			rat.invisible--;
			Dungeon.hero.invisible++;
			h.check(tick(drake) == 1 && drake.alignment == Char.Alignment.NEUTRAL, "地面友军斜向贴近后开始倒计时");
			rat.flying = true;
			h.check(tick(drake) == 1, "英雄隐身且没有地面友军时暂停");
			Dungeon.hero.invisible--;
			rat.flying = false;
			rat.alignment = Char.Alignment.ENEMY;
		});
		h.saveAndReload();
		h.world("友军离开后沿用已存进度", () -> {
			Drake loaded = (Drake)Actor.findChar(Arena.c(13, 10));
			h.require(loaded != null, "读档保留亚龙");
			h.check(tick(loaded) == 0 && loaded.alignment == Char.Alignment.NEUTRAL, "重载保留倒计时");
			float before = Dungeon.hero.time;
			tick(loaded);
			h.check(loaded.alignment == Char.Alignment.ENEMY && before == Dungeon.hero.time, "到点出土，英雄不额外耗时");
		});
		h.frames(45);
		h.waitReady();
		waitForAlly(h, false);
		waitForAlly(h, true);
	}

	private void waitForAlly(H h, boolean blind) {
		String tag = blind ? "视野外" : "视野内";
		h.world("隔离上一组已行动的生物", () -> {
			for (Mob mob : Dungeon.level.mobs) mob.state = mob.PASSIVE;
			if (blind) Buff.affect(Dungeon.hero, Blindness.class, 12f);
		});
		int y = blind ? 14 : 6;
		int start = Arena.c(9, y);
		Drake other = h.spawn(new Drake(), Arena.c(10, y));
		Rat ally = Arena.dummy(h, start);
		h.world("另一处裂缝旁只有友军", () -> ally.alignment = Char.Alignment.ALLY);
		h.require(h.get(() -> Dungeon.level.heroFOV[other.pos] != blind), "亚龙在" + tag);
		h.rest(3);
		h.frames(30);
		h.waitReady();
		h.check(h.get(() -> other.alignment == Char.Alignment.ENEMY && other.pos == Arena.c(10, y)
				&& ally.pos == start - 2 && ally.HP >= 475 && ally.HP <= 490 && Dungeon.hero.pos == Arena.c(10, 10)), tag + "出土，友军受伤并被击退，英雄原地未动");
		h.check(h.get(() -> other.cooldown() == 1f), tag + "出土后亚龙仍需等待");
	}
}
