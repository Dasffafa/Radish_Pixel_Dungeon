package com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

import java.util.BitSet;

public class Warden extends HeroSubClass {

	public Warden(){
		super("WARDEN", HeroIcon.WARDEN);
	}

	@Override public Talent[] subclassT3() {
		return new Talent[]{ Talent.DURABLE_TIPS, Talent.BARKSKIN, Talent.VINE_TRAP };
	}
	@Override public Talent[] subclassT4() {
		return new Talent[]{ Talent.MORE_DARTS, Talent.GRASS_VISION };
	}

	private static boolean isGrass( int terrain ) {
		return terrain == Terrain.GRASS || terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS;
	}

	// 普通观察只重绘英雄附近。远处草格出现或消失时才需要额外刷新迷雾。
	public static boolean addGrassVision(boolean[] heroMindFov, BitSet visibleGrass) {
		int points = Dungeon.hero == null ? 0 : Dungeon.hero.pointsInTalent( Talent.GRASS_VISION );
		if (points <= 0 && (visibleGrass == null || visibleGrass.isEmpty())) return false;
		boolean changed = false;
		int[] map = Dungeon.level.map;
		for (int i = 0; i < map.length; i++) {
			int t = map[i];
			boolean visible = points >= 1 && t == Terrain.GRASS
					|| points >= 2 && t == Terrain.HIGH_GRASS
					|| points >= 3 && t == Terrain.FURROWED_GRASS;
			if (visible) heroMindFov[i] = true;
			if (visibleGrass != null && visibleGrass.get(i) != visible) {
				visibleGrass.set(i, visible);
				if (visible) Dungeon.level.visited[i] = true;
				changed = true;
			}
		}
		return changed;
	}

	/** 草地视野 +4：站在草地上的敌人移动速度 -20%。 */
	public static float grassSpeedFactor( Char ch ) {
		if (ch.alignment == Char.Alignment.ENEMY && Dungeon.hero != null && Dungeon.level != null
				&& Dungeon.hero.pointsInTalent( Talent.GRASS_VISION ) >= 4
				&& ch.pos >= 0 && ch.pos < Dungeon.level.length() && isGrass( Dungeon.level.map[ch.pos] )) {
			return 0.8f;
		}
		return 1f;
	}
}
