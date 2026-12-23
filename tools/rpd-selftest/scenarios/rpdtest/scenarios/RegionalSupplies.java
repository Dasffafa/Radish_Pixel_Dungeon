package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.items.Torch;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.MagicPotion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfLiquidFlame;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionPack;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfMagicMapping;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.FeatherFall;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Spell;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.InventoryStone;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFlock;
import com.shatteredpixel.shatteredpixeldungeon.items.talentitem.CureHerb;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import rpdtest.H;
import rpdtest.Scenario;

public class RegionalSupplies implements Scenario {
	@Override public String describe() {
		return "冒险者在成功使用消耗品后获得激素涌动，取消、职业不符、普通投掷及扔入深渊不生效";
	}

	private static void check(H h, Mob a, Mob b, String act, int remaining, boolean reset) {
		h.world(act, () -> {
			for (Mob mob : new Mob[]{a, b}) {
				Adrenaline buff = mob.buff(Adrenaline.class);
				h.check(buff != null && buff.cooldown() == remaining && mob.attackDelay() < 1,
						act + "后剩余 " + (buff == null ? "无" : buff.cooldown()) + " 回合");
				if (reset) Buff.detach(mob, Adrenaline.class);
			}
		});
	}

	@Override public void run(H h) {
		Arena.start(h);
		DesperateAdventurer a = h.spawn(new DesperateAdventurer(), Arena.c(5, 10));
		DesperateAdventurer b = h.spawn(new DesperateAdventurer(), Arena.c(19, 18));
		h.world("远近各留一名冒险者", () -> {
			a.state = a.PASSIVE;
			b.state = b.PASSIVE;
			h.check(a.HT >= 25 && a.HT <= 50 && b.HT >= 25 && b.HT <= 50, "生命上限范围");
		});
		StoneOfAugmentation stone = h.give(new StoneOfAugmentation());
		h.use(stone, InventoryStone.AC_USE);
		h.frames(4);
		h.require(h.findWindow(WndBag.class) != null, "请求选择装备");
		h.closeWindows();
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.contains(stone) && a.buff(Adrenaline.class) == null), "取消不触发");
		MagicPotion magic = h.give(new MagicPotion());
		h.use(magic, MagicPotion.AC_DRINK);
		h.waitReady();
		h.check(h.get(() -> Dungeon.hero.belongings.contains(magic) && a.buff(Adrenaline.class) == null), "非骰子法师未喝掉魔力药水");
		h.throwAt(h.give(new Dart()), Arena.c(13, 10));
		h.check(h.get(() -> a.buff(Adrenaline.class) == null), "投掷武器未消耗药剂");
		h.setTerrain(Arena.c(11, 9), Terrain.CHASM);
		h.throwAt(h.give(new PotionOfLiquidFlame()), Arena.c(11, 9));
		h.check(h.get(() -> a.buff(Adrenaline.class) == null), "药水掉入深渊没有破碎");
		h.drink(h.give(new PotionOfHealing()));
		check(h, a, b, "饮用", 4, false);
		h.useAndWait(h.give(new Torch()), Torch.AC_LIGHT);
		check(h, a, b, "连续点火把刷新时间", 4, true);
		h.useAndWait(h.give(new Food()), Food.AC_EAT);
		check(h, a, b, "进食", 2, true);
		h.useAndWait(h.give(new CureHerb()), "EAT");
		check(h, a, b, "治疗草", 4, true);
		h.read(h.give(new ScrollOfMagicMapping()));
		check(h, a, b, "阅读卷轴", 4, true);
		h.useAndWait(h.give(new FeatherFall()), Spell.AC_CAST);
		check(h, a, b, "施放法术", 4, true);
		h.throwAt(h.give(new StoneOfFlock()), Arena.c(14, 6));
		check(h, a, b, "投掷符石", 4, true);
		PotionPack pack = new PotionPack();
		pack.potions.add(new PotionOfLiquidFlame());
		h.throwAt(h.give(pack), Arena.c(12, 14));
		check(h, a, b, "打碎药水包", 4, true);
		h.throwAt(h.give(new PotionOfLiquidFlame()), Arena.c(8, 15));
		check(h, a, b, "打碎药水", 4, false);
		h.saveAndReload();
		h.world("保留血量和状态", () -> {
			Char restored = Actor.findChar(a.pos);
			h.check(restored != null && restored.HT == a.HT && restored.buff(Adrenaline.class) != null, "重载保留生命上限和状态");
		});
	}
}
