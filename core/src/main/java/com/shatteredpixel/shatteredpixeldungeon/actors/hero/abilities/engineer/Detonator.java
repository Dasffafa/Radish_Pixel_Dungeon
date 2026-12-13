/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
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

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.Splash;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClassArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Noisemaker;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class Detonator extends ArmorAbility {

	{
		baseChargeUse = 100;
	}

	@Override
	public String targetingPrompt() {
		return getDetonator() == null ? Messages.get(this, "prompt") : null;
	}

	@Override
	public float chargeUse(Hero hero) {
		return getDetonator() == null ? super.chargeUse(hero) : 0;
	}

	@Override
	public String icon() {
		return HeroIcon.DETONATOR;
	}

	@Override
	protected void activate(ClassArmor armor, Hero hero, Integer target) {
		if (target == null || !Dungeon.level.insideMap(target)) return;
		DetonationMob device = getDetonator();
		if (device != null) {
			if (device.explosionProcess < 0) {
				device.trigger();
				hero.spendAndNext(0f);
			} else {
				GLog.w(Messages.get(this, "active"));
			}
			return;
		}
		if (Dungeon.level.distance(hero.pos, target) > 1) {
			GLog.w(Messages.get(this, "too_far"));
			return;
		}
		if (!Dungeon.level.heroFOV[target] || !Dungeon.level.passable[target] || Actor.findChar(target) != null) {
			GLog.w(Messages.get(this, "invalid_pos"));
			return;
		}
		float cost = super.chargeUse(hero);
		if (armor.charge < cost) {
			GLog.w(Messages.get(ClassArmor.class, "low_charge"));
			return;
		}
		armor.charge -= cost;
		device = new DetonationMob();
		device.paidCharge = cost;
		device.pos = target;
		GameScene.add(device);
		Dungeon.level.occupyCell(device);
		hero.busy();
		hero.spend(Actor.TICK);
		hero.sprite.operate(target);
		Item.updateQuickslot();
		Sample.INSTANCE.play(Assets.Sounds.BEACON);
	}

	private static DetonationMob getDetonator() {
		if (Dungeon.level == null) return null;
		for (Mob m : Dungeon.level.mobs.toArray(new Mob[0]))
			if (m instanceof DetonationMob) return (DetonationMob) m;
		return null;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.ALCHEMY_CRAFT, Talent.DECOY, Talent.STACKED_CHARGE, Talent.HEROIC_ENERGY};
	}

	public static class DetonationMob extends Mob {

		{
			spriteClass = DetonatorSprite.class;

			alignment = Alignment.ALLY;
			HP = HT = 1;
			properties.add(Property.INORGANIC);
			properties.add(Property.IMMOVABLE);
			properties.add(Property.STATIC);

			defenseSkill = 0;
			actPriority = HERO_PRIO + 1;
			state = WANDERING;
		}
		int explosionProcess = -1;
		private float paidCharge;

		private int delay;
		private int alertIn;
		private ArrayList<Integer> repeats = new ArrayList<>();

		@Override
		public boolean interact(Char ch) {
			if (ch != Dungeon.hero) return true;
			if (explosionProcess >= 0) {
				GLog.w(Messages.get(Detonator.class, "active"));
				return true;
			}
			ClassArmor armor = Dungeon.hero.belongings.getItem(ClassArmor.class);
			if (armor != null) {
				// 最早的存档没有实付字段，当时装置的基础费用为 65。
				float cost = paidCharge > 0 ? paidCharge : 65 * (float) Math.pow(0.8804, Dungeon.hero.pointsInTalent(Talent.HEROIC_ENERGY));
				armor.charge = Math.min(100, armor.charge + cost / 2);
			}
			die(Detonator.class);
			Item.updateQuickslot();
			GLog.h(Messages.get(Detonator.class, "demolish"));
			return true;
		}

		@Override
		protected boolean act() {
			if (explosionProcess < 0) {
				diactivate();
			} else if (delay > 0 && --delay > 0) {
				if (--alertIn == 0) {
					alert(pos);
					alertIn = 3;
				}
				spendConstant(TICK);
			} else {
				processExplode();
			}
			return true;
		}

		@Override
		protected boolean getCloser(int target) {
			return false;
		}

		@Override
		protected boolean getFurther(int target) {
			return false;
		}

		@Override
		public void damage(DamageInfo info) {
			trigger();
		}

		private void trigger() {
			if (explosionProcess >= 0) return;
			explosionProcess = 0;
			timeToNow();
			int rank = Dungeon.hero.pointsInTalent(Talent.DECOY);
			if (rank > 0) {
				delay = 1 + 2 * rank;
				alertIn = 3;
				alert(pos);
				spendConstant(TICK);
			}
			if (sprite instanceof DetonatorSprite) ((DetonatorSprite) sprite).ignite();
		}

		private void alert(int cell) {
			for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
				if (mob.alignment == Alignment.ENEMY) mob.beckon(cell);
			}
			CellEmitter.center(cell).start(Speck.factory(Speck.SCREAM), 0.3f, 3);
			Sample.INSTANCE.play(Assets.Sounds.ALERT);
		}

		@Override
		public boolean add(Buff buff) {
			return false;
		}

		@Override
		public String description() {
			String status;
			if (explosionProcess < 0) status = Messages.get(this, "stats_desc_stable");
			else if (delay > 0) status = Messages.get(this, "stats_desc_countdown", delay);
			else status = Messages.get(this, "stats_desc_explode", explosionProcess);
			return super.description() + "\n\n" + status;
		}

		private void processExplode() {
			// 本轮新产生的重复点只能进入下一回合，不能在遍历中再次触发。
			ArrayList<Integer> pending = repeats;
			repeats = new ArrayList<>();
			switch (explosionProcess) {
				case 0:
					explode(pos);
					GLog.w(Messages.get(this, "explode"));
					break;
				case 1:
				case 3:
					for (int offset : PathFinder.NEIGHBOURS4) {
						explode(pos + (explosionProcess == 1 ? 1 : 2) * offset);
					}
					break;
				case 2:
				case 4:
					for (int i = 0; i < PathFinder.CIRCLE4.length; i++) {
						int offset = PathFinder.CIRCLE4[i] + PathFinder.CIRCLE4[(i + 1) % 4];
						explode(pos + (explosionProcess == 2 ? 1 : 2) * offset);
					}
					break;
			}
			if (explosionProcess < 5) explosionProcess++;
			for (int cell : pending) explode(cell);
			if (explosionProcess >= 5 && repeats.isEmpty()) die(this);
			else spendConstant(TICK);
		}

		private void explode(int cell) {
			if (!Dungeon.level.insideMap(cell) || Dungeon.level.distance(pos, cell) > 2) return;
			int stacked = Dungeon.hero.pointsInTalent(Talent.STACKED_CHARGE);
			if (stacked > 0 && Random.Int(20) < stacked) repeats.add(cell);
			int alchemy = Dungeon.hero.pointsInTalent(Talent.ALCHEMY_CRAFT);
			Bomb bomb;
			if (alchemy > 0 && Random.Int(40) < alchemy) {
				bomb = Reflection.newInstance(Random.element(Bomb.EnhanceBomb.validIngredients.values()));
				if (bomb instanceof Noisemaker) alert(cell);
				// 部分炼金效果本身不含普通爆炸，另行结算一次基础爆炸。
				if (!bomb.explodesDestructively()) new Bomb().explode(cell);
			} else {
				bomb = new Bomb();
			}
			bomb.explode(cell);
		}

		@Override
		public CharSprite sprite() {// changes the icon in the mob info window
			DetonatorSprite sprite = (DetonatorSprite) super.sprite();

			if (explosionProcess >= 0) sprite.ignite();
			else                       sprite.idle();

			return sprite;
		}

		private static final String PROCESS = "process";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(PROCESS, explosionProcess);
			bundle.put("paid_charge", paidCharge);
			bundle.put("delay", delay);
			bundle.put("alert_in", alertIn);
			int[] points = new int[repeats.size()];
			for (int i = 0; i < points.length; i++) points[i] = repeats.get(i);
			bundle.put("repeats", points);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			explosionProcess = bundle.getInt(PROCESS);
			paidCharge = bundle.getFloat("paid_charge");
			delay = bundle.getInt("delay");
			alertIn = bundle.getInt("alert_in");
			repeats.clear();
			if (bundle.contains("repeats")) {
				for (int cell : bundle.getIntArray("repeats")) repeats.add(cell);
			}
		}
	}

	public static class DetonatorSprite extends MobSprite {

		private final Animation ignite;
		//private Emitter spark;

		public DetonatorSprite() {
			super();

			texture( Assets.Sprites.DETONATOR );

			TextureFilm film = new TextureFilm( texture, 5, 15 );

			idle = new Animation( 1, true );
			idle.frames( film, 0);

			ignite = new Animation( 1, true );
			ignite.frames( film, 1);

			run = idle.clone();

			die = new Animation( 1, false );
			die.frames( film, 2 );

			attack = new Animation( 1, false );
			attack.frames( film, 0 );

			idle();
			resetColor();
		}

		public void ignite(){
			play(ignite);
		}

		//no emotions for detonator
		public void showAlert(int color) {}
		public void showLost() {}
		public void showSleep() {}

		public void linkVisuals(Char ch) {
			super.linkVisuals(ch);
			if (((DetonationMob)ch).explosionProcess >= 0) {
				ignite();
			} else play(idle);

		}

		@Override
		public void move(int from, int to) {
			linkVisuals(ch);
			super.move(from, to);
			linkVisuals(ch);
		}

		@Override
		public void die() {
			Splash.at( center(), blood(), 10 );
			super.die();
		}
	}
}
