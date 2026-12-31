package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RangedReaction;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.ImpactBurst;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.SkeletonKey;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAggression;
import com.shatteredpixel.shatteredpixeldungeon.levels.CrocodileAmbush;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GeyserTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.BossSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;

public class SewerCrocodile extends RegionBoss {

	{
		spriteClass = BossSprite.Crocodile.class;
		HP = HT = 120;
		defenseSkill = 8;
		EXP = 10;
		maxLvl = 15;
		HUNTING = new Pursuit();
	}

	private boolean submerged;
	private boolean ambushing;
	private Char striking;
	private boolean greeting;
	private boolean surfacing;
	private boolean lostPrey;
	private boolean stayedInWater;
	private int diveCooldown;
	private int legacyFear;
	private boolean warned;
	private int briefFear;
	private boolean fled;

	public static class FearCooldown extends FlavourBuff {}
	// 每次获得恐惧时蓄好一次水爆。恐惧结束不消耗，读档也不能重新蓄好。
	private boolean canWeep;
	private boolean tears;
	private boolean crying;
	private int hole = -1;

	public boolean inWater() {
		return Dungeon.level != null && (submerged || Dungeon.level.mobs.contains(this)) && Dungeon.level.water[pos];
	}

	@Override
	public String[] baseStats() {
		return inWater() ? new String[]{rootedPrey() ? "3-9" : "4-11", "3-7", "15"} : new String[]{"2-8", "1-4", "12"};
	}

	@Override
	public int attackSkill(Char target) {
		return ambushing && target == enemy ? INFINITE_ACCURACY : inWater() ? 15 : 12;
	}

	@Override
	public int baseEvasion() {
		return super.baseEvasion() + (inWater() ? 2 : 0);
	}

	@Override
	public int defenseSkill(Char attacker) {
		int defense = super.defenseSkill(attacker);
		return defense > 0 && inWater() ? defense + 2 : defense;
	}

	private boolean rootedPrey() {
		Char victim = striking == null ? enemy : striking;
		return !ambushing && victim != null && victim.rooted;
	}

	@Override
	public int damageRoll() {
		if (!inWater()) return combatRoll(ambushing ? 3 : 2, 8);
		if (rootedPrey()) return combatRoll(3, 9);
		return combatRoll(ambushing ? 5 : 4, 11);
	}

	@Override
	public int drRoll() {
		return super.drRoll() + (inWater() ? combatRoll(3, 7) : combatRoll(1, 4));
	}

	private boolean valid(Char prey) {
		if (prey == null || prey == this || !prey.isActive() || !Actor.chars().contains(prey)) return false;
		// 激怒和狂乱解除时只清理在场生物的仇恨，潜伏者要在行动前重新检查敌我关系。
		return alignment != Alignment.ENEMY || prey.alignment != alignment || buff(Amok.class) != null
				|| prey.buff(Amok.class) != null || prey.buff(StoneOfAggression.Aggression.class) != null;
	}

	private boolean frightened() {
		return buff(Terror.class) != null || buff(Dread.class) != null;
	}

	private class Pursuit extends Hunting {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted) {
			if (enemyInFOV && tryDive(enemy, false)) {
				spend(TICK);
				return true;
			}
			return super.act(enemyInFOV, justAlerted);
		}
	}

	@Override
	public void move(int step, boolean travelling) {
		boolean onLand = !inWater();
		if (onLand) stayedInWater = false;
		super.move(step, travelling);
		if (!inWater()) stayedInWater = false;
		else if (onLand && state == HUNTING) {
			// 刚从岸上入水，先前的视野仍以岸上的格子为中心。
			if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
				fieldOfView = new boolean[Dungeon.level.length()];
			}
			Dungeon.level.updateFieldOfView(this, fieldOfView);
			tryDive(enemy, false);
		}
	}

	@Override
	protected boolean moveSprite(int from, int to) {
		return submerged || super.moveSprite(from, to);
	}

	@Override
	public boolean isActive() {
		return !submerged && super.isActive();
	}

	// 远程命中结算中，伤害会先于投掷物的附着触发下潜。
	public boolean canKeepSubmergedMissile() {
		return submerged && super.isActive() && Dungeon.level instanceof SewerBossLevel.Crocodile
				&& ((SewerBossLevel.Crocodile) Dungeon.level).hasBoss(this);
	}

	@Override
	public boolean occupiesCell() {
		return !submerged && super.occupiesCell();
	}

	@Override
	public boolean isInvulnerable(Class effect) {
		return submerged && !Buff.class.isAssignableFrom(effect) || super.isInvulnerable(effect);
	}

	private boolean tryDive(Char prey, boolean reactive) {
		if (!isActive() || !inWater() || !valid(prey) || isCharmedBy(prey) || paralysed > 0
				|| crying || tears || frightened() || !(Dungeon.level instanceof SewerBossLevel.Crocodile)) return false;
		if (!reactive && (!canSeeEnemy(prey) || diveCooldown > 0 || stayedInWater && Dungeon.level.adjacent(pos, prey.pos))) {
			return false;
		}
		if (!((SewerBossLevel.Crocodile) Dungeon.level).beginDive(this, prey, reactive)) return false;
		engage();
		enemy = prey;
		target = prey.pos;
		state = HUNTING;
		submerged = true;
		setMapPresence(this, false);
		Buff.detach(this, Burning.class);
		Buff.detach(this, Ooze.class);
		if (sprite != null) {
			sprite.hideEmo();
			sprite.place(pos);
			sprite.visible = false;
		}
		if (Dungeon.level.heroFOV[pos]) {
			Dungeon.hero.interrupt();
			GLog.w(Messages.get(this, "dive"));
			if (sprite instanceof BossSprite.Crocodile && sprite.parent != null && !sprite.isMoving) {
				((BossSprite.Crocodile) sprite).dive(pos);
			} else {
				BossSprite.Crocodile.diveSplash(pos);
			}
		}
		return true;
	}

	public void startAmbush(Char prey) {
		submerged = true;
		state = HUNTING;
		enemy = prey;
		target = prey.pos;
		Actor.addDelayed(this, TICK);
		setMapPresence(this, false);
		GameScene.addSprite(this);
		sprite.visible = false;
		engage();
	}

	@Override
	protected boolean shouldShowBossBar() {
		// 存档载入时还不知道本次潜伏是否为开场，等关卡恢复潜伏记录再决定。
		return !submerged;
	}

	@Override
	protected void announce() {
		if (!submerged) super.announce();
	}

	// 加载时 Actor.init 只登记地图里的生物。潜伏者另行接回原来的行动时间和状态。
	public void resumeDive(boolean opening) {
		submerged = true;
		Actor.add(this);
		setMapPresence(this, false);
		restoreEnemy();
		if (!opening) reveal();
	}

	private void reveal() {
		BossHealthBar.assignBoss(this);
		BossHealthBar.bleed(this, HP * 2 <= HT);
	}

	public void surface(int cell, Char prey, boolean bite, int dig, boolean opening, boolean missed) {
		pos = cell;
		path = null;
		submerged = false;
		if (opening) reveal();
		setMapPresence(this, true);
		lostPrey = missed;
		if (missed) {
			clearEnemy();
			target = -1;
		} else {
			enemy = prey;
			if (prey != null) target = prey.pos;
		}
		ambushing = bite;
		hole = dig;
		diveCooldown = 3;
		sprite.place(cell);
		sprite.visible = Dungeon.level.heroFOV[cell];
		sprite.idle();
		if (sprite.visible) {
			GameScene.ripple(cell);
			ImpactBurst.water(cell, true);
			Sample.INSTANCE.play(Assets.Sounds.CROCODILE_SPLASH, 0.9f, 1f);
		}
		surfacing = true;
		greeting = opening;
		Dungeon.level.occupyCell(this);
		stayedInWater = inWater();
		Dungeon.observe();
	}

	@Override
	protected boolean act() {
		// 手机暂停时可能存到出水或挥击的中间帧。继续未结算的动作，不再选敌、结算地形或推进冷却。
		if (surfacing || ambushing || hole >= 0 || crying) return finishSurface();
		return super.act();
	}

	@Override
	protected boolean actAfterTerrain() {
		// 旧档在受击到挥击回调之间可能仍有一次未结算的恐惧。
		if (legacyFear != 0) {
			startle(legacyFear);
			legacyFear = 0;
		}
		// 英雄先行动，仍能查看刚才的恐惧；轮到鳄鱼时不能再逃第二步。
		Terror terror = buff(Terror.class);
		if (terror != null && brief(terror) && paralysed == 0) {
			if (fled) terror.detach();
			else fled = true;
		}
		if (paralysed > 0) return super.actAfterTerrain();

		if (submerged) {
			if (!valid(enemy) || isCharmedBy(enemy)) enemy = null;
			Char prey = enemy;
			boolean forced = tears || frightened() || state != HUNTING || prey == null;
			if (!((SewerBossLevel.Crocodile) Dungeon.level).advanceDive(this, prey, forced)) {
				spend(TICK);
				return true;
			}
			if (!isAlive()) return true;
			if (sprite instanceof BossSprite.Crocodile && sprite.visible && sprite.parent != null) {
				((BossSprite.Crocodile) sprite).rise(() -> {
					if (finishSurface()) next();
				});
				return false;
			}
			return finishSurface();
		}
		if (!inWater()) stayedInWater = false;
		if (diveCooldown > 0 && !Dungeon.hero.rooted) diveCooldown--;
		if (tears) return attackWater(true);
		return super.actAfterTerrain();
	}

	private boolean finishSurface() {
		surfacing = false;
		if (!isAlive() || !Dungeon.level.mobs.contains(this)) return true;
		if (greeting) {
			greeting = false;
			announce();
		}
		if (lostPrey) {
			lostPrey = false;
			sprite.showLost();
		}
		if (hole >= 0) return attackWater(false);
		if (tears || crying) return attackWater(true);
		if (ambushing && valid(enemy) && !frightened() && !isCharmedBy(enemy)
				&& Dungeon.level.adjacent(pos, enemy.pos)) {
			return doAttack(enemy);
		}
		ambushing = false;
		spend(TICK);
		return true;
	}

	@Override
	public void onAttackComplete() {
		if (ambushing && (!valid(enemy) || !Dungeon.level.adjacent(pos, enemy.pos))) {
			ambushing = false;
			spend(TICK);
			next();
			return;
		}
		super.onAttackComplete();
	}

	private boolean attackWater(boolean weep) {
		int cell = weep ? pos : hole;
		crying = weep;
		if (weep) {
			tears = false;
			Dungeon.hero.interrupt();
			GLog.w(Messages.get(this, "tears"));
		}
		if (sprite != null && sprite.visible && sprite.parent != null) {
			sprite.attack(cell, () -> {
				sprite.idle();
				finishWater(cell, weep);
				next();
			});
			return false;
		}
		finishWater(cell, weep);
		return true;
	}

	private void finishWater(int cell, boolean weep) {
		hole = -1;
		if (isActive() && Dungeon.level.mobs.contains(this)) {
			if (weep) {
				GeyserTrap geyser = new GeyserTrap() {
					@Override
					protected boolean[] waterPath() {
						boolean[] path = super.waterPath();
						CrocodileAmbush.openDoorsToWater(Dungeon.level, path);
						return path;
					}

					@Override
					protected void flood(int target) {
						CrocodileAmbush.flood(Dungeon.level, target, true);
					}
				};
				geyser.source = this;
				geyser.pos = pos;
				geyser.activate(this);
			} else if (CrocodileAmbush.flood(Dungeon.level, cell, false)) {
				if (Dungeon.level.heroFOV[cell]) GameScene.ripple(cell);
				stayedInWater = inWater();
			}
			Dungeon.observe();
		}
		crying = false;
		spend(TICK);
	}

	@Override
	public void damage(DamageInfo info) {
		int before = HP;
		Char attacker = RangedReaction.attacker(info);
		boolean evade = inWater() && !crying && RangedReaction.canReact(this, attacker);
		super.damage(info);
		if (!isAlive()) return;
		if (before > HP) {
			if (canWeep && !crying) {
				canWeep = false;
				tears = true;
			}
			if (before - HP >= 18 || before >= 90 && HP < 90 || before >= 60 && HP < 60 || before >= 30 && HP < 30) {
				Char source = info.getAttacker();
				startle(source != null ? source.id() : valid(enemy) ? enemy.id() : Dungeon.hero.id());
			}
		}
		if (evade) tryDive(valid(enemy) ? enemy : attacker, true);
	}

	@Override
	public boolean add(Buff buff) {
		if (!super.add(buff)) return false;
		// 水下角色不参与地图选敌，但状态仍要进入调度队列。
		if (submerged && Actor.findById(id()) == this) Actor.add(buff);
		if (buff instanceof Terror || buff instanceof Dread) {
			canWeep = true;
			if (sprite != null && isAlive()) {
				Dungeon.hero.interrupt();
				GLog.w(Messages.get(this, warned ? "afraid" : "first_fear"));
				warned = true;
			}
		}
		return true;
	}

	private void startle(int source) {
		if (tears || crying || frightened() || buff(FearCooldown.class) != null) return;
		Terror fear = Buff.affect(this, Terror.class, TICK);
		if (buff(Terror.class) != fear) return;
		fear.object = source;
		briefFear = fear.id();
		fled = false;
		Buff.affect(this, FearCooldown.class, 4f);
		Sample.INSTANCE.play(Assets.Sounds.READ);
	}

	public boolean brief(Terror fear) {
		FearCooldown delay = buff(FearCooldown.class);
		// 外部追加的恐惧保留原有时长和描述。
		return fear.id() == briefFear && delay != null && fear.cooldown() <= delay.cooldown() - 3f + 0.001f;
	}

	@Override
	public boolean attack(Char victim, float dmgMulti, float dmgBonus, float accMulti) {
		Char previous = striking;
		striking = victim;
		try {
			return super.attack(victim, dmgMulti, dmgBonus, accMulti);
		} finally {
			striking = previous;
			ambushing = false;
		}
	}

	@Override
	public int attackProc(Char victim, int damage) {
		if (ambushing && victim == enemy) {
			Buff.prolong(victim, Roots.class, 2f);
			if (victim == Dungeon.hero) Statistics.qualifiedForBossChallengeBadge = false;
		}
		return super.attackProc(victim, damage);
	}

	@Override
	protected int region() {
		return 0;
	}

	@Override
	protected void finishFight() {
		if (submerged) ((SewerBossLevel.Crocodile) Dungeon.level).endDive(this, false);
		BossHealthBar.removeBoss(this);
		Dungeon.level.drop(new SkeletonKey(Dungeon.depth), pos).sprite.drop();
		scatterParts(submerged);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (submerged) bundle.put("submerged", true);
		if (ambushing) bundle.put("ambushing", true);
		if (stayedInWater) bundle.put("stayed", true);
		if (diveCooldown > 0) bundle.put("dive_delay", diveCooldown);
		bundle.put("can_weep", canWeep);
		if (tears) bundle.put("tears", true);
		if (legacyFear != 0) bundle.put("fear", legacyFear);
		if (warned) bundle.put("warned_fear", true);
		if (briefFear != 0 && buff(Terror.class) != null) {
			bundle.put("brief_fear", briefFear);
			bundle.put("fled", fled);
		}
		if (surfacing) bundle.put("surfacing", true);
		if (lostPrey) bundle.put("lost_prey", true);
		if (greeting) bundle.put("greeting", true);
		if (hole >= 0) bundle.put("hole", hole);
		if (crying) bundle.put("crying", true);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		submerged = bundle.getBoolean("submerged");
		super.restoreFromBundle(bundle);
		ambushing = bundle.getBoolean("ambushing");
		stayedInWater = bundle.getBoolean("stayed");
		diveCooldown = bundle.getInt("dive_delay");
		tears = bundle.getBoolean("tears");
		legacyFear = bundle.getInt("fear_after");
		if (legacyFear == 0) legacyFear = bundle.getInt("fear");
		briefFear = bundle.getInt("brief_fear");
		fled = bundle.getBoolean("fled");
		warned = bundle.getBoolean("warned_fear") || frightened() || tears || bundle.getBoolean("can_weep");
		surfacing = bundle.getBoolean("surfacing");
		lostPrey = bundle.getBoolean("lost_prey");
		greeting = bundle.getBoolean("greeting");
		hole = bundle.contains("hole") ? bundle.getInt("hole") : -1;
		crying = bundle.getBoolean("crying");
		canWeep = bundle.contains("can_weep") ? bundle.getBoolean("can_weep")
				: frightened() && !tears && !crying;
	}
}
