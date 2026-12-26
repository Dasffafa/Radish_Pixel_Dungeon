package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.rogue.DeathMark;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DwarfMech;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.PrimedBomb;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.events.ExplosionEvent;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

import java.util.ArrayList;
import java.util.Arrays;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.RegionBossSupport.*;

public class MechFuse implements Scenario {

	private static final ArrayList<Integer> blasts = new ArrayList<>();

	public static void onBlast(ExplosionEvent event) {
		blasts.add(event.getCell());
	}

	@Override
	public String describe() {
		return "预热炸弹的火伤、击破、连锁和清场";
	}

	private static PrimedBomb place(int cell) {
		PrimedBomb bomb = new PrimedBomb();
		Reflect.set(bomb, "payload", PrimedBomb.Payload.FLASH);
		bomb.pos = cell;
		GameScene.add(bomb, 1);
		return bomb;
	}

	@Override
	public void run(H h) {
		MechBattle.enter(h);
		h.world("连锁只结算一次", () -> {
			blasts.clear();
			EventManager.registerSubscriber(ExplosionEvent.class, MechFuse.class, "onBlast", 0);
			int near = find(DwarfMech.class).pos + Dungeon.level.width();
			int far = near + Dungeon.level.width();
			PrimedBomb first = place(far);
			PrimedBomb second = place(near);
			h.check(first.HT == 35 && first.HP == 35 && first.remaining() == 4, "初始生命和计时");
			Buff.affect(first, Burning.class).reignite(first);
			first.damage(DamageInfo.of(3, DamageType.BURNING_STATUS, null, first.buff(Burning.class)));
			first.damage(DamageInfo.of(2, DamageType.FIRE, Dungeon.hero, Dungeon.hero));
			h.check(first.HP == 25 && first.remaining() == 4, "点燃和两种火伤都不改引信，实际剩余 " + first.HP);
			hit(second, 34);
			h.require(second.HP == 1 && blasts.isEmpty(), "非致命一击不引爆");
			hit(first, 25);
			h.check(blasts.equals(Arrays.asList(far, near)), "先引爆远处，再引爆近处 " + blasts);
			h.check(!Dungeon.level.mobs.contains(first) && !Dungeon.level.mobs.contains(second)
					&& first.remaining() == 0 && second.remaining() == 0, "连锁后两枚炸弹都离场");
			h.check(find(DwarfMech.class).HP < 1000,
					"只有第二次爆炸能打到机甲");
			first.detonate();
			second.die(Dungeon.hero);
			h.check(blasts.size() == 2, "计时和受伤回调都不能二次引爆");
			PrimedBomb marked = place(far);
			h.require(Buff.prolong(marked, DeathMark.DeathMarkTracker.class, 8f) != null && marked.deathMarked,
					"标记预热炸弹");
			hit(marked, 60);
			h.check(blasts.size() == 3 && marked.HP == 0 && !Dungeon.level.mobs.contains(marked),
					"死亡标记不延迟引爆");
			PrimedBomb cleanup = place(far);
			cleanup.banish();
			cleanup.detonate();
			PrimedBomb fallen = place(near);
			fallen.die(Chasm.class);
			h.check(blasts.size() == 3 && !Dungeon.level.mobs.contains(cleanup)
					&& !Dungeon.level.mobs.contains(fallen), "战后清场和掉入深渊都不引爆");
		});
		advance(h, 1);
		h.check(h.get(() -> blasts.size() == 3), "下一回合没有残留爆炸");
	}
}
