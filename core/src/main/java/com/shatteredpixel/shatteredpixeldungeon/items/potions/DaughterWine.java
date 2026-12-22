/*
 * Radish Pixel Dungeon
 * 女儿红陈酿
 */

package com.shatteredpixel.shatteredpixeldungeon.items.potions;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AdrenalineSurge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

public class DaughterWine extends Potion {

	private static final int HEAL = 20;
	private Hero thrower;

	{
		image = ItemSpriteSheet.DAUGHTER_WINE;
	}

	@Override
	public boolean isKnown() {
		return true;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public void apply( Hero hero ) {
		identify();

		int limit = Dungeon.isChallenged(Challenges.DAMAGE_NO) ? 1 : HEAL;
		int healed = Math.min(limit, hero.HT - hero.HP);
		if (healed > 0) {
			hero.HP += healed;
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, "+" + healed);
			}
		}
		Buff.affect( hero, AdrenalineSurge.class ).reset( 2, 1000f );

		GLog.p( Messages.get(this, "drink") );
	}

	@Override
	protected void onThrow(int cell) {
		// 地上被炸碎的酒坛也会进入 shatter，不能把上一次使用物品的角色算作投掷者。
		thrower = curUser;
		try {
			super.onThrow(cell);
		} finally {
			thrower = null;
		}
	}

	private static boolean nearFlame(int cell) {
		for (Blob blob : Dungeon.level.blobs.values()) {
			// 火焰演化期间总量正在重算，邻格的炸弹可能在此时炸碎酒坛。
			if (!(blob instanceof Fire || blob instanceof Inferno) || blob.cur == null) continue;
			for (int offset : PathFinder.NEIGHBOURS9) {
				int pos = cell + offset;
				if (Dungeon.level.insideMap(pos) && blob.cur[pos] > 0) return true;
			}
		}
		return false;
	}

	@Override
	public void shatter( int cell ) {
		// 飞溅会浇灭落点的火，判定必须在它之前。
		boolean burning = nearFlame(cell);
		// 明火引起的连锁爆炸也会砸碎地上的酒。和直接烧到酒坛一样，不再浇灭正在演化的火场。
		if (!burning || thrower != null) splash(cell);
		if (Dungeon.level.heroFOV[cell]) {
			identify();
			Sample.INSTANCE.play( Assets.Sounds.SHATTER );
		}

		if (burning) ignite(cell);
	}

	public void ignite(int cell) {
		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.center(cell).burst( BlastParticle.FACTORY, 30 );
		}

		boolean opened = false;
		for (int i : PathFinder.NEIGHBOURS9) {
			int c = cell + i;
			opened |= ConvictLevel.blastWall(c);
			if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c]) {
				continue;
			}
			GameScene.add( Blob.seed( c, 3, Fire.class ) );

			Char ch = Actor.findChar( c );
			if (ch != null && ch.isAlive()) {
				int dmg = Math.round( Char.combatRoll( 5 + Dungeon.scalingDepth(),
						10 + Dungeon.scalingDepth() * 2 ) * 1.5f );
				if (ch.pos != cell) {
					dmg = Math.round( dmg * 0.67f );
				}
				ch.damage( new DamageInfo( dmg, DamageType.FIRE, thrower, this, this ) );
				if (ch.isAlive()) {
					Burning burning = Buff.affect(ch, Burning.class);
					if (thrower == null) burning.reignite(ch);
					else burning.reigniteFrom(ch, thrower);
				} else if (ch == Dungeon.hero) {
					//英雄被自己的爆炸炸死要自己做死亡结算（Hero.die 不会调 Dungeon.fail），否则没有死因、不进排行榜
					Dungeon.fail( this );
					GLog.n( Messages.get(Bomb.class, "ondeath") );
				}
			}
		}
		if (opened) Dungeon.observe();
	}

	@Override
	public int value() {
		return isKnown() ? 30 * quantity : super.value();
	}
}
