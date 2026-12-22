package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.moonlight.FatedDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.DaughterWine;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfDragonsBreath;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Scenario;

public class WineFire implements Scenario {
	public String describe() { return "女儿红与爆破合剂、普通炸弹同掷点对比，地火和炼狱点燃地面酒坛"; }

	public static class Target extends Rat {
		int damage, hits, wineHits, bombHits;
		Char attacker;

		@Override public int drRoll() { return 0; }
		@Override public void damage(DamageInfo info) {
			if (info.getSource() instanceof DaughterWine || info.getSource() instanceof PotionOfDragonsBreath
					|| info.getSource() instanceof Bomb) {
				if (info.getSource() instanceof DaughterWine) wineHits++;
				if (info.getSource() instanceof Bomb) bombHits++;
				damage = info.getDamage();
				attacker = info.getAttacker();
				hits++;
			}
			super.damage(info);
		}
	}

	private Target place(H h, int cell) {
		Target t = new Target();
		t.HP = t.HT = 500;
		t.state = t.PASSIVE;
		return h.spawn(t, cell);
	}

	public void run(H h) {
		Arena.start(h);
		int tile = Arena.c(13, 10);
		Target center = place(h, tile);
		Target edge = place(h, tile + 1);
		Target outside = place(h, tile + 2);
		h.world("锁定同一最大掷点，排除护甲和抗性", () -> {
			Buff.affect(Dungeon.hero, FatedDraw.FatedDrawTracker.class).remainingChecks = 30;
			int base = 10 + 2 * Dungeon.scalingDepth();
			int high = Math.round(base * 1.5f);
			new DaughterWine().shatter(tile);
			h.check(center.hits == 0 && edge.hits == 0, "无火不爆炸");
			new Bomb().explode(tile);
			h.check(center.damage == high && edge.damage == Math.round(high * 0.67f), "普通炸弹 " + center.damage + "/" + edge.damage);
			new PotionOfDragonsBreath().shatter(tile);
			h.check(center.damage == base && edge.damage == Math.round(base * 0.67f), "爆破合剂 " + center.damage + "/" + edge.damage);
			Dungeon.level.blobs.get(Fire.class).fullyClear();
			GameScene.add(Blob.seed(tile, 1, Fire.class));
			new DaughterWine().shatter(tile);
			h.check(center.damage == high && edge.damage == Math.round(high * 0.67f) && center.hits == 3
					&& edge.hits == 3 && outside.hits == 0, "女儿红 " + center.damage + "/" + edge.damage + "，范围外未受伤");
			Dungeon.level.blobs.get(Fire.class).fullyClear();
			GameScene.add(Blob.seed(tile + 1, 5, Inferno.class));
			new DaughterWine().shatter(tile);
			h.check(center.hits == 4 && edge.hits == 4, "扔到炼狱旁也能引燃");
			Dungeon.level.blobs.get(Inferno.class).fullyClear();
			Dungeon.level.blobs.get(Fire.class).fullyClear();
		});

		h.world("地上有酒和普通药水，身上没有投掷动作", () -> {
			Item.curUser = Dungeon.hero;
			Heap heap = Dungeon.level.drop(new DaughterWine().quantity(3), tile);
			PotionOfHealing keep = new PotionOfHealing();
			Dungeon.level.drop(keep, tile);
			int hits = center.hits;
			Fire flames = Blob.seed(tile, 1, Fire.class);
			flames.act();
			h.check(heap.items.size() == 1 && heap.items.contains(keep), "只消耗地面的酒坛");
			h.check(center.hits == hits + 1 && center.attacker == null && center.buff(Burning.class) != null, "地火引燃整叠三坛只爆一次，不借用上个使用者");
			int newlyLit = 0;
			for (int y = 9; y <= 11; y++) for (int x = 12; x <= 14; x++)
				if (flames.cur[Arena.c(x,y)] == 3) newlyLit++;
			h.check(newlyLit == 9 && flames.volume == 27 && flames.volume == Arrays.stream(flames.cur).sum(),
					"扩散完成后完整保留九格火场，实际 " + newlyLit + " 格，总量 " + flames.volume);
			flames.act();
			h.check(center.hits == hits + 1 && flames.volume == 18, "下一轮火场正常衰减，不重复引爆");
			flames.fullyClear();
			for (boolean wineFirst : new boolean[]{true, false}) {
				int wine = center.wineHits, bombs = center.bombHits;
				Dungeon.level.drop(wineFirst ? new DaughterWine() : new Bomb(), tile);
				Dungeon.level.drop(wineFirst ? new Bomb() : new DaughterWine(), tile);
				Blob.seed(tile, 1, Fire.class).act();
				h.check(center.wineHits == wine + 1 && center.bombHits == bombs + 1
						&& flames.volume == 27 && !Dungeon.level.heaps.containsKey(tile),
						(wineFirst ? "先放酒" : "先放炸弹") + "各引爆一次，酒/炸弹/火量 "
								+ (center.wineHits-wine) + "/" + (center.bombHits-bombs) + "/" + flames.volume);
				flames.fullyClear();
			}
			int wine = center.wineHits;
			Dungeon.level.drop(new DaughterWine(), tile - 1);
			Dungeon.level.drop(new Bomb(), tile);
			Blob.seed(tile, 1, Fire.class).act();
			h.check(center.wineHits == wine + 1 && flames.volume == 27, "地火点燃炸弹，炸碎邻格酒坛时仍能识别明火");
			flames.fullyClear();
			wine = center.wineHits;
			Dungeon.level.drop(new Bomb(), tile);
			Dungeon.level.drop(new DaughterWine(), tile + 1);
			Blob.seed(tile - 1, 2, Fire.class);
			Blob.seed(tile + 1, 2, Fire.class);
			Blob.seed(tile, 1, Fire.class).act();
			int sum = Arrays.stream(flames.cur).sum();
			h.check(center.wineHits == wine + 1 && flames.volume == sum && sum == 29,
					"炸碎已着火的邻格酒坛不误清火，实际总量/逐格合计 " + flames.volume + "/" + sum);
			flames.fullyClear();
			int other = tile + Dungeon.level.width();
			Dungeon.level.drop(new DaughterWine(), other);
			hits = center.hits;
			Blob.seed(other, 25, Inferno.class).act();
			h.check(!Dungeon.level.heaps.containsKey(other) && center.hits == hits + 1, "炼狱烧空单独一坛，删除空物品堆");
			Heap chest = Dungeon.level.drop(new DaughterWine(), other + 1);
			chest.type = Heap.Type.CHEST;
			Fire.burn(other + 1);
			h.check(chest.items.size() == 1, "宝箱内物品不被点燃");
			Dungeon.level.blobs.get(Inferno.class).fullyClear();
			Dungeon.level.blobs.get(Fire.class).fullyClear();
			GameScene.add(Blob.seed(tile, 3, Fire.class));
		});
		int hits = center.hits, outsideHits = outside.hits;
		h.throwAt(h.give(new DaughterWine()), tile);
		h.waitReady();
		h.check(center.hits == hits + 1 && center.attacker == Dungeon.hero && outside.hits == outsideHits,
				"实际投掷的爆燃仍归投掷者，范围不扩大");
	}
}
