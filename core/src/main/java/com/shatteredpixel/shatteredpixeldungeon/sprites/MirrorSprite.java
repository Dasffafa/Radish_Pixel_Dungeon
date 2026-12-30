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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class MirrorSprite extends MobSprite {
	
	private static final int FRAME_WIDTH	= 12;
	private static final int FRAME_HEIGHT	= 15;
	
	public MirrorSprite() {
		super();
		texture( Dungeon.hero != null ? Dungeon.hero.heroClass.spritesheet() : HeroClasses.WARRIOR.spritesheet() );
		updateArmor( 0 );
		idle();
	}
	
	@Override
	public void link( Char ch ) {
		super.link( ch );
		updateArmor();
	}

	@Override
	public void bloodBurstA(PointF from, int damage) {
		//do nothing
	}

	// 只在绑定或轮到镜像行动时同步。与 attack、onComplete 互斥，不打断已开始的动作。
	public synchronized void updateArmor() {
		if ((curAnim != idle && curAnim != run) || isMoving || animCallback != null) return;
		CharSprite source = Dungeon.hero == null ? null : Dungeon.hero.sprite;
		if (source == null || source.texture == null) return;
		Animation standing = source.idle, moving = source.run, striking = source.attack;
		if (standing == null || moving == null || striking == null) return;
		if (texture == source.texture && idle.frames == standing.frames
				&& run.frames == moving.frames && attack.frames == striking.frames) return;

		// 本体切换形态时可能还在填写新动作的帧表，等下次行动再试。
		if (!ready(standing) || !ready(moving) || !ready(striking)) return;
		// 复制本体实际使用的图集和动作。镜像仍以单帧消散，透明度和染色由自身控制。
		texture(source.texture);
		idle = standing.clone();
		run = moving.clone();
		attack = striking.clone();
		die = new Animation(20, false).frames(idle.frames[0]);
		idle();
		if (ch != null) place(ch.pos);
	}
	
	private static boolean ready(Animation anim) {
		if (anim.frames == null || anim.frames.length == 0) return false;
		for (int i = 0; i < anim.frames.length; i++) {
			if (anim.frames[i] == null) return false;
		}
		return true;
	}

	public void updateArmor( int tier ) {
		String asset = Dungeon.hero != null ? Dungeon.hero.heroClass.spritesheet() : HeroClasses.WARRIOR.spritesheet();
		TextureFilm film = new TextureFilm( HeroSprite.tiers(asset), tier, FRAME_WIDTH, FRAME_HEIGHT );
		
		idle = new Animation( 1, true );
		idle.frames( film, 0, 0, 0, 1, 0, 0, 1, 1 );
		
		run = new Animation( 20, true );
		run.frames( film, 2, 3, 4, 5, 6, 7 );
		
		die = new Animation( 20, false );
		die.frames( film, 0 );
		
		attack = new Animation( 15, false );
		attack.frames( film, 13, 14, 15, 0 );
		
		idle();
	}
}
