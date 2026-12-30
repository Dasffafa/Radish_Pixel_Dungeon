package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.events.AttackBlockedEvent;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackMissEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Tilemap;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

import java.util.Arrays;

public class NamelessSword extends MeleeWeapon {

	{
		image = ItemSpriteSheet.NAMELESS_SWORD;
		tier = 4;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 20 + 4 * lvl;
	}

	private static int scarDamage(int lvl) {
		return Math.max(1, 5 + lvl);
	}

	@Override
	public String statsInfo() {
		return Messages.get(this, "stats_desc", scarDamage(levelKnown ? buffedLvl() : 0));
	}

	private static boolean firstStrike(Char attacker, Char target) {
		return Dungeon.hero != null && Dungeon.level != null && attacker == Dungeon.hero && target instanceof Mob
				&& target.alignment == Char.Alignment.ENEMY && Dungeon.level.mobs.contains(target)
				&& !((Mob) target).struckByNameless && target.isAlive() && target.pos != attacker.pos;
	}

	private static Ballistica trace(int from, int to) {
		return new Ballistica(from, to, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
	}

	@Override
	public boolean canReach(Char owner, int target, int reachAdjustment) {
		return firstStrike(owner, Actor.findChar(target)) && trace(owner.pos, target).collisionPos == target
				|| super.canReach(owner, target, reachAdjustment);
	}

	// 在反弹等取消判定之后、击退或致死位移之前记录命中路线。
	@SubscribeEvent(event = AttackEvent.class, priority = -1000)
	public static void onAttack(AttackEvent event) {
		if (!event.isCancelled()) strike(event.getAttacker(), event.getDefender(), event.getAttackerWeapon(), true);
	}

	// 在逆转等补伤前记下这次出手。打空或被无敌挡下同样消耗首击机会。
	@SubscribeEvent(event = AttackMissEvent.class, priority = 200)
	public static void onMiss(AttackMissEvent event) {
		strike(event.getAttacker(), event.getDefender(), event.getAttackerWeapon(), false);
	}

	@SubscribeEvent(event = AttackBlockedEvent.class)
	public static void onBlocked(AttackBlockedEvent event) {
		strike(event.getAttacker(), event.getDefender(), event.getAttackerWeapon(), false);
	}

	private static void strike(Char attacker, Char target, Item weapon, boolean hit) {
		if (!(weapon instanceof NamelessSword) || !firstStrike(attacker, target)) return;
		((Mob) target).struckByNameless = true;
		if (!hit) return;
		// 攻击距离已由 canAttack 判定。索敌精英等效果可以让首击越过遮挡。
		Ballistica line = new Ballistica(attacker.pos, target.pos, Ballistica.STOP_TARGET);
		if (line.dist < 1) return;
		int damage = scarDamage(weapon.buffedLvl());
		Scar scar = Blob.seed(line.path.get(1), 0, Scar.class);
		scar.draw(line, damage);
		GameScene.add(scar);
	}

	public static class Scar extends Blob {

		// 伤害保存在楼层的 Blob 中，只另存每格的出入方向，交叉或并排的剑痕不自动相连。
		private static final String EDGES = "edges";
		private int[] edges;
		private Trail trail;

		private static int edge(int offset) {
			for (int i = 0; i < PathFinder.NEIGHBOURS8.length; i++) {
				if (PathFinder.NEIGHBOURS8[i] == offset) return 1 << i;
			}
			return 0;
		}

		private void draw(Ballistica line, int damage) {
			if (edges == null) edges = new int[cur.length];
			for (int i = 1; i <= line.dist; i++) {
				int cell = line.path.get(i);
				if (i < line.dist && Dungeon.level.solid[cell]) continue;
				if (damage > cur[cell]) seed(Dungeon.level, cell, damage - cur[cell]);
				edges[cell] |= edge(line.path.get(i - 1) - cell);
				if (i < line.dist) edges[cell] |= edge(line.path.get(i + 1) - cell);
			}
			if (trail != null) trail.refresh();
		}

		@Override
		public boolean act() {
			spend(TICK);
			if (volume <= 0) return true;
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.alignment != Char.Alignment.ENEMY || !mob.isActive() || mob.HP <= 0
						|| !Dungeon.level.insideMap(mob.pos) || cur[mob.pos] == 0 || mob.isInvulnerable(Scar.class)) continue;
				mob.damage(DamageInfo.physicalNoArmor(cur[mob.pos], this));
			}
			return true;
		}

		@Override
		public String tileDesc() {
			return Messages.get(this, "desc");
		}

		@Override
		public void use(BlobEmitter emitter) {
			super.use(emitter);
			Game.runOnRenderThread(() -> {
				if (this.emitter != emitter || Dungeon.level == null || Dungeon.level.blobs.get(Scar.class) != this) return;
				trail = new Trail(this);
				GameScene.add(trail, false);
			});
		}

		@Override
		public void clear(int cell) {
			super.clear(cell);
			if (edges != null) edges[cell] = 0;
			if (trail != null) trail.refresh();
		}

		@Override
		public void fullyClear() {
			super.fullyClear();
			edges = null;
			if (trail != null) trail.refresh();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			if (volume > 0) bundle.put(EDGES, edges);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			if (bundle.contains(EDGES)) edges = bundle.getIntArray(EDGES);
		}
	}

	private static class Trail extends CustomTilemap {
		private final Scar scar;
		private final int[] tiles;

		Trail(Scar scar) {
			this.scar = scar;
			texture = Assets.Environment.SWORD_SCAR;
			setRect(0, 0, Dungeon.level.width(), Dungeon.level.height());
			tiles = new int[tileW * tileH];
		}

		@Override
		public Tilemap create() {
			super.create();
			vis.map(tiles, tileW);
			refresh();
			return vis;
		}

		void refresh() {
			Arrays.fill(tiles, -1);
			if (scar.edges != null) {
				for (int i = 0; i < tiles.length; i++) {
					if (scar.edges[i] == 0) continue;
					// 每套裂缝按八方向掩码排列。位置决定外观，不消耗战斗随机数，读档后保持一致。
					int variant = (i * 0x9E3779B9) >>> 30;
					tiles[i] = variant * 256 + scar.edges[i];
				}
			}
			if (vis != null) vis.updateMap();
		}
	}
}
