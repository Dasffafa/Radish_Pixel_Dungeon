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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 禁疗 Buff - 阻止任何形式的生命恢复
 * 时长4回合，可叠加
 */
public class HealingBlocked extends FlavourBuff {

	{
		type = buffType.NEGATIVE;
	}

	public static final float DURATION = 4f;

	@Override
	public String icon() {
		return BuffIndicator.HEALING_BLOCKED;
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", dispTurns());
	}

	/**
	 * 检查目标是否被禁疗
	 */
	public static boolean isBlocked(Char target) {
		return target.buff(HealingBlocked.class) != null;
	}

	/** 仅用于拒绝主动选择的即时治疗。自动回复静默跳过，带其他效果的行动照常结算。 */
	public static boolean preventsUse(Char target) {
		if (!isBlocked(target)) return false;
		GLog.w(Messages.get(HealingBlocked.class, "cannot_heal"));
		return true;
	}

	public static void block(Char target, float duration) {
		// affect 会累加时长，每次追加都应计算抗性和酊剂的减时。
		Buff.affect(target, HealingBlocked.class, duration);
	}
}
