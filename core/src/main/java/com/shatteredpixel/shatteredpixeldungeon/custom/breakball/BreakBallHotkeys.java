package com.shatteredpixel.shatteredpixeldungeon.custom.breakball;

import com.badlogic.gdx.Input;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BreakBallEntity;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.input.KeyEvent;
import com.watabou.noosa.Group;
import com.watabou.utils.Signal;

public class BreakBallHotkeys extends Group {

	private final Signal.Listener<KeyEvent> keyListener = new Signal.Listener<KeyEvent>() {
		@Override
		public boolean onSignal( KeyEvent event ) {
			if ( !event.pressed || Dungeon.hero == null || !Dungeon.hero.ready
					|| GameScene.interfaceBlockingHero() || BreakBallChargeOverlay.isAiming() ) return false;
			if ( event.code == Input.Keys.C ) {
				// 没有放下的球时，C 仍是原来的拾取快捷键。
				if ( BreakBall.findEntity() == null ) return false;
				recall();
				return true;
			}
			if ( event.code == Input.Keys.V ) {
				if ( BreakBall.findEntity() == null && Dungeon.hero.belongings.getItem( BreakBall.class ) == null ) return false;
				quickFire();
				return true;
			}
			return false;
		}
	};

	public BreakBallHotkeys() {
		KeyEvent.addKeyListener( keyListener );
	}

	@Override
	public void destroy() {
		KeyEvent.removeKeyListener( keyListener );
		super.destroy();
	}

	private void recall() {
		BreakBallEntity entity = BreakBall.findEntity();
		if ( entity == null ) return;
		if ( BreakBallFlight.isFlying() ) {
			GLog.w( Messages.get( BreakBall.class, "flight_active" ) );
			return;
		}
		if ( BreakBall.recallEntity( entity ) ) {
			Dungeon.hero.spendAndNext( 1f );
		}
	}

	private void quickFire() {
		if ( BreakBallFlight.isFlying() ) {
			GLog.w( Messages.get( BreakBall.class, "flight_active" ) );
			return;
		}
		if ( BreakBall.quickFire() ) {
			Dungeon.hero.spendAndNext( 1f );
		} else {
			GLog.w( Messages.get( BreakBall.class, "miss" ) );
		}
	}
}
