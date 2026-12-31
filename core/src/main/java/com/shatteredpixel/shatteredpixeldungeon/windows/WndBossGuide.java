package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.journal.BossRoute;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.List;
import java.util.function.BooleanSupplier;

public final class WndBossGuide {

	private WndBossGuide() {}

	private static String text(String key, Object... values) {
		return Messages.get(WndBossGuide.class, key, values);
	}

	// 领取原奖励不必选路。背包、任务与楼层都可能在弹窗期间变化，最后一次确认时再收取代价。
	public static void offer(NPC npc, int boss, Runnable normal, BooleanSupplier pay, Runnable finish) {
		List<BossRoute> routes = BossRoute.options(boss);
		if (routes.isEmpty()) {
			if (normal != null) normal.run();
			return;
		}
		Hero hero = Dungeon.hero;
		String[] choices = new String[routes.size()+1];
		choices[0] = text(normal == null ? "cancel" : "normal_" + boss);
		for (int i = 0; i < routes.size(); i++) {
			BossRoute route = routes.get(i);
			choices[i+1] = route.hasTool() ? route.title() : text("need_pick");
		}
		String title = Messages.titleCase(npc.name());
		String cost = boss == 15 ? text("cost_15", BossRoute.FAVOR) : text("cost_" + boss);
		if (routes.contains(BossRoute.DRAGON)) cost += "\n\n" + text("pick");
		final String prompt = cost;
		GameScene.show(new WndOptions.Wide(npc.sprite(), title, prompt, choices) {
			@Override protected boolean enabled(int index) {
				return index == 0 || routes.get(index-1).hasTool();
			}

			@Override protected void onSelect(int index) {
				if (index == 0) {
					if (normal != null && present(hero, npc)) normal.run();
					return;
				}
				BossRoute route = routes.get(index-1);
				GameScene.show(new WndOptions.Wide(npc.sprite(), title, text("confirm", route.title()) + "\n\n" + prompt,
						text("accept"), text("cancel")) {
					@Override protected void onSelect(int answer) {
						if (answer != 0) return;
						if (!present(hero, npc) || !route.choose(pay)) {
							GLog.w(text("unavailable"));
							return;
						}
						GLog.i(text("chosen", route.title()));
						finish.run();
					}
				});
			}
		});
	}

	static boolean present(Hero hero, NPC npc) {
		return hero != null && hero == Dungeon.hero && hero.isActive() && Dungeon.level != null
				&& npc.isActive() && Dungeon.level.mobs.contains(npc);
	}
}
