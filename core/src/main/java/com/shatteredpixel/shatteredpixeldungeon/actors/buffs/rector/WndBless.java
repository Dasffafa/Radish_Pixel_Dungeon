package com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.Belief.SkillList;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTitledMessage;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.utils.DeviceCompat;

import static com.shatteredpixel.shatteredpixeldungeon.Dungeon.hero;

public class WndBless extends Window {
	private static final int WIDTH = 120;
	private static final int SIZE = 20;
	private final Belief belief;
	private final boolean preview;

	public WndBless(Belief belief) {
		this(belief, false);
	}

	private WndBless(Belief belief, boolean preview) {
		this.belief = belief;
		this.preview = preview;
		IconTitle title = new IconTitle(preview ? Icons.INFO.get() : new HeroIcon(HeroIcon.BLESS),
				preview ? Messages.get(this, "info_title") : Messages.titleCase(belief.actionName()));
		title.setRect(0, 0, WIDTH - 18, 0);
		add(title);

		IconButton toggle = new IconButton(preview ? new HeroIcon(HeroIcon.BLESS) : Icons.INFO.get()) {
			@Override protected void onClick() {
				hide();
				GameScene.show(new WndBless(belief, !preview));
			}
		};
		toggle.setRect(WIDTH - 16, 0, 16, 16);
		add(toggle);

		String hint = preview ? "info_hint" : DeviceCompat.isDesktop() ? "desktop_hint" : "mobile_hint";
		String faith = Messages.get(this, "faith", belief.displayedCredibility());
		RenderedTextBlock text = PixelScene.renderTextBlock(faith + "\n" + Messages.get(this, hint), 6);
		text.maxWidth(WIDTH);
		text.setPos(0, title.bottom() + 4);
		add(text);

		boolean executor = hero.hasSubClass(HeroSubClasses.DEAD_KNIGHT);
		boolean battle = hero.hasSubClass(HeroSubClasses.BATTLEPREIST);
		int top = (int) Math.ceil(text.bottom()) + 4;
		addRow(top, new PrayerButton(SkillList.CORRECT, new RectorSkills.CORRECT()),
				executor ? new PrayerButton(SkillList.DEADKILL, new RectorSkills.APOWER())
						: new PrayerButton(SkillList.LIGHTIMUEE, new RectorSkills.LIGHTIMUEE()),
				executor ? new PrayerButton(SkillList.BACK, new RectorSkills.BACKMESSAGE())
						: new PrayerButton(SkillList.CLEAN, new RectorSkills.CLEAN()),
				executor ? new PrayerButton(SkillList.ENDDEAD, new RectorSkills.DEADMODE())
						: battle ? new PrayerButton(SkillList.BATTLE, new RectorSkills.BLESS())
						: new PrayerButton(SkillList.PRAYERS, new RectorSkills.PRAYERS()));
		top += SIZE;
		if (hero.hasSubClass(HeroSubClasses.REDCARDINAL)) {
			ColorBlock line = new ColorBlock(WIDTH, 1, 0xFF000000);
			line.y = top + 2;
			add(line);
			addRow(top + 5, new PrayerButton(SkillList.HOLYFIRE, new RectorSkills.HOLYFIRE()),
					new PrayerButton(SkillList.HOLYLAND, new RectorSkills.HOLYLAND()));
			top += SIZE + 5;
		} else if (executor) {
			StyledButton mode = new StyledButton(Chrome.Type.RED_BUTTON,
					Messages.get(this, hero.rectorDeadKngithDeadMode ? "mode_d" : "mode_s")) {
				@Override protected void onClick() { showModes(); }
			};
			mode.setRect(10, top + 5, WIDTH - 20, 18);
			add(mode);
			top += 23;
		}
		resize(WIDTH, top);
		if (SPDSettings.interfaceSize() != 2) {
			offset(0, Math.max(0, (GameScene.uiCamera.height - height) / 2 - 30));
		}
	}

	private void addRow(int top, PrayerButton... row) {
		int left = (WIDTH - (SIZE + 4) * row.length + 4) / 2;
		for (PrayerButton button : row) {
			button.setRect(left, top, SIZE, SIZE);
			add(button);
			left += SIZE + 4;
		}
	}

	private void showModes() {
		if (preview) {
			GameScene.show(new WndTitledMessage(new ItemSprite(ItemSpriteSheet.DEADMODE),
					Messages.get(this, "mode_info"), Messages.get(this, "mode_desc")));
			return;
		}
		GameScene.show(new WndOptions(new ItemSprite(ItemSpriteSheet.DEADMODE),
				Messages.get(this, "mode"), Messages.get(this, "mode_desc"),
				Messages.get(this, "okay"), Messages.get(this, "cancel")) {
			@Override protected void onSelect(int index) {
				if (index != 0 && index != 1) return;
				hero.rectorDeadKngithDeadMode = index == 0;
				WndBless.this.hide();
				if (index == 0) GLog.n(Messages.get(WndBless.class, "dead"));
				else GLog.p(Messages.get(WndBless.class, "normal"));
			}
		});
	}

	public class PrayerButton extends IconButton {
		private final SkillList skill;
		private final RectorSkills entry;
		private final NinePatch bg;

		PrayerButton(SkillList skill, RectorSkills entry) {
			super(new ItemSprite(entry));
			this.skill = skill;
			this.entry = entry;
			bg = Chrome.get(Chrome.Type.TOAST);
			addToBack(bg);
			refresh();
		}

		@Override protected void layout() {
			super.layout();
			if (bg != null) {
				bg.size(width, height);
				bg.x = x;
				bg.y = y;
			}
		}

		private void refresh() {
			icon.alpha(preview || belief.canCast(skill) ? 1f : 0.3f);
		}

		@Override protected void onPointerUp() {
			super.onPointerUp();
			refresh();
		}

		@Override protected void onClick() {
			if (preview) {
				showInfo();
			} else if (!belief.canCast(skill)) {
				boolean cooling = belief.canUseTalent(skill) && hero.buff(Talent.NoBeliefUsedCooldown.class) != null;
				GLog.n(Messages.get(WndBless.class, cooling ? "not_talent" : "not_enough_credibility"));
			} else {
				WndBless.this.hide();
				belief.useSkills(skill);
			}
		}

		@Override protected boolean onLongClick() {
			showInfo();
			return true;
		}

		@Override protected void onRightClick() {
			showInfo();
		}

		private void showInfo() {
			String detail = entry.desc();
			if (belief.credibility < skill.cost && belief.canCast(skill)) {
				detail += "\n\n" + Messages.get(WndBless.class, "free", belief.freeCooldown());
			}
			GameScene.show(new WndTitledMessage(new ItemSprite(entry), Messages.titleCase(entry.name()), detail));
		}

		@Override protected String hoverText() {
			return "_" + Messages.titleCase(entry.name()) + "_\n" + Messages.get(WndBless.class, "cost", skill.cost);
		}
	}
}
