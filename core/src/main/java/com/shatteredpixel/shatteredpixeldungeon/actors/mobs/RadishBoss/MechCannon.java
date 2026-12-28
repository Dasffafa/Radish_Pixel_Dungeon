package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.LeafParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

// 抛出的炮弹按独立刻度落地。分段只改变同一刻的先后，不推进时间，也不替机甲消耗第二回合。
final class MechCannon extends Actor {
	private static final int ARRIVAL = MOB_PRIO + 1;
	private static final int AFTER_FUSES = PrimedBomb.Fuse.PRIORITY - 1;
	static final int MECH_ACTION = AFTER_FUSES - 1;
	private static final int AFTER_ACTION = MECH_ACTION - 1;
	private static final int EXPLOSIVES = AFTER_ACTION - 1;
	private static final int SELF = EXPLOSIVES - 1;
	private static final int STATUES = SELF - 1;

	private final DwarfMech mech;
	private int origin;
	private int center;
	private int[] cells;
	private int[] attached = new int[0];
	private boolean waitingForMove;

	MechCannon(DwarfMech mech) {
		this.mech = mech;
		actPriority = ARRIVAL;
	}

	void launch(float delay) {
		// 与本体 spendWarningTurn 使用同一取整顺序，避免小数刻度恰好跨过整回合。
		Actor.add(this);
		spendConstant(delay);
		postpone(Dungeon.hero.cooldown());
	}

	boolean airborne() {
		return actPriority == ARRIVAL || actPriority == AFTER_ACTION;
	}

	private boolean hasBombs() {
		for (Mob mob : Dungeon.level.mobs) {
			if (mob instanceof PrimedBomb && mob.isActive()) return true;
		}
		return false;
	}

	@Override
	protected boolean act() {
		if (mech.cannon != this || !mech.isActive() || !Dungeon.level.mobs.contains(mech)) {
			finish();
			return true;
		}
		switch (actPriority) {
			case ARRIVAL:
				// 接下来本体可以重新瞄准，先保存这一发的完整范围。
				origin = mech.shellOrigin();
				center = mech.aim;
				cells = mech.area;
				mech.endShellWarning();
				if (hasBombs()) {
					mech.afterFuses();
					actPriority = AFTER_FUSES;
					impact();
				} else {
					actPriority = AFTER_ACTION;
				}
				break;
			case AFTER_ACTION:
				actPriority = EXPLOSIVES;
				impact();
				break;
			case AFTER_FUSES:
			case EXPLOSIVES:
				actPriority = SELF;
				detonate();
				break;
			case SELF:
				if (contains(mech.pos)) {
					// 普通移动先写入坐标，等动画也抵达该格，再播放击退。
					CharSprite sprite = mech.sprite;
					if (sprite != null) synchronized (sprite) {
						if (sprite.isMoving && sprite.parent != null) {
							waitingForMove = true;
							return false;
						}
					}
					strike(mech);
				}
				actPriority = STATUES;
				break;
			case STATUES:
				if (Dungeon.level instanceof CityBossLevel.Mech) {
					for (int cell : cells) {
						Char target = Actor.findChar(cell);
						if (target instanceof MechStatue) {
							mech.hitTarget(target, Char.combatRoll(12, 28), ChargingBoss.Skill.SHELL);
						}
					}
					((CityBossLevel.Mech) Dungeon.level).statues.push(center, cells);
				}
				finish();
				break;
		}
		return true;
	}

	void moved() {
		if (waitingForMove) {
			waitingForMove = false;
			next();
		}
	}

	void finish() {
		Actor.remove(this);
		mech.endCannon(this);
	}

	private boolean contains(int pos) {
		for (int cell : cells) if (cell == pos) return true;
		return false;
	}

	private void impact() {
		Level level = Dungeon.level;
		Sample.INSTANCE.play(Assets.Sounds.BLAST);
		if (level.heroFOV[center]) CellEmitter.center(center).burst(BlastParticle.FACTORY, 16);
		mech.onShellImpact();
		ArrayList<Char> targets = new ArrayList<>();
		ArrayList<Integer> firecrackers = new ArrayList<>();
		boolean trampled = false;
		for (int cell : cells) {
			if (level.map[cell] == Terrain.HIGH_GRASS || level.map[cell] == Terrain.FURROWED_GRASS) {
				Level.set(cell, Terrain.GRASS);
				GameScene.updateMap(cell);
				if (level.heroFOV[cell]) CellEmitter.get(cell).burst(LeafParticle.LEVEL_SPECIFIC, 4);
				trampled = true;
			}
			Char ch = Actor.findChar(cell);
			if (ch == null || !ch.isActive()) continue;
			for (Noisemaker.Attached firecracker : ch.buffs(Noisemaker.Attached.class)) firecrackers.add(firecracker.id());
			if (ch != mech && !(ch instanceof PrimedBomb) && !(ch instanceof MechStatue)) targets.add(ch);
		}
		attached = ChargingBoss.cells(firecrackers);
		if (trampled) Dungeon.observe();
		for (Char target : targets) strike(target);
	}

	private void strike(Char ch) {
		int pos = ch.pos;
		boolean direct = pos == center;
		mech.hitTarget(ch, direct ? Char.combatRoll(18, 36) : Char.combatRoll(12, 28), ChargingBoss.Skill.SHELL);
		if (!ch.isActive() || ch.pos != pos || !mech.isActive()) return;
		// 中心沿发射时的弹道延伸。机甲自己踩到中心时，改用远离英雄的方向。
		Ballistica ray;
		if (direct) {
			int from = ch == mech ? Dungeon.hero.pos : origin;
			if (from == pos) return;
			ray = ChargingBoss.pushPath(from, pos);
		} else {
			ray = new Ballistica(pos, pos + (pos - center), Ballistica.MAGIC_BOLT);
		}
		if (ray != null) WandOfBlastWave.throwFixed(ch, ray, (direct ? 2 : 1) * (ch == mech ? 1 : 3));
	}

	private void detonate() {
		// 引信已到期的炸弹可能已被连锁引爆，只处理此时仍在原范围内的炸弹。
		for (int cell : cells) {
			Char ch = Actor.findChar(cell);
			if (ch instanceof PrimedBomb) ((PrimedBomb) ch).detonate();
		}
		for (int id : attached) {
			Actor buff = Actor.findById(id);
			if (buff instanceof Noisemaker.Attached) ((Noisemaker.Attached) buff).explode();
		}
		for (int cell : cells) Bomb.detonateLit(cell);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("step", actPriority);
		if (actPriority != ARRIVAL) {
			bundle.put("origin", origin);
			bundle.put("center", center);
			bundle.put("cells", cells);
			bundle.put("attached", attached);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		actPriority = bundle.getInt("step");
		if (actPriority != ARRIVAL) {
			origin = bundle.getInt("origin");
			center = bundle.getInt("center");
			cells = bundle.getIntArray("cells");
			attached = bundle.getIntArray("attached");
		}
	}
}
