package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Sewage;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Degrade;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hex;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DemonWind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.TrollGodEffects;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Locale;

/** 独立于三个可击破部件的行动时钟。部件死亡不移交 Actor，读档也不会重掷预警范围。 */
public class TrollRitual extends Actor {

	public enum Skill { PUNCH, SLAM, EGGS, BEAM, SEWAGE, WIND }

	public static class Cast implements Bundlable {
		public Skill skill;
		public int slot, center, step, turns;
		public int[] targets;
		public int[] pools = new int[0];
		public int volume;

		public boolean poolAt(int cell) {
			for (int p : pools) if (p == cell) return true;
			return false;
		}
		public volatile boolean active = true;
		// 预警在渲染线程更新，只引用同轮排在前面的招式。读档时按原顺序重建。
		private final ArrayList<Cast> earlier = new ArrayList<>();

		@Override
		public void storeInBundle(Bundle b) {
			b.put("skill", skill);
			b.put("part", slot);
			b.put("center", center);
			b.put("step", step);
			b.put("turns", turns);
			b.put("targets", targets);
			if (pools.length > 0) {
				b.put("pools", pools);
				b.put("volume", volume);
			}
		}

		@Override
		public void restoreFromBundle(Bundle b) {
			skill = b.getEnum("skill", Skill.class);
			slot = b.getInt("part");
			center = b.getInt("center");
			step = b.getInt("step");
			turns = Math.max(1, b.getInt("turns"));
			targets = b.getIntArray("targets");
			// 旧档里已亮起的独立产卵与污水预警照旧结算一次，不临时增加落点。
			if (b.contains("pools")) {
				pools = b.getIntArray("pools");
				volume = b.getInt("volume");
			}
		}
	}

	private final ArrayList<Cast> pending = new ArrayList<>();
	// 前三个计时器分别对应身躯的污卵和左右手。除污卵和唤风外，起手与循环相同。
	private static final int EGGS = 0, WIND = 3, BEAM = 4;
	private static final int[] CYCLE = {24, 10, 15, 18, 20};
	private final int[] cooldown = {5, 10, 15, 8, 20};
	private int broodStage;
	private volatile int awayMask;
	private volatile Cast chargingBeam;

	boolean beamCharging() {
		Cast cast = chargingBeam;
		return cast != null && cast.active;
	}

	{
		actPriority = MOB_PRIO;
	}

	boolean away(int slot) {
		return (awayMask & (1 << slot)) != 0;
	}

	void restoreWarnings(TrollGodLevel arena) {
		for (Cast cast : pending) TrollGodEffects.warn(arena, cast, true);
	}

	private static int slotOf(int clock) {
		return clock == TrollGodLevel.LEFT || clock == TrollGodLevel.RIGHT ? clock : TrollGodLevel.BODY;
	}

	private static int period(int clock, int broken) {
		int slot = slotOf(clock);
		int losses = Integer.bitCount(broken);
		int scale;
		if ((broken & (1 << slot)) != 0) {
			scale = 167;
		} else if (slot != TrollGodLevel.BODY && losses == 2) {
			scale = 100;
		} else {
			scale = 100 - 20 * losses;
		}
		return Math.round(CYCLE[clock] * scale / 100f);
	}

	void onLoss(int broken, int slot) {
		// 已亮起的预警照常结算。其余计时只换算尚未走完的部分，不重新开始蓄力。
		int prior = broken & ~(1 << slot);
		for (int i = 0; i < cooldown.length; i++) {
			cooldown[i] = Math.max(1, Math.round((float)cooldown[i] * period(i, broken) / period(i, prior)));
		}
	}

	// 按身躯损失的整段生命计数。治疗不回退，卵在孵化时读取已解锁的最高阶段。
	int broodStage() {
		return broodStage;
	}

	private int stageFor(TrollGod body) {
		if (body == null || body.HP <= 0) return 3;
		return (int)Math.max(0, (body.HT - body.HP) * 4L / body.HT);
	}

	void resume(TrollGodLevel arena) {
		// 老存档只记录距下次触发的伤害量。按当前生命接续，不在读档时补放。
		if (!arena.intact(TrollGodLevel.BODY)) broodStage = 3;
		else if (broodStage < 0) broodStage = stageFor(arena.part(TrollGodLevel.BODY));
	}

	void wounded(TrollGodLevel arena, TrollGod body) {
		int stage = stageFor(body);
		while (broodStage < stage) {
			broodStage++;
			Cast extra = new Cast();
			extra.slot = TrollGodLevel.BODY;
			extra.skill = Skill.EGGS;
			planBrood(arena, extra);
			release(arena, extra);
		}
	}

	private void planBrood(TrollGodLevel arena, Cast cast) {
		int phase = phase(arena);
		cast.targets = randomTargets(arena, 5 + 3*phase);
		cast.volume = 250 * (1 + phase);
		planPools(arena, cast);
	}

	private void planPools(TrollGodLevel arena, Cast cast) {
		ArrayList<Integer> pools = new ArrayList<>(3);
		ArrayList<Integer> spare = new ArrayList<>(3);
		for (int egg : cast.targets) {
			int start = Random.Int(8);
			boolean chosen = false;
			for (int i = 0; i < 8; i++) {
				int p = egg + PathFinder.NEIGHBOURS8[(start+i)%8];
				if (!arena.passable[p] || arena.pit[p] || p == arena.entrance() || p == arena.exit()
						|| pools.contains(p) || Actor.findChar(p) != null || reserved(cast, p)) continue;
				if (!chosen) {
					pools.add(p);
					chosen = true;
					spare.remove((Integer)p);
				} else if (!spare.contains(p)) {
					spare.add(p);
				}
				if (pools.size() == 3) break;
			}
			if (pools.size() == 3) break;
		}
		// 先分散到不同的卵附近。空地只集中在少数卵旁时，从其余相邻空格补足。
		for (int p : spare) {
			if (pools.size() == 3) break;
			pools.add(p);
		}
		cast.pools = new int[pools.size()];
		for (int i = 0; i < cast.pools.length; i++) cast.pools[i] = pools.get(i);
	}

	private boolean reserved(Cast next, int p) {
		for (int cell : next.targets) if (cell == p) return true;
		for (Cast cast : pending) {
			if (cast.skill != Skill.EGGS) continue;
			if (cast.poolAt(p)) return true;
			for (int cell : cast.targets) if (cell == p) return true;
		}
		return false;
	}

	private int phase(TrollGodLevel arena) {
		return arena.intact(TrollGodLevel.BODY) ? arena.handsLost() : 2;
	}

	@Override
	protected boolean act() {
		if (!(Dungeon.level instanceof TrollGodLevel) || !Dungeon.level.locked) {
			Actor.remove(this);
			return true;
		}
		TrollGodLevel arena = (TrollGodLevel) Dungeon.level;
		spend(TICK);
		if (Statistics.spawnersAlive > 0) {
			for (int slot = 0; slot < 3; slot++) {
				TrollGod part = arena.part(slot);
				if (part != null) heal(part, 3 * Statistics.spawnersAlive);
			}
		}

		// 同时落下的招式各结算一次。受击、反射等在结算中产生的新预警要等下一回合。
		for (Cast cast : pending.toArray(new Cast[0])) {
			if (!arena.locked || !Dungeon.hero.isAlive()) break;
			if (!cast.active) continue;
			if (--cast.turns > 0) continue;
			cast.active = false;
			pending.remove(cast);
			awayMask &= ~(1 << cast.slot);
			release(arena, cast);
		}
		if (!arena.locked || !Dungeon.hero.isAlive()) return true;

		for (int clock = 0; clock < cooldown.length; clock++) {
			int slot = slotOf(clock);
			TrollGod part = arena.part(slot);
			if (part != null && part.paralysed > 0) continue;
			if (--cooldown[clock] > 0) continue;
			Skill skill;
			switch (clock) {
				case EGGS: skill = Skill.EGGS; break;
				case WIND: skill = Skill.WIND; break;
				case BEAM: skill = Skill.BEAM; break;
				default: skill = Random.Int(2) == 0 ? Skill.PUNCH : Skill.SLAM; break;
			}
			cooldown[clock] = period(clock, arena.brokenParts());
			prepare(arena, slot, skill);
		}
		return true;
	}

	private int[] randomTargets(TrollGodLevel arena, int count) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int c = 0; c < arena.length(); c++) {
			if (!arena.insideMap(c) || !arena.passable[c] || Actor.findChar(c) != null) continue;
			if (c != arena.entrance() && c != arena.exit()) cells.add(c);
		}
		for (Cast cast : pending) {
			if (cast.skill == Skill.EGGS) {
				for (int cell : cast.targets) cells.remove((Integer)cell);
				for (int cell : cast.pools) cells.remove((Integer)cell);
			}
		}
		Random.shuffle(cells);
		int[] picks = new int[Math.min(count, cells.size())];
		for (int i = 0; i < picks.length; i++) picks[i] = cells.get(i);
		return picks;
	}

	private void prepare(TrollGodLevel arena, int slot, Skill skill) {
		Cast cast = new Cast();
		cast.skill = skill;
		cast.slot = slot;
		cast.center = Dungeon.hero.pos;
		cast.turns = skill == Skill.SLAM ? 3 : (skill == Skill.PUNCH || skill == Skill.BEAM) ? 2 : 1;
		int w = arena.width(), h = arena.height(), top = arena.fieldTop();
		switch (skill) {
			case SLAM:
				cast.targets = new int[]{cast.center};
				break;
			case PUNCH:
				cast.step = Random.Int(2) == 0 ? w : slot == TrollGodLevel.LEFT ? 1 : -1;
				cast.targets = lanes(cast.center, cast.step, w, h, top);
				break;
			case BEAM:
				int direction = Random.Int(3);
				cast.step = direction == 0 ? w : direction == 1 ? 1 : -1;
				// 来向只改变扫过的顺序和掩体朝向。左右各一列与最下行始终安全。
				cast.targets = new int[cast.step == w ? w-4 : h-2-top];
				for (int i = 0; i < cast.targets.length; i++) {
					cast.targets[i] = cast.step == w ? top*w + 2+i
							: (top+i)*w + (cast.step == 1 ? 2 : w-3);
				}
				break;
			case WIND:
				cast.step = Random.Int(2) == 0 ? w : 1;
				ArrayList<Integer> starts = new ArrayList<>();
				if (cast.step == w) {
					for (int x = 1; x < w-1; x++) starts.add(top*w+x);
				} else {
					for (int y = top; y < h-1; y++) starts.add(y*w+1);
				}
				Random.shuffle(starts);
				cast.targets = new int[6];
				for (int i = 0; i < 6; i++) cast.targets[i] = starts.get(i);
				break;
			case EGGS:
				planBrood(arena, cast);
				break;
			case SEWAGE:
				cast.targets = randomTargets(arena, 3);
				break;
		}
		if (cast.targets.length == 0) return;
		enqueue(cast);
		// 多个部件同时蓄力时只延长易伤，不叠加倍率，也不缩短玩家施加的易伤。
		for (int k = 0; k < 3; k++) {
			if (k == slot) continue;
			TrollGod part = arena.part(k);
			if (part != null) Buff.prolong(part, Vulnerable.class, cast.turns);
		}
		String key = skill.name().toLowerCase(Locale.ROOT);
		if (skill == Skill.PUNCH || skill == Skill.WIND || skill == Skill.BEAM) {
			key += cast.step == w ? "_down" : cast.step == 1 ? "_right" : "_left";
		}
		GLog.w(Messages.get(TrollGodLevel.class, key, cast.targets.length));
		Dungeon.hero.interrupt();
		TrollGodEffects.warn(arena, cast, false);
	}

	private void enqueue(Cast cast) {
		if (cast.skill == Skill.PUNCH || cast.skill == Skill.BEAM) {
			for (Cast prior : pending) {
				if (prior.turns == cast.turns && (prior.skill == Skill.PUNCH
						|| prior.skill == Skill.BEAM || prior.skill == Skill.SLAM)) cast.earlier.add(prior);
			}
		}
		pending.add(cast);
		if (cast.skill == Skill.BEAM) chargingBeam = cast;
		if (cast.slot != TrollGodLevel.BODY) awayMask |= 1 << cast.slot;
	}

	private static int[] lanes(int center, int step, int w, int h, int top) {
		int axis = step == w ? center%w : center/w;
		int limit = step == w ? w-2 : h-2;
		int first = Math.max(step == w ? 1 : top, Math.min(limit-4, axis-2));
		int[] starts = new int[5];
		for (int i = 0; i < 5; i++) {
			starts[i] = step == w ? top*w+first+i : (first+i)*w + (step == 1 ? 1 : w-2);
		}
		return starts;
	}

	/** 射线沿实际来向逐格推进。每条射线单独计算连续厚度，不累计旁边或中间断开的书架。 */
	public static ArrayList<Integer> line(TrollGodLevel level, Cast cast, int first, boolean resolve) {
		return line(level, cast, first, resolve, level.map);
	}

	private static ArrayList<Integer> line(TrollGodLevel level, Cast cast, int first, boolean resolve, int[] terrain) {
		return line(level, cast, first, resolve, terrain, null);
	}

	private static ArrayList<Integer> line(TrollGodLevel level, Cast cast, int first, boolean resolve,
	                                       int[] terrain, ArrayList<Integer> walls) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (cast.step == 0) return cells;
		int thickness = 0;
		for (int c = first; level.insideMap(c); c += cast.step) {
			if (cast.skill == Skill.BEAM && (c/level.width() >= level.height()-2
					|| c%level.width() < 2 || c%level.width() >= level.width()-2)) break;
			cells.add(c);
			if (cast.skill == Skill.WIND) continue;
			if (terrain[c] == Terrain.BOOKSHELF) {
				if (resolve) level.breakShelf(c);
				if (++thickness == 3) break;
			} else {
				thickness = 0;
			}
		}
		// 连续三层书架即使恰好贴边也会挡住这一路飞拳。
		if (walls != null && thickness < 3 && !cells.isEmpty()) walls.add(cells.get(cells.size()-1) + cast.step);
		return cells;
	}

	public static ArrayList<Integer> area(TrollGodLevel level, Cast cast) {
		if (cast.earlier.isEmpty()) return area(level, cast, level.map);
		// 数招一起落下时，一堵墙只能挡一次。用当前的掩体预演前几招，不提前改动场地。
		int[] terrain = level.map.clone();
		for (Cast prior : cast.earlier) {
			if (!prior.active) continue;
			for (int cell : area(level, prior, terrain)) {
				if (terrain[cell] == Terrain.BOOKSHELF) terrain[cell] = Terrain.EMPTY;
			}
		}
		return area(level, cast, terrain);
	}

	private static ArrayList<Integer> area(TrollGodLevel level, Cast cast, int[] terrain) {
		ArrayList<Integer> result = new ArrayList<>();
		switch (cast.skill) {
			case SLAM:
				int x = cast.center%level.width(), y = cast.center/level.width();
				for (int i = Math.max(1, x-2); i <= Math.min(level.width()-2, x+2); i++) {
					for (int j = Math.max(level.fieldTop(), y-2); j <= Math.min(level.height()-2, y+2); j++) {
						result.add(j*level.width()+i);
					}
				}
				break;
			case PUNCH: case BEAM: case WIND:
				for (int start : cast.targets) result.addAll(line(level, cast, start, false, terrain));
				break;
			default:
				for (int c : cast.targets) result.add(c);
				for (int c : cast.pools) if (!level.solid[c] && !level.pit[c]) result.add(c);
		}
		return result;
	}

	private void release(TrollGodLevel arena, Cast cast) {
		TrollGod source = arena.part(cast.slot);
		TrollGodEffects.cast(arena, cast, source);
		switch (cast.skill) {
			case EGGS:
				for (int cell : cast.targets) {
					if (!arena.passable[cell] || Actor.findChar(cell) != null) continue;
					DemonEgg egg = new DemonEgg();
					egg.pos = cell;
					GameScene.add(egg, 1);
				}
				for (int cell : cast.pools) {
					if (!arena.solid[cell] && !arena.pit[cell]) GameScene.add(Blob.seed(cell, cast.volume, Sewage.class));
				}
				break;
			case SEWAGE:
				// 旧档已预告的独立污水仍按原档位结算，身躯倒下时回到初始量。
				int oldPhase = arena.intact(TrollGodLevel.BODY) ? arena.handsLost() : 0;
				for (int cell : cast.targets) {
					if (!arena.solid[cell]) GameScene.add(Blob.seed(cell, 500+250*oldPhase, Sewage.class));
				}
				break;
			case WIND:
				for (int first : cast.targets) DemonWind.summon(first, cast.step);
				break;
			default:
				// 先固定所有目标，再处理击退，避免同一角色在下一个格子再次吃到伤害。
				ArrayList<Integer> area = new ArrayList<>();
				boolean fracture = Statistics.spawnersAlive == 4 && cast.skill != Skill.BEAM;
				ArrayList<Integer> breaks = new ArrayList<>();
				ArrayList<Integer> exposed = new ArrayList<>();
				if (cast.skill == Skill.SLAM) {
					area = area(arena, cast);
					for (int c : area) arena.breakShelf(c);
					area.sort((a, b) -> Integer.compare(arena.distance(b, cast.center), arena.distance(a, cast.center)));
					if (fracture) breaks.addAll(area);
				} else if (fracture) {
					ArrayList<Integer> walls = new ArrayList<>();
					for (int first : cast.targets) {
						walls.clear();
						ArrayList<Integer> row = line(arena, cast, first, true, arena.map, walls);
						area.addAll(row);
						if (walls.isEmpty()) continue;
						int wall = walls.get(0);
						if (arena.map[wall] == Terrain.WALL) {
							breaks.add(wall);
							breaks.add(wall - cast.step);
						} else if (arena.map[wall] == Terrain.CHASM) {
							exposed.addAll(row);
						}
					}
					Collections.reverse(area);
				} else {
					for (int first : cast.targets) area.addAll(line(arena, cast, first, true));
					Collections.reverse(area);
				}
				ArrayList<Char> targets = new ArrayList<>();
				for (int c : area) {
					Char target = Actor.findChar(c);
					if (target != null && !(target instanceof TrollGod || target instanceof DemonWind)
							&& !target.properties().contains(Char.Property.NPC)) targets.add(target);
				}
				for (Char target : targets) {
					if (!arena.locked || !Dungeon.hero.isAlive()) break;
					if (target.isAlive() && target.isActive()) {
						strike(arena, cast, source, target, breaks, exposed.contains(target.pos));
					}
				}
				if (arena.locked && !breaks.isEmpty()) arena.shatter(breaks, cast.skill == Skill.SLAM);
				Dungeon.observe();
		}
	}

	private void strike(TrollGodLevel arena, Cast cast, TrollGod source, Char target, ArrayList<Integer> breaks, boolean exposed) {
		boolean beam = cast.skill == Skill.BEAM;
		if (target == Dungeon.hero) TrollGodEffects.hit(cast.skill);
		int damage = Random.NormalIntRange(25, beam ? 40 : 35);
		target.damage(new DamageInfo(damage, beam ? DamageType.MAGICAL : DamageType.PHYSICAL,
				source, null, source == null ? this : source));
		if (!target.isAlive()) {
			kill(arena, target);
			return;
		}
		if (beam) {
			if (target.buff(MagicImmune.class) == null) {
				Buff.prolong(target, Degrade.class, 15);
				Buff.prolong(target, Blindness.class, 15);
				Buff.prolong(target, Hex.class, 15);
				Buff.prolong(target, Vertigo.class, 15);
			}
			return;
		}

		int from = target.pos;
		if (cast.skill == Skill.PUNCH) {
			int to = push(arena, target, cast.step, arena.width(), breaks, exposed);
			if (to != from && target.pos == to && target.isAlive()) Actor.add(new Pushing(target, from, to));
			if (target.isAlive()) {
				Buff.prolong(target, Paralysis.class, 1);
				Buff.prolong(target, Weakness.class, 15);
				Buff.prolong(target, Vulnerable.class, 15);
			}
		} else {
			int w = arena.width();
			int dx = Integer.compare(from%w, cast.center%w);
			int dy = Integer.compare(from/w, cast.center/w);
			int step = dx == 0 && dy == 0 ? w : dx+w*dy;
			int to = push(arena, target, step, 3, null, false);
			if (target.isAlive()) impact(target, source, from, to);
		}
	}

	private static int push(TrollGodLevel arena, Char target, int step, int limit, ArrayList<Integer> breaks, boolean exposed) {
		int from = target.pos;
		if (target.rooted || Char.hasProp(target, Char.Property.IMMOVABLE)) return from;
		int to = from;
		for (int n = 0; n < limit; n++) {
			int cell = to+step;
			// 掌击造成的破地可能先于边墙恢复。墙洞仍在时即使脚下有地也能被推出。
			if (exposed && !target.flying && arena.pit[cell] && Actor.findChar(cell) == null) {
				target.pos = arena.insideMap(cell) ? cell : to;
				dropThrough(arena, target, false);
				return from;
			}
			if (!arena.insideMap(cell) || Actor.findChar(cell) != null) break;
			// 首次撞墙时目标停在缺口前，下一拳才会从已打开的边缘将其推出。
			if (!arena.passable[cell] || breaks != null && breaks.contains(cell)
					|| Char.hasProp(target, Char.Property.LARGE) && !arena.openSpace[cell]) break;
			to = cell;
		}
		if (to != from) {
			target.pos = to;
			if (target == Dungeon.hero) Dungeon.hero.interrupt();
			arena.occupyCell(target);
		}
		return to;
	}

	static void dropThrough(TrollGodLevel arena, Char target, boolean alreadyLanded) {
		if (target == Dungeon.hero) {
			if (alreadyLanded) arena.returnFromPit(false);
			else Chasm.heroFall(target.pos);
		} else if (target instanceof Mob) {
			Chasm.mobFall((Mob)target);
		}
		// 只计算出招当下造成的击杀，之后自行踏入深渊不归首领。
		if (!target.isAlive()) recover(arena, target);
	}

	public static void fall(Char target, Char source) {
		if (target.isAlive() && !target.properties().contains(Char.Property.NPC)) {
			if (target == Dungeon.hero && !target.flying) TrollGodEffects.hit(Skill.WIND);
			impact(target, source, target.pos, target.pos);
		}
	}

	private static void impact(Char target, Char source, int from, int to) {
		if (!(Dungeon.level instanceof TrollGodLevel)) return;
		TrollGodLevel arena = (TrollGodLevel) Dungeon.level;
		if (target.sprite != null && target.sprite.parent != null
				&& (arena.heroFOV[from] || arena.heroFOV[to])) {
			Actor.add(Pushing.toss(target, from, to));
		} else if (target.sprite != null) {
			target.sprite.place(to);
		}
		if (target.flying) return;
		if (target == Dungeon.hero) {
			Chasm.heroLand(false);
		} else {
			target.damage(new DamageInfo(Math.max(1, target.HT/2), DamageType.CHASM, source, null, Chasm.class));
		}
		// 英雄的坠落死亡由 Chasm 统一记账。
		if (!target.isAlive()) recover(arena, target);
	}

	private static void kill(TrollGodLevel arena, Char victim) {
		if (victim == Dungeon.hero) {
			Badges.validateDeathFromEnemyMagic();
			Dungeon.fail(TrollGod.class);
			GLog.n(Messages.get(TrollGod.class, "ondeath"));
		}
		recover(arena, victim);
	}

	private static void recover(TrollGodLevel arena, Char victim) {
		ArrayList<TrollGod> hurt = new ArrayList<>();
		for (int slot = 0; slot < 3; slot++) {
			TrollGod part = arena.part(slot);
			if (part != null && part.HP < part.HT) hurt.add(part);
		}
		if (!hurt.isEmpty()) heal(Random.element(hurt), Math.round(victim.HT * 0.5f));
	}

	private static void heal(TrollGod part, int amount) {
		if (!part.isAlive() || part.HP >= part.HT) return;
		int gain = Math.min(part.HT - part.HP, amount);
		part.HP += gain;
		if (part.sprite != null) part.sprite.showStatus(CharSprite.POSITIVE, "+" + gain);
		BossHealthBar.bleed(part, part.HP*2 <= part.HT);
	}

	@Override
	public void storeInBundle(Bundle b) {
		super.storeInBundle(b);
		b.put("skill_clocks", cooldown);
		b.put("brood_stage", broodStage);
		b.put("pending", pending);
	}

	@Override
	public void restoreFromBundle(Bundle b) {
		super.restoreFromBundle(b);
		if (b.contains("skill_clocks")) {
			int[] saved = b.getIntArray("skill_clocks");
			System.arraycopy(saved, 0, cooldown, 0, Math.min(saved.length, cooldown.length));
		} else if (b.contains("cooldown")) {
			// 老档只有一个身躯时钟。保留原定下一次出招时刻，不补放已过去的招式。
			int[] old = b.getIntArray("cooldown");
			if (old.length == 3) {
				cooldown[EGGS] = old[0];
				cooldown[TrollGodLevel.LEFT] = old[TrollGodLevel.LEFT];
				cooldown[TrollGodLevel.RIGHT] = old[TrollGodLevel.RIGHT];
			}
		}
		broodStage = b.contains("brood_stage") ? b.getInt("brood_stage") : -1;
		pending.clear();
		chargingBeam = null;
		awayMask = 0;
		for (Bundlable item : b.getCollection("pending")) {
			if (!(item instanceof Cast)) continue;
			enqueue((Cast)item);
		}
	}
}
