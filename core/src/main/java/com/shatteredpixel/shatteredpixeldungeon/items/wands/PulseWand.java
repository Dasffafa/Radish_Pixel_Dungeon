/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * Radish Pixel Dungeon
 * Copyright (C) 2026 TheCatist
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
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PulseInfection;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerPassive;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.engineer.EngineerRules;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.RangeMap;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.TrapHack;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

/**
 * 脉冲法杖：工程师的初始法杖。
 *
 * 放在 items.wands 包里是因为它要改充能器的充能因数，那个字段只在包内可见。
 */
public class PulseWand extends Wand {

	{
		image = ItemSpriteSheet.PULSE;
		collisionProperties = Ballistica.STOP_TARGET | Ballistica.STOP_SOLID;

		unique = true;
		bones = false;
	}

	private static final ZapCost HACK = new ZapCost(0.3f, 0.5f);

	@Override
	protected boolean canUsePartialCharge() {
		return !cursed && partialCharge + CHARGE_EPSILON >= HACK.charge;
	}

	@Override
	protected int displayedTenths() {
		if (!curChargeKnown || curCharges >= maxCharges) return 0;
		return Math.min(9, (int) ((partialCharge + CHARGE_EPSILON) * 10));
	}

	@Override
	public String status() {
		String normal = super.status();
		int tenths = displayedTenths();
		return normal != null && tenths > 0 ? curCharges + "." + tenths + "/" + maxCharges : normal;
	}

	// 蛛网阻挡弹道，但不保护落点上的敌人。墙和关门等真正的实体地形仍然阻挡脉冲。
	private Char pulseEnemy(int cell) {
		if (Dungeon.level.solid[cell] && (Blob.volumeAt(cell, Web.class) == 0
				|| (Terrain.flags[Dungeon.level.map[cell]] & Terrain.SOLID) != 0)) return null;
		Char target = Actor.findChar(cell);
		return target != null && target.alignment == Char.Alignment.ENEMY ? target : null;
	}

	private int[] pulseCells(Hero hero, int cell) {
		return hero.hasSubClass(HeroSubClasses.HACKER)
				? RangeMap.centeredRect(cell, 1, 1) : new int[]{cell};
	}

	@Override
	protected ZapCost reducedZapCost(Hero owner, int cell) {
		boolean hack = false;
		for (int hit : pulseCells(owner, cell)) {
			if (!Dungeon.level.insideMap(hit)) continue;
			if (pulseEnemy(hit) != null) return null;
			if (Dungeon.level.solid[hit]) continue;
			Trap trap = Dungeon.level.traps.get(hit);
			if (trap == null || trap instanceof Trap.Vent) continue;
			if (!trap.active && owner.hasTalent(Talent.ELECTRONIC_REPAIR)) return null;
			// 不足一发时不能靠试点空地探测隐藏的陷阱。
			if (trap.active && !TrapHack.isHacked(trap) && (trap.visible || curCharges > 0)) hack = true;
		}
		return hack ? HACK : null;
	}

	@Override
	public String statsDesc() {
		boolean hacker = Dungeon.hero != null && Dungeon.hero.hasSubClass(HeroSubClasses.HACKER);
		String duration = Messages.decimalFormat("#.##", EngineerRules.pulseDuration(Dungeon.hero, level()));
		return Messages.get(this, hacker ? "bolt" : "arc") + "\n\n" + Messages.get(this, "stats_desc", duration);
	}

	@Override
	public int targetingPos(Hero user, int dst) {
		return new Ballistica(user.pos, dst, collisionProperties(dst)).collisionPos;
	}

	@Override
	public void fx(Ballistica bolt, Callback callback) {
		if (curUser.hasSubClass(HeroSubClasses.HACKER)) {
			super.fx(bolt, callback);
		} else {
			curUser.sprite.parent.addToFront(new Lightning(curUser.sprite.center(), bolt.collisionPos, null));
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
			callback.call();
		}
	}

	@Override
	public void onZap(Ballistica attack) {
		Hero hero = curUser;
		int cell = attack.collisionPos;
		boolean hacker = hero.hasSubClass(HeroSubClasses.HACKER);
		int[] cells = pulseCells(hero, cell);
		int rank = hero.pointsInTalent(Talent.ELECTRIC_CHARGE);
		PulseInfection.Burst burst = null;
		if (rank > 0 && cells.length > 1) {
			burst = new PulseInfection.Burst();
			for (int hit : cells) {
				if (Dungeon.level.insideMap(hit)) burst.capture(pulseEnemy(hit));
			}
		}
		Trap repair = null;
		for (int hit : cells) {
			if (!Dungeon.level.insideMap(hit)) continue;
			Char enemy = pulseEnemy(hit);
			if (Dungeon.level.solid[hit] && enemy == null) continue;
			if (hacker && Dungeon.level.heroFOV[hit]) {
				CellEmitter.center(hit).burst(SparkParticle.FACTORY, 3);
			}
			if (enemy != null) {
				EngineerRules.applyPulse(hero, enemy, level());
				partialCharge += 0.05f * hero.pointsInTalent(Talent.BACKFIRE);
			}
			if (Dungeon.level.solid[hit]) continue;
			Trap trap = Dungeon.level.traps.get(hit);
			if (trap == null || trap instanceof Trap.Vent) continue;
			if (trap.active) TrapHack.hack(trap);
			else if (hit == cell || repair == null) repair = trap;
		}
		if (burst != null) burst.resolve(rank);
		if (repair != null && !isTwinCast()) TrapHack.offerRepair(hero, repair);
		int shielding = 4 * hero.pointsInTalent(Talent.PULSE_ENERGY);
		if (shielding > 0) Buff.affect(hero, Barrier.class).setShield(shielding);
	}

	@Override
	public int initialCharges() {
		return 1;
	}

	@Override
	public int level() {
		return Dungeon.hero == null ? 0 : Dungeon.hero.lvl / 5;
	}

	@Override
	protected int currentMorelloBonus() {
		return 0;
	}

	@Override
	public void updateLevel() {
		updateCapacity(Dungeon.hero);
	}

	private void updateCapacity(Hero owner) {
		maxCharges = owner != null && owner.pointsInTalent(Talent.WAND_ENGINEERING) >= 3 ? 2 : 1;
		curCharges = Math.min( curCharges, maxCharges );
	}

	@Override
	public void charge( Char owner ) {
		// 读档时背包先于 Dungeon.hero 恢复，必须从实际持有者取天赋。
		if (owner instanceof Hero) updateCapacity((Hero) owner);
		super.charge( owner );
		charger.setScaleFactor( 0.75f );
	}

	@Override
	public void charge( Char owner, float scale ) {
		charge( owner );
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
	}

	/** 点天赋时调用（Talent.onTalentUpgraded）：「杖构工学」+3 把充能上限提到 2。 */
	public static void onTalentUpgraded( Hero hero, Talent talent ) {
		if (talent == Talent.WAND_ENGINEERING) {
			PulseWand wand = hero.belongings.getItem( PulseWand.class );
			if (wand != null) {
				int previous = wand.maxCharges;
				wand.updateCapacity(hero);
				if (previous != wand.maxCharges) updateQuickslot();
			}
		}
	}

	/** 工程师身上没有脉冲法杖、也没发过时补发一根（旧存档）。由常驻状态每回合调用，要足够便宜。 */
	public static void ensureGranted( Hero hero ) {
		EngineerPassive passive = hero.buff( EngineerPassive.class );
		if (passive == null || passive.pulseWandGranted) return;
		if (hero.belongings.getItem( PulseWand.class ) == null) {
			PulseWand wand = new PulseWand();
			wand.identify();
			if (!wand.collect()) return;
		}
		passive.pulseWandGranted = true;
		Buff.detach( hero, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Pulse.class );
	}
}
