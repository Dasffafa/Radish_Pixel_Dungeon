package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class FloodGate extends RoomDevice.Mechanism {

	public int dir;
	private int step;
	private boolean flowing;
	private int lowering;
	private boolean closed;
	private final Item[] cargo = new Item[2];
	private int[] slots = {0, 0};

	{ spriteClass = GrateSprite.class; }

	private int cell(int lane) {
		return pos + (step - 6) * dir + (lane == 0 ? -1 : 1) * Dungeon.level.width();
	}

	private boolean matches(int lane, Item item) {
		return lane == 0 ? item instanceof StoneOfBlink : item instanceof EnergyCrystal;
	}

	@Override
	protected void onAdd() {
		super.onAdd();
		if (closed || slots == null) return;
		for (int i = 0; i < 2; i++) {
			Heap heap = Dungeon.level.heaps.get(cell(i));
			if (heap == null) continue;
			if (slots[i] >= 0 && slots[i] < heap.size() && matches(i, heap.items.get(slots[i]))) {
				cargo[i] = heap.items.get(slots[i]);
			}
		}
		slots = null;
	}

	private int slot(int lane) {
		if (closed || cargo[lane] == null) return -1;
		Heap heap = Dungeon.level.heaps.get(cell(lane));
		return heap == null || heap.type != Heap.Type.HEAP ? -1 : heap.items.indexOf(cargo[lane]);
	}

	@Override
	public String description() {
		return Messages.get(this, closed ? "closed" : "desc");
	}

	@Override
	protected String[] choices() {
		String leave = Messages.get(this, "leave");
		if (closed || lowering > 0) return new String[]{leave};
		return new String[]{Messages.get(this, "lower"), leave};
	}

	@Override
	protected float operate(Hero hero, int index) {
		if (closed || lowering > 0) return 0;
		lowering = 3;
		alarm(pos);
		GLog.w(Messages.get(this, "alarm"));
		return 3 * TICK;
	}

	@Override
	protected boolean act() {
		if (!closed) {
			for (int i = 0; i < 2; i++) if (slot(i) < 0) cargo[i] = null;
			if ((cargo[0] == null) != (cargo[1] == null)) {
				int lane = cargo[0] == null ? 1 : 0;
				if (flowing) {
					drift(lane);
				} else {
					flowing = true;
					if (Dungeon.level.heroFOV[cell(1 - lane)]) GLog.w(Messages.get(this, "flow"));
				}
			}
			if (lowering > 0 && --lowering == 0) {
				closed = true;
				for (int side : new int[]{-1, 1}) {
					int grate = pos + side * Dungeon.level.width();
					if (Dungeon.level.water[grate]) {
						Level.set(grate, Terrain.EMPTY_SP);
						GameScene.updateMap(grate);
					}
				}
			}
		}
		spend(TICK);
		return true;
	}

	private void drift(int lane) {
		Level level = Dungeon.level;
		int from = cell(lane), to = from + dir;
		Heap src = level.heaps.get(from);
		Heap dest = level.heaps.get(to);
		if (level.solid[to] || (dest != null && dest.type != Heap.Type.HEAP)) return;

		// 混堆后只冲走原来的一份。落入井口时沿用本层的物品坠落规则。
		Item item = cargo[lane];
		Item moved = item.quantity() > 1 ? item.split(1) : src.pickUp(item);
		if (moved == null) return;
		step++;
		cargo[lane] = null;
		Heap landed = level.drop(moved, to);
		if (level.pit[to] || level.heaps.get(to) != landed) return;
		if (landed.sprite != null) landed.sprite.drop(from);
		if (step <= 6) {
			for (Item other : landed.items) if (matches(lane, other)) cargo[lane] = other;
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("dir", dir);
		bundle.put("step", step);
		bundle.put("flowing", flowing);
		bundle.put("lowering", lowering);
		bundle.put("closed", closed);
		bundle.put("slots", slots != null ? slots : new int[]{slot(0), slot(1)});
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		dir = bundle.getInt("dir");
		step = bundle.getInt("step");
		flowing = bundle.getBoolean("flowing");
		lowering = bundle.getInt("lowering");
		closed = bundle.getBoolean("closed");
		slots = bundle.getIntArray("slots");
	}

	public static class GrateSprite extends DeviceSprite {
		public GrateSprite() { super(ItemSpriteSheet.WATERWHEEL); }
	}
}
