package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.TalentRequirement;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import rpdtest.H;
import rpdtest.Scenario;

public class JumbleFirstDrawer implements Scenario {
	public String describe() { return "杂散先放下变身得到的抽卡器，再首次点天赋，不能复制原件"; }

	public void run(H h) {
		ImpVaultMirrorJumble.warriorLoadout(h);
		CardDrawer drawer = h.give(new CardDrawer());
		h.require(h.get(() -> Dungeon.hero.cardDeck == null), "杂散拿到抽卡器后尚未打开牌组");
		h.useAndWait(drawer, Item.AC_DROP);
		h.world("没有牌组时首次点卡牌天赋", () -> {
			Hero hero = Dungeon.hero;
			h.require(hero.talentRequirementItems.contains(CardDrawer.class.getName()), "放下杂散的抽卡器会登记原件");
			hero.talents.get(2).put(Talent.CARD_ENCHANT, 1);
			TalentRequirement.sync(hero);
			h.check(hero.cardDeck != null && hero.belongings.getItem(CardDrawer.class) == null
					&& Dungeon.level.heaps.get(hero.pos).peek() == drawer, "仅初始化牌组，不复制放下的抽卡器");
		});
		h.saveAndReload();
		h.check(h.get(() -> !CardDeck.available(Dungeon.hero)), "读档后须先拾回抽卡器");
		h.tap(h.heroPos());
		h.waitReady();
		h.world("拾回杂散的原件", () -> {
			int count = 0;
			for (Item item : Dungeon.hero.belongings) if (item instanceof CardDrawer) count++;
			h.check(count == 1 && CardDeck.available(Dungeon.hero), "只有一件，能正常抽牌");
		});
	}
}
