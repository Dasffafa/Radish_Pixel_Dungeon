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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.glwrap.Blending;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.utils.PointF;

public class ShieldHalo extends Halo {

	public interface Source {
		default void updateShieldHalo(Char target, boolean on) {
			if (on) {
				target.sprite.add(CharSprite.State.SHIELDED);
			} else {
				// detach 已先移除当前状态。多种护盾共用一个光环，最后一个来源消失时才能熄灭。
				for (Buff buff : target.buffs()) {
					if (buff instanceof Source) return;
				}
				target.sprite.remove(CharSprite.State.SHIELDED);
			}
		}
	}
	
	private CharSprite target;
	
	private float phase, orbit;
	
	public ShieldHalo( CharSprite sprite ) {
		
		//rectangular sprite to circular radius. Pythagorean theorem
		super( (float)Math.sqrt(Math.pow(sprite.width()/2f, 2) + Math.pow(sprite.height()/2f, 2)), 0xBBAACC, 1f );
		
		am = -0.33f;
		aa = +0.33f;
		
		target = sprite;
		
		phase = 1;
	}
	
	@Override
	public void update() {
		super.update();
		orbit = (orbit + Game.elapsed * 2.2f) % 6.2831855f;
		
		if (phase < 1) {
			if ((phase -= Game.elapsed) <= 0) {
				killAndErase();
			} else {
				scale.set( (2 - phase) * radius / RADIUS );
				am = phase * (-1);
				aa = phase * (+1);
			}
		}
		
		if (visible = target.visible) {
			PointF p = target.center();
			point( p.x, p.y );
		}
	}
	
	@Override
	public void draw() {
		Blending.setLightMode();
		super.draw();
		Blending.setNormalMode();
		SceneDetails details = GameScene.details();
		if (details == null || !target.visible || !target.alive || phase <= 0) return;
		PointF center = target.center();
		for (int i = 0; i < 3; i++) {
			float a = orbit + i * 2.094395f;
			for (int k = 0; k < 4; k++) {
				float x = center.x + (float)Math.cos(a) * radius;
				float y = center.y + (float)Math.sin(a) * radius * 0.75f;
				details.rect(x, y, k == 0 ? 2 : 1, k == 0 ? 2 : 1, k == 0 ? 0xE3FFFF : 0x63CCFF, phase * (1 - k * 0.23f));
				a -= 0.17f;
			}
		}
	}
	
	public void putOut() {
		phase = 0.999f;
	}
	
}
