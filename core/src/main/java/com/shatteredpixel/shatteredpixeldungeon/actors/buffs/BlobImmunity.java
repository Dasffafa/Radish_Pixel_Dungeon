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

import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ConfusionGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DragonBreath;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Electricity;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Regrowth;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SmokeScreen;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StormCloud;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Web;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.VaultFlameTraps;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.MagicalFireRoom;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class BlobImmunity extends FlavourBuff {

	private static final List<Class<? extends Blob>> AREA_IMMUNITIES = Arrays.asList(
			Blizzard.class, ConfusionGas.class, CorrosiveGas.class, DragonBreath.class,
			DragonBreath.FireWater.class, Freezing.class, ParalyticGas.class, Regrowth.class,
			SmokeScreen.class, StenchGas.class, Web.class, VaultFlameTraps.class);

	// 部分环境按伤害类型提供免疫。净化地面时仍要逐一找到对应的环境，不能给继承免疫的生物额外抗性。
	private static final List<Class<? extends Blob>> PURIFIABLE = new ArrayList<>(AREA_IMMUNITIES);
	static {
		Collections.addAll(PURIFIABLE, Electricity.class, Fire.class, MagicalFireRoom.EternalFire.class,
				Inferno.class, StormCloud.class, ToxicGas.class, Tengu.FireAbility.FireBlob.class);
	}

	public static ArrayList<Blob> purifiableBlobs(Level level) {
		ArrayList<Blob> result = new ArrayList<>();
		for (Class<? extends Blob> type : PURIFIABLE) {
			Blob blob = level.blobs.get(type);
			if (blob != null && (blob.volume > 0 || blob.isEvolving())) {
				result.add(blob);
			}
		}
		return result;
	}

	{
		type = buffType.POSITIVE;
		immunities.addAll(AREA_IMMUNITIES);
		typeImmunities.add(DamageType.CORROSIVE);
		typeImmunities.add(DamageType.FIRE);
		typeImmunities.add(DamageType.LIGHTNING);
		typeImmunities.add(DamageType.TOXIC);
	}
	
	public static final float DURATION	= 20f;
	
	@Override
	public String icon() {
		return BuffIndicator.IMMUNITY;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}
}
