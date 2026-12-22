package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HeroSelectScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndHeroInfo;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoSubclass;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoImpSuperTalent;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoTalent;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.ui.Component;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.Arrays;
import java.util.List;

public class SubclassPreview implements Scenario {
	public String describe() { return "无徽章时从职业介绍打开转职及天赋"; }

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.CARDTRICKSTER);
		String version = Game.version;
		h.get(() -> {
			Game.version = version.replace("-INDEV", "");
			Game.switchScene(HeroSelectScene.class);
			return null;
		});
		h.frames(30);
		h.require(Game.scene() instanceof HeroSelectScene && Dungeon.hero == null, "在实际选角场景查看职业资料");
		h.require(!Badges.isUnlocked(Badges.Badge.BOSS_SLAIN_2), "测试档未击败第二位首领");
		try {
			for (Languages language : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
				for (HeroClass cls : HeroClasses.ALL) {
					WndHeroInfo info = h.get(() -> {
						if (Messages.lang() != language) Messages.setup(language);
						HeroClass[] choices = Reflect.getStatic(HeroSelectScene.class, "heroClasses");
						Reflect.setStatic(HeroSelectScene.class, "heroClassIndex", Arrays.asList(choices).indexOf(cls));
						Reflect.call(Game.scene(), "setSelectedHero", new Class<?>[0]);
						h.check(GamesInProgress.selectedClass == cls, "选中 " + cls.name());
						IconButton show = Reflect.get(Game.scene(), "infoButton");
						WndHeroInfo window = open(show, WndHeroInfo.class);
						window.select(1);
						Component tab = Reflect.get(window, "talentInfo");
						TalentsPane first = Reflect.get(tab, "talentPane");
						List<TalentsPane.TalentTierPane> panes = Reflect.get(first, "panes");
						h.check(tab.visible && tab.active && (cls == HeroClasses.JUMBLE || panes.size() == 2),
								cls.name() + " 不受徽章限制查看前两阶");
						for (TalentsPane.TalentTierPane pane : panes) checkTalents(h, pane);
						window.select(2);
						return window;
					});
					h.frames(2);
					IconButton[] buttons = h.get(() -> {
						Component page = Reflect.get(info, "subclassInfo");
						h.check(page.visible && page.active && fits(info), language + " " + cls.name() + " 转职页高度 " + info.camera.height + "/" + PixelScene.uiCamera.height);
						IconButton[] details = Reflect.get(page, "subClsInfos");
						checkButtons(h, page, details);
						return details;
					});
					HeroSubClass[] subs = cls.subClasses();
					h.check(buttons.length == subs.length, "每个转职都有详情按钮");
					if (cls == HeroClasses.CARDTRICKSTER) h.screenshot(language + "-subclasses");
					for (int i = 0; i < buttons.length; i++) {
						IconButton button = buttons[i];
						HeroSubClass sub = subs[i];
						WndInfoSubclass detail = h.get(() -> {
							WndInfoSubclass view = open(button, WndInfoSubclass.class);
							h.check(fits(view), language + " " + sub.name() + " 窗口高度 " + view.camera.height + " / " + PixelScene.uiCamera.height);
							if (cls != HeroClasses.JUMBLE && sub != HeroSubClasses.DICE_MAGE) {
								List<Gizmo> children = Reflect.get(view, "members");
								TalentsPane.TalentTierPane pane = (TalentsPane.TalentTierPane) children.stream()
										.filter(g -> g instanceof TalentsPane.TalentTierPane).findFirst().orElseThrow();
								checkTalents(h, pane);
							}
							return view;
						});
						if (cls == HeroClasses.CARDTRICKSTER && i == 0) {
							h.frames(2);
							h.screenshot(language + "-talents");
						}
						h.get(() -> {
							detail.hide();
							return null;
						});
					}
					h.get(() -> {
						for (int slot : new int[]{3, 4}) {
							boolean armor = slot == 3;
							info.select(slot);
							Component tab = Reflect.get(info, armor ? "abilityInfo" : "impSuperTalentInfo");
							IconButton[] details = Reflect.get(tab, armor ? "abilityInfos" : "subClsInfos");
							h.check(tab.visible && tab.active, cls.name() + " 可查看" + (armor ? "护甲技能" : "恶魔之力"));
							checkButtons(h, tab, details);
							for (IconButton button : details) {
								Window detail = armor ? open(button, WndInfoArmorAbility.class) : open(button, WndInfoImpSuperTalent.class);
								h.check(fits(detail), language + " " + cls.name() + " " + slot + " 详情高度 " + detail.camera.height);
								List<Gizmo> children = Reflect.get(detail, "members");
								for (Gizmo g : children) {
									if (g instanceof TalentsPane.TalentTierPane) checkTalents(h, (TalentsPane.TalentTierPane) g);
								}
								detail.hide();
							}
						}
						info.hide();
						return null;
					});
				}
			}
		} finally {
			h.get(() -> {
				Game.version = version;
				Messages.setup(Languages.CHINESE);
				return null;
			});
		}
		h.check(!Badges.isUnlocked(Badges.Badge.BOSS_SLAIN_2), "查看资料不发放徽章");
	}

	private static <T extends Window> T open(Component button, Class<T> type) {
		Reflect.call(button, "onClick", new Class<?>[0]);
		List<Gizmo> children = Reflect.get(Game.scene(), "members");
		for (Gizmo child : children) if (type.isInstance(child)) return type.cast(child);
		throw new AssertionError("未打开 " + type.getSimpleName());
	}

	private static void checkTalents(H h, TalentsPane.TalentTierPane pane) {
		List<TalentButton> buttons = Reflect.get(pane, "buttons");
		for (TalentButton button : buttons) {
			WndInfoTalent talent = open(button, WndInfoTalent.class);
			h.check(fits(talent), "天赋 " + Reflect.<Talent>get(button, "talent").name() + " 详情高度 " + talent.camera.height);
			talent.hide();
		}
	}

	private static void checkButtons(H h, Component tab, IconButton[] buttons) {
		float bottom = 0;
		for (IconButton button : buttons) {
			h.check(button.top() >= bottom && button.bottom() <= tab.height() && button.right() <= tab.width(),
					"详情按钮范围 " + button.top() + "–" + button.bottom() + " 与相邻按钮不重叠");
			bottom = button.bottom();
		}
	}

	private static boolean fits(Window window) {
		return window.camera.height <= PixelScene.uiCamera.height && window.camera.width <= PixelScene.uiCamera.width;
	}
}
