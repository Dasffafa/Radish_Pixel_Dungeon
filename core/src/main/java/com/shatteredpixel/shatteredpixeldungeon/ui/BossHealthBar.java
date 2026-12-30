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

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.TrollGod;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BloodParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoMob;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.ui.Component;

public class BossHealthBar extends Component {

	// 每个血条的高度，用于垂直排列
	private static final int BAR_HEIGHT = 20;
	// 最大支持的Boss数量
	public static final int MAX_BOSSES = 4;

	// 单个血条的UI组件（数组形式）
	private Image[] bars;
	private Image[] rawShieldings;
	private Image[] shieldedHPs;
	private Image[] hps;
	private BitmapText[] hpTexts;
	private Button[] bossInfos;
	private BuffIndicator[] buffs;
	private Image[] skulls;
	private Emitter[] bloods;

	// 静态变量改为数组
	private static Mob[] bosses = new Mob[MAX_BOSSES];
	private static boolean[] bleeding = new boolean[MAX_BOSSES];
	// 这个槽位里的 Boss 是否已经在某个场景的血条上显示过（assignBoss 靠它认出上一个场景留下的 Boss）
	private static boolean[] shown = new boolean[MAX_BOSSES];

	private static String asset = Assets.Interfaces.BOSSHP;
	private static volatile BossHealthBar instance;

	// 巨魔神三段血条按战场站位排列，分配槽位在读档后可能不同。
	private float segment(Mob boss) {
		return boss instanceof TrollGod ? Math.min(64, (int)(PixelScene.uiCamera.width-2)/3) / 64f : 1f;
	}

	public BossHealthBar() {
		super();
		synchronized (BossHealthBar.class) {
			visible = active = getBossCount() > 0;
			instance = this;
		}
	}

	@Override
	public synchronized void destroy() {
		super.destroy();
		if (instance == this) instance = null;
		if (buffs != null) {
			for (int i = 0; i < MAX_BOSSES; i++) {
				BuffIndicator.setBossInstance(i, null);
			}
		}
	}

	@Override
	protected void createChildren() {
		// 初始化所有血条组件数组
		bars = new Image[MAX_BOSSES];
		rawShieldings = new Image[MAX_BOSSES];
		shieldedHPs = new Image[MAX_BOSSES];
		hps = new Image[MAX_BOSSES];
		hpTexts = new BitmapText[MAX_BOSSES];
		bossInfos = new Button[MAX_BOSSES];
		buffs = new BuffIndicator[MAX_BOSSES];
		skulls = new Image[MAX_BOSSES];
		bloods = new Emitter[MAX_BOSSES];

		for (int i = 0; i < MAX_BOSSES; i++) {
			// 血条背景
			bars[i] = new Image(asset, 0, 0, 64, 16);
			add(bars[i]);

			// 护盾底层
			rawShieldings[i] = new Image(asset, 15, 25, 47, 4);
			rawShieldings[i].alpha(0.5f);
			add(rawShieldings[i]);

			// 护盾血条
			shieldedHPs[i] = new Image(asset, 15, 25, 47, 4);
			add(shieldedHPs[i]);

			// 生命值血条
			hps[i] = new Image(asset, 15, 19, 47, 4);
			add(hps[i]);

			// 生命值文本
			hpTexts[i] = new BitmapText(PixelScene.pixelFont);
			hpTexts[i].alpha(0.6f);
			add(hpTexts[i]);

			// Boss信息按钮（闭包中使用final的i）
			final int index = i;
			bossInfos[i] = new Button() {
				@Override
				protected void onClick() {
					super.onClick();
					Mob boss = getBoss(index);
					if (boss != null) {
						GameScene.show(new WndInfoMob(boss));
					}
				}

				@Override
				protected String hoverText() {
					Mob boss = getBoss(index);
					if (boss != null) {
						return boss.name();
					}
					return super.hoverText();
				}
			};
			add(bossInfos[i]);

			// Buff指示器
			Mob boss;
			synchronized (BossHealthBar.class) {
				boss = bosses[i];
				if (boss != null) shown[i] = true;
			}
			if (boss != null) {
				buffs[i] = new BuffIndicator(boss, false);
				BuffIndicator.setBossInstance(index, buffs[i]);
				add(buffs[i]);
				// 新增：强制刷新Buff布局
				buffs[i].needsRefresh = true;
				buffs[i].layout();
			}

			// 骷髅图标
			skulls[i] = new Image(asset, 5, 18, 6, 6);
			add(skulls[i]);

			// 流血特效
			bloods[i] = new Emitter();
			bloods[i].pos(skulls[i]);
			bloods[i].pour(BloodParticle.FACTORY, 0.3f);
			bloods[i].autoKill = false;
			bloods[i].on = false;
			add(bloods[i]);

			setComponentVisible(i, boss != null);
		}

		// 设置组件总尺寸
		width = bars[0].width;
		height = BAR_HEIGHT * MAX_BOSSES;
	}

	@Override
	protected void layout() {
		// 为每个Boss血条布局，垂直排列
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (bars[i] == null) continue;

			Mob boss = getBoss(i);
			float scale = segment(boss);
			float barY = y + (i * BAR_HEIGHT);
			bars[i].x = x;
			bars[i].scale.x = scale;
			if (boss instanceof TrollGod) {
				int slot = ((TrollGod)boss).slot();
				int column = slot == 0 ? 1 : slot == 1 ? 0 : 2;
				bars[i].x = PixelScene.align((PixelScene.uiCamera.width - 3*bars[i].width())/2 + column*bars[i].width());
				barY = y + 14;
			}
			bars[i].y = barY;

			// 血条和护盾位置
			hps[i].x = shieldedHPs[i].x = rawShieldings[i].x = bars[i].x + 15 * scale;
			hps[i].y = shieldedHPs[i].y = rawShieldings[i].y = bars[i].y + 3;

			// 生命值文本位置
			hpTexts[i].scale.set(PixelScene.align(0.5f));
			hpTexts[i].x = hps[i].x + 1;
			hpTexts[i].y = hps[i].y + (hps[i].height - (hpTexts[i].baseLine() + hpTexts[i].scale.y)) / 2f;
			hpTexts[i].y -= 0.001f;
			PixelScene.align(hpTexts[i]);

			// 信息按钮区域
			bossInfos[i].setRect(bars[i].x, barY, bars[i].width(), bars[i].height);

			// Buff指示器位置
			if (buffs[i] != null) {
				// 巨魔神分栏不能越界。其他首领可利用生命条右侧的空位。
				float span = boss instanceof TrollGod ? 47 * scale
						: Math.min(104, PixelScene.uiCamera.width - hps[i].x - BuffIndicator.SIZE_SMALL - 2);
				buffs[i].setRect(hps[i].x, hps[i].y + 5, span, 8);
				// 新增：确保BuffIndicator可见并刷新
				buffs[i].visible = true;
				buffs[i].needsRefresh = true;
			}

			// 骷髅图标位置
			skulls[i].x = PixelScene.align(bars[i].x + 8*scale - 3);
			skulls[i].y = bars[i].y + 5;

			// 流血特效位置
			bloods[i].pos(skulls[i]);
		}
	}

	// 状态按钮持有图形缓冲。战斗线程只清除首领记录，下一帧或血条被复用时再由渲染线程释放。
	private void releaseIndicator(int index) {
		BuffIndicator old = buffs[index];
		if (old == null) return;
		buffs[index] = null;
		remove(old);
		old.destroy();
	}

	private static boolean onLevel(Mob boss) {
		if (Dungeon.level instanceof SewerBossLevel.Crocodile) {
			return ((SewerBossLevel.Crocodile) Dungeon.level).hasBoss(boss);
		}
		return Dungeon.level != null && Dungeon.level.mobs.contains(boss);
	}

	@Override
	public void update() {
		super.update();
		boolean hasActiveBoss = false;

		// 更新每个Boss的血条状态
		for (int i = 0; i < MAX_BOSSES; i++) {
			Mob boss = getBoss(i);
			if (boss != null && (!boss.isAlive() || !onLevel(boss))) {
				// 检查存活状态期间，战斗线程可能已经把这个位置交给另一个首领。
				removeBoss(boss);
				boss = null;
			}
			if (boss != null) {
				hasActiveBoss = true;

				// 更新血条数值
				int health = boss.HP;
				int shield = boss.shielding();
				int max = boss.HT;

				float scale = segment(boss);
				hps[i].scale.x = scale * Math.max(0, (health - shield) / (float) max);
				shieldedHPs[i].scale.x = scale * health / (float) max;
				rawShieldings[i].scale.x = scale * shield / (float) max;

				// 更新流血特效
				boolean bleed = bleedingAt(i);
				if (bleed != bloods[i].on) {
					if (bleed) {
						skulls[i].tint(0xcc0000, 0.6f);
					} else {
						skulls[i].resetColor();
					}
					bloods[i].on = bleed;
				}

				// 更新生命值文本
				if (shield <= 0) {
					hpTexts[i].text(health + "/" + max);
				} else {
					hpTexts[i].text(health + "+" + shield + "/" + max);
				}

				if (buffs[i] != null) {
					buffs[i].needsRefresh = true;
					buffs[i].update();
					buffs[i].layout();
				}

				// 显示当前血条组件
				setComponentVisible(i, true);
			} else {
				setComponentVisible(i, false);
				releaseIndicator(i);
			}
		}

		BuffIndicator.refreshAllBosses();

		// 更新整体可见性
		visible = active = hasActiveBoss;
	}

	/**
	 * 设置指定索引的血条组件可见性
	 */
	private void setComponentVisible(int index, boolean visible) {
		bars[index].visible = visible;
		rawShieldings[index].visible = visible;
		shieldedHPs[index].visible = visible;
		hps[index].visible = visible;
		hpTexts[index].visible = visible;
		bossInfos[index].visible = visible;
		skulls[index].visible = visible;
		bloods[index].visible = visible;
		if (buffs[index] != null) {
			buffs[index].visible = visible;
		}
	}

	/**
	 * 分配Boss到第一个空的位置
	 */
	public static synchronized void assignBoss(Mob boss) {
		// 检查是否已存在
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (bosses[i] == boss) return;
		}

		// 没有血条实例 = 正在读档或生成关卡。这时还占着槽位、并且在之前的场景里显示过的 Boss，
		// 属于已经结束的那一局（槽位只在「返回主菜单」时清空）。不先清掉的话，读出来的 Boss 会被排到
		// 后面的槽位，而 bleed(boolean) / isBleeding() 这些原版留下的接口只认第 0 号槽。
		// 仍在当前关卡里的不动：同一次读档里先后登记的几个 Boss 也不会被清（它们还没显示过）。
		if (instance == null) {
			for (int i = 0; i < MAX_BOSSES; i++) {
				if (bosses[i] != null && shown[i]
						&& !onLevel(bosses[i])) {
					removeBoss(i);
				}
			}
		}

		// 找到第一个空位置
		int emptyIndex = -1;
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (bosses[i] == null) {
				emptyIndex = i;
				break;
			}
		}

		// 如果有空位置，分配Boss
		if (emptyIndex != -1) {
			bosses[emptyIndex] = boss;
			bleeding[emptyIndex] = false;
			shown[emptyIndex] = instance != null;

			if (instance != null) {
				// 登记 Boss 多半发生在逻辑线程（Mob.notice 等），而血条每帧都在渲染线程里重排这些 Buff 图标
				// （BuffIndicator.layout 没有加锁）。界面这一段挪到渲染线程做，免得两个线程同时改同一个图标栏。
				final int index = emptyIndex;
				Game.runOnRenderThread(() -> {
					// 排到渲染线程的这一会儿里，场景可能已经销毁，这个槽位也可能已经换了 Boss
					if (instance == null || getBoss(index) != boss) return;

					instance.visible = instance.active = true;

					instance.releaseIndicator(index);
					instance.buffs[index] = new BuffIndicator(boss, false);
					BuffIndicator.setBossInstance(index, instance.buffs[index]);
					instance.add(instance.buffs[index]);

					instance.buffs[index].needsRefresh = true;
					instance.buffs[index].layout();  // 强制布局
					instance.buffs[index].update();  // 强制更新
					instance.setComponentVisible(index, true);

					instance.layout();

					// 全局刷新所有Boss Buff
					BuffIndicator.refreshAllBosses();
				});
			}
		}
	}

	/**
	 * 移除指定的Boss
	 */
	public static synchronized void removeBoss(Mob boss) {
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (bosses[i] == boss) {
				removeBoss(i);
				break;
			}
		}
	}

	/**
	 * 移除指定索引的Boss
	 */
	public static synchronized void removeBoss(int index) {
		if (index >= 0 && index < MAX_BOSSES) {
			bosses[index] = null;
			bleeding[index] = false;
			shown[index] = false;
		}
	}

	/**
	 * 检查是否有已分配的Boss
	 */
	public static boolean isAssigned() {
		for (int i = 0; i < MAX_BOSSES; i++) {
			Mob boss = getBoss(i);
			if (boss != null && boss.isAlive() && onLevel(boss)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 检查指定Boss是否已分配
	 */
	public static boolean isAssigned(Mob boss) {
		if (boss == null) return false;
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (getBoss(i) == boss && boss.isAlive() && onLevel(boss)) {
				return true;
			}
		}
		return false;
	}

	/**
	 * 设置指定Boss的流血状态
	 */
	private static synchronized boolean bleedingAt(int index) {
		return bleeding[index];
	}

	public static synchronized void bleed(Mob boss, boolean value) {
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (bosses[i] == boss) {
				bleeding[i] = value;
				break;
			}
		}
	}

	/**
	 * 设置指定索引Boss的流血状态（兼容原有方法）
	 */
	public static synchronized void bleed(boolean value) {
		// 兼容原有调用方式，设置第一个Boss的流血状态
		if (MAX_BOSSES > 0) {
			bleeding[0] = value;
		}
	}

	/**
	 * 检查指定Boss是否在流血
	 */
	public static boolean isBleeding(Mob boss) {
		for (int i = 0; i < MAX_BOSSES; i++) {
			if (getBoss(i) == boss) {
				return isAssigned(boss) && bleedingAt(i);
			}
		}
		return false;
	}

	/**
	 * 兼容原有方法
	 */
	public static boolean isBleeding() {
		return isAssigned() && bleedingAt(0);
	}

	/**
	 * 获取已分配的Boss数量
	 */
	public static synchronized int getBossCount() {
		int count = 0;
		for (Mob boss : bosses) {
			if (boss != null) {
				count++;
			}
		}
		return count;
	}

	public static synchronized void clearAllBossData() {
		// 返回主菜单只预约切换，处理点击后旧场景还会更新这一帧。血条随所属场景统一销毁。
		for (int i = 0; i < MAX_BOSSES; i++) removeBoss(i);
	}


	/**
	 * 获取指定索引的Boss
	 */
	public static synchronized Mob getBoss(int index) {
		if (index >= 0 && index < MAX_BOSSES) {
			return bosses[index];
		}
		return null;
	}
}