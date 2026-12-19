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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.challenge.SnakeBiteChallengeManager;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

class EnchantedItemSlot extends ItemSlot {

	private Image halo;
	private static final int EDGE_SIZE = 24;
	private static final int COLUMNS = 12;
	private static final float EDGE_SPEED = 8f;
	private static final RectF[] FRAMES = new RectF[4 * (EDGE_SIZE - 1)];

	EnchantedItemSlot() {
		super();
	}

	EnchantedItemSlot(Item item) {
		super(item);
	}

	@Override
	protected void createChildren() {
		halo = new Image() {
			private final int phase = (System.identityHashCode(this) & 0x7FFFFFFF) % FRAMES.length;
			private int lastFrame = -1;

			@Override
			public void draw() {
				float perimeter = 2 * (width() + height() - 2);
				if (perimeter <= 0) return;
				int index = ((int)(Game.timeTotal * EDGE_SPEED * FRAMES.length / perimeter) + phase) % FRAMES.length;
				if (index != lastFrame) {
					frame(FRAMES[index]);
					lastFrame = index;
				}
				alpha(sprite.alpha());
				super.draw();
			}
		};
		halo.visible = false;
		add(halo);

		super.createChildren();
	}

	@Override
	protected void layout() {
		super.layout();
		layoutHalo();
	}

	private void layoutHalo() {
		if (!halo.visible) return;
		int inset = UITheme.isDiceMage() ? 1 : 0;
		halo.scale.set(Math.max(0, width - 2 * inset) / EDGE_SIZE, Math.max(0, height - 2 * inset) / EDGE_SIZE);
		halo.x = x + inset;
		halo.y = y + inset;
		PixelScene.align(halo);
	}

	private static SmartTexture haloTexture() {
		if (TextureCache.contains(EnchantedItemSlot.class)) return TextureCache.get(EnchantedItemSlot.class);
		// 所有物品格共用一张逐帧纹理，走光只改变采样区域，不为每个光点创建对象。
		int side = EDGE_SIZE - 1;
		Pixmap pixels = new Pixmap(COLUMNS * EDGE_SIZE, (FRAMES.length + COLUMNS - 1) / COLUMNS * EDGE_SIZE, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int i = 0; i < FRAMES.length; i++) {
			int left = (i % COLUMNS) * EDGE_SIZE, top = (i / COLUMNS) * EDGE_SIZE;
			pixels.setColor(0x00000040);
			pixels.drawRectangle(left, top, EDGE_SIZE, EDGE_SIZE);
			// 保留物品本身的明暗变化，在下面垫一层同色的柔光。
			for (int y = 1; y < side; y++) {
				for (int x = 1; x < side; x++) {
					float distance = (float)Math.hypot(x - side / 2f, y - side / 2f);
					if (distance < 10) pixels.drawPixel(left + x, top + y, Math.round((10 - distance) * 11));
				}
			}
			for (int point = 0; point < 3; point++) {
				for (int tail = 0; tail < 4; tail++) {
					int pos = (i + point * 4 * side / 3 - tail + 4 * side) % (4 * side);
					int x = Math.min(side, Math.min(pos, 3 * side - pos));
					int y = Math.min(side, Math.min(pos - side, 4 * side - pos));
					int rgba = tail == 0 ? 0x777777FF : 0x10101000 | (224 - 48 * tail);
					pixels.drawPixel(left + Math.max(0, x), top + Math.max(0, y), rgba);
				}
			}
		}
		SmartTexture texture = new SmartTexture(pixels, SmartTexture.NEAREST, SmartTexture.CLAMP, false);
		for (int i = 0; i < FRAMES.length; i++) {
			FRAMES[i] = texture.uvRectBySize((i % COLUMNS) * EDGE_SIZE, (i / COLUMNS) * EDGE_SIZE, EDGE_SIZE, EDGE_SIZE);
		}
		TextureCache.put(EnchantedItemSlot.class, texture);
		return texture;
	}

	@Override
	public void item(Item item) {
		ItemSprite.Glowing glow = null;
		boolean enchanted = item instanceof Weapon && ((Weapon)item).enchantment != null
				|| item instanceof Armor && ((Armor)item).glyph != null;
		if (enchanted && !SnakeBiteChallengeManager.shouldReplaceItemSprite(item)) {
			glow = item.glowing();
		}
		halo.visible = glow != null;
		if (glow != null) {
			if (halo.texture == null) {
				halo.texture(haloTexture());
				halo.frame(FRAMES[0]);
			}
			halo.color(glow.color);
			halo.rm = 1 - halo.ra;
			halo.gm = 1 - halo.ga;
			halo.bm = 1 - halo.ba;
		}
		super.item(item);
		layoutHalo();
	}
}
