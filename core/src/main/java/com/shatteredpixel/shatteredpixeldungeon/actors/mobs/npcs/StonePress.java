package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

public class StonePress extends TradeDevice {
	{
		spriteClass = HammerSprite.class;
	}

	private Item output;

	// 赠石和成品分开抽取，不消耗本局符石牌堆，也不能出现赠石无法使用的同款成品。
	public Item fill() {
		Random.pushGenerator(Dungeon.seed + 0x5349474EL);
		try {
			Generator.Category stones = Generator.Category.STONE;
			float[] weights = stones.defaultProbs.clone();
			int input = Random.chances(weights);
			weights[input] = 0;
			output = (Item)Reflection.newInstance(stones.classes[Random.chances(weights)]);
			return (Item)Reflection.newInstance(stones.classes[input]);
		} finally {
			Random.popGenerator();
		}
	}

	@Override public String description() { return Messages.get(this, "desc", output.name()); }

	@Override
	protected String[] choices() {
		return new String[]{Messages.get(this, "choose"), Messages.get(this, "leave")};
	}

	@Override
	protected float select(Hero hero, int index) {
		return exchange(hero, output, Generator.Category.STONE);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("output", output);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		output = (Item)bundle.get("output");
	}

	public static class HammerSprite extends DeviceSprite {
		public HammerSprite() { super(ItemSpriteSheet.WAR_HAMMER); }
	}
}
