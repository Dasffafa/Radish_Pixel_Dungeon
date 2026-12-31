package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.SewerCrocodile;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.levels.CrocodileAmbush;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.CrocodileDive.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class CrocodileReaction implements Scenario {

	public String describe() { return "反远程看相连水域，不同步英雄；伏击以真正追击的角色为目标"; }

	public void run(H h) {
		int step = pool(h);
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int origin = boss.pos;
		int door = origin + 3 * step;
		int w = h.get(() -> Dungeon.level.width());
		h.world("隔干地远攻、水里受毒、贴身近战", () -> {
			Level.set(origin, Terrain.WATER);
			Level.set(origin + step, Terrain.EMPTY);
			Level.set(door, Terrain.DOOR);
			Level.set(Dungeon.hero.pos, Terrain.EMPTY);
			hit(boss, 1);
			h.check(!hidden(), "隔开的水域不计入距离");
			Level.set(origin + step, Terrain.WATER);
			boss.damage(DamageInfo.of(1, DamageType.POISON, Dungeon.hero, new Poison()));
			h.check(!hidden(), "来自英雄的毒不触发");
		});
		move(h, origin + step);
		h.world("相邻攻击", () -> {
			hit(boss, 1);
			h.check(!hidden(), "近战攻击不触发");
		});
		move(h, origin + 4*step);
		h.world("远程命中带有小数行动时间的鳄鱼", () -> {
			boss.time = Actor.now() + .625f;
			hit(boss, 2);
			h.require(hidden(), "有更近的相连水格，立即被动下潜");
			h.check(boss.cooldown() == .625f && BossHealthBar.isAssigned(boss), "保持原来的行动时间和血条");
		});
		advance(h, .5f);
		h.check(h.get(() -> hidden() && Dungeon.level.map[door] == Terrain.DOOR), "未轮到首领时不提前掘门");
		advance(h, .25f);
		h.check(h.get(() -> hidden() && boss.cooldown() == .875f && Dungeon.level.map[door] == Terrain.DOOR),
				"第一次轮到鳄鱼消耗自己的行动潜伏，英雄有机会踩水，门仍未被掘开");
		h.saveAndReload();
		advance(h, 1);
		h.world("第二次轮到鳄鱼", () -> {
			SewerCrocodile resumed = find(SewerCrocodile.class);
			h.check(!hidden() && resumed.pos == door && resumed.inWater() && Dungeon.level.water[door], "掘开普通门后从新水坑里现身");
			h.check(!Dungeon.level.water[Dungeon.hero.pos] && Dungeon.hero.HP == 1000 && resumed.cooldown() == .875f,
					"本轮只扩展一格且耗时一回合");
			Level.set(door-w, Terrain.LOCKED_DOOR);
			h.check(!CrocodileAmbush.flood(Dungeon.level, door-w, false)
					&& Dungeon.level.map[door-w] == Terrain.LOCKED_DOOR, "普通掘坑也不能破坏锁门");
			hit(resumed, 500);
		});

		int toward = resetPool(h);
		SewerCrocodile tracking = h.get(() -> find(SewerCrocodile.class));
		int remembered = tracking.pos + toward - w;
		h.world("远程诱潜", () -> {
			Level.set(tracking.pos, Terrain.WATER);
			Level.set(tracking.pos + 3*toward, Terrain.EMPTY);
			Level.set(tracking.pos + 4*toward, Terrain.EMPTY);
			hit(tracking, 1);
			h.require(hidden(), "岸上的目标触发潜水");
		});
		advance(h, 1);
		move(h, remembered);
		h.world("轮到鳄鱼前短暂停在岸边", () -> {
			tracking.time = Actor.now() + 0.5f;
			Dungeon.level.occupyCell(Dungeon.hero);
		});
		advance(h, 0.25f);
		move(h, tracking.pos + 5*toward);
		h.saveAndReload();
		advance(h, 1);
		h.world("远离水面后掘坑", () -> {
			SewerCrocodile surfaced = find(SewerCrocodile.class);
			h.check(surfaced.pos == remembered && Dungeon.level.water[remembered],
					"挖开读档前最后看到目标的岸边，不追踪远处的目标");
			hit(surfaced, 500);
		});

		int dir = resetPool(h);
		SewerCrocodile second = h.get(() -> find(SewerCrocodile.class));
		int bank = second.pos + 4*dir;
		h.world("目标在出水前进入同一水域", () -> {
			Level.set(second.pos, Terrain.WATER);
			Level.set(bank, Terrain.EMPTY);
			hit(second, 1);
			h.require(hidden(), "岸上来袭时潜水");
		});
		h.saveAndReload();
		advance(h, 1);
		h.require(h.get(CrocodileDive::hidden), "潜水后读档仍留出一次入水机会");
		h.tap(bank-dir);
		h.check(h.get(() -> hidden() && !Dungeon.level.water[bank]), "不再追着旧位置挖坑");
		advance(h, 2);
		h.check(h.get(() -> !hidden() && Dungeon.hero.rooted && Dungeon.hero.HP < 1000), "改为伏击入水目标");
		h.world("重置", () -> {
			hit(find(SewerCrocodile.class), 500);
			Buff.detach(Dungeon.hero, Roots.class);
		});

		int way = resetPool(h);
		SewerCrocodile last = h.get(() -> find(SewerCrocodile.class));
		int at = last.pos + 3 * way;
		move(h, last.pos + 5 * way);
		Rat prey = Arena.dummy(h, at);
		h.world("追击一只友方老鼠", () -> {
			prey.alignment = Char.Alignment.ALLY;
			last.aggro(prey);
			last.move(last.pos + way, false);
			h.require(hidden(), "玩家在岸上也能根据其他目标潜伏");
		});
		h.saveAndReload();
		advance(h, 3);
		h.world("重载后仍追击原目标", () -> {
			h.require(!hidden(), "合法目标可以触发伏击");
			Char target = Actor.findChar(at);
			h.check(!hidden() && target instanceof Rat && target.HP < 500 && target.rooted, "原目标被伏击并缠绕");
			h.check(Dungeon.hero.HP == 1000 && !Dungeon.hero.rooted && Statistics.qualifiedForBossChallengeBadge,
					"不改咬玩家，不取消英雄的挑战资格");
			hit(find(SewerCrocodile.class), 500);
		});
		checkAggression(h, false);
		checkAggression(h, true);
	}

	private void checkAggression(H h, boolean amok) {
		int step = resetPool(h);
		SewerCrocodile boss = h.get(() -> find(SewerCrocodile.class));
		int first = boss.pos + step;
		move(h, first + 4*step);
		Rat marked = Arena.dummy(h, first + 2*step);
		h.world("追击同阵营的怪物", () -> {
			if (amok) Buff.prolong(boss, Amok.class, 8f);
			else Buff.prolong(marked, StoneOfAggression.Aggression.class, 1f);
			boss.aggro(marked);
			boss.move(first, false);
			h.require(hidden(), "追逐激怒或狂乱目标时潜伏");
		});
		advance(h, 3);
		h.world("核对伏击对象", () -> {
			if (amok) {
				h.check(!hidden() && marked.HP < 500 && marked.rooted, "狂乱尚未结束时，同阵营敌怪仍可被伏击");
			} else {
				h.check(marked.buff(StoneOfAggression.Aggression.class) == null
						&& !boss.isTargeting(marked) && !hidden() && marked.HP == 500 && !marked.rooted,
						"激怒消失后不再伏击同阵营敌怪");
			}
			if (!hidden()) hit(boss, 500);
		});
	}
}
