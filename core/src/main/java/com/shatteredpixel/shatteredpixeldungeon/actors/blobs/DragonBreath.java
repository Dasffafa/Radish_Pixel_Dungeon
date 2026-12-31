package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BlobImmunity;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.CaveDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.DragonBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.BitSet;

public class DragonBreath extends Blob implements Hero.Doom {

	private static void fireDeath(Blob source) {
		Badges.validateDeathFromFire();
		Dungeon.fail(source);
		GLog.n(Messages.get(Burning.class, "ondeath"));
	}

	@Override
	public void onDeath() {
		fireDeath(this);
	}

	// 新一口龙息能覆盖旧水面，当前这一口却不能立刻从旁边漫回刚扑灭的格子。
	private BitSet cleared = new BitSet();

	@Override
	public void seed(Level level, int cell, int amount) {
		if (amount <= 0) return;
		if (volume == 0) cleared.clear();
		cleared.clear(cell);
		super.seed(level, cell, amount);
		if (level == Dungeon.level) FireWater.cover(cell);
	}

	@Override
	public void clear(int cell) {
		if (volume > 0) cleared.set(cell);
		super.clear(cell);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (volume > 0 && !cleared.isEmpty()) bundle.put("extinguished", cleared.toLongArray());
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains("extinguished")) cleared = BitSet.valueOf(bundle.getLongArray("extinguished"));
	}

	@Override
	protected void evolve() {
		super.evolve();
		for (int y = area.top; y < area.bottom; y++) {
			for (int x = area.left; x < area.right; x++) {
				int cell = x + y * Dungeon.level.width();
				if (cur[cell] == 0 && off[cell] == 0) continue;
				if (cleared.get(cell) || Blob.volumeAt(cell, StormCloud.class) > 0) {
					volume -= off[cell];
					off[cell] = 0;
				} else {
					FireWater.cover(cell);
					ignite(Actor.findChar(cell), 5);
				}
			}
		}
	}

	// 同层后续吐息会复用原来的气体对象，它的下次行动可能就在这一回合内。
	public void startSpreadTimer() {
		postpone(TICK);
	}

	private static boolean exposed(Char ch) {
		return ch != null && ch.isActive() && !(ch instanceof CaveDragon) && !(ch instanceof DragonCore)
				&& ch.buff(BlobImmunity.class) == null && !ch.isImmuneTo(DamageType.BURNING_STATUS);
	}

	// 仅喷吐瞬间结算两次。气云蔓延、近战点燃和普通地面接触不重复喷吐。
	public void hit(Char ch) {
		if (!exposed(ch)) return;
		Buff.prolong(ch, LavaCooldown.class, TICK);
		for (int i = 0; i < 2 && exposed(ch); i++) {
			ch.damage(DamageInfo.burningStatus(Burning.burnDamage(ch), this));
		}
		ignite(ch, 5);
	}

	public static class LavaCooldown extends FlavourBuff {}

	public static void ignite(Char ch, int turns) {
		if (ch == null || !ch.isActive() || Dungeon.level.water[ch.pos]
				|| ch.buff(BlobImmunity.class) != null || ch.isImmune(Burning.class)) return;
		Burning burning = Buff.affect(ch, Burning.class);
		if (burning != null) burning.reignite(ch, turns);
	}

	@Override
	public void use(BlobEmitter emitter) {
		super.use(emitter);
		emitter.pour(FlameParticle.FACTORY, 0.12f);
	}

	@Override
	public String tileDesc() {
		return Messages.get(this, "desc");
	}

	// 只借用气体扩散算法，不加入行动队列，也不写回真实气云。
	public static class Forecast extends Blob {
		public void edges(DragonBreath gas, BitSet moving) {
			moving.clear();
			if (gas == null || gas.volume <= 0 || gas.cur == null) return;
			cur = gas.cur;
			if (off == null || off.length != cur.length) off = new int[cur.length];
			area.set(gas.area);
			if (area.isEmpty()) setupArea();
			volume = 0;
			super.evolve();
			int w = Dungeon.level.width();
			for (int y = area.top; y < area.bottom; y++) {
				for (int x = area.left; x < area.right; x++) {
					int cell = x + w * y;
					if (off[cell] <= 0 || cur[cell] > 0 || gas.cleared.get(cell)
							|| volumeAt(cell, StormCloud.class) > 0 || FireWater.groundAt(Dungeon.level, cell) < 0) continue;
					for (int dir : PathFinder.NEIGHBOURS4) {
						int edge = cell + dir;
						if (cur[edge] > 0 && volumeAt(edge, FireWater.class) > 0) moving.set(edge);
					}
				}
			}
		}
	}

	// 火云散去后，留在地面的液体仍可由水爆、暴风骤雨和净化药剂清除。
	public static class FireWater extends Blob implements Hero.Doom {
		@Override
		public void onDeath() {
			fireDeath(this);
		}

		private static int groundAt(Level level, int cell) {
			if (!(level instanceof DragonBossLevel) || !level.insideMap(cell) || level.solid[cell]
					|| volumeAt(cell, FireWater.class) > 0 || level.getTransition(cell) != null) return -1;
			int ground = level.map[cell];
			switch (ground) {
				case Terrain.TRAP: case Terrain.SECRET_TRAP: case Terrain.INACTIVE_TRAP:
					// 像暴风骤雨一样冲掉陷阱。净化时不能复原一个没有陷阱实体的地块。
					return Terrain.EMPTY;
				case Terrain.WATER: case Terrain.EMPTY: case Terrain.EMPTY_DECO: case Terrain.EMPTY_SP:
				case Terrain.GRASS: case Terrain.EMBERS: case Terrain.HIGH_GRASS: case Terrain.FURROWED_GRASS:
					return ground;
				default: return -1;
			}
		}

		private static void cover(int cell) {
			Level level = Dungeon.level;
			int ground = groundAt(level, cell);
			if (ground < 0) return;
			// 只铺一次，格内的正数记录熄灭时应恢复的地形。
			GameScene.add(Blob.seed(cell, ground, FireWater.class));
			Level.set(cell, Terrain.CUSTOM_DECO_EMPTY);
			((DragonBossLevel)level).refreshFireWater(cell);
		}

		public void touch(Char ch) {
			if (ch.flying || !exposed(ch) || Dungeon.level.water[ch.pos]) return;
			ignite(ch, 5);
			LavaCooldown cooldown = ch.buff(LavaCooldown.class);
			if (ch.buff(Burning.class) != null || (cooldown != null && cooldown.cooldown() > 0)) return;
			// 踩入和液面行动可能紧挨着，先记时再结算，防止受伤位移再次触发。
			Buff.prolong(ch, LavaCooldown.class, TICK);
			ch.damage(DamageInfo.burningStatus(Burning.burnDamage(ch), this));
		}

		@Override
		public boolean act() {
			if (volume > 0) {
				for (Char ch : Actor.chars()) {
					if (Dungeon.level.insideMap(ch.pos) && cur[ch.pos] > 0) touch(ch);
				}
			}
			spend(TICK);
			return true;
		}

		@Override
		public void clear(int cell) {
			if (volume == 0 || cur[cell] == 0) return;
			int ground = cur[cell];
			super.clear(cell);
			if (Dungeon.level.map[cell] == Terrain.CUSTOM_DECO_EMPTY) Level.set(cell, ground);
			((DragonBossLevel)Dungeon.level).refreshFireWater(cell);
		}

		@Override
		public void fullyClear() {
			if (volume > 0) {
				for (int i = 0; i < cur.length; i++) if (cur[i] > 0) clear(i);
			}
			super.fullyClear();
		}
	}
}
