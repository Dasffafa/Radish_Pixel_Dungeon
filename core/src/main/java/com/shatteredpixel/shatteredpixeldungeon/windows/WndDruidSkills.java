package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.Druid;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.DeviceCompat;

import java.util.ArrayList;

/**
 * 德鲁伊法术书。
 *
 * 布局与破碎的 {@code WndClericSpells} 一致：120 宽，法术按阶分行，
 * 每行居中排列 20×20 图标；右上角按钮在「施放 / 说明」之间切换；
 * 点图标直接施放，长按或右键查看说明。
 */
public class WndDruidSkills extends Window {

	protected static final int WIDTH = 120;
	public static int BTN_SIZE = 20;

	private static final String[] KEYS = {
			"boar", "wolves", "bear", "oak_sage", "vines",
			"sunflower", "enchant_arrow", "firestorm", "thundercloud", "cataclysm"
	};
	private static final Druid.Animal[] ANIMALS = { Druid.Animal.BOAR, Druid.Animal.WOLVES, Druid.Animal.BEAR };
	private static final int[] OTHER_COSTS = { 15, 10, 30, 5, 10, 16, 30 };
	// 与 KEYS 一一对应，每个召唤物/法术用各自的图标
	private static final String[] ICONS = {
			HeroIcon.DRUID_BOAR, HeroIcon.DRUID_WOLVES, HeroIcon.DRUID_BEAR,
			HeroIcon.DRUID_OAK_SAGE, HeroIcon.DRUID_VINES, HeroIcon.DRUID_SUNFLOWER,
			HeroIcon.DRUID_ENCHANT_ARROW, HeroIcon.DRUID_FIRESTORM,
			HeroIcon.DRUID_THUNDERCLOUD, HeroIcon.DRUID_CATACLYSM
	};
	private static final int[][] TIERS = {
			{ 0, 1, 2 },
			{ 3, 4, 5 },
			{ 6, 7, 8, 9 }
	};

	// 按钮、长按说明和施法共用当前消耗，不能把队伍变化前的价格缓存下来。
	private static int realCost( int index ) {
		Hero hero = Dungeon.hero;
		if (index < ANIMALS.length) return ANIMALS[index].cost( hero );
		int base = OTHER_COSTS[index - ANIMALS.length];
		return index >= 6 ? (int) Druid.spellCost( hero, base ) : base;
	}

	private String descOf( int index ) {
		return Messages.get( this, KEYS[index] + ".desc" )
				+ "\n\n" + Messages.get( this, "cost", realCost( index ) );
	}

	private final Druid.DruidEnergy energy;

	public WndDruidSkills( Druid.DruidEnergy energy, boolean info ) {
		this.energy = energy;

		IconTitle title;
		if (!info) {
			title = new IconTitle( new HeroIcon( HeroIcon.DRUID_SKILL ),
					Messages.titleCase( Messages.get( this, "cast_title" ) ) );
		} else {
			title = new IconTitle( Icons.INFO.get(),
					Messages.titleCase( Messages.get( this, "info_title" ) ) );
		}
		title.setRect( 0, 0, WIDTH, 0 );
		add( title );

		IconButton btnInfo = new IconButton( info ? new HeroIcon( HeroIcon.DRUID_SKILL ) : Icons.INFO.get() ) {
			@Override
			protected void onClick() {
				GameScene.show( new WndDruidSkills( energy, !info ) );
				hide();
			}
		};
		btnInfo.setRect( WIDTH - 16, 0, 16, 16 );
		add( btnInfo );

		RenderedTextBlock msg;
		if (info) {
			msg = PixelScene.renderTextBlock( Messages.get( this, "info_desc" ), 6 );
		} else {
			// 向下取整，和快捷栏按钮上的数字一致；四舍五入会出现「显示 12 却放不出 12 点的法术」
			String energyLine = Messages.get( this, "energy",
					(int) Druid.energy( Dungeon.hero ), (int) Druid.maxEnergy( Dungeon.hero ) );
			String hint = DeviceCompat.isDesktop()
					? Messages.get( this, "cast_desc_desktop" )
					: Messages.get( this, "cast_desc_mobile" );
			msg = PixelScene.renderTextBlock( energyLine + "\n" + hint, 6 );
		}
		msg.maxWidth( WIDTH );
		msg.setPos( 0, title.bottom() + 4 );
		add( msg );

		int top = (int) msg.bottom() + 4;

		for (int t = 0; t < TIERS.length; t++) {
			if (t > 0) {
				top += BTN_SIZE + 2;
				ColorBlock sep = new ColorBlock( WIDTH, 1, 0xFF000000 );
				sep.y = top;
				add( sep );
				top += 3;
			}

			ArrayList<IconButton> btns = new ArrayList<>();
			for (int idx : TIERS[t]) {
				IconButton b = new SpellButton( idx, info );
				add( b );
				btns.add( b );
			}

			int left = 2 + (WIDTH - btns.size() * (BTN_SIZE + 4)) / 2;
			for (IconButton b : btns) {
				b.setRect( left, top, BTN_SIZE, BTN_SIZE );
				left += (int) b.width() + 4;
			}
		}

		int bottom = top + BTN_SIZE;
		if (Dungeon.hero.hasTalent( Talent.REGROUP )) {
			Talent.RegroupCooldown cd = Dungeon.hero.buff( Talent.RegroupCooldown.class );
			String label = Messages.titleCase( Talent.REGROUP.title() );
			if (!info && cd != null) label += " (" + cd.iconTextDisplay() + ")";
			RedButton recall = new RedButton( label ) {
				@Override
				protected void onClick() {
					if (info || cd != null) {
						showTalent();
						return;
					}
					hide();
					Hero hero = Dungeon.hero;
					if (Druid.regroup( hero )) {
						hero.sprite.operate( hero.pos );
						hero.spendAndNext( 1f );
					} else {
						GLog.i( Messages.get( WndDruidSkills.this, "no_regroup" ) );
					}
				}

				@Override
				protected boolean onLongClick() {
					showTalent();
					return true;
				}

				@Override
				protected void onRightClick() {
					showTalent();
				}

				private void showTalent() {
					GameScene.show( new WndInfoTalent( Talent.REGROUP, Dungeon.hero.pointsInTalent( Talent.REGROUP ), null ) );
				}
			};
			recall.icon( new TalentIcon( Talent.REGROUP ) );
			recall.setRect( 0, bottom + 4, WIDTH, BTN_SIZE );
			add( recall );
			bottom = (int) recall.bottom();
		}
		resize( WIDTH, bottom );

		if (SPDSettings.interfaceSize() != 2) {
			offset( 0, (int) (GameScene.uiCamera.height / 2 - 30 - height / 2) );
		}
	}

	public class SpellButton extends IconButton {

		private final int index;
		private final boolean info;
		private NinePatch bg;

		public SpellButton( int index, boolean info ) {
			super( new HeroIcon( ICONS[index] ) );
			this.index = index;
			this.info = info;

			if (!canCast()) {
				icon.alpha( 0.3f );
			}

			bg = Chrome.get( Chrome.Type.TOAST );
			addToBack( bg );
		}

		private boolean canCast() {
			return Druid.energy( Dungeon.hero ) >= realCost( index );
		}

		@Override
		protected void onPointerUp() {
			super.onPointerUp();
			icon.alpha( canCast() ? 1f : 0.3f );
		}

		@Override
		protected void layout() {
			super.layout();
			if (bg != null) {
				bg.size( width, height );
				bg.x = x;
				bg.y = y;
			}
		}

		@Override
		protected void onClick() {
			if (info) {
				showInfo();
				return;
			}
			hide();
			if (!canCast()) {
				GLog.w( Messages.get( WndDruidSkills.this, "no_energy" ) );
				return;
			}
			runSkill( index );
		}

		@Override
		protected boolean onLongClick() {
			showInfo();
			return true;
		}

		@Override
		protected void onRightClick() {
			showInfo();
		}

		private void showInfo() {
			GameScene.show( new WndTitledMessage( new HeroIcon( ICONS[index] ),
					Messages.titleCase( Messages.get( WndDruidSkills.this, KEYS[index] ) ),
					descOf( index ) ) );
		}

		@Override
		protected String hoverText() {
			return "_" + Messages.titleCase( Messages.get( WndDruidSkills.this, KEYS[index] ) ) + "_\n"
					+ Messages.get( WndDruidSkills.this, "cost", realCost( index ) );
		}
	}

	private void runSkill( int i ) {
		Hero hero = Dungeon.hero;
		if (hero == null) {
			return;
		}
		boolean ok;
		switch (i) {
			case 0: ok = Druid.summonBoar( hero ); break;
			case 1: ok = Druid.summonWolves( hero ); break;
			case 2: ok = Druid.summonBear( hero ); break;
			case 3: ok = Druid.summonOakSage( hero ); break;
			case 4:
			case 5: choosePlantCell(hero, i); return;
			case 6: ok = Druid.castEnchantArrow( hero ); break;
			case 7: Druid.promptTargeted( hero, 0 ); return;
			case 8: Druid.promptTargeted( hero, 1 ); return;
			case 9: Druid.promptTargeted( hero, 2 ); return;
			default: return;
		}
		// 没放出来时不在这里提示：原因不止能量不足（还可能是周围没有空位），由 Druid 里的各个入口自己说明
		if (ok) finishCast(hero, hero.pos);
	}

	private static void choosePlantCell(Hero hero, int index) {
		Level level = Dungeon.level;
		GameScene.selectCell(new CellSelector.Listener() {
			@Override
			public void onSelect(Integer cell) {
				if (cell == null || level != Dungeon.level || hero != Dungeon.hero || !hero.isAlive()) return;
				boolean planted = index == 4 ? Druid.summonVines(hero, cell) : Druid.summonSunflower(hero, cell);
				if (planted) finishCast(hero, cell);
			}

			@Override
			public String prompt() {
				return Messages.get(WndDruidSkills.class, "plant_prompt", Messages.get(WndDruidSkills.class, KEYS[index]));
			}
		});
	}

	private static void finishCast(Hero hero, int cell) {
		Sample.INSTANCE.play( Assets.Sounds.READ );
		hero.sprite.operate( cell );
		hero.spendAndNext( 1f );
	}
}
