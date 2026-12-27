package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Bat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import rpdtest.H;
import rpdtest.Scenario;

public class OozeWater implements Scenario {
	public String describe() { return "淤泥须接触水面才能洗掉，飞行与落地分开检查"; }

	public void run(H h) {
		Arena.start(h);
		int over = Arena.c(13, 10), in = Arena.c(9, 12);
		h.setTerrain(over, Terrain.WATER);
		h.setTerrain(in, Terrain.WATER);
		Bat bat = h.spawn(new Bat(), over);
		Rat rat = Arena.dummy(h, in);
		Rat dry = Arena.dummy(h, Arena.c(12, 9));
		h.world("同时沾染淤泥", () -> {
			h.require(bat.flying && !rat.flying && Dungeon.level.water[bat.pos], "飞行蝙蝠与地面老鼠");
			bat.state = bat.PASSIVE;
			Buff.affect(bat, Ooze.class).set(7);
			Buff.affect(rat, Ooze.class).set(7);
			Buff.affect(dry, Ooze.class).set(7);
		});
		h.rest(1);
		h.check(bat.buff(Ooze.class) != null, "从水面上飞过仍有淤泥");
		h.check(rat.buff(Ooze.class) == null, "涉水洗去淤泥");
		h.check(dry.buff(Ooze.class) != null, "干地不能洗去淤泥");
		h.saveAndReload();
		Bat restored = h.get(() -> (Bat)Actor.findChar(over));
		h.check(restored.flying && restored.buff(Ooze.class) != null, "水面上空读档仍保有淤泥");
		h.world("蝙蝠落入水中", () -> restored.flying = false);
		h.rest(1);
		h.check(restored.buff(Ooze.class) == null, "结束飞行后可洗去");
	}
}
