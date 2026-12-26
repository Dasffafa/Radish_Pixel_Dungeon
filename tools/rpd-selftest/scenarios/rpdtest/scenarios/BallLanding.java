package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallBallistics;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallChargeOverlay;
import com.shatteredpixel.shatteredpixeldungeon.custom.breakball.BreakBallFlight;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageResult;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ReplacePoint;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.input.PointerEvent;
import com.watabou.input.ScrollEvent;
import com.watabou.noosa.Camera;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;
import com.watabou.utils.Signal;

import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BallLanding implements Scenario {
	public String describe() {
		return "破坏球的地面操作、取消、空挥、落点、召回与跨帧碰撞";
	}

	static int scrollListeners() {
		return Reflect.<Signal<?>>getStatic( ScrollEvent.class, "scrollSignal" ).numListeners();
	}

	private void open( H h, int cell ) {
		h.tryTap( cell );
		h.frames( 4 );
		h.require( h.findWindow( WndOptions.class ) != null, "点地上的球能选择打飞或收回" );
	}

	private void swing( H h, int cell, int side, float charge ) {
		int listeners = h.get( BallLanding::scrollListeners );
		open( h, cell );
		h.chooseOption( 0 );
		release(h, cell, side, charge, listeners);
	}

	static void release(H h, int cell, int side, float charge, int listeners) {
		h.input( "按下并松开打飞", () -> {
			BreakBallChargeOverlay overlay = Reflect.getStatic( BreakBallChargeOverlay.class, "aiming" );
			h.require( overlay != null, "进入蓄力" );
			PointF center = Dungeon.hero.sprite.center();
			int dx = cell % Arena.W - Dungeon.hero.pos % Arena.W;
			int dy = cell / Arena.W - Dungeon.hero.pos / Arena.W;
			Point at = Camera.main.cameraToScreen( center.x + side * dx * 32, center.y + side * dy * 32 );
			PointerEvent down = new PointerEvent( at.x, at.y, 0, PointerEvent.Type.DOWN, PointerEvent.LEFT );
			overlay.onSignal( down );
			Reflect.set( overlay, "charge", charge );
			overlay.onSignal( down.up() );
			h.check( Reflect.getStatic( BreakBallChargeOverlay.class, "aiming" ) == null
					&& scrollListeners() == listeners, "离开蓄力后清理输入监听" );
			h.check( Dungeon.hero.buff( ReplacePoint.PhysicalHitsTracker.class ) == null, "挥杆不叠改锥连击" );
		} );
		h.waitReady();
	}

	@Override
	public void run( H h ) {
		Arena.start( h );
		h.timeScale( 1f );
		h.world( "装备改锥", () -> Dungeon.hero.belongings.setWeapon( new ReplacePoint() ) );
		BreakBall item = h.give( new BreakBall() );
		h.useAndWait( item, Item.AC_DROP );
		BreakBallEntity ball = h.get( BreakBall::findEntity );
		h.require( ball != null && h.get( () -> Dungeon.hero.belongings.getItem( BreakBall.class ) == null ),
				"放下最后一颗球" );
		int cell = h.get( () -> ball.pos );
		float start = h.now();
		float initial = h.get( item::durabilityLeft );
		open( h, cell );
		h.screenshot( "last-ball" );
		h.closeWindows();
		swing( h, cell, 1, 0f );
		swing( h, cell, -1, 1f );
		h.check( h.now() == start && h.get( item::durabilityLeft ) == initial, "取消和打空都不消耗时间或耐久" );
		swing( h, cell, 1, 0.05f );
		float left = h.get( item::durabilityLeft );
		h.check( h.now() == start + 1 && Math.abs( initial - left - h.get( item::durabilityPerUse ) ) < 0.01f,
				"发射只扣一次耐久和一个回合" );
		h.check( h.get( () -> ball.pos == cell && H.spriteOnCell( ball.sprite, cell ) ), "轻推未出格时不凭空移动" );
		h.saveAndReload();
		BreakBallEntity saved = h.get( BreakBall::findEntity );
		h.require( saved != null && h.get( () -> saved.pos == cell && saved.getSourceItem().durabilityLeft() == left ),
				"实体读档保留站位和耐久" );
		BreakBall savedItem = h.get( saved::getSourceItem );
		int otherCell = cell == Arena.c( 11, 10 ) ? Arena.c( 9, 10 ) : Arena.c( 11, 10 );
		BreakBallEntity other = h.spawn( new BreakBallEntity( new BreakBall() ), otherCell );
		ArrayList<Item> filler = new ArrayList<>();
		h.world( "填满背包", () -> {
			Bag bag = Dungeon.hero.belongings.backpack;
			while ( bag.items.size() < bag.capacity() ) {
				Item dagger = new Dagger();
				filler.add( dagger );
				bag.items.add( dagger );
			}
		} );
		float before = h.now();
		open( h, cell );
		h.chooseOption( 1 );
		h.waitReady();
		h.check( h.now() == before + 1 && h.get( () -> !saved.isAlive() && other.isAlive()
				&& Dungeon.level.heaps.get( Dungeon.hero.pos ) != null
				&& Dungeon.level.heaps.get( Dungeon.hero.pos ).peek() == savedItem ), "只收回指定球，满包落脚下" );
		h.world( "清空填充物", () -> Dungeon.hero.belongings.backpack.items.removeAll( filler ) );
		h.input( "召回另一颗球", () -> {
			h.require( BreakBall.recallEntity( other ), "召回成功" );
			h.check( !BreakBall.recallEntity( other ) && !BreakBall.startKnock( other ), "飞行中禁止重复召回或打飞" );
			Dungeon.hero.spendAndNext( 1f );
		} );
		h.waitReady();
		h.check( h.get( () -> !BreakBallFlight.isFlying() && BreakBall.findEntity() == null
				&& Dungeon.hero.belongings.getItem( BreakBall.class ) != null ), "召回后回合正常恢复" );

		BreakBall source = new BreakBall();
		source.baseStrReq = 14;
		BreakBallEntity roller = h.spawn( new BreakBallEntity( source ), Arena.c( 5, 7 ) );
		ImpactRat rat = h.spawn( new ImpactRat(), Arena.c( 8, 7 ) );
		int slow = roll( h, roller, rat, 0.316f );
		h.check( slow > 0 && h.get( () -> rat.hits == 1 && roller.pos != rat.pos
				&& H.spriteOnCell( roller.sprite, roller.pos ) ), "终点有人则只撞一次并落到可用格" );
		h.timeScale( 24f );
		int fast = roll( h, roller, rat, 0.316f );
		h.check( fast == slow && h.get( () -> rat.hits == 1 ), "加速后碰撞次数和伤害一致" );
		roll( h, roller, rat, 0.5f );
		h.check( h.get( () -> rat.hits == 1 && roller.pos % Arena.W > 8 ), "单帧越过目标也只能撞一次" );
		h.world( "移到反弹路径上", () -> {
			rat.pos = Arena.c( 15, 7 );
			rat.sprite.place( rat.pos );
			Reflect.set( source, "durability", 1f );
		} );
		roll( h, roller, rat, 1f );
		h.check( h.get( () -> rat.hits == 2 && !roller.isAlive() && !BreakBallFlight.isFlying() ),
				"反弹再次经过允许第二次撞击，最后一发落地破损" );
		h.rest( 1 );
	}

	private int roll( H h, BreakBallEntity roller, ImpactRat rat, float charge ) {
		h.input( "沿水平方向发射", () -> {
			rat.hits = rat.damage = 0;
			roller.pos = Arena.c( 5, 7 );
			roller.sprite.place( roller.pos );
			BreakBallBallistics.Result path = BreakBallBallistics.computeStraight(
					5, 7, 1, 0, charge, 15, roller.mass(), BreakBallFlight.solidTest() );
			roller.consumeDurability();
			Actor.add( new BreakBallFlight( roller, path, roller.ballRadius() ) );
			Dungeon.hero.spendAndNext( 1f );
		} );
		h.waitReady();
		return h.get( () -> rat.damage );
	}

	public static class ImpactRat extends Rat {
		int hits, damage;

		public ImpactRat() {
			state = PASSIVE;
			HP = HT = 500;
		}

		@Override
		public DamageResult applyDamage( DamageInfo info ) {
			if ( info.getSource() instanceof BreakBallFlight.BreakBallImpact ) {
				hits++;
				damage += info.getDamage();
			}
			return super.applyDamage( info );
		}
	}
}
