package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.KickTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoBuff;
import rpdtest.H;
import rpdtest.Scenario;

import static rpdtest.scenarios.EnchantmentText.readable;

public class KnightKickText implements Scenario {
	public String describe() { return "检查小骑士踹飞的中英文按钮、状态说明和战斗日志"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		Arena.dummy(h, Arena.c(12, 10));
		Arena.dummy(h, Arena.c(10, 8));
		Arena.dummy(h, Arena.c(8, 10));
		Arena.dummy(h, Arena.c(10, 12));
		h.world("切换到小骑士", () -> {
			Dungeon.hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			KickTracker.checkKick(Dungeon.hero);
		});
		h.require(h.get(() -> Dungeon.hero.buff(KickTracker.class) != null), "获得踹飞");
		for (Languages language : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("四名敌人时查看踹飞", () -> {
				Messages.setup(language);
				KickTracker kick = Dungeon.hero.buff(KickTracker.class);
				boolean chinese = language == Languages.CHINESE;
				String desc = kick.desc();
				String result = Messages.get(kick, "kicked", 5);
				String cost = chinese ? "1 回合" : "1 turn";
				for (String value : new String[]{kick.name(), kick.actionName(), desc,
						Messages.get(kick, "not_enough_enemies"), result}) {
					h.check(readable(value, chinese), language + " " + value);
				}
				h.check(desc.contains(chinese ? "4 个敌人" : "4 enemies") && result.contains("5"), "显示实际敌人数");
				h.check(desc.contains(cost) && HeroSubClasses.LITTLE_KNIGHT.desc().contains(cost), "两处标明踹飞耗时");
				GameScene.show(new WndInfoBuff(kick));
			});
			h.frames(14);
			h.screenshot(language.name() + "-kick");
			h.closeWindows();
		}
		h.world("使用踹飞", () -> {
			float before = Dungeon.hero.cooldown();
			Dungeon.hero.buff(KickTracker.class).doAction();
			h.check(Math.abs(Dungeon.hero.cooldown() - before - 1f) < 0.001f, "踹飞耗时一回合");
			h.check(Dungeon.hero.buff(KickTracker.class) == null, "使用后移除踹飞");
		});
	}
}
