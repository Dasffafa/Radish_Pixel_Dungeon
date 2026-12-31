package com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.gltextures.AtlasFrame;
import com.watabou.gltextures.RuntimeAtlasRegistry;
import com.watabou.noosa.Game;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class SeedSluice extends NPC {

	{
		spriteClass = SluiceSprite.class;
		properties.add(Property.IMMOVABLE);
		properties.add(Property.INORGANIC);
	}

	private Item upper, lower;

	public void fill() {
		Random.pushGenerator(Dungeon.seed + 0x53454544L);
		try {
			upper = Generator.randomUsingDefaults(Generator.Category.SEED);
			do {
				lower = Generator.randomUsingDefaults(Generator.Category.SEED);
			} while (lower.getClass() == upper.getClass());
		} finally {
			Random.popGenerator();
		}
	}

	private boolean available(Hero hero) {
		return hero == Dungeon.hero && hero.isAlive() && Dungeon.level.mobs.contains(this)
				&& canInteract(hero) && upper != null && lower != null;
	}

	@Override
	public boolean interact(Char c) {
		if (c instanceof Hero) {
			Hero hero = (Hero)c;
			Game.runOnRenderThread(() -> {
				if (!available(hero)) return;
				GameScene.show(new WndOptions(sprite(), Messages.titleCase(name()), description(),
						upper.name(), lower.name(), Messages.get(SeedSluice.class, "leave")) {
					@Override
					protected void onSelect(int index) {
						if (index < 0 || index > 1 || !available(hero)) return;
						Item seed = index == 0 ? upper : lower;
						if (seed.doPickUpInstantly(hero, pos)) {
							upper = lower = null;
							SeedSluice.this.destroy();
							sprite.killAndErase();
							hero.spendAndNext(TICK);
						} else {
							GLog.n(Messages.get(Hero.class, "you_cant_have", seed.name()));
						}
					}
				});
			});
		}
		return false;
	}

	@Override public boolean add(Buff buff) { return false; }
	@Override public boolean reset() { return true; }
	@Override public int defenseSkill(Char enemy) { return INFINITE_EVASION; }

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put("upper", upper);
		bundle.put("lower", lower);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		upper = (Item)bundle.get("upper");
		lower = (Item)bundle.get("lower");
	}

	public static class SluiceSprite extends MobSprite {
		public SluiceSprite() {
			AtlasFrame gate = RuntimeAtlasRegistry.get(ItemSpriteSheet.ATLAS).frame(ItemSpriteSheet.PETRIFIED_SEED);
			texture = gate.texture;
			idle = new Animation(1, false);
			idle.frames(gate.uv);
			run = idle.clone();
			attack = idle.clone();
			die = idle.clone();
			play(idle);
		}
	}
}
