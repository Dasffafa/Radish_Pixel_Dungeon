package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallBallistics;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallChargeOverlay;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallFlight;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.Camera;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BreakBall extends MissileWeapon {

	public static final String AC_KNOCK = "KNOCK";
	public static final String AC_RECALL = "RECALL";

	public static final int VARIANT_1 = 0;
	public static final int VARIANT_2 = 1;
	public static final int VARIANT_EGG = 2;

	public int variant;
	public int baseStrReq;

	{
		tier = 5;
		baseUses = 10;
		sticky = false;
	}

	public BreakBall() {
		super();
		// 生成时在 10-18 之间随机力量需求，同时作为破坏球的质量
		baseStrReq = Random.IntRange( 10, 18 );
		// 0.5% 几率生成原先的奶蛋贴图，其余在两张破坏球贴图间等概率随机
		float roll = Random.Float();
		if ( roll < 0.005f ) {
			setVariant( VARIANT_EGG );
		} else if ( roll < 0.5025f ) {
			setVariant( VARIANT_1 );
		} else {
			setVariant( VARIANT_2 );
		}
	}

	@Override
	public int STRReq( int lvl ) {
		lvl = Math.max( 0, lvl );
		return baseStrReq - (int) (Math.sqrt( 8 * lvl + 1 ) - 1) / 2;
	}

	public float mass() {
		return Math.max( 1f, STRReq() );
	}

	public void setVariant( int variant ) {
		this.variant = variant;
		switch ( variant ) {
			case VARIANT_2:
				image = ItemSpriteSheet.BREAK_BALL_2;
				break;
			case VARIANT_EGG:
				image = ItemSpriteSheet.BREAK_BALL_EGG;
				break;
			case VARIANT_1:
			default:
				image = ItemSpriteSheet.BREAK_BALL_1;
				break;
		}
	}

	@Override
	public boolean isSimilar( Item item ) {
		return super.isSimilar( item )
				&& ((BreakBall) item).variant == variant
				&& ((BreakBall) item).baseStrReq == baseStrReq;
	}

	@Override
	public Item split( int amount ) {
		Item split = super.split( amount );
		if ( split instanceof BreakBall ) {
			((BreakBall) split).setVariant( this.variant );
			((BreakBall) split).baseStrReq = this.baseStrReq;
		}
		return split;
	}

	// 正常投掷只能投掷较短距离：(力量 - 力量需求) 格
	@Override
	public int throwPos( Hero user, int dst ) {
		int maxDist = Math.max( 1, user.STR() - STRReq() );
		Ballistica trajectory = new Ballistica( user.pos, dst, Ballistica.PROJECTILE );
		int dist = Math.min( trajectory.dist, maxDist );
		return trajectory.cellBeforeBars( dist );
	}

	// 点击放下时在英雄身边生成 BreakBallEntity
	@Override
	public void doDrop( Hero hero ) {
		if ( Dungeon.level == null || hero == null ) {
			super.doDrop( hero );
			return;
		}

		int cell = findSpawnCell( hero.pos );
		if ( cell == -1 ) {
			GLog.w( Messages.get( this, "no_space" ) );
			return;
		}

		BreakBall single = (BreakBall) detach( hero.belongings.backpack );
		if ( single == null ) return;

		spawnEntityAt( single, cell, false );
		hero.spendAndNext( TIME_TO_DROP );
		GLog.i( Messages.get( this, "spawned" ) );
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if ( hero != null && !BreakBallFlight.isFlying() && findEntity() != null ) {
			actions.add( AC_KNOCK );
			actions.add( AC_RECALL );
		}
		return actions;
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if ( !hero.ready ) return;

		if ( !AC_RECALL.equals( action ) && !AC_KNOCK.equals( action ) ) return;
		if ( BreakBallFlight.isFlying() ) {
			GLog.w( Messages.get( this, "flight_active" ) );
			return;
		}
		BreakBallEntity entity = findEntity();
		if ( entity == null ) {
			GLog.w( Messages.get( this, "no_egg" ) );
			return;
		}
		if ( AC_KNOCK.equals( action ) ) {
			startKnock( entity );
		} else if ( recallEntity( entity ) ) {
			hero.spendAndNext( 1f );
		}
		updateQuickslot();
	}

	private static boolean available( BreakBallEntity entity ) {
		return entity != null && entity.isAlive() && !BreakBallFlight.isFlying()
				&& Dungeon.level != null && Dungeon.level.mobs.contains( entity )
				&& Dungeon.hero != null && Dungeon.hero.sprite != null && GameScene.tilemap() != null;
	}

	public static boolean startKnock( BreakBallEntity entity ) {
		if ( !available( entity ) ) return false;
		new BreakBallChargeOverlay(GameScene.tilemap(), entity);
		GLog.i( Messages.get( BreakBall.class, "charging" ) );
		return true;
	}

	// 直接投掷后留下的是物品堆，“放下”生成的则是实体。长按时只操作点中的这一颗。
	public static Runnable knockAction(Object target) {
		if (target instanceof BreakBallEntity) {
			BreakBallEntity entity = (BreakBallEntity)target;
			return () -> {
				if (inReach(entity.pos) && Dungeon.hero.ready) startKnock(entity);
			};
		}
		if (!(target instanceof Heap)) return null;
		Heap heap = (Heap)target;
		if (heap.type != Heap.Type.HEAP || !(heap.peek() instanceof BreakBall)) return null;
		BreakBall ball = (BreakBall)heap.peek();
		return () -> {
			if (inReach(heap.pos) && ball.canLaunchFrom(heap)) {
				new BreakBallChargeOverlay(GameScene.tilemap(), heap, ball);
				GLog.i(Messages.get(BreakBall.class, "charging"));
			}
		};
	}

	private static boolean inReach(int cell) {
		if (!Dungeon.level.adjacent(Dungeon.hero.pos, cell)) {
			GLog.w(Messages.get(BreakBall.class, "too_far"));
			return false;
		}
		return true;
	}

	public boolean canLaunchFrom(Heap heap) {
		return Dungeon.hero.ready && !BreakBallFlight.isFlying() && GameScene.tilemap() != null
				&& Dungeon.level.heaps.get(heap.pos) == heap && heap.type == Heap.Type.HEAP && heap.peek() == this
				&& Dungeon.level.adjacent(Dungeon.hero.pos, heap.pos) && Dungeon.level.heroFOV[heap.pos]
				&& !Dungeon.level.solid[heap.pos] && !Dungeon.level.pit[heap.pos] && Actor.findChar(heap.pos) == null;
	}

	// 只有蓄力结束且轨迹有效时才从原堆分出一颗，取消和挥空不改变堆叠或耐久。
	public BreakBallEntity launchFrom(Heap heap) {
		if (!canLaunchFrom(heap)) return null;
		BreakBall single = (BreakBall)(quantity() > 1 ? split(1) : heap.pickUp());
		return single == null ? null : spawnEntityAt(single, heap.pos, true);
	}

	/** 每次发射消耗一次耐久，返回是否已损毁 */
	public boolean consumeLaunchDurability() {
		decrementDurability();
		return durability <= 0;
	}

	public static boolean recallEntity( BreakBallEntity entity ) {
		if ( !available( entity ) ) return false;
		int width = Dungeon.level.width();
		float heroX = Dungeon.hero.pos % width;
		float heroY = Dungeon.hero.pos / width;
		float ex = entity.pos % width;
		float ey = entity.pos / width;

		BreakBallBallistics.Result result = BreakBallBallistics.computeRecall(
				ex, ey, heroX, heroY, 0.35f, BreakBallFlight.solidTest() );
		if ( result == null ) {
			entity.collectToHero();
			return true;
		}

		Actor.add( new BreakBallFlight( entity, result, entity.ballRadius(), true ) );
		return true;
	}

	public static BreakBallEntity findEntity() {
		if ( Dungeon.level == null || Dungeon.hero == null ) return null;
		BreakBallEntity nearest = null;
		float best = Float.MAX_VALUE;
		for ( Mob mob : Dungeon.level.mobs ) {
			if ( !(mob instanceof BreakBallEntity) || !mob.isAlive() ) continue;
			float distance = Dungeon.level.trueDistance( Dungeon.hero.pos, mob.pos );
			if ( nearest == null || distance < best || (distance == best && mob.pos < nearest.pos) ) {
				nearest = (BreakBallEntity) mob;
				best = distance;
			}
		}
		return nearest;
	}

	public static boolean quickFire() {
		if ( BreakBallFlight.isFlying() || GameScene.tilemap() == null || Dungeon.hero == null
				|| Dungeon.hero.sprite == null || !Dungeon.hero.ready ) return false;

		Camera cam = Camera.main;
		if ( cam == null ) return false;
		PointF hover = PointerEvent.currentHoverPos();
		if ( hover == null ) return false;
		PointF mouse = cam.screenToCamera( (int) hover.x, (int) hover.y );

		float size = DungeonTilemap.SIZE;
		float heroX = Dungeon.hero.pos % Dungeon.level.width();
		float heroY = Dungeon.hero.pos / Dungeon.level.width();
		PointF originWorld = new PointF( (heroX + 0.5f) * size, (heroY + 0.5f) * size );

		BreakBallEntity entity = findEntity();
		BreakBall previewItem = entity != null ? entity.getSourceItem() : Dungeon.hero.belongings.getItem( BreakBall.class );
		if ( entity == null && previewItem == null ) return false;

		// 飞行中也要为新球保留合法格子，避免中途存档后和英雄重叠。
		int cell = entity == null ? findSpawnCell( Dungeon.hero.pos ) : entity.pos;
		if ( cell < 0 ) return false;
		float dx = mouse.x - originWorld.x;
		float dy = mouse.y - originWorld.y;
		if ( Math.hypot( dx, dy ) < 1e-4f ) return false;
		float mass = entity != null ? entity.mass() : previewItem.mass();
		float weaponDmg = Dungeon.hero.projectileDamageRoll();
		BreakBallBallistics.Result result = BreakBallBallistics.computeStraight(
				heroX, heroY, dx, dy,
				1f, weaponDmg, mass, BreakBallFlight.solidTest() );
		if ( result == null ) return false;

		if ( entity == null ) {
			BreakBall single = (BreakBall) previewItem.detach( Dungeon.hero.belongings.backpack );
			if ( single == null ) return false;
			entity = spawnEntityAt( single, cell, true );
		}

		entity.consumeDurability();
		Actor.add( new BreakBallFlight( entity, result, entity.ballRadius() ) );
		return true;
	}

	private static int findSpawnCell( int around ) {
		for ( int i : PathFinder.NEIGHBOURS8 ) {
			int p = around + i;
			if ( Dungeon.level.insideMap( p )
					&& !Dungeon.level.solid[p]
					&& !Dungeon.level.avoid[p]
					&& Actor.findChar( p ) == null ) {
				return p;
			}
		}
		return -1;
	}

	private static BreakBallEntity spawnEntityAt( BreakBall item, int cell, boolean launching ) {
		// 放到地上后独立消耗耐久，不能再记到拆出它的那一叠上。
		item.parent = null;
		BreakBallEntity entity = new BreakBallEntity( item );
		entity.pos = cell;
		entity.state = entity.PASSIVE;
		GameScene.add( entity, 1f );
		// 快捷发射从英雄格起飞，落地前不触发临时格的陷阱。
		if ( !launching ) {
			ScrollOfTeleportation.appear( entity, cell );
		}
		return entity;
	}

	@Override
	public String statsInfo() {
		return Messages.get( this, "ability_desc" );
	}

	private static final String VARIANT = "variant";
	private static final String BASE_STR_REQ = "base_str_req";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( VARIANT, variant );
		bundle.put( BASE_STR_REQ, baseStrReq );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		setVariant( bundle.getInt( VARIANT ) );
		baseStrReq = bundle.contains( BASE_STR_REQ ) ? bundle.getInt( BASE_STR_REQ ) : 14;
	}
}
