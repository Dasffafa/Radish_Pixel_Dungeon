package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.SubscribeEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily.Form;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Greatsword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.KillBoatSword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.RottenLance;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Seekingspear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.utils.PointF;

import java.util.ArrayList;

public class WeaponHitEffect extends Group {

	// 命中事件中的武器优先。只有镜像和幽灵需要另取借用的武器，不能拿主手覆盖投射物。
	@SubscribeEvent(event = AttackHitEvent.class, priority = 90)
	public static void onHit(AttackHitEvent event) {
		Char attacker = event.getAttacker(), victim = event.getDefender();
		Item actual = event.getAttackerWeapon();
		Item weapon = actual == null && attacker instanceof Mob ? ((Mob) attacker).borrowedWeapon() : actual;
		WeaponFamily family = WeaponFamily.of(weapon);
		if (family == null) return;
		// 英雄的斩舰刀由 SceneCutEffect 处理。怪物命中只显示刀光，不触发全屏斩杀。
		boolean heavyBlade = weapon instanceof KillBoatSword;
		if (heavyBlade) {
			if (!(attacker instanceof Mob) || !KillBoatSlashEffect.enabled) return;
		} else if (family.form == Form.SLASH && !SwordSlashEffect.enabled) return;

		Level level = Dungeon.level;
		int from = attacker.pos, to = victim.pos;
		if (Dungeon.hero == null || !visible(level, from) || !visible(level, to) || from == to
				|| attacker.sprite == null || victim.sprite == null
				|| !attacker.sprite.visible || !victim.sprite.visible) return;
		PointF center = victim.sprite.destinationCenter();
		float radians = (float) Math.atan2(to / level.width() - from / level.width(),
				to % level.width() - from % level.width());
		Game.runOnRenderThread(() -> {
			if (Game.switchingScene() || Dungeon.level != level || !visible(level, to)) return;
			if (heavyBlade) {
				if (KillBoatSlashEffect.enabled && victim.sprite != null && victim.sprite.visible) {
					KillBoatSlashEffect.preview(victim.sprite.parent, center, false);
				}
				return;
			}
			WeaponHitEffect effect = GameScene.weaponHitEffect();
			if (effect != null) effect.reset(level, to, center, radians, family, weapon);
		});
	}

	private static boolean visible(Level level, int cell) {
		return level != null && level.heroFOV != null && cell >= 0 && cell < level.heroFOV.length && level.heroFOV[cell];
	}

	private Level level;
	private int cell;
	private WeaponFamily family;
	private SwordSlashEffect slash;
	private final ArrayList<ColorBlock> sparks = new ArrayList<>();
	private int used;
	private boolean lance, thrown;
	private float x, y, dx, dy, angle, age, duration, fade;

	private void reset(Level level, int cell, PointF center, float radians, WeaponFamily family, Item weapon) {
		revive();
		this.level = level;
		this.cell = cell;
		this.family = family;
		angle = (float) Math.toDegrees(radians);
		if (family == WeaponFamily.SWORD) {
			if (slash == null) {
				slash = new SwordSlashEffect();
				slash.listener = animation -> kill();
				add(slash);
			}
			slash.reset(center, weapon instanceof Greatsword ? 0.6f : 0.48f, angle + SwordSlashEffect.angleOffset);
			return;
		}
		lance = weapon instanceof RottenLance || weapon instanceof Seekingspear;
		thrown = weapon instanceof MissileWeapon;
		x = center.x;
		y = center.y;
		dx = (float) Math.cos(radians);
		dy = (float) Math.sin(radians);
		age = 0;
		duration = family.form == Form.PIERCE ? 0.19f : 0.24f;
		drawFrame(0);
	}

	@Override
	public void update() {
		if (level != Dungeon.level || !visible(level, cell)) {
			kill();
		} else if (family == WeaponFamily.SWORD) {
			slash.update();
		} else {
			age += Game.elapsed;
			if (age >= duration) kill();
			else drawFrame(age / duration);
		}
	}

	@Override
	public void kill() {
		super.kill();
		level = null;
	}

	// 以攻向为横轴，固定轨迹不消耗战斗随机数。各图形用到的色块随整个特效回收。
	private void line(float along, float across, float tilt, float length, float width, int rgb) {
		if (used == sparks.size()) {
			ColorBlock block = new ColorBlock(1, 1, 0xFFFFFFFF);
			block.origin.set(0.5f);
			sparks.add(block);
			add(block);
		}
		ColorBlock s = sparks.get(used++);
		s.revive();
		s.x = x + along * dx - across * dy - 0.5f;
		s.y = y + along * dy + across * dx - 0.5f;
		s.angle = angle + tilt;
		s.size(length, width);
		s.hardlight(rgb);
		s.alpha(fade);
	}

	private static float cos(float a) { return (float)Math.cos(a * Math.PI / 180); }
	private static float sin(float a) { return (float)Math.sin(a * Math.PI / 180); }

	private void arc(float offset, float radius, float start, float sweep, float width, int rgb) {
		for (int i = 0; i < 8; i++) {
			float a = start + sweep * (i + 0.5f) / 8;
			line(offset + radius*cos(a), radius*sin(a), a+90, radius*sweep*0.00225f,
					width*(0.25f + i/10f), i < 5 ? rgb : 0xFFFBE3);
		}
	}

	private void rays(int count, float tilt, float radius, float length, float width, int rgb) {
		for (int i = 0; i < count; i++) {
			float a = tilt + i*360f/count;
			line(radius*cos(a), radius*sin(a), a, length, width, rgb);
		}
	}

	private void star(float tilt, float radius, int rgb) {
		line(0, 0, tilt, 2*radius, 1.5f, rgb);
		line(0, 0, tilt+90, radius*1.6f, 1.5f, rgb);
	}

	private void point(float head, float length, float width, int rgb) {
		line(head - length/2, 0, 0, length, width, rgb);
		line(head - length/2, 0, 0, length + 1, 0.8f, 0xFFFFFF);
		line(head-2, 1, -28, 4, 1, rgb);
		line(head-2, -1, 28, 4, 1, rgb);
	}

	private void drawFrame(float t) {
		int previous = used;
		used = 0;
		float out = t * (2 - t);
		float tail = 1 - t;
		fade = Math.min(1f, 1.5f * tail);
		switch (family) {
			case BLADE:
				arc(-6, 10, -150 + 135*out, 110, 2, 0x87BCE9);
				arc(-5, 12, -155 + 135*out, 70, 1, 0x5094FF);
				break;
			case AXE:
				arc(-4, 9, -138 + 115*out, 78, 5*tail, 0xF8AB50);
				rays(4, 30, 2+7*out, 4*tail, 1.5f, 0xFFD473);
				break;
			case SCYTHE:
				arc(1, 9-4*out, -165+215*out, 215, 2.4f, 0x5CCBA7);
				line(1, 0, 35+145*out, 11*tail, 1, 0xBAFFE9);
				break;
			case CLAW:
				for (int i = -1; i <= 1; i++) {
					line(5*out-2+i*3, -4+8*out, 55, 13*tail, 2, 0xF5615A);
					line(6*out-1+i*3, -4+8*out, 55, 10*tail, 0.8f, 0xFFE4C8);
				}
				break;
			case THROWING_BLADE:
				rays(4, 220*out, 2+4*out, 6*tail, 1.5f, 0xCFDDFF);
				rays(4, 220*out+24, 1+4*out, 3*tail, 1, 0x71A4E6);
				break;
			case SPEAR:
				if (lance) {
					point(10*out, 16*tail, 3, 0xFFBA57);
					arc(-2+6*out, 3+3*out, -75, 150, 1.5f, 0xFFD782);
				} else if (thrown) {
					point(5*out, 17*tail, 2, 0x6ADCBC);
					rays(5, 0, 1+6*out, 3*tail, 1, 0xB5FAEA);
				} else {
					point(12*out-1, 12*tail, 2, 0x62C8FF);
					for (int side = -1; side <= 1; side += 2) {
						line(12*out-9, side*2, 0, 7*tail, 1, 0x54BEFC);
						line(3*out, side*(1+4*out), side*55, 3-2*t, 1, 0xB7F5FF);
					}
				}
				break;
			case DAGGER:
				line(7*out-3, 1, -28, 12*tail, 2, 0xC293F9);
				line(6*out-1, -1, 28, 9*tail, 1, 0xF6DFFF);
				star(12, 3*(1-out), 0xFFFFFF);
				break;
			case THRUSTING_SWORD:
				line(13*out-4, 0, 0, 18*tail, 1, 0xFFFFFF);
				line(9*out-5, 2, -8, 9*tail, 1, 0x89BFFF);
				star(45, 6*tail, 0xFFF8C0);
				break;
			case SPIKE:
				for (int i = -1; i <= 1; i++) line(8*out-3, i*2, i*12, 8*tail, 1, i==0 ? 0xFFFFFF : 0x6BEACC);
				break;
			case ARROW:
			case BOW:
				point(5*out, 9*tail, 1.4f, 0xE8D68A);
				if (family == WeaponFamily.BOW) arc(-2, 3+6*out, -70, 140, 1.5f, 0x68D983);
				else rays(3, 0, 2+4*out, 2*tail, 1, 0xFFF8BE);
				break;
			case ODACHI:
				arc(-7, 9, -140+120*out, 115, 3, 0xCF835E);
				star(45, 6*tail, 0xFFDB88);
				break;
			case CHAIN_SCYTHE:
			case FLEXIBLE:
				for (int i = 0; i < 9; i++) {
					float a = 33*i-250*t;
					float wave = 3*sin(a);
					boolean chain = family == WeaponFamily.CHAIN_SCYTHE;
					line(-11+i*2+5*out, wave, 40*cos(a), chain ? 1.5f : 3, chain ? 1.5f : 1,
							chain ? 0xC6CCEF : 0xF1B368);
				}
				if (family == WeaponFamily.CHAIN_SCYTHE) arc(2, 5, -160+180*out, 140, 2, 0x968BDC);
				else star(25, 4*tail, 0xFFF2C6);
				break;
			case HAMMER:
				line(0, 0, 45, 7*(1-out), 7*(1-out), 0xFFD250);
				star(0, 7*(1-out), 0xFFF7C0);
				rays(6, 15, 2+7*out, 4-3*out, 2-out, 0xFFB637);
				break;
			case FIST:
				line(0, 0, 45, 6*tail, 6*tail, 0xFF9366);
				for (int i = -1; i <= 1; i++) line(7*out, i*(1+4*out), 27*i, 6*tail, 1.5f, 0xFFF0BD);
				break;
			case SHIELD:
				arc(-3, 4+7*out, -80, 160, 3*tail, 0x6AA7E9);
				arc(-3, 2+6*out, -75, 150, 1, 0xD0F5FF);
				break;
			case STAFF:
				star(45, 6*tail, 0xFFEEA7);
				rays(4, 25+50*out, 2+5*out, 2, 2, 0xDDA752);
				break;
			case CROSSBOW:
				for (int i = -1; i <= 1; i += 2) {
					line(4*out, i*(1+3*out), i*32, 9*tail, 2, 0xE1B782);
					line(1-4*out, i*2, -i*32, 5*tail, 1, 0xFFEED9);
				}
				break;
			case RELIC:
				star(90*out, 7*tail, 0xFCCFFF);
				rays(4, 45+90*out, 3+4*out, 3*tail, 2, 0xA481F3);
				break;
			case HEAVY:
				arc(0, 2+7*out, 0, 360, 3*tail, 0xF7CF9B);
				rays(4, 45, 4+6*out, 2, 2, 0xBD8F72);
				break;
			case CANNON:
				star(0, 10*tail, 0xFFF7CE);
				rays(8, 30, 1+8*out, 5*tail, 2, 0xFF8057);
				break;
			default:
				star(30, 6*tail, 0xFFF8C0);
				rays(5, 0, 2+5*out, 3*tail, 1, 0xEABD7F);
		}
		for (int i = used; i < previous; i++) sparks.get(i).kill();
	}
}
