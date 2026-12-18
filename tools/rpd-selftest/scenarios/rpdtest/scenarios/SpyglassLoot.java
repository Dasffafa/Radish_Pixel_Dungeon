package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.CrackedSpyglass;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolyDecree;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.watabou.noosa.particles.Emitter;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class SpyglassLoot implements Scenario {
	public String describe() { return "幻象裂镜额外物品的透明度，含换图、叠放与读档"; }

	public void run(H h) {
		Arena.start(h);
		CrackedSpyglass glass = h.give(new CrackedSpyglass());
		int pos = Arena.c(12, 10);
		int weapon = Arena.c(12, 8);
		h.world("同一精灵切换隐藏和普通物品", () -> {
			Heap hidden = Dungeon.level.drop(new PotionOfHealing(), pos);
			Heap normal = Dungeon.level.drop(new PotionOfHealing(), Arena.c(8, 10));
			hidden.hidden = true;
			ItemSprite sprite = new ItemSprite();
			for (int level = 0; level <= 4; level++) {
				glass.level(level);
				sprite.view(hidden);
				h.check(Math.abs(sprite.alpha() - (0.2f-0.025f*level)) < 0.0001f,
						"裂镜 +" + level + " 的可见度，实际 " + sprite.alpha());
				sprite.view(normal);
				h.check(sprite.alpha() == 1, "换到普通物品完全可见");
			}
			sprite.destroy();
			hidden.sprite.link(hidden);
			Heap glowing = Dungeon.level.drop(new HolyDecree(), weapon);
			glowing.hidden = true;
			glowing.sprite.link(glowing);
			Dungeon.level.drop(new HolyDecree(), Arena.c(8, 8));
		});
		h.frames(45);
		checkParticles(h, weapon);
		h.screenshot("loot-before");
		h.saveAndReload();
		h.frames(45);
		checkParticles(h, weapon);
		h.screenshot("loot-after");
		h.world("读档与额外物品叠放", () -> {
			Heap hidden = Dungeon.level.heaps.get(pos);
			h.check(hidden.hidden && Math.abs(hidden.sprite.alpha()-0.1f) < 0.0001f, "读档后仍为 10% 可见度");
			Dungeon.level.drop(new Gold(1), pos);
			h.check(!hidden.hidden && hidden.sprite.alpha() == 1, "叠放解除隐藏后恢复亮度");
			Heap revealed = Dungeon.level.heaps.get(weapon);
			revealed.hidden = false;
			revealed.sprite.view(revealed);
			Emitter butterflies = Reflect.get(revealed.sprite, "emitter");
			h.check(revealed.sprite.alpha() == 1 && butterflies != null && butterflies.visible, "武器恢复亮度与粒子");
		});
	}

	private void checkParticles(H h, int weapon) {
		h.world("武器自带粒子", () -> {
			ItemSprite hidden = Dungeon.level.heaps.get(weapon).sprite;
			ItemSprite normal = Dungeon.level.heaps.get(Arena.c(8, 8)).sprite;
			Emitter a = Reflect.get(hidden, "emitter");
			Emitter b = Reflect.get(normal, "emitter");
			h.check(Math.abs(hidden.alpha()-0.1f) < 0.0001f && (a == null || !a.visible), "隐藏武器不露出全亮的粒子");
			h.check(normal.alpha() == 1 && b != null && b.visible, "普通武器仍有粒子");
		});
	}
}
