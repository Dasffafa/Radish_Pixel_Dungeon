package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.cardtrickster.DeckRestore;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CardTricksterArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.EscapeCrystal;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Scenario;

public class CardStorageRules implements Scenario {
	public String describe() { return "临时管理的存取、重复计时、扩容、普通复活和丢失计时的旧档"; }

	private static float remaining(Hero hero) {
		CardEffects.CardStorage timer = hero.buff(CardEffects.CardStorage.class);
		return timer == null ? -1 : timer.cooldown();
	}

	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.world("旧档中过长的存储计时", () -> Buff.affect(Dungeon.hero, CardEffects.CardStorage.class, 39f));
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		h.check(h.get(() -> remaining(hero) == 39), "读入旧档时保留原来的超长计时");
		CardDeck deck = hero.cardDeck;
		DeckRestore skill = new DeckRestore();
		CardTricksterArmor armor = new CardTricksterArmor();
		Card defense = new Card(CardType.DEFENSE);
		Card hormone = new Card(CardType.HORMONE);
		h.world("按下护甲技能", () -> {
			hero.armorAbility = skill;
			armor.charge = 100f;
			deck.held = defense;
			Buff.prolong(hero, CardDrawer.DrawCooldown.class, 80f);
			skill.use(armor, hero);
			h.check(armor.charge == 50 && remaining(hero) == 20 && deck.held == null
					&& deck.stored.contains(defense), "存牌消耗50充能，持续20回合");
			deck.held = hormone;
			CardEffects.playStored(hero, defense);
			skill.use(armor, hero);
			h.check(deck.held == hormone && deck.stored.contains(defense) && armor.charge == 50,
					"手中有牌不能取牌，满槽不能存牌或扣费");
			deck.held = null;
			h.require(hero.buff(CardDrawer.DrawCooldown.class).cooldown() > 0, "取牌之前仍在抽卡冷却");
		});
		h.input("冷却时打出存储卡", () -> CardEffects.playStored(hero, defense));
		h.waitReady();
		h.check(h.get(() -> hero.buff(Barrier.class) != null && deck.stored.isEmpty()), "抽卡冷却不限制打出存牌");
		h.world("再次存牌", () -> {
			Buff.prolong(hero, CardDrawer.DrawCooldown.class, 80f);
			deck.held = hormone;
			skill.use(armor, hero);
			h.check(remaining(hero) == 20, "重新存储持续20回合，实际 " + remaining(hero));
		});
		h.check(h.get(() -> "20".equals(hero.buff(CardEffects.CardStorage.class).iconTextDisplay())),
				"刚存下时倒计时与说明一致");
		h.rest(19);
		h.check(h.get(() -> remaining(hero) == 1 && deck.stored.contains(hormone)
				&& "1".equals(hero.buff(CardEffects.CardStorage.class).iconTextDisplay())),
				"十九回合后剩一回合");
		h.rest(1);
		h.check(h.get(() -> remaining(hero) == -1 && deck.stored.isEmpty() && deck.drawPile.get(0) == hormone
				&& hero.buff(Haste.class) == null), "到期归底，不会自动打出激素卡");
		h.world("点满长期存储并扩容", () -> {
			hero.talents.get(3).put(Talent.LONG_STORAGE, 4);
			hero.talents.get(3).put(Talent.BAG_EXPANSION, 1);
			armor.charge = 100f;
			deck.held = new Card(CardType.BLANK);
			skill.use(armor, hero);
			h.check(remaining(hero) == 40, "点满后可存40回合");
		});
		h.rest(3);
		h.world("第二个槽位", () -> {
			deck.held = new Card(CardType.SPIN);
			skill.use(armor, hero);
			h.check(deck.stored.size() == 2 && remaining(hero) == 40, "续存刷新共用时限，不把剩余时间相加");
			float before = remaining(hero);
			EscapeCrystal.refreshHero(hero);
			h.check(remaining(hero) == before, "宝库重整状态不会翻倍或清除存储时间");
		});
		int total = h.get(deck::totalSize);
		h.world("未祝福十字架复活", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(5);
		h.check(h.get(() -> remaining(hero) > 0 && remaining(hero) <= 40 && deck.stored.size() == 2),
				"普通复活后仍保留存牌和倒计时，剩余 " + h.get(() -> remaining(hero)));
		h.saveAndReload();
		h.check(h.get(() -> remaining(Dungeon.hero) > 0 && Dungeon.hero.cardDeck.stored.size() == 2
				&& Dungeon.hero.cardDeck.totalSize() == total), "有计时的存档正常保留存牌");
		h.world("模拟复活后计时丢失的旧档", () -> Buff.detach(Dungeon.hero, CardEffects.CardStorage.class));
		h.saveAndReload();
		h.check(h.get(() -> {
			CardDeck restored = Dungeon.hero.cardDeck;
			return restored.stored.isEmpty() && restored.totalSize() == total && restored.drawPile.get(0).type == CardType.SPIN;
		}), "计时丢失的存牌只归底一次，牌数不变");
	}
}
