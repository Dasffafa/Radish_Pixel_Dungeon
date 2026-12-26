package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.TalentSet;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoImpSuperTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoSubclass;
import com.watabou.noosa.Image;
import java.util.LinkedHashSet;
import rpdtest.H;
import rpdtest.HarnessLogger;
import rpdtest.Scenario;

public class HeroClassWindows implements Scenario {
	@Override
	public String describe() {
		return "杂散和工程师的职业介绍、天赋、转职与护甲技能窗口可显示且图文逐段对应";
	}

	private static boolean valid(String text) {
		return text != null && !text.isEmpty() && !text.contains(Messages.NO_TEXT_FOUND);
	}

	private static void checkTalents(H h, LinkedHashSet<Talent> unique, Talent[] talents) {
		for (Talent talent : talents) {
			if (unique.add(talent)) {
				h.check(valid(talent.title()) && valid(talent.desc()) && valid(talent.desc(true)),
						"天赋原说明与蜕变说明 " + talent.name());
			}
		}
	}

	@Override
	public void run(H h) {
		h.newGameInArena(HeroClasses.ENGINEER, "RPDTEST");
		inspect(h, "zh");
		h.world("切换英文", () -> Messages.setup(Languages.ENGLISH));
		inspect(h, "en");
		h.world("恢复中文", () -> Messages.setup(Languages.CHINESE));
		h.check(HarnessLogger.missingTextKeys().isEmpty(), "没有缺失的说明键 " + HarnessLogger.missingTextKeys());
	}

	private static void inspect(H h, String language) {
		LinkedHashSet<Talent> unique = new LinkedHashSet<>();
		for (HeroClass cls : new HeroClass[]{HeroClasses.ENGINEER, HeroClasses.JUMBLE}) {
			String name = language + (cls == HeroClasses.ENGINEER ? "-engineer" : "-jumble");
			h.world("职业介绍 " + name, () -> {
				WndHeroInfo window = new WndHeroInfo(cls);
				GameScene.show(window);
				Object details = rpdtest.Reflect.get(window, "heroInfo");
				Image[] icons = rpdtest.Reflect.get(details, "icons");
				Object[] lines = rpdtest.Reflect.get(details, "info");
				h.check(icons.length == lines.length, name + " 各段说明均有一个图标");
				h.check(valid(cls.title()) && valid(cls.desc()) && valid(cls.shortDesc()), name + " 职业说明齐全");
				TalentSet set = cls.talentSet();
				checkTalents(h, unique, set.getTier1());
				checkTalents(h, unique, set.getTier2());
				checkTalents(h, unique, set.getTier3());
				checkTalents(h, unique, set.getTier4());
			});
			h.frames(4);
			h.screenshot(name + "-intro");
			h.closeInfoWindows();
			for (HeroSubClass sub : cls.subClasses()) {
				h.world("转职介绍 " + sub.name(), () -> {
					h.check(valid(sub.title()) && valid(sub.shortDesc()) && valid(sub.desc()), "转职说明 " + sub.name());
					GameScene.show(new WndInfoSubclass(cls, sub));
					checkTalents(h, unique, sub.subclassT3());
				});
				h.frames(3);
				h.screenshot(name + "-" + sub.name());
				h.closeInfoWindows();
				h.world("恶魔之力 " + sub.name(), () -> {
					GameScene.show(new WndInfoImpSuperTalent(cls, sub));
					checkTalents(h, unique, sub.subclassT4());
				});
				h.frames(2);
				h.closeInfoWindows();
			}
			for (ArmorAbility ability : cls.armorAbilities()) {
				h.world("护甲技能 " + ability.getClass().getSimpleName(), () -> {
					h.check(valid(ability.name()) && valid(ability.desc()) && valid(ability.shortDesc()),
							"护甲技能说明 " + ability.getClass().getSimpleName());
					GameScene.show(new WndInfoArmorAbility(cls, ability));
					checkTalents(h, unique, ability.talents());
				});
				h.frames(3);
				h.screenshot(name + "-" + ability.getClass().getSimpleName());
				h.closeInfoWindows();
			}
		}
		h.note("检查了 " + unique.size() + " 种不同天赋");
		h.check(h.get(() -> Dungeon.hero.isAlive()), "查看介绍未影响英雄状态");
	}
}
