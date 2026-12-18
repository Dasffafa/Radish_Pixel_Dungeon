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

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;

public class ShieldHalo extends Image {

	public interface Source {
		default void updateShieldHalo(Char target, boolean on) {
			if (on) {
				target.sprite.add(CharSprite.State.SHIELDED);
			} else {
				// detach 已先移除当前状态。多种护盾共用一个光环，最后一个来源消失时才能熄灭。
				for (Buff buff : target.buffs()) {
					if (buff instanceof Source) return;
				}
				target.sprite.remove(CharSprite.State.SHIELDED);
			}
		}
	}

	private final CharSprite target;
	private final float size;
	private float phase = 1;

	public ShieldHalo(CharSprite sprite) {
		super(bubble());
		target = sprite;
		size = (float) Math.ceil(Math.hypot(sprite.width(), sprite.height())) + 2;
		resetBubble();
	}

	private static synchronized SmartTexture bubble() {
		if (TextureCache.contains(ShieldHalo.class)) return TextureCache.get(ShieldHalo.class);

		// 共用一张像素圆罩，中心留透，亮边和弧光不依赖场景粒子层。
		Pixmap pixels = new Pixmap(24, 24, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int y = 0; y < 24; y++) {
			for (int x = 0; x < 24; x++) {
				float dx = x - 11.5f, dy = y - 11.5f;
				float r2 = dx * dx + dy * dy;
				if (r2 > 144) continue;
				int color;
				if (r2 > 121) {
					color = dx + dy < -10 ? 0xD7FBFFFF : 0x70CFFFC0;
				} else if (r2 > 100) {
					color = 0x4FA9FF66;
				} else if (r2 > 78 && dx < -3 && dy < -3) {
					color = 0xCEFFFFBD;
				} else {
					color = r2 > 64 ? 0x56C4FF30 : 0x54BDFF10;
				}
				pixels.drawPixel(x, y, color);
			}
		}
		SmartTexture texture = new SmartTexture(pixels);
		TextureCache.put(ShieldHalo.class, texture);
		return texture;
	}

	// 角色可能在行动线程补盾，检查和恢复不能跨过渲染线程的淡出回收。
	public synchronized boolean tryRefresh() {
		if (!alive || parent == null) return false;
		resetBubble();
		return true;
	}

	private void resetBubble() {
		phase = 1;
		scale.set(size / width);
		alpha(1);
		follow();
	}

	private void follow() {
		visible = target.visible && target.alive;
		x = target.x + (target.width() - width()) / 2;
		y = target.y + (target.height() - height()) / 2;
	}

	@Override
	public synchronized void update() {
		super.update();
		if (phase < 1) {
			phase -= Game.elapsed * 4;
			if (phase <= 0) {
				killAndErase();
				destroy();
				return;
			}
			scale.set(size / width * (1 + 0.25f * (1 - phase)));
			alpha(phase);
		}
		follow();
	}

	public synchronized void putOut() {
		if (phase == 1) phase = 0.999f;
	}
}
