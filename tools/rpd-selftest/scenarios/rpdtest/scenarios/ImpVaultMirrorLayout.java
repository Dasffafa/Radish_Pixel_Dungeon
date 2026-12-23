package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VaultMirror;
import com.shatteredpixel.shatteredpixeldungeon.items.cards.CardDrawer;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultMirrorLayout implements Scenario {
	public String describe() { return "杂散及八职业黑镜中英文确认框、取消重开"; }

	public void run(H h) {
		h.newGame(HeroClasses.JUMBLE, "RPDTEST");
		ImpVault.enterFromMain(h, 19);
		Languages original = h.get(Messages::lang);
		VaultMirror mirror = h.get(ImpVaultMirror::mirror);
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			for (HeroClass heroClass : HeroClasses.ALL) {
				if (heroClass == HeroClasses.JUMBLE) continue;
				for (boolean jumble : new boolean[]{false, true}) {
					String tag = lang.name() + (jumble ? "-JUMBLE-" : "-") + heroClass.name();
					h.world(tag, () -> {
						Messages.setup(lang);
						Dungeon.hero.heroClass = jumble ? HeroClasses.JUMBLE : heroClass;
						mirror.createReward(heroClass);
						String text = Reflect.call(mirror, "sceneText", new Class[]{Hero.class}, Dungeon.hero);
						h.check(!text.contains("!!!") && !text.contains("%s") && (!jumble || text.contains(mirror.reward.name())),
								tag + " 对应物品文案完整");
						if (!jumble && heroClass == HeroClasses.MOONLIGHT) {
							h.check(text.contains(lang == Languages.CHINESE ? "庭院" : "courtyard"), tag + " 月华的庭院");
						}
						if (!jumble && heroClass == HeroClasses.CARDTRICKSTER) {
							h.check(text.contains("_" + mirror.reward.name() + "_") && !text.contains("__"),
									tag + " 强调抽卡器名称");
							String info = mirror.reward.desc();
							h.check(!info.contains("!!!") && !info.equals(Messages.get(CardDrawer.class, "desc"))
									&& info.contains(lang == Languages.CHINESE ? "宝库" : "vault"), tag + " 单独说明临时牌组");
						}
						mirror.interact(Dungeon.hero);
					});
					h.frames(4);
					WndOptions window = h.findWindow(WndOptions.class);
					h.require(window != null, "黑镜确认框已出现");
					h.check(h.get(() -> window.camera.height <= PixelScene.uiCamera.height && window.camera.width <= PixelScene.uiCamera.width),
							tag + " " + window.camera.width + "x" + window.camera.height + " / " + PixelScene.uiCamera.width + "x" + PixelScene.uiCamera.height);
					if (heroClass == HeroClasses.MAGE || heroClass == HeroClasses.CARDTRICKSTER
							|| heroClass == HeroClasses.MOONLIGHT) h.screenshot(tag);
					h.world("取消领取", window::onBackPressed);
					h.frames(4);
					h.check(h.get(() -> mirror.reward != null), "取消仍保留奖励");
				}
			}
		}
		h.world("恢复语言", () -> Messages.setup(original));
	}
}
