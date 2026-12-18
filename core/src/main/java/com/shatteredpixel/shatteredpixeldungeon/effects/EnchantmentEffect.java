package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.LittleKnight;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.ColorMath;
import com.watabou.utils.PointF;

public class EnchantmentEffect extends Gizmo {

	enum Shape { EMBER, ICE, BOLT, LEAF, DROP, SHADE, STAR, FORCE }

	private static Shape shape(Weapon.Enchantment e) {
		if (e.curse() || e instanceof Grim || e instanceof Eclipse || e instanceof Corrupting
				|| e instanceof SoulRend || e instanceof Distortion || e instanceof VoidRift) return Shape.SHADE;
		if (e instanceof Blazing || e instanceof BlazingFury || e instanceof Meteor) return Shape.EMBER;
		if (e instanceof Chilling || e instanceof Crystal) return Shape.ICE;
		if (e instanceof Shocking || e instanceof Pulse || e instanceof Fluctuation) return Shape.BOLT;
		if (e instanceof Blooming || e instanceof Survival || e instanceof Reaping) return Shape.LEAF;
		if (e instanceof Vampiric || e instanceof Lamprey || e instanceof WetEnchantment
				|| e instanceof Rainstorm || e instanceof Saturation) return Shape.DROP;
		if (e instanceof Kinetic || e instanceof Striking || e instanceof Elastic || e instanceof Projecting
				|| e instanceof Propulsion || e instanceof Sweeping || e instanceof Blocking
				|| e instanceof Clash || e instanceof Combos) return Shape.FORCE;
		return Shape.STAR;
	}

	public static Look look(Item item, Char shooter) {
		if (!(item instanceof Weapon)) return null;
		Weapon source = item instanceof MissileWeapon ? ((MissileWeapon) item).enchantmentSource(shooter) : (Weapon)item;
		if (source.enchantment == null || (source.enchantment.curse() && !source.cursedKnown)) return null;
		ItemSprite.Glowing glow = source.glowing();
		return glow == null ? null : new Look(shape(source.enchantment), glow.color);
	}

	// 一次出手只记录形状和颜色。渲染不再读取装备，也不从战斗的随机数序列取样。
	public static final class Look {
		private final Shape shape;
		private final int color;
		private final int light;

		private Look(Shape shape, int color) {
			this.shape = shape;
			this.color = color;
			light = ColorMath.interpolate(color, 0xFFFFFF, 0.55f);
		}

		public void trail(float startX, float startY, float x, float y, float alpha) {
			SceneDetails scene = GameScene.details();
			if (scene != null) scene.trail.render(shape, color, startX, startY, x, y, alpha, 0);
		}

		public void fade(Group parent, float startX, float startY, float x, float y, float alpha) {
			if (parent == null || alpha <= 0 || !visible(x, y)) return;
			Afterglow tail = (Afterglow)parent.recycle(Afterglow.class);
			if (tail != null) tail.reset(this, startX, startY, x, y, alpha);
		}

		private void impact(SceneDetails scene, float x, float y, float age) {
			float a = 1 - age;
			float spread = 1 - a*a;
			int count = shape == Shape.FORCE ? 12 : 6;
			for (int i = 0; i < count; i++) {
				int side = (i & 1) == 0 ? 1 : -1;
				float angle = (float)(2 * Math.PI * i / count);
				float r = 4 + 10*spread + side*1.5f;
				float lift = 0;
				switch (shape) {
					case EMBER:
						lift = -age * (11 + 4*side);
						r *= 0.78f;
						break;
					case ICE:
						angle += 0.52f;
						break;
					case BOLT:
						angle += side * ((int)(age*6) % 2 == 0 ? 0.18f : -0.18f);
						break;
					case LEAF:
						angle += 1.5f*age;
						lift = 12*age*age - 8*age;
						break;
					case DROP:
						lift = 24*age*age - 13*age;
						break;
					case SHADE:
						angle -= 1.8f*age;
						r = 3 + 12*a;
						break;
					case STAR:
						angle += age;
						r += side * 2;
						break;
					case FORCE:
						r = 5 + 10*spread;
						break;
				}
				float dx = (float)Math.cos(angle), dy = (float)Math.sin(angle);
				float px = x + r*dx, py = y + r*dy + lift;
				mote(scene, px, py, a, side);
				if (shape == Shape.BOLT || shape == Shape.ICE) {
					for (int k = 1; k <= 3; k++) {
						float bend = shape == Shape.BOLT && k == 2 ? 2*side : 0;
						float sx = px - dx*k*2 - dy*bend, sy = py - dy*k*2 + dx*bend;
						if (visible(sx, sy)) scene.rect(sx, sy, 2, 2, color, a*(1 - k*0.2f));
					}
				}
			}
		}

		private void mote(SceneDetails scene, float x, float y, float a, int side) {
			if (!visible(x, y)) return;
			switch (shape) {
				case EMBER:
					scene.rect(x, y-2, 1, 3, color, a);
					scene.rect(x, y, 1, 1, 0xFFDD62, a);
					break;
				case BOLT:
					scene.rect(x-side, y-1, 2, 1, color, a);
					scene.rect(x, y, 1, 2, light, a);
					break;
				case LEAF:
					scene.rect(x, y, 2, 2, color, a);
					scene.rect(x+side, y-1, 1, 2, light, a);
					break;
				case DROP:
					scene.rect(x, y, 2, 2, color, a);
					scene.rect(x, y-1, 1, 1, light, a);
					break;
				case ICE:
					scene.rect(x-2, y, 5, 1, color, a);
					scene.rect(x, y-2, 1, 5, light, a);
					break;
				case SHADE:
					scene.rect(x-1, y-1, 3, 3, light, a*0.7f);
					scene.rect(x, y, 2, 2, color, a);
					break;
				case FORCE:
					scene.rect(x, y, 2, 1, light, a);
					break;
				case STAR:
					scene.rect(x-1, y, 3, 1, color, a);
					scene.rect(x, y-1, 1, 3, light, a);
					break;
			}
		}
	}

	// 飞行精灵到达后即可回收。余辉只保留落点和外观，不能延后命中回调。
	public static class Afterglow extends Gizmo {
		private Level level;
		private Look look;
		private float startX, startY, x, y, alpha, fade;

		private void reset(Look look, float startX, float startY, float x, float y, float alpha) {
			revive();
			level = Dungeon.level;
			this.look = look;
			this.startX = startX;
			this.startY = startY;
			this.x = x;
			this.y = y;
			this.alpha = alpha;
			fade = 0;
		}

		@Override
		public void update() {
			fade += Game.elapsed / 0.16f;
			if (fade >= 1 || Dungeon.level != level || !visible(x, y)) kill();
		}

		@Override
		public void draw() {
			SceneDetails scene = GameScene.details();
			if (scene != null && Dungeon.level == level) {
				scene.trail.render(look.shape, look.color, startX, startY, x, y, alpha, fade);
			}
		}
	}

	static boolean visible(float x, float y) {
		Level level = Dungeon.level;
		int col = (int)(x/DungeonTilemap.SIZE), row = (int)(y/DungeonTilemap.SIZE);
		return level != null && x >= 0 && y >= 0 && col < level.width() && row < level.height()
				&& level.heroFOV[col + row*level.width()];
	}

	private Level level;
	private Look look;
	private float x, y, dx, dy, age;
	private int cell;
	private boolean landed, melee;

	// 弧光只表示附魔武器的出手，不参与附魔触发或伤害判定。
	public static void strike(Char attacker, Char target, Item item, boolean landed) {
		boolean melee = !(item instanceof MissileWeapon);
		if (!(item instanceof Weapon) || (!melee && !landed)
				|| attacker.sprite == null || !attacker.sprite.visible || target.sprite == null || !target.sprite.visible
				|| attacker.buff(MagicImmune.class) != null || LittleKnight.pokeIsPlain(attacker)) return;
		Level level = Dungeon.level;
		int from = attacker.pos, to = target.pos;
		if (level == null || from < 0 || from >= level.length() || to < 0 || to >= level.length()
				|| !level.heroFOV[to] || !level.heroFOV[from]) return;
		Look look = look(item, attacker);
		if (look == null) return;
		Game.runOnRenderThread(() -> {
			if (Game.switchingScene() || Dungeon.level != level || !level.heroFOV[to]) return;
			EnchantmentEffect effect = GameScene.enchantmentEffect();
			if (effect != null) effect.reset(look, from, to, melee, landed);
		});
	}

	private void reset(Look look, int from, int to, boolean melee, boolean landed) {
		revive();
		level = Dungeon.level;
		this.look = look;
		this.cell = to;
		this.melee = melee;
		this.landed = landed;
		age = 0;
		PointF center = DungeonTilemap.raisedTileCenterToWorld(to);
		x = center.x;
		y = center.y;
		float vx = to % level.width() - from % level.width();
		float vy = to / level.width() - from / level.width();
		float len = (float)Math.sqrt(vx*vx + vy*vy);
		dx = len > 0 ? vx/len : 1;
		dy = len > 0 ? vy/len : 0;
	}

	@Override
	public void update() {
		age += Game.elapsed / (landed ? 0.34f : 0.16f);
		if (age >= 1 || level != Dungeon.level || !level.heroFOV[cell]) kill();
	}

	@Override
	public void draw() {
		SceneDetails scene = GameScene.details();
		if (scene == null || level != Dungeon.level || !level.heroFOV[cell]) return;
		float a = 1 - age;
		if (melee) {
			float reach = landed ? 3 : 8;
			float start = -10 + 16 * age;
			for (int k = 0; k <= 14; k++) {
				float side = start + k;
				if (side > 10) break;
				float back = reach + 0.07f * side * side;
				float px = x - dx*back - dy*side, py = y - dy*back + dx*side;
				if (!visible(px, py)) continue;
				float strength = a * (1 - Math.abs(k - 8) / 10f);
				scene.rect(px-1, py-1, 3, 3, look.color, strength * (landed ? 0.8f : 0.4f));
				scene.rect(px, py, 1, 1, look.light, strength);
			}
		}
		if (landed) look.impact(scene, x, y, age);
	}
}
