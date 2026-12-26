package com.shatteredpixel.shatteredpixeldungeon.custom.breakball;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamagePipeline;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.GameMath;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.HashMap;

public class BreakBallFlight extends Actor {

	private static final float MAX_ROLL_SPEED = 720f;
	private static final int MAX_IMPACT_DAMAGE = 30;
	private static final float FULL_SPEED = 31f;
	private static final int MAX_HITS_PER_CHAR = 2;

	private final BreakBallEntity entity;
	private final ArrayList<PointF> path;
	private final ArrayList<Float> times;
	private final ArrayList<Float> speeds;
	private final ArrayList<BreakBallBallistics.Crossing> crossings;
	private final float duration;
	private final float radiusCells;
	private final int levelWidth;

	private static volatile BreakBallFlight active;

	private final boolean recallMode;
	private static final float RECALL_MAX_TIME = 6f;
	private static final float CONTACT_DIST = 0.65f;

	public static boolean isFlying() {
		// 读档后实体来自新的关卡，旧场景尚未结束的动画不能继续锁住新球。
		BreakBallFlight flight = active;
		return flight != null && flight.onLevel();
	}

	private boolean onLevel() {
		return Dungeon.level != null && entity != null && entity.isAlive() && Dungeon.level.mobs.contains( entity );
	}

	{
		actPriority = VFX_PRIO + 11;
	}

	public BreakBallFlight( BreakBallEntity entity, BreakBallBallistics.Result result, float radiusCells ) {
		this( entity, result, radiusCells, false );
	}

	public BreakBallFlight( BreakBallEntity entity, BreakBallBallistics.Result result, float radiusCells, boolean recallMode ) {
		this.entity = entity;
		this.path = result.path;
		this.times = result.times;
		this.speeds = result.speeds;
		this.crossings = result.crossings;
		this.duration = Math.max( 0.05f, result.duration );
		this.radiusCells = radiusCells;
		this.levelWidth = Dungeon.level.width();
		this.recallMode = recallMode;
		active = this;
	}

	@Override
	protected boolean act() {
		Actor.remove( this );

		if ( active != this || !onLevel() ) {
			if ( active == this ) active = null;
			return true;
		}

		if ( entity.sprite == null || entity.sprite.parent == null ) {
			land();
			active = null;
			return true;
		}
		new Effect();
		return false;
	}

	private void land() {
		if ( recallMode ) {
			entity.collectToHero();
			return;
		}

		PointF end = path.get( path.size() - 1 );
		int cell = freeCell( BreakBallBallistics.cellOf( end.x ), BreakBallBallistics.cellOf( end.y ) );
		if ( cell == -1 ) {
			entity.collectToHero();
			return;
		}

		entity.pos = cell;
		if ( entity.isBrokenAfterFlight() ) {
			entity.shatter();
		} else {
			if ( entity.sprite != null ) {
				entity.sprite.place( cell );
				entity.sprite.angle = 0;
				entity.sprite.visible = Dungeon.level.heroFOV[cell];
			}
			Dungeon.level.occupyCell( entity );
			if ( entity.isAlive() && entity.sprite != null && Dungeon.level.heroFOV[cell] ) {
				entity.sprite.flash();
			}
		}
	}

	private boolean canLand( int cell ) {
		if ( !Dungeon.level.insideMap( cell ) || Dungeon.level.solid[cell] || Dungeon.level.pit[cell]
				|| cell == Dungeon.hero.pos ) return false;
		Char occupying = Actor.findChar( cell );
		return occupying == null || occupying == entity;
	}

	private int freeCell( int cx, int cy ) {
		int h = Dungeon.level.height();
		int best = -1;
		int bestDist = Integer.MAX_VALUE;

		for ( int y = Math.max( 0, cy - 3 ); y <= Math.min( h - 1, cy + 3 ); y++ ) {
			for ( int x = Math.max( 0, cx - 3 ); x <= Math.min( levelWidth - 1, cx + 3 ); x++ ) {
				int cell = y * levelWidth + x;
				if ( !canLand( cell ) ) continue;
				int d = (cx - x) * (cx - x) + (cy - y) * (cy - y);
				if ( d < bestDist ) {
					bestDist = d;
					best = cell;
				}
			}
		}

		return best != -1 ? best : canLand( entity.pos ) ? entity.pos : -1;
	}

	private void impactFx( PointF at, float speed ) {
		float f = GameMath.gate( 0.15f, speed / 28f, 1f );

		int cell = BreakBallBallistics.cellOf( at.y ) * levelWidth + BreakBallBallistics.cellOf( at.x );
		if ( cell >= 0 && cell < Dungeon.level.length() ) {
			WandOfBlastWave.BlastWave.blast( cell, 1.2f + 2.4f * f );
		}

		PixelScene.shake( 1, 0.15f + 0.55f * f );
		Sample.INSTANCE.play( Assets.Sounds.BREAK_BALL_ANDY, 0.35f + 0.65f * f, 1f );
	}

	private void hitChar( Char ch, float speed ) {
		if ( ch == Dungeon.hero || ch == entity || !ch.isAlive() ) return;

		// 碰撞伤害与动量（质量 × 速度）成正比
		float massFactor = entity.mass() / BreakBallBallistics.REF_MASS;
		int dmg = Math.max( 1, Math.round( MAX_IMPACT_DAMAGE * massFactor * (speed / FULL_SPEED) ) );
		DamagePipeline.apply( ch, new DamageInfo( dmg, DamageType.PHYSICAL, null, null,
				new BreakBallImpact() ) );

		if ( ch instanceof Mob && ch.isAlive() ) {
			((Mob) ch).aggro( entity );
		}
	}

	public static class BreakBallImpact {}

	public static BreakBallBallistics.SolidTest solidTest() {
		return ( cx, cy ) -> {
			int w = Dungeon.level.width();
			int h = Dungeon.level.height();
			if ( cx < 0 || cy < 0 || cx >= w || cy >= h ) return true;
			return Dungeon.level.solid[cy * w + cx];
		};
	}

	private void finish() {
		if ( active == this ) active = null;
		next();
	}

	private class Effect extends Visual {

		private float elapsed;
		private int lastBounce;
		private int nextCrossing;
		private final PointF spriteOffset;
		private final HashMap<Char, Integer> hitCount = new HashMap<>();

		public Effect() {
			super( 0, 0, 0, 0 );
			spriteOffset = entity.sprite.worldToCamera( entity.pos );
			spriteOffset.x -= (entity.pos % levelWidth) * DungeonTilemap.SIZE;
			spriteOffset.y -= (entity.pos / levelWidth) * DungeonTilemap.SIZE;
			entity.sprite.origin.set( entity.sprite.width() / 2f, entity.sprite.height() / 2f );
			entity.sprite.parent.add( this );
		}

		@Override
		public void destroy() {
			if ( BreakBallFlight.active == BreakBallFlight.this ) finish();
			super.destroy();
		}

		private void complete() {
			killAndErase();
			try {
				if ( BreakBallFlight.active == BreakBallFlight.this && onLevel() ) land();
			} finally {
				finish();
			}
		}

		@Override
		public void update() {
			super.update();
			if ( BreakBallFlight.active != BreakBallFlight.this || !onLevel()
					|| entity.sprite == null || entity.sprite.parent == null ) {
				complete();
				return;
			}

			elapsed += Game.elapsed;
			float t = Math.min( elapsed, duration );

			int seg = 0;
			while ( seg < times.size() - 2 && t > times.get( seg + 1 ) ) {
				seg++;
			}

			PointF a = path.get( seg );
			PointF b = path.get( Math.min( seg + 1, path.size() - 1 ) );
			float t0 = times.get( seg );
			float t1 = times.get( Math.min( seg + 1, times.size() - 1 ) );
			float f = GameMath.gate( 0f, (t - t0) / Math.max( 1e-3f, t1 - t0 ), 1f );
			if ( seg < speeds.size() ) {
				// 与轨迹积分使用相同的减速，避免长直线上先掉血、球还在后面。
				float initial = speeds.get( seg );
				float decel = BreakBallBallistics.FRICTION * (t1 - t0) / 2f;
				f *= (initial - decel * f) / Math.max( 1e-3f, initial - decel );
			}
			float x = a.x + (b.x - a.x) * f;
			float y = a.y + (b.y - a.y) * f;
			entity.sprite.x = spriteOffset.x + x * DungeonTilemap.SIZE;
			entity.sprite.y = spriteOffset.y + y * DungeonTilemap.SIZE;

			float segLen = PointF.distance( a, b );
			float segSpeed = segLen / Math.max( 1e-3f, t1 - t0 );
			float degPerSec = Math.min( MAX_ROLL_SPEED,
					segSpeed / (2f * (float) Math.PI * Math.max( 0.05f, radiusCells )) * 360f );
			entity.sprite.angle += degPerSec * Game.elapsed;

			if ( !recallMode && seg > lastBounce ) {
				lastBounce = seg;
				float prevDur = Math.max( 1e-3f, times.get( seg ) - times.get( seg - 1 ) );
				float impactSpeed = Math.max( 0f, speeds.get( seg - 1 ) - BreakBallBallistics.FRICTION * prevDur );
				impactFx( a, impactSpeed );
			}

			if ( recallMode ) {
				float dxp = x - Dungeon.hero.pos % levelWidth;
				float dyp = y - Dungeon.hero.pos / levelWidth;
				if ( dxp * dxp + dyp * dyp <= CONTACT_DIST * CONTACT_DIST || elapsed >= RECALL_MAX_TIME ) {
					complete();
					return;
				}
			} else {
				// 一次穿过只命中一次，反弹后再次进入该格才有第二次命中。
				while ( nextCrossing < crossings.size() && crossings.get( nextCrossing ).time <= t ) {
					BreakBallBallistics.Crossing step = crossings.get( nextCrossing++ );
					Char ch = Actor.findChar( step.y * levelWidth + step.x );
					if ( ch == null || ch == Dungeon.hero || ch == entity ) continue;
					int hits = hitCount.getOrDefault( ch, 0 );
					if ( hits >= MAX_HITS_PER_CHAR ) continue;
					hitCount.put( ch, hits + 1 );
					hitChar( ch, step.speed );
				}
			}

			if ( elapsed >= duration ) complete();
		}
	}
}
