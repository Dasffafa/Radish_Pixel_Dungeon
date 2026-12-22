package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.NewStarHalo;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfNewStar;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.ConeAOE;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class NewStarHaloView implements Scenario {
	public String describe() { return "新星以本人或盟友为中心扩散，光环与结算格相同且不阻塞施法"; }

	private NewStarHalo halo() {
		List<?> effects = Reflect.get(Reflect.get(Game.scene(), "effects"), "members");
		for (Object effect : effects) if (effect instanceof NewStarHalo && ((NewStarHalo) effect).alive) return (NewStarHalo) effect;
		return null;
	}

	private void show(H h, WandOfNewStar wand, int level, Char origin, String name) {
		AtomicInteger callbacks = new AtomicInteger();
		h.timeScale(0.15f);
		h.world("施放 " + name, () -> {
			Item.curUser = Dungeon.hero;
			wand.level(level);
			int aimed = origin == Dungeon.hero ? Arena.c(9, 10) : origin.pos;
			wand.fx(new Ballistica(Dungeon.hero.pos, aimed, Ballistica.PROJECTILE), callbacks::incrementAndGet);
		});
		h.frames(4);
		h.world("比较实际光环与法杖范围", () -> {
			NewStarHalo halo = halo();
			h.require(halo != null, "已绘制光环");
			ConeAOE area = Reflect.call(wand, "starArea", new Class<?>[]{Char.class}, origin);
			HashSet<Integer> shown = new HashSet<>();
			for (int c : (int[])Reflect.get(halo, "cells")) shown.add(c);
			h.check((int)Reflect.get(halo, "center") == origin.pos && !shown.contains(origin.pos)
					&& shown.equals(area.cells), name + " 匹配 " + shown.size() + " 格");
			if (Dungeon.level.solid[Arena.c(12, 10)]) {
				h.check(!shown.contains(Arena.c(13, 10)), "墙后没有光环");
			}
			Reflect.set(halo, "elapsed", 0.07f);
		});
		h.screenshot(name + "-rising");
		h.world("展开到外圈", () -> {
			NewStarHalo halo = halo();
			Reflect.set(halo, "elapsed", (float) Reflect.get(halo, "sweep"));
		});
		h.screenshot(name + "-edge");
		h.timeScale(4f);
		h.frames(45);
		h.check(callbacks.get() == 1 && h.get(this::halo) == null, "仅回调一次且光环自行结束");
	}

	public void run(H h) {
		Arena.start(h);
		WandOfNewStar wand = h.give(new WandOfNewStar());
		Rat ally = Arena.dummy(h, Arena.c(9, 8));
		h.world("盟友", () -> ally.alignment = Char.Alignment.ALLY);
		show(h, wand, 0, Dungeon.hero, "base");
		show(h, wand, 3, Dungeon.hero, "open");
		h.fillTerrain(12, 4, 12, 15, Terrain.WALL);
		show(h, wand, 6, Dungeon.hero, "wall");
		show(h, wand, 12, ally, "ally");
		AtomicInteger callbacks = new AtomicInteger();
		h.world("中心精灵缺失或离开视野", () -> {
			Ballistica shot = new Ballistica(Dungeon.hero.pos, ally.pos, Ballistica.PROJECTILE);
			CharSprite sprite = ally.sprite;
			boolean visible = Dungeon.level.heroFOV[ally.pos];
			try {
				ally.sprite = null;
				wand.fx(shot, callbacks::incrementAndGet);
				h.check(callbacks.get() == 1, "没有精灵时立即完成且仅回调一次");
				ally.sprite = sprite;
				Dungeon.level.heroFOV[ally.pos] = false;
				wand.fx(shot, callbacks::incrementAndGet);
			} finally {
				ally.sprite = sprite;
				Dungeon.level.heroFOV[ally.pos] = visible;
			}
		});
		h.frames(3);
		h.check(h.get(this::halo) == null, "不显示视野外光环");
		h.frames(45);
		h.check(callbacks.get() == 2, "不显示光环仍然交还回合");
	}
}
