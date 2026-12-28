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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfBenediction;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class Barkskin extends Buff {
	
	{
		type = buffType.POSITIVE;
	}

	private int level = 0;
	private int interval = 1;
	private Source source;

	public enum Source {
		WARDEN(1), FROZEN_CARPACCIO(1), PHANTOM_MEAT(1), EARTHROOT(5), EARTHEN_ARMOR(50);

		final int interval;

		Source(int interval) {
			this.interval = interval;
		}
	}
	
	@Override
	public boolean act() {
		if (target.isAlive()) {

			spend( interval );
			if (--level <= 0) {
				detach();
			}
			
		} else {
			
			detach();
			
		}
		
		return true;
	}
	
	public int level() {
		return level;
	}

	@Override
	public boolean attachTo(Char ch) {
		if (!super.attachTo(ch)) return false;
		// 旧档只记录了实际间隔。同间隔的树肤衰减速度相同，保留等级高、同级时下次衰减晚的一份。
		if (source == null && level > 0) {
			for (Barkskin other : ch.buffs(Barkskin.class)) {
				if (other == this || other.source != null || other.interval != interval) continue;
				if (other.level > level || (other.level == level && other.time >= time)) {
					detach();
					return false;
				}
				other.detach();
			}
		}
		return true;
	}
	
	@Override
	public String icon() {
		return BuffIndicator.BARKSKIN;
	}

	@Override
	public float iconFadePercent() {
		if (target instanceof Hero){
			float max = ((Hero) target).lvl*((Hero) target).pointsInTalent(Talent.BARKSKIN)/2f;
			max = Math.max(max, 2+((Hero) target).lvl/3f);
			return Math.max(0, (max-level)/max);
		}
		return 0;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(level);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", level, dispTurns(visualcooldown()));
	}
	
	private static final String LEVEL	    = "level";
	private static final String INTERVAL    = "interval";
	private static final String SOURCE      = "source";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( INTERVAL, interval );
		bundle.put( LEVEL, level );
		if (source != null) bundle.put(SOURCE, source);
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		interval = Math.max(1, bundle.getInt(INTERVAL));
		level = bundle.getInt( LEVEL );
		source = bundle.contains(SOURCE) ? bundle.getEnum(SOURCE, Source.class) : null;
	}

	public static int currentLevel(Char ch ){
		int level = 0;
		for (Barkskin b : ch.buffs(Barkskin.class)){
			level = Math.max(level, b.level);
		}
		return level;
	}

	static boolean hasEarthenArmor(Char ch) {
		for (Barkskin b : ch.buffs(Barkskin.class)) {
			// 旧档无法判定来源，保留原有守护直至旧树肤消退。
			if (b.source == Source.EARTHEN_ARMOR || b.source == null) return true;
		}
		return false;
	}

	public static void grant(Char ch, int value, Source source) {
		if (value <= 0) return;
		int interval = source.interval;
		if (ch == Dungeon.hero) {
			interval = Math.max(1, (int)(interval * RingOfBenediction.periodMultiplier(ch)));
		}

		Barkskin skin = null;
		for (Barkskin b : ch.buffs(Barkskin.class)) {
			if (b.source == source) {
				skin = b;
				break;
			}
			if (b.source == null && b.interval == interval) skin = b;
		}
		if (skin == null) skin = Buff.append(ch, Barkskin.class);
		// 优先保留更强、更持久的一份。比较和保存都用祝福之戒修正后的间隔。
		if (Math.sqrt(skin.interval) * skin.level <= Math.sqrt(interval) * value) {
			skin.source = source;
			skin.level = value;
			skin.interval = interval;
			skin.spend(interval - skin.cooldown() - 1);
		}
	}
}
