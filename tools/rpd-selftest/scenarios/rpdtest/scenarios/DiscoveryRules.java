package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deminion;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DemonLord;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Deviloon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Gorgon;
import com.shatteredpixel.shatteredpixeldungeon.items.LawFragment;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.ScrollHolder;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.PaperCutter;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import rpdtest.H;
import rpdtest.Scenario;

public class DiscoveryRules implements Scenario {
	@Override
	public String describe() {
		return "测试图鉴与普通探索隔离、卷轴筒收纳、地狱怪物视野";
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.WARRIOR, "RPDTEST");
		h.check(h.get(() -> new Deminion().viewDistance == 6 && new DemonLord().viewDistance == 6
				&& new Deviloon().viewDistance == 6 && new Gorgon().viewDistance == 6), "视野统一为六格");
		h.check(h.get(() -> new ScrollHolder().canHold(new LawFragment())), "卷轴筒接收律法残页");
		int flags = h.get(() -> Dungeon.challenges);
		try {
			h.world("普通模式", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
			Catalog cat = Catalog.MELEE_WEAPONS;
			h.check(h.get(() -> cat.items().contains(PaperCutter.class) && !Catalog.isSeen(PaperCutter.class)), "裁纸刀列入图鉴但不会自动解锁");
			Class<?> item = h.get(() -> cat.items().stream().filter(c -> c != PaperCutter.class && !Catalog.isSeen(c)).findFirst().orElse(null));
			h.checkFatal(item != null, "新档有未发现条目");
			int before = h.get(cat::totalSeen);
			h.world("测试模式使用", () -> {
				Dungeon.challenges |= Challenges.TEST_MODE;
				Catalog.setSeen(item);
				Catalog.countUse(item);
				Dungeon.hero.belongings.weapon = new PaperCutter();
				Catalog.recoverOwnedEntries();
			});
			h.check(h.get(() -> Catalog.isSeen(item) && cat.totalSeen() == cat.totalItems()), "测试模式图鉴全开");
			h.world("退出测试", () -> Dungeon.challenges &= ~Challenges.TEST_MODE);
			h.check(h.get(() -> !Catalog.isSeen(item) && cat.totalSeen() == before
					&& Catalog.useCount(item) == 0), "测试模式不污染普通图鉴");
			h.world("未鉴定裁纸刀", Catalog::recoverOwnedEntries);
			h.check(h.get(() -> !Catalog.isSeen(PaperCutter.class)), "测试模式和未鉴定武器不补记");
			h.world("旧档已鉴定裁纸刀", () -> {
				Dungeon.hero.belongings.weapon.identify(false);
				Catalog.recoverOwnedEntries();
				Catalog.recoverOwnedEntries();
			});
			h.check(h.get(() -> Catalog.isSeen(PaperCutter.class) && cat.totalSeen() == before + 1), "旧档仅补记一次");
			h.world("普通模式发现", () -> Catalog.setSeen(item));
			h.check(h.get(() -> Catalog.isSeen(item) && cat.totalSeen() == before + 2), "普通模式逐项解锁");
		} finally {
			h.world("恢复挑战", () -> Dungeon.challenges = flags);
		}
	}
}
