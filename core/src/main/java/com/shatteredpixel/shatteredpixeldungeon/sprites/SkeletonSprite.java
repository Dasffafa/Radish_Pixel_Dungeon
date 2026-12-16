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

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.watabou.noosa.TextureFilm;

public class SkeletonSprite extends MobSprite {
	
	public SkeletonSprite() {
		this(0, 15);
	}

	public static class Vault extends SkeletonSprite {
		public Vault() {
			super(21, 16);
		}
	}

	private SkeletonSprite(int offset, int frameHeight) {
		texture( Assets.Sprites.SKELETON );
		
		TextureFilm frames = new TextureFilm( texture, 12, frameHeight );
		
		idle = new Animation( 12, true );
		idle.frames( frames, offset, offset, offset, offset, offset, offset, offset, offset, offset, offset, offset, offset, offset, offset+1, offset+2, offset+3 );
		
		run = new Animation( 15, true );
		run.frames( frames, offset+4, offset+5, offset+6, offset+7, offset+8, offset+9 );
		
		attack = new Animation( 15, false );
		attack.frames( frames, offset+14, offset+15, offset+16 );
		
		die = new Animation( 12, false );
		die.frames( frames, offset+10, offset+11, offset+12, offset+13 );
		
		play( idle );
	}
	
	@Override
	public void die() {
		super.die();
		if (Dungeon.level.heroFOV[ch.pos]) {
			emitter().burst( Speck.factory( Speck.BONE ), 6 );
		}
	}
	
	@Override
	public int blood() {
		return 0xFFcccccc;
	}
}
