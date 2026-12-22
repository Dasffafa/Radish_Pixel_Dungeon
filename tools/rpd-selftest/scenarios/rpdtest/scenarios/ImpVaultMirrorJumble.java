package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.JumbleChangeBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.JumbleTalents;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.ClassSpecificItems;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.Wheelchair;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.watabou.utils.Random;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultMirrorJumble implements Scenario {
	public String describe() { return "杂散黑镜读档与连续变身，不生成无法使用或可直接带走的专属物品"; }

	private static Item item() {
		for (Item item : Dungeon.hero.belongings) if (item.isClassSpecific()) return item;
		return null;
	}

	static void warriorLoadout(H h) {
		// 杂散开局的职业装备不跟随地图种子。用游戏内的旧档迁移路径固定为战士开局。
		h.newGame(HeroClasses.WARRIOR, "RPDTEST");
		h.world("固定杂散初始装备", () -> {
			JumbleTalents.migrate(Dungeon.hero);
			JumbleChangeBuff.resetCountdownIfMissing();
		});
	}

	public void run(H h) {
		warriorLoadout(h);
		ImpVault.enterFromMain(h, 19);
		Class<?> type = h.get(() -> ImpVaultMirror.mirror().reward.getClass());
		h.saveAndReload();
		h.check(h.get(() -> ImpVaultMirror.mirror().reward.getClass() == type), "读档不重抽镜像");
		ImpVaultMirror.claim(h);
		h.world("连续变身", () -> {
			Hero hero = Dungeon.hero;
			h.require(item() != null && item().getClass() == type, "拿到镜中显示的职业物品");
			Buff.affect(hero, Belief.class);
			hero.talentRequirementBuffs.add(Belief.class.getName());
			h.check(!ClassSpecificItems.canMirror(hero, HeroClasses.RECTOR), "失去信仰天赋时残留的信仰记录不开放戒指");
			hero.talents.get(0).put(Talent.PRAYER_BEFORE_MEALS, 1);
			h.check(ClassSpecificItems.canMirror(hero, HeroClasses.RECTOR), "信仰生效时可以抽到戒指");
			hero.talents.get(0).remove(Talent.PRAYER_BEFORE_MEALS);
			HashSet<HeroClass> seen = new HashSet<>();
			JumbleChangeBuff change = new JumbleChangeBuff();
			Random.pushGenerator(1337);
			try {
				for (int i = 0; i < 120; i++) {
					if (i == 60) {
						h.check(seen.size() == 6 && !seen.contains(HeroClasses.CARDTRICKSTER)
								&& !seen.contains(HeroClasses.RECTOR), "无牌组和信仰时只出现六种可用物品");
						hero.cardDeck = CardDeck.starterDeck();
						hero.talents.get(0).put(Talent.PRAYER_BEFORE_MEALS, 1);
					}
					Item old = item();
					Reflect.call(change, "transmuteClassSpecificItems", new Class[]{Hero.class}, hero);
					Item next = item();
					HeroClass owner = ClassSpecificItems.ownerOf(next);
					h.require(owner != null && owner != ClassSpecificItems.ownerOf(old)
							&& ClassSpecificItems.canMirror(hero, owner), "替换为可用职业物品");
					if (seen.add(owner)) {
						h.check(!ImpVaultMirror.canKeep(next), owner.name() + " 生成的镜像不能直接带走");
						if (next instanceof Wheelchair) h.check(next instanceof Wheelchair.Mirror && next.unique,
								"变身生成的轮椅保留宝库装备所需的独特标记");
						if (next instanceof CardDrawer) h.check(next instanceof CardDrawer.Mirror && !CardDeck.sealedInVault(hero),
								"变出镜像时能操作牌组");
					}
				}
			} finally {
				Random.popGenerator();
			}
			h.check(seen.size() == 8, "有牌组和信仰后能变出全部八种职业物品");
		});
		h.saveAndReload();
		h.check(h.get(() -> item() != null && !ImpVaultMirror.canKeep(item())), "变身结果读档仍为库内专用");
		ImpVault.takeStatue(h);
		ImpVault.leave(h);
	}
}
