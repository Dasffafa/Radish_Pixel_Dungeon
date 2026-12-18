package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnchantmentEffect.Shape;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;

class EnchantmentTrail extends Image {

	private static final int WIDTH = 128;
	private static final int HEIGHT = 32;
	private static final float LENGTH = 56f;

	private static float soft(float distance, float width) {
		float p = Math.max(0, 1 - Math.abs(distance) / width);
		return p*p*(3 - 2*p);
	}

	private static float spark(float x, float y) {
		return soft(x, 0.62f)*soft(y, 2f) + soft(x, 1.8f)*soft(y, 0.55f);
	}

	// 每种形状缓存一张灰度光带，透明度决定外晕，灰度决定从附魔原色到白芯的过渡。
	private static SmartTexture ribbon(Shape shape) {
		if (TextureCache.contains(shape)) return TextureCache.get(shape);
		Pixmap pixels = new Pixmap(WIDTH, HEIGHT, Pixmap.Format.RGBA8888);
		pixels.setBlending(Pixmap.Blending.None);
		for (int i = 0; i < WIDTH; i++) {
			float u = (i + 0.5f) / WIDTH;
			float wave = (float)Math.sin(12*u);
			float axis = 0, strand = 0;
			float radius = 0.42f + 0.58f*u;
			float brightness = 1;
			switch (shape) {
				case EMBER:
					axis = (wave - 1.5f)*(1-u);
					strand = -2.8f*(1-u);
					break;
				case ICE:
					brightness = 0.72f + 0.28f*(float)Math.cos(42*u);
					strand = 1.9f*(1-u);
					break;
				case BOLT:
					axis = (Math.abs((u*18)%2 - 1)*2 - 1)*(1-u);
					strand = -2*axis;
					break;
				case LEAF:
					axis = wave*(1-u);
					strand = -2.6f*axis;
					break;
				case DROP:
					axis = (1 + wave*0.5f)*(1-u);
					radius += 0.24f*(float)Math.sin(19*u);
					break;
				case SHADE:
					strand = 2.6f*(1-u);
					brightness = 0.65f;
					break;
				case STAR:
					strand = (float)Math.sin(19*u)*(1-u)*2.4f;
					brightness = 0.85f + 0.15f*(float)Math.cos(38*u);
					break;
				case FORCE:
					strand = -1.6f;
					break;
			}
			float fade = Math.min(1, (1-u)*14) * (float)Math.sqrt(u);
			float r = (u - 0.38f) * LENGTH;
			float s = (u - 0.74f) * LENGTH;
			for (int j = 0; j < HEIGHT; j++) {
				float d = (j + 0.5f - HEIGHT/2f) * (12f/HEIGHT) - axis;
				float line = soft(d, 1.85f*radius);
				float core = soft(d, 0.9f*radius);
				float mist = soft(d, 5*radius);
				float edge = soft(d-strand, 0.8f*radius);
				if (shape == Shape.SHADE || shape == Shape.FORCE) edge += soft(d+strand, 0.8f*radius);
				float glint = spark(r, d+2) + 0.85f*spark(s, d-2.2f);
				int gray = Math.round(255 * Math.min(1, brightness * (core + 0.2f*edge) + glint));
				int opacity = Math.round(255 * fade * Math.min(1, line*0.72f + mist*0.48f + edge*0.4f + glint));
				pixels.drawPixel(i, j, gray*0x01010100 | opacity);
			}
		}
		SmartTexture result = new SmartTexture(pixels, SmartTexture.LINEAR, SmartTexture.CLAMP, false);
		TextureCache.put(shape, result);
		return result;
	}

	void render(Shape shape, int color, float fromX, float fromY, float x, float y, float alpha, float fade) {
		float dx = x - fromX, dy = y - fromY;
		float length = (float)Math.sqrt(dx*dx + dy*dy);
		if (length < 4 || alpha <= 0 || fade >= 1 || !EnchantmentEffect.visible(x, y)) return;
		dx /= length;
		dy /= length;
		x -= dx*3;
		y -= dy*3;
		float span = Math.min(length - 3, LENGTH) * (1 - 0.65f*fade);
		// 穿墙投射物可能越过一段黑雾，光带不能把两侧的可见格连起来。
		for (int i = 0; i < span; i++) {
			if (!EnchantmentEffect.visible(x - dx*i, y - dy*i)) {
				span = i;
				break;
			}
		}
		if (span < 1) return;
		SmartTexture tex = ribbon(shape);
		if (texture != tex) {
			texture(tex);
			origin.set(0, height/2);
		}
		angle = (float)Math.toDegrees(Math.atan2(dy, dx));
		this.x = x - dx*span;
		this.y = y - dy*span - origin.y;
		scale.set(span / width, (12f / height) * (1 - fade*0.45f));
		// 电击附魔本身是纯白，给白芯加冷色外晕，留出亮度层次。
		color(shape == Shape.BOLT && color == 0xFFFFFF ? 0x4CCBFF : color);
		rm = 1 - ra;
		gm = 1 - ga;
		bm = 1 - ba;
		alpha(alpha * Math.min(1, span/8) * (1-fade)*(1-fade));
		draw();
	}
}
