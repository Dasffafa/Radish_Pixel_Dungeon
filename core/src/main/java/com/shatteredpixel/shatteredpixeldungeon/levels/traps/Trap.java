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

package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerTalents;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

public abstract class Trap implements Bundlable {

	//trap colors
	public static final int RED     = 0;
	public static final int ORANGE  = 1;
	public static final int YELLOW  = 2;
	public static final int GREEN   = 3;
	public static final int TEAL    = 4;
	public static final int VIOLET  = 5;
	public static final int WHITE   = 6;
	public static final int GREY    = 7;
	public static final int BLACK   = 8;

	//trap shapes
	public static final int DOTS        = 0;
	public static final int WAVES       = 1;
	public static final int GRILL       = 2;
	public static final int STARS       = 3;
	public static final int DIAMOND     = 4;
	public static final int CROSSHAIR   = 5;
	public static final int LARGE_DOT   = 6;

	public int color;
	public int shape;

	public int pos;

	public boolean visible;
	public boolean active = true;
	boolean hacked;
	boolean waitingForHero;
	float readyAt;
	// 飞镖会在陷阱失效后才选目标，保留本次触发时的敌我关系。
	private boolean hackedShot;
	protected boolean hackerActivation;
	public boolean mcOnlyUpgrade = false;
	public boolean disarmedByActivation = true;
	
	public boolean canBeHidden = true;
	public boolean canBeSearched = true;

	//Only Repair 一次性修复陷阱
	public boolean onlyRepair = true;

	public boolean avoidsHallways = false; //whether this trap should avoid being placed in hallways

	//陷阱师打出的陷阱卡生成的陷阱，不存档
	public boolean fromJokerCard = false;

	//陷阱精通 +1：陷阱卡里会自己找目标的陷阱不选英雄
	protected boolean ignoresTarget(Char ch) {
		if (hackedShot && ch != null && (ch.alignment != Char.Alignment.ENEMY
				|| (hackerActivation && Dungeon.level.distance(pos, ch.pos) > 2))) return true;
		return fromJokerCard && ch != null && ch == Dungeon.hero
				&& Dungeon.hero.pointsInTalent(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent.TRAP_MASTERY) >= 1;
	}

	protected void onTargeted(Char target) {
		if (hackedShot) EngineerTalents.markCoordinated(target);
	}

	public Trap set(int pos){
		this.pos = pos;
		return this;
	}

	public Trap reveal() {
		visible = true;
		GameScene.updateMap(pos);
		return this;
	}

	public Trap hide() {
		if (canBeHidden) {
			visible = false;
			GameScene.updateMap(pos);
			return this;
		} else {
			return reveal();
		}
	}

	public void trigger() {
		trigger(null);
	}

	public void trigger(Char source) {
		if (active) {
			hackerActivation = hacked && TrapHack.hackerActive();
			if (hackerActivation && !TrapHack.beginActivation(this)) return;
			if (hacked && source != null) EngineerTalents.markCoordinated(source);
			if (Dungeon.level.heroFOV[pos]) {
				Sample.INSTANCE.play(Assets.Sounds.TRAP);
			}
			hackedShot = hacked;
			if (disarmedByActivation) disarm();
			Dungeon.level.discover(pos);
			activate();
		}
	}

	public abstract void activate();

	// 只借用陷阱的图块，喷发由对应的 Blob 驱动。既不靠踩踏，也没有可修复的机关。
	public abstract static class Vent extends Trap {
		{
			canBeHidden = false;
			active = false;
		}

		@Override
		public final void activate() {}
	}

	public void disarm(){
		active = false;
		hacked = false;
		waitingForHero = false;
		readyAt = 0;
		Dungeon.level.disarmTrap(pos);
	}

	// 固定陷阱沿用楼层强度，回收再用的陷阱才享受登顶挑战的层级。
	protected int scalingDepth(){
		return Dungeon.level.traps.get(pos) == this ? Dungeon.floorScalingDepth() : Dungeon.scalingDepth();
	}

	public String name(){
		return Messages.get(this, "name");
	}

	public String desc() {
		return Messages.get(this, "desc") + TrapHack.description(this);
	}

	private static final String POS	= "pos";
	private static final String VISIBLE	= "visible";
	private static final String ACTIVE = "active";

	private static final String ONLYREPAIR = "onlyRepair";

	private static final String MC_ONLY = "mc";

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		pos = bundle.getInt( POS );
		hacked = bundle.getBoolean("hacked");
		waitingForHero = bundle.getBoolean("waiting_for_hero");
		readyAt = bundle.getFloat("hack_ready_at");
		visible = bundle.getBoolean( VISIBLE );
		if (bundle.contains(ACTIVE)){
			active = bundle.getBoolean(ACTIVE);
		}
		if(bundle.contains(ONLYREPAIR)){
			onlyRepair = bundle.getBoolean(ONLYREPAIR);
		}
		if (bundle.contains(MC_ONLY)) {
			mcOnlyUpgrade = bundle.getBoolean(MC_ONLY);
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		bundle.put( POS, pos );
		if (hacked) bundle.put("hacked", true);
		if (waitingForHero) bundle.put("waiting_for_hero", true);
		if (readyAt > 0) bundle.put("hack_ready_at", readyAt);
		bundle.put( VISIBLE, visible );
		bundle.put( ACTIVE, active );
		bundle.put( ONLYREPAIR,onlyRepair);
		bundle.put( MC_ONLY, mcOnlyUpgrade );
	}
}
