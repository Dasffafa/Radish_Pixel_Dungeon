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

package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitaeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WardenPrototype;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class RingOfDestruction extends Ring {
	{
		icon = ItemSpriteSheet.Icons.RING_DESTRUCTION;
	}

	// 灼烧按百分之一点、反伤按二十分之一点累计，避免反复取整吞掉低血量目标的伤害。
	private final Map<Integer, Integer> fractions = new HashMap<>();
	private int recoil;

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("recoil", recoil);
		int[] data = new int[fractions.size() * 2];
		int index = 0;
		for (Map.Entry<Integer, Integer> entry : fractions.entrySet()) {
			data[index++] = entry.getKey();
			data[index++] = entry.getValue();
		}
		bundle.put("burn_fractions", data);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		recoil = bundle.getInt("recoil");
		fractions.clear();
		if (bundle.contains("burn_fractions")) {
			int[] data = bundle.getIntArray("burn_fractions");
			for (int i = 0; i + 1 < data.length; i += 2) fractions.put(data[i], data[i+1]);
		}
	}

	@Override
	protected RingBuff buff() {
		return new Destruction();
	}

	private static int burnPercent(int bonus) {
		return bonus <= 0 ? 0 : Math.min(100, 2 + bonus);
	}

	@Override
	public String statsInfo() {
		return isIdentified() ? Messages.get(this, "stats", burnPercent(soloBuffedBonus()))
				: Messages.get(this, "typical_stats", burnPercent(1));
	}

	@Override
	public String upgradeStat1(int level) {
		return "5%";
	}

	@Override
	public String upgradeStat2(int level) {
		return burnPercent(cursed && cursedKnown ? 0 : level + 1) + "%";
	}

	public class Destruction extends RingBuff {
		private boolean cancelled;

		@Override
		public String icon() {
			return BuffIndicator.NONE;
		}

		public boolean cancelIfLethal(int damage, DamageInfo info) {
			long available = (long) target.HP + target.shielding();
			for (VitaeBuff vitae : target.buffs(VitaeBuff.class)) available += vitae.getVitae() + vitae.damageReduction(info);
			cancelled = damage >= available;
			return cancelled;
		}

		public boolean cancelled() {
			return cancelled;
		}

		private boolean eligible(Mob mob) {
			return mob != target && mob.alignment == Char.Alignment.ENEMY
					&& mob.pos >= 0 && mob.pos < target.fieldOfView.length && target.fieldOfView[mob.pos]
					&& !(mob instanceof WardenPrototype && ((WardenPrototype) mob).isInactive())
					&& mob.HP > 0 && mob.isAlive() && !mob.isInvulnerable(getClass())
					&& !mob.isImmune(getClass()) && !mob.isImmuneTo(DamageType.MAGICAL);
		}

		@Override
		public boolean act() {
			spend(TICK);
			// 读档先激活杂物栏，不能按激活先后决定哪枚戒指保管小数。
			if (target != Dungeon.hero || target.fieldOfView == null) return true;
			Ring main = Dungeon.hero.belongings.ring();
			if (main instanceof RingOfDestruction ? main.buff != this : target.buff(Destruction.class) != this) return true;
			int percent = burnPercent(Ring.getBuffedBonus(target, Destruction.class));
			if (percent == 0) return true;

			Map<Mob, Integer> hits = new LinkedHashMap<>();
			Map<Integer, Integer> next = new HashMap<>();
			long total = recoil;
			for (Mob mob : Dungeon.level.mobs) {
				Integer remainder = fractions.get(mob.id());
				if (!eligible(mob)) {
					if (remainder != null) next.put(mob.id(), remainder);
					continue;
				}
				long amount = (long) mob.HP * percent + (remainder == null ? 0 : remainder);
				if (amount % 100 != 0) next.put(mob.id(), (int)(amount % 100));
				int damage = (int)(amount / 100);
				if (damage > 0) {
					hits.put(mob, damage);
					total += damage;
				}
			}

			// 先让反伤走正常减伤和护盾判断。致死时连本轮的零头也不提交。
			cancelled = false;
			if (total >= 20) target.damage(DamageInfo.magical((int)Math.min(Integer.MAX_VALUE, total / 20), this));
			if (cancelled) return true;
			recoil = (int)(total % 20);
			fractions.clear();
			fractions.putAll(next);
			for (Map.Entry<Mob, Integer> hit : hits.entrySet()) {
				Mob mob = hit.getKey();
				if (mob.isAlive()) mob.damage(DamageInfo.magical(hit.getValue(), this).addCause(target));
			}
			return true;
		}
	}
}
