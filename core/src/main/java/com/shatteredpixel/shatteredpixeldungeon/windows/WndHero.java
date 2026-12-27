/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2024 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.custom.messages.M;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.text.HeroStat;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StatusPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TalentsPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.DungeonSeed;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.Locale;

public class WndHero extends WndTabbed {

	private static final int WIDTH		= 120;
	private static final int HEIGHT		= 160;

	private StatsTab stats;
	private TalentsTab talents;
	private BuffsTab buffs;

	public static int lastIdx = 0;

	public WndHero() {

		super();

		resize( WIDTH, HEIGHT );

		stats = new StatsTab();
		add( stats );

		talents = new TalentsTab();
		add(talents);
		talents.setRect(0, 0, WIDTH, HEIGHT);

		buffs = new BuffsTab();
		add( buffs );
		buffs.setRect(0, 0, WIDTH, HEIGHT);
		buffs.setupList();

		add( new IconTab( Icons.get(Icons.RANKINGS) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) {
					lastIdx = 0;
					stats.initialize(); // 每次打开都刷新数据
				}
				stats.visible = stats.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.TALENT) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) lastIdx = 1;
				if (selected) StatusPane.talentBlink = 0;
				talents.visible = talents.active = selected;
			}
		} );
		add( new IconTab( Icons.get(Icons.BUFFS) ) {
			protected void select( boolean value ) {
				super.select( value );
				if (selected) lastIdx = 2;
				buffs.visible = buffs.active = selected;
			}
		} );

		layoutTabs();

		talents.setRect(0, 0, WIDTH, HEIGHT);
		talents.pane.scrollTo(0, talents.pane.content().height() - talents.pane.height());
		talents.layout();

		select( lastIdx );
	}

	@Override
	public void offset(int xOffset, int yOffset) {
		super.offset(xOffset, yOffset);
		talents.layout();
		buffs.layout();
	}

	private class StatsTab extends Group {

		private static final int GAP = 6;
		private float pos;
		private float step;

		public void initialize(){

			for (Gizmo g : members){
				if (g != null) g.destroy();
			}
			clear();

			Hero hero = Dungeon.hero;

			IconTitle title = new IconTitle();
			title.icon( HeroSprite.avatar(hero.heroClass, hero.tier_for_image()) );
			if (hero.name().equals(hero.className()))
				title.label( Messages.get(this, "title", hero.lvl, hero.className() ).toUpperCase( Locale.ENGLISH ) );
			else
				title.label((hero.name() + "\n" + Messages.get(this, "title", hero.lvl, hero.className())).toUpperCase(Locale.ENGLISH));
			title.color(Window.TITLE_COLOR);
			title.setRect( 0, 0, WIDTH-16, 0 );
			add(title);

			IconButton infoButton = new IconButton(Icons.get(Icons.INFO)){
				@Override
				protected void onClick() {
					super.onClick();
					if (ShatteredPixelDungeon.scene() instanceof GameScene){
						GameScene.show(new WndHeroInfo(hero.heroClass));
					} else {
						ShatteredPixelDungeon.scene().addToFront(new WndHeroInfo(hero.heroClass));
					}
				}

				@Override
				protected String hoverText() {
					return Messages.titleCase(Messages.get(WndKeyBindings.class, "hero_info"));
				}

			};
			infoButton.setRect(title.right(), 0, 16, 16);
			add(infoButton);

			pos = title.bottom() + GAP;

			if (SPDSettings.graphicStats()) {
				// 图形化属性栏（图标 + 数值布局）
				initializeIconLayout();
			} else {
				// 原始纯文本属性栏
				initializeOriginalLayout();
			}
		}

		private String combatValue(float value, int infinite) {
			if (value >= infinite) return "∞";
			if (value > 0 && value < 0.01f) return "<0.01";
			return String.format(Locale.ROOT, "%.2f", value).replaceFirst("\\.?0+$", "");
		}

		private String satietyValue() {
			Hunger hunger = Dungeon.hero.buff(Hunger.class);
			return hunger == null ? M.L(HeroStat.class, "hunger_none")
					: hunger.satiety() + "/" + (int)hunger.getMaxHunger();
		}

		/** 原始布局：文本标签 + 数值，两列对齐 */
		private void initializeOriginalLayout(){
			Hero hero = Dungeon.hero;
			boolean test = Dungeon.isChallenged(Challenges.TEST_MODE);
			step = Math.min(test ? 10 : 12, (HEIGHT - pos - GAP) / (test ? 12 : 10));

			int strBonus = hero.STR() - hero.STR;
			if (strBonus > 0)           statSlot( Messages.get(this, "str"), hero.STR + " + " + strBonus );
			else if (strBonus < 0)      statSlot( Messages.get(this, "str"), hero.STR + " - " + -strBonus );
			else                        statSlot( Messages.get(this, "str"), hero.STR() );
			if (hero.shielding() > 0)   statSlot( Messages.get(this, "health"), hero.HP + "+" + hero.shielding() + "/" + hero.HT );
			else                        statSlot( Messages.get(this, "health"), (hero.HP) + "/" + hero.HT );
			statSlot( Messages.get(this, "exp"), hero.exp + "/" + hero.maxExp() );
			textSlot(Messages.get(this, "accuracy"), combatValue(hero.currentAccuracy(), Char.INFINITE_ACCURACY),
					0, WIDTH / 2f);
			textSlot(Messages.get(this, "evasion"), combatValue(hero.currentEvasion(), Char.INFINITE_EVASION),
					WIDTH / 2f, WIDTH / 2f);
			pos += step;
			float c=hero.critSkill();
			int cd=hero.critDamage_shown();
			statSlot(Messages.get(this,"crit"),c+"%");
			statSlot(Messages.get(this,"critdamage"),cd+"%");
			//pos += GAP;

			statSlot( Messages.get(this, "gold"), Statistics.goldCollected );
			statSlot( Messages.get(this, "depth"), Statistics.deepestFloor );
			if (Dungeon.daily){
				if (!Dungeon.dailyReplay) {
					statSlot(Messages.get(this, "daily_for"), "_" + Dungeon.customSeedText + "_");
				} else {
					statSlot(Messages.get(this, "replay_for"), "_" + Dungeon.customSeedText + "_");
				}
			} else if (!Dungeon.customSeedText.isEmpty()){
				statSlot( Messages.get(this, "custom_seed"), "_" + Dungeon.customSeedText + "_" );
			} else {
				statSlot( Messages.get(this, "dungeon_seed"), DungeonSeed.convertToCode(Dungeon.seed) );
			}

			pos += GAP;
			statSlot(M.L(HeroStat.class, "satiety"), satietyValue());
			if (Dungeon.isChallenged(Challenges.TEST_MODE)) {
				statSlot(M.L(HeroStat.class, "turns"), String.format(Locale.ENGLISH, "%.2f", Statistics.turnsPassed));
				int t_all_sec = Math.round(Statistics.real_seconds);
				int t_hour = t_all_sec / 3600;
				int t_minute = (t_all_sec - t_hour * 3600) / 60;
				int t_second = t_all_sec - t_hour * 3600 - t_minute * 60;
				statSlot(M.L(HeroStat.class, "playtime"), String.format(Locale.ENGLISH, "%dh %dm %ds", t_hour, t_minute, t_second));
			}
			pos += GAP;

		}

		private RenderedTextBlock statText(String text, float width) {
			RenderedTextBlock txt = PixelScene.renderTextBlock(text, 8);
			if (txt.width() > width) txt.zoom(width / txt.width() / PixelScene.defaultZoom);
			add(txt);
			return txt;
		}

		private void textSlot(String label, String value, float left, float width) {
			float split = width * 0.55f;
			RenderedTextBlock name = statText(label, split - 2);
			RenderedTextBlock number = statText(value, width - split - 1);
			name.setPos(left, pos);
			number.setPos(left + split, pos);
			PixelScene.align(name);
			PixelScene.align(number);
		}

		private void statSlot( String label, String value ) {
			textSlot(label, value, 0, WIDTH);
			pos += step;
		}

		private void statSlot( String label, int value ) {
			statSlot( label, Integer.toString( value ) );
		}

		/** 图形化布局：属性图标 + 数值，两列排布，鼠标悬停图标可看到属性名 */
		private void initializeIconLayout(){
			Hero hero = Dungeon.hero;
			// 双行职业名或测试模式占用更多高度，只压缩行距，保留 12×12 的图标。
			int rows = Dungeon.isChallenged(Challenges.TEST_MODE) ? 8 : 7;
			step = Math.min(16, (HEIGHT - pos) / rows);

			int strBonus = hero.STR() - hero.STR;
			String strValue = hero.STR + (strBonus != 0 ? " " + (strBonus > 0 ? "+" : "-") + Math.abs(strBonus) : "");
			statSlot(Icons.ABILITY_STR, Messages.get(this, "str"), strValue, 0, true);

			// —— 生命（独占一行） ——
			String healthValue = hero.HP + (hero.shielding() > 0 ? "+" + hero.shielding() : "") + "/" + hero.HT;
			statSlot(Icons.ABILITY_HP, Messages.get(this, "health"), healthValue, 0, true);

			statSlot(Icons.ABILITY_HUNGER, M.L(HeroStat.class, "satiety"), satietyValue(), 0, false);
			statSlot(Icons.ABILITY_EXP, Messages.get(this, "exp"), hero.exp + "/" + hero.maxExp(), WIDTH/2f, true);

			statSlot(Icons.ABILITY_ACCURACY, Messages.get(this, "accuracy"),
					combatValue(hero.currentAccuracy(), Char.INFINITE_ACCURACY), 0, false);
			statSlot(Icons.ABILITY_EVASION, Messages.get(this, "evasion"),
					combatValue(hero.currentEvasion(), Char.INFINITE_EVASION), WIDTH / 2f, true);

			// —— 暴击率 | 暴击倍率 ——
			statSlot(Icons.ABILITY_CRIT, Messages.get(this, "crit"), hero.critSkill() + "%", 0, false);
			statSlot(Icons.ABILITY_CRITDMG, Messages.get(this, "critdamage"), hero.critDamage_shown() + "%", WIDTH/2f, true);

			// —— 金币收集数 | 最高层数 ——
			statSlot(Icons.ABILITY_GOLD, Messages.get(this, "gold"), Statistics.goldCollected, 0, false);
			statSlot(Icons.ABILITY_DEPTH, Messages.get(this, "depth"), Statistics.deepestFloor, WIDTH/2f, true);

			// —— 地牢种子（独占一行） ——
			// 种子文本可能很长（自定义种子/种子码），独占一行
			if (Dungeon.daily){
				if (!Dungeon.dailyReplay) {
					statSlot(Icons.ABILITY_SEED, Messages.get(this, "daily_for"), "_" + Dungeon.customSeedText + "_", 0, true);
				} else {
					statSlot(Icons.ABILITY_SEED, Messages.get(this, "replay_for"), "_" + Dungeon.customSeedText + "_", 0, true);
				}
			} else if (!Dungeon.customSeedText.isEmpty()){
				statSlot(Icons.ABILITY_SEED, Messages.get(this, "custom_seed"), "_" + Dungeon.customSeedText + "_", 0, true);
			} else {
				statSlot(Icons.ABILITY_SEED, Messages.get(this, "dungeon_seed"), DungeonSeed.convertToCode(Dungeon.seed), 0, true);
			}

			// —— 游戏时间 | 回合数 ——
			// 仅在测试模式显示，与文本布局保持一致
			if (Dungeon.isChallenged(Challenges.TEST_MODE)) {
				int t_all_sec = Math.round(Statistics.real_seconds);
				int t_hour = t_all_sec / 3600;
				int t_minute = (t_all_sec - t_hour * 3600) / 60;
				int t_second = t_all_sec - t_hour * 3600 - t_minute * 60;
				statSlot(Icons.ABILITY_TIMES, M.L(HeroStat.class, "playtime"),
						String.format(Locale.ENGLISH, "%dh %dm %ds", t_hour, t_minute, t_second), 0, false);
				statSlot(Icons.ABILITY_TURNS, M.L(HeroStat.class, "turns"),
						String.format(Locale.ENGLISH, "%.2f", Statistics.turnsPassed), WIDTH/2f, true);
			}
		}

		/**
		 * 图形化布局的单个条目：左侧属性图标（悬停显示属性名），右侧数值。
		 *
		 * @param type   属性图标
		 * @param tooltip 悬停提示文本（属性名）
		 * @param value   数值文本
		 * @param xStart  该列起始偏移，0 = 左列，WIDTH/2f = 右列
		 * @param enter   是否结束本行；true 时把 pos 推进到下一行
		 */
		private void statSlot( Icons type, String tooltip, String value, float xStart, boolean enter ){
			IconButton iconBtn = new IconButton(Icons.get(type)) {
				@Override
				protected String hoverText() {
					return tooltip;
				}
			};
			iconBtn.setRect(3 + xStart, pos, 12, 12);
			add( iconBtn );
			float width = xStart == 0 && enter ? WIDTH : WIDTH / 2f;
			RenderedTextBlock txt = statText(value, width - 19);
			txt.setPos(18 + xStart, pos + (12 - txt.height()) / 2f);
			PixelScene.align( txt );

			if (enter) pos += step;
		}

		private void statSlot( Icons type, String tooltip, int value, float xStart, boolean enter ) {
			statSlot( type, tooltip, Integer.toString( value ), xStart, enter );
		}

		public float height() {
			return pos;
		}
	}

	public class TalentsTab extends Component {

		TalentsPane pane;

		@Override
		protected void createChildren() {
			super.createChildren();
			pane = new TalentsPane(TalentButton.Mode.UPGRADE);
			add(pane);
		}

		@Override
		protected void layout() {
			super.layout();
			pane.setRect(x, y, width, height);
		}

	}

	private class BuffsTab extends Component {

		private static final int GAP = 2;

		private float pos;
		private ScrollPane buffList;
		private ArrayList<BuffSlot> slots = new ArrayList<>();

		@Override
		protected void createChildren() {

			super.createChildren();

			buffList = new ScrollPane( new Component() ){
				@Override
				public void onClick( float x, float y ) {
					int size = slots.size();
					for (int i=0; i < size; i++) {
						if (slots.get( i ).onClick( x, y )) {
							break;
						}
					}
				}
			};
			add(buffList);
		}

		@Override
		protected void layout() {
			super.layout();
			buffList.setRect(0, 0, width, height);
		}

		private void setupList() {
			Component content = buffList.content();
			for (Buff buff : Dungeon.hero.buffs()) {
				if (!BuffIndicator.NONE.equals(buff.icon())) {
					BuffSlot slot = new BuffSlot(buff);
					slot.setRect(0, pos, WIDTH, slot.icon.height());
					content.add(slot);
					slots.add(slot);
					pos += GAP + slot.height();
				}
			}
			content.setSize(buffList.width(), pos);
			buffList.setSize(buffList.width(), buffList.height());
		}

		private class BuffSlot extends Component {

			private Buff buff;

			Image icon;
			RenderedTextBlock txt;

			public BuffSlot( Buff buff ){
				super();
				this.buff = buff;

				icon = new BuffIcon(buff, true);
				icon.y = this.y;
				add( icon );

				txt = PixelScene.renderTextBlock( Messages.titleCase(buff.name()), 8 );
				txt.setPos(
						icon.width + GAP,
						this.y + (icon.height - txt.height()) / 2
				);
				PixelScene.align(txt);
				add( txt );

			}

			@Override
			protected void layout() {
				super.layout();
				icon.y = this.y;
				txt.maxWidth((int)(width - icon.width()));
				txt.setPos(
						icon.width + GAP,
						this.y + (icon.height - txt.height()) / 2
				);
				PixelScene.align(txt);
			}

			protected boolean onClick ( float x, float y ) {
				if (inside( x, y )) {
					GameScene.show(new WndInfoBuff(buff));
					return true;
				} else {
					return false;
				}
			}
		}
	}
}
