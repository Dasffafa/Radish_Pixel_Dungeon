/*
 * Radish Pixel Dungeon
 *
 * 典狱长战中破解原型机，获胜后接管敌方机械。
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AllyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.MD100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfSirensSong.Enthralled;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class SimpleController extends Item {

	public static final String AC_CONTROL = "CONTROL";
	private static final int COOLDOWN = 500;

	{
		image = ItemSpriteSheet.CONTROLLER;
		stackable = false;
		unique = true;
		defaultAction = AC_CONTROL;
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		actions.add( AC_CONTROL );
		return actions;
	}

	@Override
	public String desc() {
		if (Statistics.controllerReadyAt < 0) return super.desc();
		String text = Messages.get(this, "desc_machine", COOLDOWN);
		int left = cooldown();
		return left > 0 ? text + "\n\n" + Messages.get(this, "cooling", left) : text;
	}

	private int cooldown() {
		return Math.max(0, (int) Math.ceil(Statistics.controllerReadyAt - (Statistics.duration + Actor.now())));
	}

	private boolean cooling() {
		int left = cooldown();
		if (left == 0) return false;
		GLog.w(Messages.get(this, "cooling", left));
		return true;
	}

	@Override
	public void execute( Hero hero, String action ) {
		usesTargeting = false;
		if (!executeItemAction(hero, action) || !AC_CONTROL.equals(action)
				|| !hero.belongings.contains(this) || cooling()) return;
		usesTargeting = true;
		GameScene.selectCell( listener );
	}

	private void controlMachine(Hero hero, Char ch) {
		if (cooling()) return;
		// MD-100 是后加的巡逻机械，它的扫射仍不分敌我。
		if (!(ch instanceof Mob) || ch.alignment != Char.Alignment.ENEMY || !ch.isActive() || ch.invisible > 0
				|| !Dungeon.level.heroFOV[ch.pos] || !(EngineerRules.isMechanical(ch) || ch instanceof MD100)
				|| Char.hasProp(ch, Char.Property.BOSS) || Char.hasProp(ch, Char.Property.BOSS_MINION)
				|| ch.isImmune(Enthralled.class) || ch.isInvulnerable(getClass())) {
			GLog.w(Messages.get(this, "no_machine"));
			return;
		}
		if (Dungeon.level.distance(hero.pos, ch.pos) > 3) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		Mob machine = (Mob) ch;
		AllyBuff.affectAndLoot(machine, hero, Enthralled.class);
		if (machine.buff(Enthralled.class) == null) {
			GLog.w(Messages.get(this, "no_machine"));
			return;
		}
		machine.clearEnemy();
		Statistics.controllerReadyAt = Statistics.duration + Actor.now() + COOLDOWN;
		hero.sprite.operate(hero.pos);
		hero.spendAndNextConstant(Actor.TICK);
	}

	private final CellSelector.Listener listener = new CellSelector.Listener() {
		@Override
		public void onSelect( Integer cell ) {
			if (cell == null || curUser != Dungeon.hero || !curUser.isAlive()
					|| !curUser.belongings.contains(SimpleController.this)) {
				return;
			}
			Char ch = Actor.findChar( cell );
			if (Statistics.controllerReadyAt >= 0) {
				controlMachine(curUser, ch);
				return;
			}
			if ( !(ch instanceof WardenPrototype) ) {
				GLog.w( Messages.get( SimpleController.class, "no_target" ) );
				return;
			}
			WardenPrototype p = (WardenPrototype) ch;
			if ( !p.isInactive() ) {
				GLog.w( Messages.get( SimpleController.class, "already_active" ) );
				return;
			}
			if (Dungeon.level.distance( curUser.pos, p.pos ) > 3) {
				GLog.w( Messages.get( SimpleController.class, "too_far" ) );
				return;
			}
			p.beginHeroActivation();
			GLog.i( Messages.get( SimpleController.class, "hacking_lock" ) );
			// 操作终端本身就占用这些回合，不能被净化提前解除。
			curUser.spendAndNextConstant(p.playerActivationTurns());
		}

		@Override
		public String prompt() {
			return Messages.get(SimpleController.class, Statistics.controllerReadyAt < 0 ? "prompt" : "prompt_machine");
		}
	};
}
