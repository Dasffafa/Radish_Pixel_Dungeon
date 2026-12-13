package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon.BlastRune;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import java.util.ArrayList;

import rpdtest.H;
import rpdtest.Scenario;

public class Feedback_RuneLife implements Scenario {

	@Override
	public String describe() {
		return "地面火印不入背包、不转下层，读档后保留触发与归属";
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		int origin = Arena.c(6, 10);
		Feedback_RuneShot.cast(h, origin);
		h.rest(1);
		h.world("地面印记的携带和坠落限制", () -> {
			ArrayList<Heap> runes = Feedback_RuneShot.runes();
			h.require(runes.size() == 3, "直接命中时布下三枚火印");
			Item rune = runes.get(0).peek();
			h.check(rune instanceof BlastRune && !rune.collect(Dungeon.hero.belongings.backpack),
					"火印不可收进背包");
			if (Dungeon.hero.belongings.contains(rune)) rune.detachAll(Dungeon.hero.belongings.backpack);
			Gold gold = new Gold();
			Dungeon.dropToChasm(gold);
			Dungeon.dropToChasm(rune);
			ArrayList<Item> dropped = Dungeon.droppedItems.get(Dungeon.depth + 1);
			h.check(dropped != null && dropped.contains(gold) && !dropped.contains(rune),
					"塌陷直落路径只转移普通物品");
			Dungeon.droppedItems.remove(Dungeon.depth + 1);
			((Deviloon) Actor.findChar(origin)).state = ((Deviloon) Actor.findChar(origin)).PASSIVE;
		});
		h.saveAndReload();
		h.rest(1);
		h.world("读档后触发一枚火印", () -> {
			ArrayList<Heap> runes = Feedback_RuneShot.runes();
			h.check(runes.size() == 3, "未触发的印记存读档后仍在地面 " + runes.size());
			if (!runes.isEmpty()) Dungeon.level.drop(new Gold(), runes.get(0).pos);
		});
		h.rest(1);
		h.check(h.get(() -> Feedback_RuneShot.runes().size() < 3 && Dungeon.hero.HP < 300), "同格物品引爆并波及英雄");
		h.world("杀死布印者", () -> ((Deviloon) Actor.findChar(origin)).die(this));
		h.rest(1);
		h.check(h.get(() -> Feedback_RuneShot.runes().isEmpty()), "主人死亡后引爆剩余火印");
	}
}
