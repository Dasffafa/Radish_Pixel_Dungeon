package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollGodLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Cast;
import com.shatteredpixel.shatteredpixeldungeon.levels.TrollRitual.Skill;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RadishEnemySprite.TrollGodSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PointF;
import java.util.ArrayList;
import java.util.Arrays;

/** 预警复用实际判定的地格。出招时先记下掩体截断处，动画不读已被打碎的书架。 */
public final class TrollGodEffects {
	public static final float HAND_DURATION = 0.4f;
	private static final TextureFilm signs = new TextureFilm(Assets.Effects.TROLL_SIGNS, 16, 16);
	private static final TextureFilm bursts = new TextureFilm(Assets.Effects.TROLL_CAST, 32, 32);
	private static final TextureFilm hands = new TextureFilm(Assets.Sprites.TROLL_HAND, 48, 80);

	// 残骸只读关卡已有的击破记录，不创建生物，不参与寻路和瞄准。
	public static Remains[] addRemains(TrollGodLevel arena, Group layer) {
		Remains[] parts = new Remains[3];
		for (int slot = 0; slot < parts.length; slot++) {
			parts[slot] = new Remains(arena, slot);
			layer.add(parts[slot]);
		}
		return parts;
	}

	public static final class Remains extends Image {
		private final TrollGodLevel arena;
		private final int slot;
		private final TextureFilm sheet;
		private float elapsed, flight, invoke;

		Remains(TrollGodLevel arena, int slot) {
			super(slot == TrollGodLevel.BODY ? Assets.Sprites.TROLL_GOD : Assets.Sprites.TROLL_HAND);
			this.arena = arena;
			this.slot = slot;
			sheet = slot == TrollGodLevel.BODY ? new TextureFilm(texture, 48, 80) : hands;
			// 零血帧只在击破瞬间播放。重进战场的残影直接按四分之一血量显示。
			elapsed = arena.intact(slot) ? 0 : -1;
			frame(sheet.get(TrollGodSprite.DAMAGED_FRAME));
			flipHorizontal = slot == TrollGodLevel.RIGHT;
			scale.set(arena.suspended() ? 2f : 1f);
			PointF center = DungeonTilemap.tileCenterToWorld(arena.anchor(slot));
			float halfTile = DungeonTilemap.SIZE / 2f;
			x = center.x - width()/2f - (arena.suspended() ? halfTile : 0);
			y = center.y + halfTile - height();
			visible = false;
		}

		public void invoke() {
			if (slot != TrollGodLevel.BODY) flight = HAND_DURATION;
			invoke = 4f / 13;
		}

		@Override
		public void update() {
			visible = arena.locked && !arena.intact(slot);
			if (!visible) return;
			if (elapsed >= 0) {
				frame(sheet.get(TrollGodSprite.REMAINS_FRAME - 3 + (int)(elapsed * 9)));
				elapsed += Game.elapsed;
				if (elapsed >= 4f / 9) elapsed = -1;
				return;
			}
			if (flight > 0 || arena.away(slot)) {
				flight -= Game.elapsed;
				visible = false;
				return;
			}
			int base = TrollGodSprite.DAMAGED_FRAME;
			if (invoke > 0) {
				frame(sheet.get(base + 4 + Math.min(3, (int)((4f / 13 - invoke) * 13))));
				invoke -= Game.elapsed;
			} else {
				if (slot == TrollGodLevel.BODY && arena.beamCharging()) {
					base = TrollGodSprite.REMAINS_FRAME + 1 + (base / 8) * 4;
				}
				frame(sheet.get(base + ((int)(Game.timeTotal*5) & 3)));
			}
		}
	}

	private static float direction(Cast cast) {
		return cast.step == 1 ? -90 : cast.step == -1 ? 90 : 0;
	}

	public static void warn(TrollGodLevel arena, Cast cast, boolean restoring) {
		Group layer = arena.warningLayer();
		if (layer == null) return;
		Game.runOnRenderThread(() -> {
			if (Dungeon.level == arena && cast.active && arena.locked && layer == arena.warningLayer()) {
				layer.add(new Warning(arena, cast));
				if (!restoring) chargeSound(cast.skill);
			}
		});
	}

	private static void chargeSound(Skill skill) {
		switch (skill) {
			case PUNCH: Sample.INSTANCE.play(Assets.Sounds.CHAINS, 0.5f, 0.86f); break;
			case SLAM: Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.55f, 0.7f); break;
			case BEAM: Sample.INSTANCE.play(Assets.Sounds.CHARGEUP, 0.74f, 0.83f); break;
			case EGGS: Sample.INSTANCE.play(Assets.Sounds.MELD, 0.5f, 0.8f); break;
			case SEWAGE: Sample.INSTANCE.play(Assets.Sounds.WATER, 0.6f, 0.66f); break;
			case WIND: Sample.INSTANCE.play(Assets.Sounds.FALLING, 0.45f, 1.15f); break;
		}
	}

	// 只在命中英雄时调用。坠落本身有更强的震屏，不在落地后再叠一次。
	public static void hit(Skill skill) {
		if (skill != Skill.WIND) PixelScene.shake(skill == Skill.BEAM ? 1f : 2f, 0.22f);
		if (SPDSettings.vibration()) Game.vibrate(skill == Skill.BEAM ? 65 : 90);
	}

	private static final class Warning extends Group {
		private final TrollGodLevel arena;
		private final Cast cast;
		private final Image[] marks;
		private final boolean[] hit;
		private int revision = -1;
		private int last = -1;

		Warning(TrollGodLevel arena, Cast cast) {
			this.arena = arena;
			this.cast = cast;
			marks = new Image[arena.length()];
			hit = new boolean[arena.length()];
			update();
		}

		@Override
		public void update() {
			if (!cast.active || Dungeon.level != arena || !arena.locked) {
				killAndErase();
				destroy();
				return;
			}
			if (revision != arena.coverRevision()) {
				revision = arena.coverRevision();
				Arrays.fill(hit, false);
				for (int cell : TrollRitual.area(arena, cast)) {
					hit[cell] = true;
					if (marks[cell] != null) continue;
					Image mark = marks[cell] = new Image(Assets.Effects.TROLL_SIGNS);
					mark.origin.set(8);
					mark.angle = direction(cast);
					mark.alpha(cast.skill == Skill.BEAM ? 0.72f : 0.9f);
					mark.point(DungeonTilemap.tileToWorld(cell));
					add(mark);
				}
				last = -1;
			}
			int frame = cast.skill.ordinal()*8 + ((int)(Game.timeTotal*13) & 7);
			for (int i = 0; i < marks.length; i++) {
				if (marks[i] == null) continue;
				marks[i].visible = hit[i] && arena.heroFOV[i];
				if (frame != last) marks[i].frame(signs.get(cast.poolAt(i) ? Skill.SEWAGE.ordinal()*8 + frame%8 : frame));
			}
			last = frame;
		}
	}

	public static void cast(TrollGodLevel arena, Cast cast, TrollGod sourcePart) {
		int[] ends = cast.targets.clone();
		if (cast.skill == Skill.BEAM || cast.skill == Skill.PUNCH || cast.skill == Skill.WIND) {
			for (int i = 0; i < ends.length; i++) {
				ArrayList<Integer> path = TrollRitual.line(arena, cast, ends[i], false);
				if (!path.isEmpty()) ends[i] = path.get(path.size()-1);
			}
		}
		Game.runOnRenderThread(() -> {
			if (arena != Dungeon.level || !arena.locked) return;
			// 妖风和污卵会在结算线程增删怪物。沿用结算时的施法者，渲染回调不遍历怪物集合。
			TrollGod part = sourcePart != null && sourcePart.isAlive() && arena.intact(cast.slot) ? sourcePart : null;
			if (part != null && part.sprite instanceof TrollGodSprite) {
				((TrollGodSprite)part.sprite).invoke();
			} else if (part == null) {
				arena.invokeRemains(cast.slot);
			}
			int source = arena.anchor(cast.slot);
			switch (cast.skill) {
				case SLAM:
					GameScene.effect(new Hand(arena, part, cast, cast.center, cast.center));
					GameScene.effect(new Flash(Skill.SLAM, cast.center, cast.center, 0.14f, 0.3f, 2.5f));
					Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_CRUSH, 0.14f, 0.85f, 0.67f);
					break;
				case PUNCH:
					for (int i = 0; i < ends.length; i++) {
						GameScene.effect(new Flash(Skill.PUNCH, cast.targets[i], ends[i], 0, 0.31f, 0.7f));
					}
					GameScene.effect(new Hand(arena, part, cast, cast.targets[2], ends[2]));
					Sample.INSTANCE.play(Assets.Sounds.MISS, 0.66f, 0.8f);
					Sample.INSTANCE.playDelayed(Assets.Sounds.HIT_STRONG, 0.1f, 0.8f, 0.75f);
					break;
				case BEAM:
					for (int i = 0; i < ends.length; i++) {
						int distance = cast.step == 0 ? 0 : (ends[i]-cast.targets[i])/cast.step;
						Flash beam = new Flash(Skill.BEAM, cast.targets[i], ends[i], 0, (1+distance)*0.031f, 0.5f);
						beam.angle = direction(cast);
						GameScene.effect(beam);
					}
					Sample.INSTANCE.play(Assets.Sounds.RAY, 0.78f, 0.78f);
					break;
				case WIND:
					for (int i = 0; i < ends.length; i++) {
						GameScene.effect(new Flash(Skill.WIND, cast.targets[i], ends[i], 0, 0.42f, 0.65f));
					}
					Sample.INSTANCE.play(Assets.Sounds.MISS, 0.8f, 0.6f);
					break;
				case EGGS: case SEWAGE:
					for (int cell : ends) {
						GameScene.effect(new Flash(cast.skill, source, cell, 0, 0.33f, 0.56f));
						GameScene.effect(new Flash(cast.skill, cell, cell, 0.29f, 0.28f, 1.15f));
					}
					for (int cell : cast.pools) {
						if (!arena.solid[cell] && !arena.pit[cell]) GameScene.effect(new Flash(Skill.SEWAGE, cell, cell, 0.29f, 0.28f, 1.15f));
					}
					Sample.INSTANCE.play(cast.skill == Skill.EGGS ? Assets.Sounds.PUFF : Assets.Sounds.GAS, 0.7f, 0.86f);
					break;
			}
		});
	}

	public static void hatch(int cell) {
		TrollGodLevel arena = (TrollGodLevel)Dungeon.level;
		Game.runOnRenderThread(() -> {
			if (Dungeon.level == arena && arena.heroFOV[cell]) {
				GameScene.effect(new Flash(Skill.EGGS, cell, cell, 0, 0.36f, 1f));
			}
		});
	}

	private static final class Hand extends Image {
		private final PointF start, end;
		private final boolean slam;
		private final int startFrame;
		private float time;

		Hand(TrollGodLevel arena, TrollGod part, Cast cast, int from, int to) {
			super(Assets.Sprites.TROLL_HAND);
			startFrame = TrollGodSprite.firstFrame(part) + 4;
			origin.set(24, 40);
			scale.set(arena.suspended() ? 2f : 1f);
			angle = direction(cast);
			flipHorizontal = cast.slot == TrollGodLevel.RIGHT;
			slam = cast.skill == Skill.SLAM;
			start = DungeonTilemap.tileCenterToWorld(from);
			end = DungeonTilemap.tileCenterToWorld(to);
			place(0);
		}

		private void place(float p) {
			float t = Math.min(1, p * 1.3f);
			float drop = slam ? Math.max(0, 1 - p*2.5f) : 0;
			frame(hands.get(startFrame + (int)(p*4)));
			PointF here = PointF.inter(start, end, t);
			x = here.x - 24;
			y = here.y - 40 - drop*76;
			alpha(Math.min(1, (1-p)*4));
		}

		@Override
		public void update() {
			time += Game.elapsed;
			if (time >= HAND_DURATION) killAndErase();
			else place(time/HAND_DURATION);
		}
	}

	private static final class Flash extends Image {
		private final Skill skill;
		private final PointF start, end;
		private final float duration;
		private final boolean arc;
		private float time;

		Flash(Skill skill, int from, int to, float delay, float duration, float size) {
			super(Assets.Effects.TROLL_CAST);
			this.skill = skill;
			this.duration = duration;
			start = DungeonTilemap.tileCenterToWorld(from);
			end = DungeonTilemap.tileCenterToWorld(to);
			arc = from != to && (skill == Skill.EGGS || skill == Skill.SEWAGE);
			time = -delay;
			origin.set(16);
			scale.set(size);
			visible = delay == 0;
			place(0);
		}

		private void place(float p) {
			PointF here = PointF.inter(start, end, p);
			x = here.x - 16;
			y = here.y - 16 - (arc ? 112*p*(1-p) : 0);
			frame(bursts.get(skill.ordinal()*8 + (int)(p*8)));
			alpha(Math.min(1f, (1-p)*5));
		}

		@Override
		public void update() {
			time += Game.elapsed;
			if (time >= duration) killAndErase();
			else if (time >= 0) {
				visible = true;
				place(time/duration);
			}
		}
	}
}
