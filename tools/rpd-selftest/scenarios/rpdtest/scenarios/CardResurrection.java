package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDeck;
import com.shatteredpixel.shatteredpixeldungeon.items.LostBackpack;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CardAutoDraw;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeldCardTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LostInventory;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.Card;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardType;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ActionIndicator;
import com.watabou.noosa.Game;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class CardResurrection implements Scenario {
	@Override
	public String describe() {
		return "戏卡者复活后保留手牌按钮和自动抽牌，旧档能继续出牌";
	}

	private static boolean hasButton(Hero hero) {
		HeldCardTracker tracker = hero.buff(HeldCardTracker.class);
		return tracker != null && ActionIndicator.action == tracker && ActionIndicator.count() == 1;
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		h.world("创建未抽过牌的旧档", () -> {
			Buff.detach(Dungeon.hero, CardAutoDraw.class);
			h.require(Dungeon.hero.cardDeck.held == null && Dungeon.hero.cardDeck.drawCountThisCycle == 0,
					"未使用的起始牌组");
		});
		h.saveAndReload();
		Hero hero = Dungeon.hero;
		h.check(h.get(() -> hero.cardDeck.held == null && hero.buff(CardAutoDraw.class) == null),
				"未使用的牌组不额外启动自动抽牌");
		h.world("抽到防御卡", () -> {
			h.require(CardDrawer.drawCard(hero), "可主动抽牌");
			hero.cardDeck.held.type = CardType.DEFENSE;
		});
		Card card = hero.cardDeck.held;
		int total = hero.cardDeck.totalSize();
		h.require(h.get(() -> hasButton(hero)), "复活前有一个出牌按钮");
		h.world("普通十字架的复活场景", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.frames(5);
		h.check(h.get(() -> hero.buff(LostInventory.class) != null && hero.cardDeck.held == card
				&& hero.cardDeck.totalSize() == total), "丢失背包期间手牌和牌数不变");
		h.check(h.get(() -> hasButton(hero)), "复活后右侧出牌按钮可用");
		h.check(h.get(() -> hero.buff(CardAutoDraw.class) != null), "复活后保留自动抽牌");
		if (h.get(() -> hasButton(hero))) {
			h.input("点击复活后的出牌按钮", () ->
					Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
			h.waitReady();
			h.check(h.get(() -> hero.buff(Barrier.class) != null && hero.cardDeck.held != card),
					"复活后不进背包即可打出原防御卡");
		}
		h.world("旧档已遗失出牌按钮及自动抽牌", () -> {
			Buff.detach(hero, Barrier.class);
			if (hero.cardDeck.held == null) hero.cardDeck.draw();
			hero.cardDeck.held.type = CardType.DEFENSE;
			Buff.detach(hero, HeldCardTracker.class);
			Buff.detach(hero, CardAutoDraw.class);
		});
		h.saveAndReload();
		Hero loaded = Dungeon.hero;
		h.check(h.get(() -> hasButton(loaded) && loaded.cardDeck.held.type == CardType.DEFENSE
				&& loaded.buff(CardAutoDraw.class) != null), "读旧档恢复原手牌按钮与自动抽牌");
		h.world("重复抽卡", () -> h.check(!CardDrawer.drawCard(loaded) && hasButton(loaded)
				&& loaded.cardDeck.totalSize() == total, "不多抽、按钮不重复"));
		Card restored = loaded.cardDeck.held;
		h.input("点击读档后恢复的出牌按钮", () ->
				Reflect.call(Reflect.get(Game.scene(), "action"), "onClick", new Class<?>[0]));
		h.waitReady();
		h.check(h.get(() -> loaded.buff(Barrier.class) != null && loaded.cardDeck.held != restored
				&& (loaded.cardDeck.held == null || loaded.cardDeck.held.type == CardType.BLANK)), "防御卡正常出牌");
		h.rest(12);
		h.check(h.get(() -> loaded.cardDeck.held != null && hasButton(loaded)
				&& loaded.cardDeck.totalSize() == total), "后续自动抽牌仍只有一个出牌按钮");
		int pack = h.get(() -> {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.peek() instanceof LostBackpack) return heap.pos;
			}
			return -1;
		});
		h.require(pack >= 0, "找到第一次复活丢下的背包");
		h.placeHero(pack);
		h.tap(pack);
		h.waitReady();
		h.require(h.get(() -> !loaded.belongings.lostInventory()), "取回第一次复活的背包");
		h.world("第二次使用普通十字架", () -> {
			InterlevelScene.mode = InterlevelScene.Mode.RESURRECT;
			Game.switchScene(InterlevelScene.class);
		});
		h.waitReady();
		h.check(h.get(() -> loaded.belongings.lostInventory() && CardDeck.canPlay(loaded, loaded.cardDeck.held)
				&& hasButton(loaded)), "第二次丢包仍能使用原手牌");
		h.saveAndReload();
		h.check(h.get(() -> CardDeck.canPlay(Dungeon.hero, Dungeon.hero.cardDeck.held)
				&& hasButton(Dungeon.hero) && Dungeon.hero.belongings.getAllItems(CardDrawer.class).size() == 1),
				"第二次丢包读档后抽卡器和手牌按钮仍唯一");
		for (int cycle : new int[]{0, 1}) {
			h.world("模拟已出牌但丢失自动抽牌的旧档", () -> {
				Hero current = Dungeon.hero;
				current.cardDeck.playDone(current.cardDeck.held);
				current.cardDeck.drawCountThisCycle = cycle == 0 ? 1 : 0;
				current.cardDeck.cycles = cycle;
				HeldCardTracker.clear(current);
				Buff.detach(current, CardAutoDraw.class);
				CardDrawer.cancelCooldown(current);
				Buff.affect(current, CardDrawer.DrawCooldown.class, 4f);
			});
			h.saveAndReload();
			h.check(h.get(() -> Dungeon.hero.buff(CardAutoDraw.class) != null
					&& Dungeon.hero.cardDeck.held == null && ActionIndicator.count() == 0),
					"空手旧档恢复自动抽牌且遵守剩余冷却，轮次 " + cycle);
			h.rest(6);
			h.check(h.get(() -> Dungeon.hero.cardDeck.held != null && hasButton(Dungeon.hero)
					&& Dungeon.hero.cardDeck.totalSize() == total), "冷却结束自动补牌，轮次 " + cycle);
		}
	}
}
