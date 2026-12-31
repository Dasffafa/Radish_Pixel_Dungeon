package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BridgeCrack;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PitfallParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class BridgeSign extends RoomDevice.Mechanism {

	private static final int LENGTH = 7;
	private static final int FALLING = -1;
	public int first;
	private int[] foot = new int[LENGTH];
	private float[] delay = new float[LENGTH];
	private volatile int markerId;
	private boolean warned;

	{
		spriteClass = SignSprite.class;
		spendConstant(TICK);
	}

	@Override protected String[] choices() { return new String[]{Messages.get(this, "leave")}; }
	@Override protected float operate(Hero hero, int index) { return 0; }

	public void stepped(Char ch) {
		// 同次位移可能重复结算落地。离开原板后再上去，也不能重置已启动的倒计时。
		int index = ch.pos - first;
		for (int i = 0; i < LENGTH; i++) {
			if (foot[i] > 0 && foot[i] == ch.id() && (i != index || ch.flying)) startFall(i);
		}
		if (index < 0 || index >= LENGTH || foot[index] != 0 || ch.flying || !ch.isAlive()
				|| Char.hasProp(ch, Property.IMMOVABLE) || Dungeon.level.map[ch.pos] != Terrain.EMPTY_SP) return;
		foot[index] = ch.id();
		if (ch == Dungeon.hero && !warned) {
			warned = true;
			GLog.w(Messages.get(this, "cracks"));
		}
	}

	private void startFall(int i) {
		foot[i] = FALLING;
		// 以本机关下一次行动为基准保存余量，跨读档归零和非整数步速都不变。
		delay[i] = Math.max(0, TICK - cooldown());
	}

	@Override
	protected boolean act() {
		float step = TICK;
		boolean heroFalls = false;
		for (int i = 0; i < LENGTH; i++) {
			if (foot[i] == 0) continue;
			int cell = first + i;
			if (Dungeon.level.map[cell] != Terrain.EMPTY_SP) {
				foot[i] = 0;
				continue;
			}
			Char ch = Actor.findChar(cell);
			// 死亡、起飞等没有正常落地回调的离板情形。
			if (foot[i] > 0 && (ch == null || ch.id() != foot[i] || ch.flying)) startFall(i);
			if (foot[i] == FALLING) {
				if (delay[i] <= 0.001f) {
					foot[i] = 0;
					heroFalls |= collapse(cell, ch);
				} else {
					step = Math.min(step, delay[i]);
				}
			}
		}
		for (int i = 0; i < LENGTH; i++) if (foot[i] == FALLING) delay[i] -= step;
		spendConstant(step);
		if (heroFalls) Chasm.heroFall(Dungeon.hero.pos);
		return !heroFalls;
	}

	private boolean collapse(int cell, Char ch) {
		Heap heap = Dungeon.level.heaps.get(cell);
		if (heap != null && heap.type != Heap.Type.HEAP) return false;
		if (ch != null && Char.hasProp(ch, Property.IMMOVABLE) && ch.alignment != Alignment.ENEMY) return false;
		Level.set(cell, Terrain.CHASM);
		GameScene.updateMap(cell);
		if (Dungeon.level.heroFOV[cell]) CellEmitter.floor(cell).burst(PitfallParticle.FACTORY8, 12);
		if (heap != null) {
			for (Item item : heap.items) Dungeon.dropToChasm(item);
			heap.destroy();
		}
		if (ch == null || ch.flying) return false;
		if (ch == Dungeon.hero) return true;
		if (ch instanceof Mob) Chasm.mobFall((Mob)ch);
		return false;
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		if (sprite == null || sprite.parent == null) return;
		Level level = Dungeon.level;
		int id = ++markerId;
		for (int i = 0; i < LENGTH; i++) {
			int index = i, cell = first + i;
			sprite.parent.addToBack(new BridgeCrack(cell) {
				@Override public void update() {
					if (id != markerId || level != Dungeon.level || !BridgeSign.this.isActive()) {
						killAndErase();
						return;
					}
					visible = foot[index] != 0 && level.heroFOV[cell] && level.map[cell] == Terrain.EMPTY_SP;
					if (visible) illuminate(cell, foot[index] == FALLING);
				}
			});
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("first", first);
		bundle.put("foot", foot);
		bundle.put("delay", delay);
		bundle.put("warned", warned);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		first = bundle.getInt("first");
		foot = bundle.getIntArray("foot");
		delay = bundle.getFloatArray("delay");
		warned = bundle.getBoolean("warned");
	}

	public static class SignSprite extends DeviceSprite {
		public SignSprite() { super(ItemSpriteSheet.PARCHMENT_SCRAP); }
	}
}
