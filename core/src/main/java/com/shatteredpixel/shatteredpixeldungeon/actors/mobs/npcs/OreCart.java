package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.LiquidMetal;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DarkGold;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.utils.Bundle;

public class OreCart extends RoomDevice.Mechanism {

	private static final int END = 8;
	public int start, dir, coins;
	private int step;
	private boolean downhill;
	private boolean moving;

	{ spriteClass = CartSprite.class; }

	private boolean smelt() {
		return Blacksmith.Quest.completed() || Blacksmith.Quest.oldBloodQuest();
	}

	@Override
	public String description() {
		if (step == END) return Messages.get(this, smelt() ? "smelt" : "arrived");
		return Messages.get(this, "desc") + "\n\n" + Messages.get(this, downhill ? "down" : "up");
	}

	@Override
	protected String[] choices() {
		String leave = Messages.get(this, "leave");
		if (moving) return new String[]{leave};
		return new String[]{Messages.get(this, step == END ? "take" : "push"), leave};
	}

	@Override
	protected float operate(Hero hero, int index) {
		if (moving) return 0;
		if (step == END) {
			float cost = take(hero, smelt() ? new LiquidMetal().quantity(10) : new DarkGold());
			if (cost > 0) retire();
			return cost;
		}
		moving = true;
		timeToNow();
		postpone(TICK);
		return TICK;
	}

	private void retire() {
		destroy();
		sprite.killAndErase();
	}

	private int track(int at) {
		int along = Math.min(2, at) + Math.max(0, at - 4);
		int slope = Math.max(0, Math.min(2, at - 2));
		return start + along * dir + (downhill ? slope : -slope) * Dungeon.level.width();
	}

	@Override
	protected boolean act() {
		if (!moving) return super.act();
		Level level = Dungeon.level;
		int from = pos;
		for (int n = 0; n < 2; n++) {
			int next = track(step + 1);
			boolean crash = downhill && step == END - 1;
			if (pos != track(step) || Actor.findChar(next) != null || (!crash && (!level.passable[next] || level.pit[next]))) {
				moving = false;
				if (level.heroFOV[pos]) GLog.i(Messages.get(this, "stalled"));
				break;
			}
			if (crash) {
				// 薄墙和藏钱的凹槽同时露出，沿用生成时已抽好的钱袋。
				for (int cell : new int[]{next, next + dir}) {
					Level.set(cell, Terrain.EMPTY_SP);
					GameScene.updateMap(cell);
				}
				level.cleanWalls();
				Dungeon.observe();
				level.drop(new Gold(coins), next + dir).sprite.drop();
				if (level.heroFOV[pos]) GLog.p(Messages.get(this, "crash"));
				retire();
				return true;
			}
			move(next, false);
			if (pos != next) {
				moving = false;
				break;
			}
			if (++step == END) {
				moving = false;
				break;
			}
		}
		if (from != pos) moveSprite(from, pos);
		spend(TICK);
		return true;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("start", start);
		bundle.put("dir", dir);
		bundle.put("step", step);
		bundle.put("downhill", downhill);
		bundle.put("moving", moving);
		bundle.put("coins", coins);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		start = bundle.getInt("start");
		dir = bundle.getInt("dir");
		step = bundle.getInt("step");
		downhill = bundle.getBoolean("downhill");
		moving = bundle.getBoolean("moving");
		coins = bundle.getInt("coins");
	}

	public static class Turnout extends RoomDevice.Mechanism {
		public int cartId;

		{ spriteClass = LeverSprite.class; }

		private OreCart cart() {
			Actor actor = Actor.findById(cartId);
			if (!(actor instanceof OreCart)) return null;
			OreCart cart = (OreCart)actor;
			return !cart.moving && cart.step <= 2 ? cart : null;
		}

		@Override public String description() {
			OreCart cart = cart();
			if (cart == null) return Messages.get(this, "spent");
			return Messages.get(this, "desc") + "\n\n" + Messages.get(cart, cart.downhill ? "down" : "up");
		}

		@Override protected String[] choices() {
			OreCart cart = cart();
			String leave = Messages.get(OreCart.class, "leave");
			if (cart == null) return new String[]{leave};
			return new String[]{Messages.get(this, cart.downhill ? "up" : "down"), leave};
		}

		@Override protected float operate(Hero hero, int index) {
			OreCart cart = cart();
			if (cart == null) return 0;
			cart.downhill = !cart.downhill;
			GLog.i(Messages.get(cart, cart.downhill ? "down" : "up"));
			return TICK;
		}

		@Override public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("cart", cartId);
		}

		@Override public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			cartId = bundle.getInt("cart");
		}
	}

	public static class CartSprite extends DeviceSprite {
		private final ColorBlock rail = new ColorBlock(14, 1, 0xFFBBC1BE);
		private final ColorBlock bin = new ColorBlock(12, 4, 0xFF626773);
		private final ColorBlock axle = new ColorBlock(12, 1, 0xFF252531);
		private final ColorBlock wheel = new ColorBlock(3, 2, 0xFF252531);

		public CartSprite() { super(ItemSpriteSheet.ORE); }

		@Override public void draw() {
			super.draw();
			float mid = x + width / 2f;
			float base = y + height - 2;
			drawPart(wheel, mid - 5, base);
			drawPart(wheel, mid + 2, base);
			drawPart(bin, mid - 6, base - 4);
			drawPart(axle, mid - 6, base - 1);
			drawPart(rail, mid - 7, base - 5);
		}

		private void drawPart(ColorBlock part, float px, float py) {
			part.camera = camera();
			part.x = px;
			part.y = py;
			part.alpha(am);
			part.draw();
		}

		@Override public void destroy() {
			rail.destroy();
			bin.destroy();
			axle.destroy();
			wheel.destroy();
			super.destroy();
		}
	}

	public static class LeverSprite extends DeviceSprite {
		public LeverSprite() { super(ItemSpriteSheet.METAL_PART); }
	}
}
