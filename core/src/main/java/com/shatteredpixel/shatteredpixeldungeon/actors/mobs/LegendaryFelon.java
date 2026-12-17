/*
 * Radish Pixel Dungeon
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Prisoner;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.EarthParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.levels.ConvictLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FelonSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class LegendaryFelon extends Prisoner {

	private int skillCd = 0;
	private int roarCd = 0;
	private int markedCell = -1;
	private int quakeRing = 0;
	private volatile int warningId;

	protected AiState CHARGING = new Charging();
	protected AiState QUAKING = new Quaking();

	{
		spriteClass = FelonSprite.class;

		HP = HT = 140;

		// 小 boss：拥有独立血条（同天狗）
		properties.add( Property.BOSS );

		// 掉落由 die() 自定义
		loot = null;
		lootChance = 0f;

		// 使用带技能的狩猎状态
		HUNTING = new FelonHunting();
	}

	private static final String SKILL_CD    = "skill_cd";
	private static final String ROAR_CD     = "roar_cd";
	private static final String MARKED_CELL = "marked_cell";
	private static final String QUAKE_RING  = "quake_ring";
	private static final String SKILL_STATE = "skill_state";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( SKILL_CD, skillCd );
		bundle.put( ROAR_CD, roarCd );
		bundle.put( MARKED_CELL, markedCell );
		bundle.put( QUAKE_RING, quakeRing );
		// Mob 不保存自定义状态，读档后还要补画待结算的那一圈。
		if (state == CHARGING) {
			bundle.put( SKILL_STATE, Charging.TAG );
		} else if (quakeRing > 0) {
			bundle.put( SKILL_STATE, Quaking.TAG );
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		// 旧存档没有这些键，保持字段初始值
		if (bundle.contains( SKILL_CD )) skillCd = bundle.getInt( SKILL_CD );
		if (bundle.contains( ROAR_CD )) roarCd = bundle.getInt( ROAR_CD );
		if (bundle.contains( MARKED_CELL )) markedCell = bundle.getInt( MARKED_CELL );
		if (bundle.contains( QUAKE_RING )) quakeRing = bundle.getInt( QUAKE_RING );
		if (markedCell < 0 || quakeRing < 0 || quakeRing > 3) quakeRing = 0;
		if (bundle.contains( SKILL_STATE )) {
			String skillState = bundle.getString( SKILL_STATE );
			if (Charging.TAG.equals(skillState) || "SLAMMING".equals(skillState)) {
				state = CHARGING;
			} else if (Quaking.TAG.equals(skillState) && quakeRing > 0) {
				state = QUAKING;
			}
		}
	}

	@Override
	protected boolean act() {
		if (skillCd > 0) {
			skillCd--;
		}
		if (roarCd > 0) {
			roarCd--;
		}
		// 独立血条（进入视野才显示，同原版 Boss）
		if (!BossHealthBar.isAssigned() && Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
			BossHealthBar.assignBoss( this );
		}
		if (HP * 2 <= HT) {
			BossHealthBar.bleed( true );
		}
		// 作为 Boss：一旦进入战斗状态就封锁本层，打完才能离开（同史莱姆王）
		if (state != SLEEPING && Dungeon.level != null) {
			if (!Dungeon.level.locked) {
				Dungeon.level.seal();
				GLog.n( Messages.get( this, "seal" ) );
			}
			if (Dungeon.level instanceof ConvictLevel) {
				// 玩家还没走进竞技场时不锁门（否则会被关在外面卡死），进门那一刻才锁
				((ConvictLevel) Dungeon.level).sealBossDoor();
			}
		}
		// 落地后的地裂波按世界回合推进，不能被 Mob 的麻痹跳过或被冻伤减速。
		if (quakeRing > 0) return QUAKING.act(false, false);
		if (state == CHARGING && rooted) {
			finishLeap();
			spend(TICK);
			return true;
		}
		return super.act();
	}

	/**
	 * 战吼：对视野内的英雄施加恐惧，恐惧期间英雄无法使用近战攻击。
	 */
	private void roar( Char target ) {
		roarCd = 22;
		if (target != null && target.isAlive()) {
			Terror fear = Buff.prolong(target, Terror.class, 8f);
			if (fear != null) fear.object = id();
		}
		Sample.INSTANCE.play(Assets.Sounds.CHALLENGE, 0.55f, 0.85f);
		GLog.w( Messages.get( this, "roar" ) );
		Camera.main.shake( 4, 0.4f );
	}

	@Override
	public void die( Object cause ) {
		// 掉落 800~1200 金币与 1~2 坛女儿红陈酿
		Dungeon.level.drop( new Gold().quantity( Random.NormalIntRange( 800, 1200 ) ), pos ).sprite.drop();
		int wine = Random.NormalIntRange( 1, 2 );
		if (wine > 0) {
			Dungeon.level.drop( new DaughterWine().quantity( wine ), pos ).sprite.drop();
		}
		if (Dungeon.level != null) {
			Dungeon.level.unseal();
			// 传奇重犯副本：击败后打开那扇上锁的门
			if (Dungeon.level instanceof ConvictLevel) {
				((ConvictLevel) Dungeon.level).openBossDoor();
				GameScene.showBossVictory();
			}
		}
		super.die( cause );
	}

	@Override
	public void damage(DamageInfo info) {
		boolean aboveHalf = HP * 2 > HT;
		boolean leaping = state == CHARGING || state == QUAKING;
		boolean wasAlerted = alerted;
		super.damage(info);
		// 大跳的两个状态仍在战斗中，不能因离开了通用狩猎状态就把受击当作初次发现敌人。
		if (leaping) alerted = wasAlerted;
		if (aboveHalf && isAlive() && HP * 2 <= HT) {
			GLog.w(Messages.get(this, "half_health"));
		}
	}

	@Override
	public void aggro(Char ch) {
		// 镜像等友军命中时会强制转移仇恨，但已经预告的落点不能随之重置。
		if (state == CHARGING || state == QUAKING) {
			enemy = ch;
		} else {
			super.aggro(ch);
		}
	}

	@Override
	protected Char chooseEnemy() {
		// 寻敌时的激怒效果也会把状态切回追击，等落地后再选目标。
		return state == CHARGING ? enemy : super.chooseEnemy();
	}

	// 狩猎时若技能就绪且能看到目标，则改为蓄力
	protected class FelonHunting extends Hunting {
		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			// 技能锁定英雄，而不是被召唤物带偏
			Char target = null;
			if (canSeeEnemy(Dungeon.hero)) {
				target = Dungeon.hero;
			} else if (enemyInFOV && enemy != null && enemy.isAlive()) {
				target = enemy;
			}

			if (roarCd <= 0 && target != null
					&& Dungeon.level.distance( pos, target.pos ) <= 7
					&& target.buff( Terror.class ) == null) {
				roar( target );
				spend( TICK );
				return true;
			}

			if (skillCd <= 0 && !rooted && target != null
					&& Dungeon.level.distance( pos, target.pos ) <= 8) {
				// 半血时镣铐破碎，先前移再瞄准，不能在玩家躲开后重锁落点。
				if (HP * 2 <= HT && !canAttack(target)) {
					int before = pos;
					if (getCloser(target.pos)) moveSprite(before, pos);
					if (!isAlive()) return true;
				}
				markedCell = target.pos;
				state = CHARGING;
				showWarning();
				if (Dungeon.level.heroFOV[markedCell]) CellEmitter.get(markedCell).burst(EarthParticle.FACTORY, 6);
				spend( TICK );
				return true;
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	protected class Charging implements AiState {
		public static final String TAG = "CHARGING";

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			warningId++;
			if (!Dungeon.level.insideMap(markedCell) || !Dungeon.level.passable[markedCell] || Dungeon.level.pit[markedCell]) {
				finishLeap();
				spend(TICK);
				return true;
			}
			final int land = markedCell;
			if (sprite instanceof FelonSprite && sprite.parent != null) {
				((FelonSprite) sprite).leap(pos, land, () -> {
					if (isAlive()) {
						impact(land);
						spendConstant(TICK);
					}
					next();
				});
				return false;
			}
			impact(land);
			spendConstant(TICK);
			return true;
		}
	}

	protected class Quaking implements AiState {
		public static final String TAG = "QUAKING";

		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			doQuake(quakeRing);
			if (++quakeRing > 3) finishLeap();
			else showWarning();
			spendConstant(TICK);
			return true;
		}
	}

	private void finishLeap() {
		warningId++;
		markedCell = -1;
		quakeRing = 0;
		resetLeapCooldown();
		state = HUNTING;
	}

	public void resetLeapCooldown() {
		skillCd = 9 + Random.Int(2) + Random.Int(2);
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		showWarning();
	}

	private void showWarning() {
		final int id = ++warningId;
		if (sprite == null || sprite.parent == null || Dungeon.level == null
				|| (state != CHARGING && quakeRing == 0)) return;
		for (int cell : cellsInRing(quakeRing)) {
			// 普通标记按秒消失，回合制预警应一直保留到技能结算或中断。
			TargetedCell warning = new TargetedCell(cell, 0xFF0000) {
				@Override
				public void update() {
					if (warningId != id || !LegendaryFelon.this.isAlive() || Dungeon.level == null
							|| (quakeRing == 0 && state != CHARGING)) {
						killAndErase();
					} else {
						visible = Dungeon.level.heroFOV[cell];
					}
				}
			};
			warning.visible = Dungeon.level.heroFOV[cell];
			sprite.parent.addToBack(warning);
		}
	}

	private ArrayList<Integer> cellsInRing(int ring) {
		ArrayList<Integer> cells = new ArrayList<>();
		if (!Dungeon.level.insideMap(markedCell) || ring < 0 || ring > 3) return cells;
		int w = Dungeon.level.width();
		int cx = markedCell % w, cy = markedCell / w;
		for (int y = Math.max(1, cy - ring); y <= Math.min(Dungeon.level.height() - 2, cy + ring); y++) {
			for (int x = Math.max(1, cx - ring); x <= Math.min(w - 2, cx + ring); x++) {
				if (Math.max(Math.abs(x - cx), Math.abs(y - cy)) != ring) continue;
				int cell = x + y * w;
				if (!Dungeon.level.solid[cell] || ConvictLevel.breakableWall(cell)) cells.add(cell);
			}
		}
		return cells;
	}

	private boolean canSlam(Char ch) {
		// 监狱守卫会主动追捕囚犯，双方却都使用 ENEMY 阵营。
		return ch != null && ch != this && (ch.alignment != alignment
				|| (alignment == Alignment.ENEMY && ch instanceof Guard));
	}

	private void impact( int landCell ) {
		// 200% 攻击力伤害
		Char ch = Actor.findChar( landCell );
		if (canSlam(ch)) {
			int dmg = Math.round( damageRoll() * 2f );
			ch.damage( new DamageInfo( dmg, DamageType.PHYSICAL, this, null, this ) );
			// 技能伤害不经过 Char.attack，砸死英雄要自己记录死因，否则这局不会进排行榜
			if (ch == Dungeon.hero && !ch.isAlive()) {
				Dungeon.fail( getClass() );
				GLog.n( Messages.capitalize( Messages.get( Char.class, "kill", name() ) ) );
			}
		}

		// 落地（目标格被占据时落到旁边）
		if (landCell != pos) {
			int dest = -1;
			if (Actor.findChar( landCell ) == null && Dungeon.level.passable[landCell]) {
				dest = landCell;
			} else {
				for (int i : PathFinder.NEIGHBOURS8) {
					int c = landCell + i;
					if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]
							&& !Dungeon.level.pit[c] && Actor.findChar( c ) == null) {
						dest = c;
						break;
					}
				}
			}
			if (dest != -1) move(dest, false);
		}
		if (sprite != null && isAlive()) {
			sprite.place(pos);
			sprite.idle();
		}

		if (Dungeon.level.heroFOV[landCell]) {
			CellEmitter.get( landCell ).burst( EarthParticle.FACTORY, 20 );
		}
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );
		PixelScene.shake( 4, 0.8f );

		if (!isAlive() || Dungeon.level.distance(pos, landCell) > 1) {
			finishLeap();
			return;
		}
		markedCell = pos;
		quakeRing = 1;
		state = QUAKING;
		showWarning();
	}

	private void doQuake(int ring) {
		boolean terrainChanged = false;
		for (int cell : cellsInRing(ring)) {
			if (Dungeon.level.solid[cell]) {
				terrainChanged |= ConvictLevel.shakeWall(cell);
				continue;
			}
			int tile = Dungeon.level.map[cell];
			if (tile == Terrain.HIGH_GRASS || tile == Terrain.FURROWED_GRASS) {
				Level.set(cell, Terrain.GRASS);
				GameScene.updateMap(cell);
				terrainChanged = true;
			}
			if (Dungeon.level.heroFOV[cell]) CellEmitter.get(cell).burst(EarthParticle.FACTORY, 4);
			Char ch = Actor.findChar(cell);
			if (!canSlam(ch)) continue;
			ch.damage(new DamageInfo(damageRoll(), DamageType.PHYSICAL, this, null, this));
			if (ch.isAlive()) {
				Buff.prolong(ch, Cripple.class, 2f);
			} else if (ch == Dungeon.hero) {
				Dungeon.fail(getClass());
				GLog.n(Messages.capitalize(Messages.get(Char.class, "kill", name())));
			}
		}
		if (terrainChanged) Dungeon.observe();
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);
		PixelScene.shake(1f, 0.4f);
	}
}
