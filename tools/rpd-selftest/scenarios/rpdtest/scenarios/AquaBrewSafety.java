package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Freezing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.FrostBomb;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.AquaBrew;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.AquaBlast;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;

import rpdtest.H;
import rpdtest.Scenario;

public class AquaBrewSafety implements Scenario {

	@Override
	public String describe() {
		return "水爆魔药地面碎瓶、投入深渊、脚下投掷和旧水爆晶核";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		h.world("没有物品使用者时，地面上的魔药也能碎裂", () -> {
			Hero previous = Item.curUser;
			try {
				Item.curUser = null;
				int cell = Arena.c(6, 10);
				Dungeon.level.drop(new AquaBrew(), cell).explode();
				h.check(Dungeon.level.water[cell], "爆炸打碎地上的水爆魔药，正常铺水");
				cell = Arena.c(10, 6);
				Dungeon.level.drop(new AquaBrew(), cell).freeze();
				h.check(Dungeon.level.water[cell], "冻结打碎水爆魔药，正常铺水");
			} finally {
				Item.curUser = previous;
			}
		});

		Arena.chasmEastOf(h, 14);
		int pit = Arena.c(14, 10);
		h.throwAt(h.give(new AquaBrew()), pit);
		h.check(h.get(() -> Dungeon.level.pit[pit] && !Dungeon.level.water[pit-1]), "魔药坠入深渊不会在空中碎裂");
		h.cast(h.give(new AquaBlast()), pit);
		h.check(h.get(() -> Dungeon.level.pit[pit] && Dungeon.level.water[pit-1]), "旧晶核仍能从深渊向岸边铺水");

		h.fillTerrain(8, 8, 9, 9, Terrain.CHASM);
		h.throwAt(h.give(new AquaBrew()), h.heroPos());
		h.frames(35);
		// 英雄站在入口，楼梯本身不铺水。检查相邻的地面和落点。
		h.check(h.get(() -> Dungeon.level.water[Arena.c(10, 11)] && Dungeon.level.distance(Dungeon.hero.pos, Arena.c(10, 10)) == 2
				&& !Dungeon.level.pit[Dungeon.hero.pos] && Dungeon.hero.HP == 300), "原地投掷避开左上角的深渊");

		h.placeHero(Arena.c(10, 10));
		h.world("霜冻中途冻碎水爆魔药", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.backpack.items.removeIf(i -> !i.unique && (i instanceof Potion || i instanceof MysteryMeat));
			AquaBrew bottle = new AquaBrew();
			hero.belongings.backpack.items.add(bottle);
			new FrostBomb().explode(Arena.c(8, 10));
			h.require(hero.buff(Frost.class) != null && !hero.belongings.backpack.items.contains(bottle),
					"寒霜波及英雄并冻碎魔药");
			h.check(Blob.volumeAt(Arena.c(12, 10), Freezing.class) == 0
					&& Blob.volumeAt(Arena.c(6, 11), Freezing.class) > 0, "水爆不能把剩余冰区移到英雄身边");
		});
	}
}
