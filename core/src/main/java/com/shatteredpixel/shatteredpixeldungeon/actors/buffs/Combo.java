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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.AttackIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.BArray;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndCombo;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.Visual;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;

public class Combo extends Buff implements ActionIndicator.Action {

	{
		type = buffType.POSITIVE;
	}

	private int count = 0;//连击数
	private float comboTime = 0f;//消退时间
	public boolean isFinish=false;//是否是终结技
	public int couldUseTime=0;//允许使用次数

	@Override
	public String icon() {
		return BuffIndicator.COMBO;
	}
	//buff图标颜色
	@Override
	public void tintIcon(Image icon) {
		if (count >= 9)    icon.hardlight(1f, 0f, 0f);
		else if (count >= 7)icon.hardlight(1f, 0.8f, 0f);
		else if (count >= 5)icon.hardlight(1f, 1f, 0f);
		else if (count >= 3)icon.hardlight(0.8f, 1f, 0f);
		else if (count >= 1)icon.hardlight(0f, 1f, 0f);
		else                icon.resetColor();
	}

	private int vigilance() {
		return Dungeon.hero == null ? 0 : Dungeon.hero.pointsInTalent(Talent.KEEP_VIGILANCE);
	}

	private float comboDuration() {
		switch (vigilance()) {
			case 1: return 6;
			case 2: return 15;
			default: return 4;
		}
	}

	@Override
	public float iconFadePercent() {
		return vigilance() >= 3 ? 0 : Math.max(0, 1 - comboTime / comboDuration());
	}

	@Override
	public String iconTextDisplay() {
		return vigilance() >= 3 ? "" : Integer.toString((int)comboTime);
	}

	//战技自己发起的攻击正在结算
	private boolean moveAttacking = false;
	private Char crushTarget;

	@Override
	public void modifyOutgoingAttackDamage(Char attacker, Char defender, DamageInfo info) {
		// 只替换震击的这次主伤害，不能让随后触发的追击也穿甲。
		if (crushTarget != null && defender == crushTarget) {
			crushTarget = null;
			if (info.getType() == DamageType.PHYSICAL) info.setType(DamageType.PHYSICAL_NO_ARMOR);
		}
	}

	public void hit() {
		//角斗士「命中 +1 连击」的子职业钩子挂在 Hero.attackProc 里，战技自己的 hero.attack() 也会经过它。
		//战技命中后加不加连击由 doAttack 自己决定，钩子的这一次必须忽略，否则战技每次命中都算两遍：
		//终结技「连斩」每打一下扣 1 连击，命中又被钩子加回来，只有打空才会真的减少
		if (moveAttacking) return;
		count++;
		if(count%2==1)couldUseTime++;
		comboTime = comboDuration();

		if (count >0&&couldUseTime>0) {

			ActionIndicator.setAction( this );
			Badges.validateMasteryCombo( count );

			GLog.p( Messages.get(this, "combo", count) );

		}

		BuffIndicator.refreshHero(); //击中时刷新可视buff。 refresh the buff visually on-hit

	}

	public void addTime( float time ){
		comboTime += time;
	}

	@Override
	public void detach() {
		super.detach();
		ActionIndicator.clearAction(this);
	}

	@Override
	public boolean act() {
		if (vigilance() < 3) comboTime -= TICK;
		spend(TICK);
		if (comboTime <= 0) {
			detach();
		}
		return true;
	}

	@Override
	public String desc() {
		String info = Messages.get(this, "desc", count, dispTurns(comboTime));
		if (vigilance() >= 3) {
			int end = info.lastIndexOf("\n\n");
			return (end > 0 ? info.substring(0, end + 2) : "") + Messages.get(this, "held");
		}
		return info;
	}

	private boolean crushUsed = false;
	private boolean parryUsed = false;
	private boolean cleaveUsed = false;
	private boolean furyUsed = false;
	private boolean spurtUsed = false;


	private static final String CRUSH_USED = "slap_used";
	private static final String PARRY_USED   = "parry_used";
	private static final String CLEAVE_USED   = "cleave_used";
	private static final String FURY_USED   = "fury_used";
	private static final String SPURT_USED = "spurt_used";
	private static final String COUNT = "count";
	private static final String TIME  = "combotime";
	private static final String ISFINISH  = "isfinish";
	private static final String COULDUSETIME  = "couldusetime";


	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COUNT, count);
		bundle.put(TIME, comboTime);
		bundle.put(ISFINISH, isFinish);
		bundle.put(COULDUSETIME, couldUseTime);

		bundle.put(CRUSH_USED, crushUsed);
		bundle.put(PARRY_USED, parryUsed);
		bundle.put(CLEAVE_USED, cleaveUsed);
		bundle.put(FURY_USED, furyUsed);
		bundle.put(SPURT_USED, spurtUsed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		count = bundle.getInt( COUNT );
		comboTime = bundle.getFloat( TIME );
		isFinish = bundle.getBoolean( ISFINISH );
		couldUseTime = bundle.getInt( COULDUSETIME );

		crushUsed = bundle.getBoolean(CRUSH_USED);
		parryUsed = bundle.getBoolean(PARRY_USED);
		cleaveUsed= bundle.getBoolean(CLEAVE_USED);
		furyUsed = bundle.getBoolean(FURY_USED);
		spurtUsed = bundle.getBoolean(SPURT_USED);
		//与 hit() 里按钮出现的条件保持一致：战技次数用完后按钮是收起来的，读档不能把它再放出来
		//（战技窗口本身不检查剩余次数，按钮回来就等于白送战技）
		if (count > 0 && couldUseTime > 0) ActionIndicator.setAction(this);
	}

	@Override
	public String actionName() {
		return Messages.get(this, "action_name");
	}

	@Override
	public String actionIcon() {
		return HeroIcon.COMBO;
	}
	@Override
	public Visual secondaryVisual() {
		BitmapText txt = new BitmapText(PixelScene.pixelFont);
		txt.text( Integer.toString(count) );
		txt.hardlight(CharSprite.POSITIVE);
		txt.measure();
		return txt;
	}

	@Override
	public int indicatorColor() {

		if (count >= 9)    return 0xFF0000;
		else if (count >= 7)return 0xFFCC00;
		else if (count >= 5)return 0xFFFF00;
		else if (count >= 3)return 0xCCFF00;
		else if (count >= 1)return 0x00FF00;
		else return 0xDFDFDF;
	}

	@Override
	public void doAction() {
		if (couldUseTime > 0) GameScene.show(new WndCombo(this));
	}

	public enum ComboMove {
		CRUSH, PARRY,  CLEAVE,FURY, SPURT,FINISH,CALM;
		public String desc(int count,boolean isFinish){
			if (!isFinish) return Messages.get(this, name()+".desc");
			String key=".finish_desc";
			switch (this){
				case CRUSH:
					return Messages.get(this, name()+key, count*15);
				case PARRY:
					return Messages.get(this, name()+key, count*20);
				case CLEAVE:
					return Messages.get(this, name()+key, count*25);
				case FURY:
					return Messages.get(this, name()+key, count);
				case SPURT:
					return Messages.get(this, name()+key, count/2,count/2);
				case FINISH:
					return Messages.get(this, name()+key);
				case CALM:
					return Messages.get(this, name()+key,count*2);
				default:
					return Messages.get(this, name()+key);
			}
		}
		public String title(){
			return Messages.get(this, name() + ".name");
		}
	}

	public int getComboCount(){
		return count;
	}

	// 角斗士4-4 武器大师：设置连击数
	public void setComboCount(int newCount) {
		count = Math.max(0, newCount);
		comboTime = comboDuration();
		if (couldUseTime > 0 && count > 0) ActionIndicator.setAction(this);
		else ActionIndicator.clearAction(this);
		BuffIndicator.refreshHero();
	}

	public boolean canUseMove(ComboMove move){
		if (couldUseTime <= 0) return false;
		if (move == ComboMove.CRUSH && crushUsed)   return false;
		if (move == ComboMove.PARRY && parryUsed)  return false;
		if (move == ComboMove.CLEAVE && cleaveUsed)  return false;
		if (move == ComboMove.FURY && furyUsed)  return false;
		if (move == ComboMove.SPURT && spurtUsed)  return false;
		if (move == ComboMove.FINISH){
			if(count<7&&Dungeon.hero.pointsInTalent(Talent.VENT_NOPLACE)<2){
				return false;
			}else if (count<5&&Dungeon.hero.pointsInTalent(Talent.VENT_NOPLACE)>1){
				return  false;
			}

		}
		return true;
	}
	public void useMove(ComboMove move){
		if (move == ComboMove.PARRY){
			parryUsed = true;
			// 格挡本身消耗次数；即使这一回合没有敌人攻击，也已使用战技。
			if (!isFinish) consumeMove();
			comboTime = Math.max(comboTime, 5f);
			Invisibility.dispel();
			ParryTracker parry = Buff.affect(target, ParryTracker.class, Actor.TICK);
			parry.isFinish = isFinish;
			// 格挡占用一回合，奖励资格按出招时判断，正常结束时再发放。
			parry.defenseRank = isFinish ? takeDefense() : 0;
			((Hero)target).spendAndNext(TICK);
			Dungeon.hero.busy();
			Dungeon.hero.onOperateComplete();
		} else if(move == ComboMove.FINISH){
			isFinish=true;
			if (Dungeon.hero.hasTalent(Talent.VENT_NOPLACE)){
				hit();
				if (Dungeon.hero.pointsInTalent(Talent.VENT_NOPLACE)==3)hit();
			}
			GameScene.show(new WndCombo(this));
		}else if (move==ComboMove.CALM){
			int heal =Math.round(count*0.02f* (target.HT-target.HP));
			PotionOfHealing.cure(target);
			if (heal > 0) Buff.affect(target, Healing.class).setHeal(heal, 0, 1);
			Dungeon.hero.sprite.operate(Dungeon.hero.pos);
			completeFinisher(0);
			((Hero)target).spendAndNext(TICK);
		}else {
			moveBeingUsed = move;
			GameScene.selectCell(listener);
		}
	}
	private void consumeMove() {
		couldUseTime--;
		if (couldUseTime <= 0) ActionIndicator.clearAction(this);
		if (Dungeon.hero.hasTalent(Talent.LETHAL_DEFENSE)) Buff.affect(target, LethalDefense.class).resetTime();
	}

	private int takeDefense() {
		LethalDefense defense = target.buff(LethalDefense.class);
		if (defense == null) return 0;
		defense.detach();
		return ((Hero) target).pointsInTalent(Talent.LETHAL_DEFENSE);
	}

	// 终结技的最后一击才结算返还。按新连击数计算战技次数，返还不算额外命中。
	private void completeFinisher(int refund) {
		completeFinisher(refund, -1);
	}

	private void completeFinisher(int refund, int rank) {
		if (!target.isAlive() || target.buff(Combo.class) != this) return;
		if (rank < 0) rank = takeDefense();
		if (rank > 0) {
			Buff.affect(target, Adrenaline.class, rank >= 3 ? 3 : 2);
			refund += Math.min(2, rank);
		}
		if (refund <= 0) {
			detach();
		} else {
			resetCombo();
			couldUseTime = (refund + 1) / 2;
			setComboCount(refund);
		}
	}

	public void resetCombo(){
		crushUsed = false;
		parryUsed = false;
		cleaveUsed = false;
		furyUsed = false;
		spurtUsed = false;
		isFinish=false;
		couldUseTime=0;
	}
	public static class ParryTracker extends FlavourBuff{
		{ actPriority = HERO_PRIO+1;}

		private static final String DEFENSE_RANK = "defense_rank";
		boolean isFinish;
		private int defenseRank;
		public void parry(){
			if(!isFinish){
				detach();
			}
		}

		@Override
		public boolean act() {
			// 格挡可能反击多次，也可能无人出手，只在正常结束时结算一次。
			Combo combo = target.buff(Combo.class);
			if (isFinish && combo != null && combo.isFinish) {
				isFinish = false;
				combo.completeFinisher(0, defenseRank);
			}
			return super.act();
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(ISFINISH, isFinish);
			bundle.put(DEFENSE_RANK, defenseRank);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			isFinish = bundle.getBoolean(ISFINISH);
			defenseRank = bundle.contains(DEFENSE_RANK) ? bundle.getInt(DEFENSE_RANK) : -1;
		}

		@Override
		public void detach() {
			if (isFinish) {
				//连击可能已经先一步没了：英雄在格挡的回合里死亡或复活时，身上的状态按挂上去的先后逐个移除，
				//连击总是先于格挡被移除
				Combo combo = target.buff(Combo.class);
				if (combo != null) combo.detach();
			}
			super.detach();
		}
	}
	public static class RiposteTracker extends Buff{
		{ actPriority = VFX_PRIO;}
		public Char enemy;
		@Override
		public boolean act() {
			final Combo combo = target.buff(Combo.class);
			if (combo != null && target.isAlive() && enemy != null && enemy.isActive()) {
				moveBeingUsed = ComboMove.PARRY;
				target.sprite.attack(enemy.pos, new Callback() {
					@Override
					public void call() {
						if (enemy.isActive()) combo.doAttack(enemy);
						next();
					}
				});
				detach();
				return false;
			} else {
				detach();
				return true;
			}
		}
	}
	private static ComboMove moveBeingUsed;

	//战技自己的攻击：结算期间屏蔽子职业钩子的那一次 hit()
	private boolean moveAttack(Hero hero, Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		moveAttacking = true;
		if (moveBeingUsed == ComboMove.CRUSH) crushTarget = enemy;
		try {
			return hero.attack(enemy, dmgMulti, dmgBonus, accMulti);
		} finally {
			crushTarget = null;
			moveAttacking = false;
		}
	}

	// 攻击中的反伤或复活可能移除原连击，动画回调不能继续出招或给新连击记账。
	private boolean interrupted(Hero hero) {
		if (!hero.isAlive()) return true;
		if (hero.buff(Combo.class) == this) return false;
		if (moveBeingUsed != ComboMove.PARRY) hero.spendAndNext(hero.attackDelay());
		return true;
	}

	private void doAttack(final Char enemy) {
		AttackIndicator.target(enemy);

		boolean wasAlly = enemy.alignment == target.alignment;
		Hero hero = (Hero) target;
		if (interrupted(hero)) return;

		float dmgMulti = 1f;
		float accMulti=1f;


		//variance in damage dealt
		switch (moveBeingUsed) {
			case CRUSH:
				dmgMulti =isFinish?count*0.15f:0.6f;
				accMulti=Char.INFINITE_ACCURACY;
				break;
			case PARRY:
				dmgMulti = isFinish?count*0.2f:1f;
				if (isFinish)accMulti=Char.INFINITE_ACCURACY;
				break;
			case CLEAVE:
				dmgMulti = isFinish?0.25f*count:1f;
				accMulti=Char.INFINITE_ACCURACY;
				break;
			case FURY:
				dmgMulti = 0.75f;
				accMulti=0.85f;
				break;
			case SPURT:

				break;
		}
		boolean landed = moveAttack(hero, enemy, dmgMulti, 0, accMulti);
		if (interrupted(hero)) return;
		if (landed) {
			if (moveBeingUsed == ComboMove.CRUSH) {
				WandOfBlastWave.BlastWave.blast(enemy.pos);
				PathFinder.buildDistanceMap(enemy.pos, BArray.not(Dungeon.level.solid, null), isFinish?3:1);
				for (Char ch : Actor.chars()) {
					if (ch != enemy && ch.alignment == Char.Alignment.ENEMY
							&& PathFinder.distance[ch.pos] < Integer.MAX_VALUE) {
						int aoeHit = Math.round(target.damageRoll() * dmgMulti);
						// 溅射不属于王座挑战的直接攻击，脆弱等承伤修正在 damage 内统一结算。
						Object source = DwarfKing.throneBoss(ch) ? this : target;
						ch.damage(DamageInfo.of(aoeHit, DamageType.PHYSICAL_NO_ARMOR, target, source));
						if (interrupted(hero)) return;
						ch.sprite.bloodBurstA(enemy.sprite.center(), aoeHit);
						ch.sprite.flash();

						if (!ch.isAlive()) {
							if (hero.hasTalent(Talent.LETHAL_DEFENSE) && hero.buff(BrokenSeal.WarriorShield.class) != null) {
								BrokenSeal.WarriorShield shield = hero.buff(BrokenSeal.WarriorShield.class);
								shield.supercharge(Math.round(shield.maxShield() * hero.pointsInTalent(Talent.LETHAL_DEFENSE) / 3f));
							}
						}
					}
				}
			}
			if (!isFinish) hit();
		}
		Invisibility.dispel();
		//Post-attack behaviour
		if(isFinish){
			switch(moveBeingUsed) {
				case CLEAVE:
					boolean defeated = !enemy.isAlive() || (!wasAlly && enemy.alignment == target.alignment);
					completeFinisher(defeated ? count / 2 : 0);
					hero.spendAndNext(hero.attackDelay());
					break;
				case PARRY:
					break;
				case FURY:
					count--;
					if (count > 0 && enemy.isAlive() && hero.canAttack(enemy) &&
							(wasAlly || enemy.alignment != target.alignment)){
						target.sprite.attack(enemy.pos, new Callback() {
							@Override
							public void call() {
								doAttack(enemy);
							}
						});
					} else {
						completeFinisher(0);
						Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
						hero.spendAndNext(hero.attackDelay());
					}
					break;
				default:
					completeFinisher(0);
					hero.spendAndNext(hero.attackDelay());
					break;
			}
		}else {
			switch(moveBeingUsed){
				case CRUSH:
					crushUsed = true;
					hero.spendAndNext(hero.attackDelay());
					break;
				case CLEAVE:
					cleaveUsed=true;
					if(!enemy.isAlive() || (!wasAlly && enemy.alignment == target.alignment)){
						hit();
					}
					hero.spendAndNext(hero.attackDelay());
					break;
				case FURY:
					furyUsed=true;
					if (enemy.isAlive() && hero.canAttack(enemy)
							&& (wasAlly || enemy.alignment != target.alignment)) {
						target.sprite.attack(enemy.pos, new Callback() {
							@Override
							public void call() {
								if (interrupted(hero)) return;
								boolean hitAgain = moveAttack(hero, enemy, 0.75f, 0, 0.85f);
								if (interrupted(hero)) return;
								if (hitAgain) {
									hit();
								}
								hero.spendAndNext(hero.attackDelay());
							}
						});
					}else {
						hero.spendAndNext(hero.attackDelay());
					}
					break;
				default:
					break;
			}
			if (moveBeingUsed != ComboMove.PARRY) consumeMove();
		}
		if (!enemy.isAlive() || (!wasAlly && enemy.alignment == target.alignment)) {
			if (hero.hasTalent(Talent.LETHAL_DEFENSE) && hero.buff(BrokenSeal.WarriorShield.class) != null){
				BrokenSeal.WarriorShield shield = hero.buff(BrokenSeal.WarriorShield.class);
				shield.supercharge(Math.round(shield.maxShield() * hero.pointsInTalent(Talent.LETHAL_DEFENSE)/3f));
			}
		}

	}
	private CellSelector.Listener listener = new CellSelector.Listener() {

		@Override
		public void onSelect(Integer cell) {
			if (cell == null||cell==-1) return;
			final Char enemy = Actor.findChar( cell );
			final Hero hero=(Hero) target;
			boolean couldAttak=(enemy != null && enemy != hero
					&&Dungeon.level.heroFOV[cell] &&!hero.isCharmedBy( enemy ));

			if (moveBeingUsed==ComboMove.SPURT){
				int range = 4;
				if (isFinish)range=count/2;
				if (hero.rooted){
					Camera.main.shake(1, 1f);
					return;
				}

				if (Dungeon.level.distance(hero.pos, cell) > range){
					GLog.w(Messages.get(Combo.class, "bad_target"));
					return;
				}

				Ballistica dash = new Ballistica(hero.pos, cell, Ballistica.PROJECTILE);

				if (!dash.collisionPos.equals(cell)
						|| Actor.findChar(cell) != null
						|| (Dungeon.level.solid[cell] && !Dungeon.level.passable[cell])){
					GLog.w(Messages.get(Combo.class, "bad_target"));
					return;
				}

				hero.busy();
				Sample.INSTANCE.play(Assets.Sounds.MISS);
				float distance = Math.max( 1f, Dungeon.level.trueDistance( hero.pos, cell ));
				hero.sprite.emitter().start(Speck.factory(Speck.JET), 0.01f, Math.round(1 +distance));
				hero.sprite.jump(hero.pos, cell, 2f*distance, 0.07f*distance, new Callback() {
					@Override
					public void call() {
						if (Dungeon.level.map[hero.pos] == Terrain.OPEN_DOOR) {
							Door.leave( hero.pos );
						}
						hero.pos = cell;
						Dungeon.level.occupyCell(hero);
						hero.spendAndNext(TICK);
					}
				});
				if (isFinish){
					Buff.affect(hero, Adrenaline.class,count/2);
					completeFinisher(0);
				}else {
					spurtUsed =true;
					consumeMove();
				}
			}else {
				if(couldAttak&&hero.canAttack(enemy)){
					hero.busy();
					hero.sprite.attack(cell, new Callback() {
						@Override
						public void call() {
							doAttack(enemy);
						}
					});
				}else {
					GLog.w(Messages.get(Combo.class, "bad_target"));
				}
			}

		}

		@Override
		public String prompt() {
			return Messages.get(Combo.class, "prompt");
		}
	};
}
	/*
	private void doVolley(final Char enemy){

		Hero hero = (Hero) target;
		ArrayList<MissileWeapon> missiles = hero.belongings.getAllItems(MissileWeapon.class);
		ArrayList<MissileWeapon> list = new ArrayList<>(missiles);
		for(MissileWeapon m :list){
			for (int i=1;i<m.quantity();i++){
				missiles.add(m);
			}
		}
		hero.busy();
		Random.shuffle(missiles);
		Buff.affect(hero, VolleyTracker.class, 0f);
		castMissile(missiles,hero,enemy);
		if (hero.hasTalent(Talent.LETHAL_DEFENSE) && hero.buff(BrokenSeal.WarriorShield.class) != null) {
			BrokenSeal.WarriorShield shield = hero.buff(BrokenSeal.WarriorShield.class);
			shield.recoverShield(Math.round(shield.maxShield() * hero.pointsInTalent(Talent.LETHAL_DEFENSE) / 3f));
		}
	}
	public static class VolleyTracker extends FlavourBuff{};
	Actor volleyActor = null;
	private void castMissile( ArrayList<MissileWeapon> missiles, Hero hero, Char enemy){
		MissileWeapon cur = missiles.remove(0);
		hero.sprite.zap(enemy.pos);
		hero.busy();
		float startTime = Game.timeTotal;
		((MissileSprite) hero.sprite.parent.recycle(MissileSprite.class)).
				reset(hero.sprite,
						enemy.sprite,
						cur,
						new Callback() {
							@Override
							public void call() {
								cur.throwSound();
								Item i = cur.detach(hero.belongings.backpack);
								boolean wasAlly = enemy.alignment == target.alignment;
								if (i != null) i.Throw(hero,enemy.pos);
								if (Game.timeTotal - startTime < 0.33f){
									hero.sprite.parent.add(new Delayer(0.33f - (Game.timeTotal - startTime)) {
										@Override
										protected void onComplete() {
											afterCast( missiles, hero, enemy,wasAlly);
										}
									});
								} else {
									afterCast(missiles, hero, enemy,wasAlly);
								}
							}
						});
	}
	private void afterCast(  ArrayList<MissileWeapon> missiles, Hero hero, Char enemy,boolean wasAlly){
		if (volleyActor != null){
			volleyActor.next();
			volleyActor = null;
		}
		count--;
		boolean enemyDie=!enemy.isAlive() || (!wasAlly && enemy.alignment == target.alignment);
		if (!missiles.isEmpty() &&!enemyDie&&hero.isAlive()&&count!=0) {
			Actor.add(new Actor() {
				{
					actPriority = VFX_PRIO-1;
				}

				@Override
				protected boolean act() {
					volleyActor = this;
					castMissile(missiles, hero, enemy);
					Actor.remove(this);
					return false;
				}
			});
			hero.next();
		} else {
			if (hero.buff(WildMagic.WildMagicTracker.class) != null) {
				hero.buff(WildMagic.WildMagicTracker.class).detach();
			}
			detach();
			ActionIndicator.clearAction(Combo.this);
			hero.spendAndNext(1f/ RingOfFuror.attackSpeedMultiplier(hero));
			Item.updateQuickslot();
		}
	}

	 */
