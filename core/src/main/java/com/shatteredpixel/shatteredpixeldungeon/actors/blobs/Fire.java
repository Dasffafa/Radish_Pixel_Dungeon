/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;

import java.util.BitSet;

public class Fire extends Blob {

	// 只有需要在下一回合追踪同一处火源的攻击才分配编号。灭火后同格的新火另计。
	private int lastIgnition;
	private int[] ignitions;
	private BitSet fresh;
	private BitSet doused;
	private BitSet pendingFireballs;
	private boolean restoreFireballs;

	// 发射时只登记落点。首次创建火场时由攻击者的行动顺序决定它哪一轮开始燃烧。
	public static Fire aimFireball(int cell) {
		Fire fire = Blob.seed(cell, 0, Fire.class);
		if (fire.pendingFireballs == null) fire.pendingFireballs = new BitSet();
		fire.pendingFireballs.set(cell);
		GameScene.add(fire);
		return fire;
	}

	// 火球落在空地只留一回合火。只有压倒草时才需要更新地形和视野。
	public boolean landFireball(Level level, int cell) {
		if (pendingFireballs == null || !pendingFireballs.get(cell)) return false;
		pendingFireballs.clear(cell);
		if (level.water[cell]) return false;
		int terrain = level.map[cell];
		boolean grass = terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS;
		if (grass) Level.set(cell, Terrain.GRASS, level);
		seed(level, cell, grass ? 4 : 1);
		return grass;
	}

	@Override
	public void onBuildFlagMaps(Level level) {
		super.onBuildFlagMaps(level);
		// 飞行动画不存档。仅在读回该关卡时补上尚未执行的落点，不依赖花还活着。
		if (!restoreFireballs) return;
		restoreFireballs = false;
		for (int i = pendingFireballs.nextSetBit(0); i >= 0 && i < level.length(); i = pendingFireballs.nextSetBit(i+1)) {
			landFireball(level, i);
		}
		// 读档的旧火量尚未计入范围。首帧按完整的火场重新计算，不能只扫描新落点。
		area.setEmpty();
	}

	public void igniteBlast(int cell, boolean wasBurning) {
		if (isEvolving()) {
			// 连锁爆炸时 seed 也在排队，先等旧火场完成扩散。
			deferUntilEvolved(() -> igniteBlast(cell, wasBurning));
		} else if (Blob.volumeAt(cell, Freezing.class) > 0) {
			Dungeon.level.blobs.get(Freezing.class).clearAfterEvolve(cell);
			clear(cell);
		} else if (cur[cell] > 0) {
			igniteNow(cell, wasBurning);
		}
	}

	public int igniteNow(int cell, boolean wasBurning) {
		if (ignitions == null) ignitions = new int[cur.length];
		if (ignitions[cell] == 0) {
			ignitions[cell] = ++lastIgnition;
			// 旧火场的下一次行动可能不足一回合。只推迟新火的首轮蔓延和消耗。
			if (!wasBurning && cooldown() < TICK) {
				if (fresh == null) fresh = new BitSet();
				fresh.set(cell);
			}
		}
		int id = ignitions[cell];
		burnCell(cell);
		return id;
	}

	public boolean stillBurning(int cell, int id) {
		return id != 0 && ignitions != null && ignitions[cell] == id && cur[cell] > 0;
	}

	private boolean spreadsFrom(int cell) {
		return cur[cell] > 0 && (fresh == null || !fresh.get(cell));
	}

	private void forget(int cell) {
		if (ignitions != null) ignitions[cell] = 0;
		if (fresh != null) fresh.clear(cell);
	}

	@Override
	public void clear(int cell) {
		super.clear(cell);
		forget(cell);
	}

	@Override
	public void fullyClear() {
		super.fullyClear();
		ignitions = null;
		fresh = null;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (pendingFireballs != null && !pendingFireballs.isEmpty()) bundle.put("pending_fireballs", pendingFireballs.toLongArray());
		if (lastIgnition > 0) bundle.put("last_ignition", lastIgnition);
		if (volume > 0 && ignitions != null) bundle.put("ignitions", ignitions);
		if (fresh != null && !fresh.isEmpty()) bundle.put("fresh_fire", fresh.toLongArray());
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		String pending = bundle.contains("pending_fireballs") ? "pending_fireballs" : "pending_grass";
		if (bundle.contains(pending)) {
			pendingFireballs = BitSet.valueOf(bundle.getLongArray(pending));
			restoreFireballs = true;
		}
		if (bundle.contains("last_ignition")) lastIgnition = bundle.getInt("last_ignition");
		if (bundle.contains("ignitions")) ignitions = bundle.getIntArray("ignitions");
		if (bundle.contains("fresh_fire")) fresh = BitSet.valueOf(bundle.getLongArray("fresh_fire"));
	}

	@Override
	public void seed(Level level, int cell, int amount) {
		// 地火烧到酒坛时仍在遍历旧火场。此时写入 cur 会漏掉扫过的格子，还会把火量算两次。
		if (isEvolving()) {
			deferUntilEvolved(() -> super.seed(level, cell, amount));
		} else {
			super.seed(level, cell, amount);
		}
	}

	@Override
	public boolean act() {
		try {
			return super.act();
		} finally {
			if (fresh != null) fresh.clear();
		}
	}

	public static boolean extinguish( int cell ) {
		boolean extinguished = false;
		for (Blob blob : Dungeon.level.blobs.values()) {
			if (blob instanceof Fire && (blob.volume > 0 || blob.isEvolving()) && blob.cur[cell] > 0) {
				Fire fire = (Fire) blob;
				if (fire.isEvolving()) {
					if (fire.doused == null) fire.doused = new BitSet();
					fire.doused.set(cell);
				} else {
					fire.clear(cell);
				}
				extinguished = true;
			}
		}
		return extinguished;
	}

	@Override
	protected void evolve() {

		boolean[] flamable = Dungeon.level.flamable;
		int cell;
		int fire;
		
		Freezing freeze = (Freezing)Dungeon.level.blobs.get( Freezing.class );

		boolean observe = false;

		for (int i = area.left-1; i <= area.right; i++) {
			for (int j = area.top-1; j <= area.bottom; j++) {
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0) {
					
					if (freeze != null && freeze.volume > 0 && freeze.cur[cell] > 0){
						freeze.clear(cell);
						off[cell] = cur[cell] = 0;
						forget(cell);
						continue;
					}

					if (fresh != null && fresh.get(cell)) {
						volume += (off[cell] = cur[cell]);
						continue;
					}

					burnCell( cell );

					fire = cur[cell] - 1;
					if (fire <= 0) forget(cell);
					if (fire <= 0 && flamable[cell]) {

						Dungeon.level.destroy( cell );

						observe = true;
						GameScene.updateMap( cell );

					}

				} else if (freeze == null || freeze.volume <= 0 || freeze.cur[cell] <= 0) {

					if (flamable[cell]
							&& (spreadsFrom(cell-1)
							|| spreadsFrom(cell+1)
							|| spreadsFrom(cell-Dungeon.level.width())
							|| spreadsFrom(cell+Dungeon.level.width()))) {
						fire = 4;
						burnCell( cell );
						area.union(i, j);
					} else {
						fire = 0;
					}

				} else {
					fire = 0;
				}

				volume += (off[cell] = fire);
			}
		}

		// 普通药水溅落只浇灭已有火焰。尚未铺开的酒火之后才加入，仍可被范围净化清除。
		if (doused != null) {
			for (int pos = doused.nextSetBit(0); pos >= 0; pos = doused.nextSetBit(pos + 1)) {
				volume -= off[pos];
				off[pos] = 0;
				forget(pos);
			}
			doused = null;
		}
		if (observe) {
			Dungeon.observe();
		}
	}
	
	protected void burnCell( int pos ) {
		burn( pos );
	}

	public static void burn( int pos ) {
		burn( pos, true );
	}

	protected static void burn( int pos, boolean burnCharacter ) {
		Char ch = Actor.findChar( pos );
		if (burnCharacter && ch != null && !ch.isImmuneTo(DamageType.FIRE)) {
			Buff.affect( ch, Burning.class ).reignite( ch );
		}
		
		Heap heap = Dungeon.level.heaps.get( pos );
		if (heap != null) {
			heap.burn();
		}

		Plant plant = Dungeon.level.plants.get( pos );
		if (plant != null){
			plant.wither();
		}
	}
	
	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );
		emitter.pour( FlameParticle.FACTORY, 0.03f );
	}
	
	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}
}
