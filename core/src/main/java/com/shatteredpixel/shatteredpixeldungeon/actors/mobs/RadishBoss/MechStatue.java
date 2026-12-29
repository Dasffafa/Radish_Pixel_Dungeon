package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.watabou.noosa.TextureFilm;

// 只在雕像封路时提供攻击目标。可见外观、阻挡和击退仍由同一格地形负责。
public final class MechStatue extends Mob {

	public static final int HEALTH = 800;

	{
		spriteClass = StatueSprite.class;
		HP = HT = HEALTH;
		EXP = defenseSkill = 0;
		maxLvl = -2;
		state = PASSIVE;
		alignment = Alignment.NEUTRAL;
		properties.add(Property.IMMOVABLE);
		properties.add(Property.INORGANIC);
		properties.add(Property.STATIC);
	}

	@Override
	public String name() {
		return Messages.get(Level.class, "statue_name");
	}

	@Override
	public String description() {
		return Messages.get(CityBossLevel.Mech.class, "statue_desc");
	}

	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	@Override
	protected boolean act() {
		diactivate();
		return true;
	}

	@Override
	public int attackSkill(Char target) {
		return 0;
	}

	@Override
	public int damageRoll() {
		return 0;
	}

	@Override
	public int drRoll() {
		return Char.combatRoll(0, 20);
	}

	@Override
	public float speed() {
		return 0;
	}

	@Override
	public boolean isImmune(Class effect) {
		return Buff.class.isAssignableFrom(effect) || Blob.class.isAssignableFrom(effect)
				|| Trap.class.isAssignableFrom(effect) || super.isImmune(effect);
	}

	@Override
	public boolean add(Buff buff) {
		return false;
	}

	@Override
	public void die(Object cause) {
		if (banished) return;
		HP = 0;
		((CityBossLevel.Mech) Dungeon.level).statues.shatter(pos);
	}

	@Override
	public void banish() {
		// 恢复为地形时不触发击杀、掉落、消失动画和经验奖励。
		if (!Dungeon.level.mobs.remove(this)) return;
		banished = true;
		removeFromWorld();
		if (sprite != null) sprite.killAndErase();
	}

	@Override
	public CharSprite sprite() {
		return new StatueSprite(CityBossLevel.statueFacesLeft(pos));
	}

	public static final class StatueSprite extends MobSprite {
		public StatueSprite() {
			this(false);
		}

		private StatueSprite(boolean left) {
			flipHorizontal = left;
			texture(Assets.Environment.TILES_WAR_CITY);
			idle = new Animation(1, true);
			idle.frames(new TextureFilm(texture, 16, 16), DungeonTileSheet.FLAT_STATUE);
			play(idle);
		}

		@Override
		public void turnTo(int from, int to) {}

		@Override
		public void draw() {
			if (ch == null) super.draw();
		}
	}
}
