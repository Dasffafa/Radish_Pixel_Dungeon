/*
 * Radish Pixel Dungeon
 * Copyright (C) 2026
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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class ThrowingChain extends Item {

	{
		image = ItemSpriteSheet.THROWING_CHAIN;
		stackable = false;
	}

	public ArrayList<MissileWeapon> missiles = new ArrayList<>();

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	public boolean isEmpty() {
		return missiles.isEmpty();
	}

	@Override
	public String info() {
		StringBuilder sb = new StringBuilder( super.info() );
		if (!missiles.isEmpty()) {
			sb.append( "\n\n" );
			for (MissileWeapon m : missiles) {
				sb.append( "\n• " ).append( m.title() );
			}
		}
		return sb.toString();
	}

	@Override
	protected void onThrow( int cell ) {
		if (missiles.isEmpty()) return;
		if (curUser == null) {
			super.onThrow(cell);
			return;
		}
		// 先解开链子再逐件处理落点。各武器自行判断命中和耐久，不重复投掷或扣费。
		ArrayList<MissileWeapon> contents = new ArrayList<>(missiles);
		missiles.clear();
		for (MissileWeapon m : contents) {
			if (m != null) m.onThrow(cell);
		}
	}

	@Override
	public int value() {
		int v = 0;
		for (MissileWeapon m : missiles) {
			v += m.value();
		}
		return v;
	}

	private static final String CONTENTS = "contents";
	// 新格式：直接存 Item 列表（等级也会跟随 Bundle）；旧档的 "类名:等级" 字符串仍可读。
	private static final String CONTENTS_V2 = "contents_v2";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		ArrayList<Bundlable> list = new ArrayList<>();
		for (MissileWeapon m : missiles) {
			if (m != null) list.add( m );
		}
		bundle.put( CONTENTS_V2, list );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		missiles.clear();
		for (Bundlable b : bundle.getCollection( CONTENTS_V2 )) {
			if (b instanceof MissileWeapon) missiles.add( (MissileWeapon)b );
		}
		if (missiles.isEmpty() && bundle.contains( CONTENTS )) {
			String raw = bundle.getString( CONTENTS );
			if (raw == null || raw.isEmpty()) return;
			for (String entry : raw.split( "\\|" )) {
				try {
					String[] parts = entry.split( ":" );
					MissileWeapon m = (MissileWeapon) Class.forName( parts[0] ).newInstance();
					if (parts.length > 1) {
						m.level( Integer.parseInt( parts[1] ) );
					}
					m.identify();
					missiles.add( m );
				} catch (Exception e) {
					// 旧存档里可能出现已删除的武器类型，直接忽略
				}
			}
		}
	}

	public void add( MissileWeapon m ) {
		if (m != null && missiles.size() < 3) {
			// 离开原叠后，命中只扣这一件的耐久。
			m.parent = null;
			m.quantity( 1 );
			missiles.add( m );
		}
	}
}
