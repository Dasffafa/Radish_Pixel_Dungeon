package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.custom.utils.timing.VirtualActor;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

/**
 * 千本：一次扇形甩出多枚细针，各针按极短间隔依次出手，每针出手时才计算自己的朝向。
 * 每枚针各自结算伤害，沿直线飞行直到撞上墙壁或敌人，撞上即消失，不会落地。
 * 物品本身留在背包里，每次投掷消耗一次耐久，耐久耗尽后整束消失。
 */
public class Senbon extends MissileWeapon {

	/** 每次发射的针数 */
	private static final int SHOTS = 12;

	/** 相邻两针的发射间隔（秒） */
	private static final float SHOT_INTERVAL = 0.05f;

	/** 扇形总夹角（弧度） */
	private static final double SPREAD = Math.toRadians(40);

	/** 单枚伤害占武器伤害的比例 */
	private static final float DAMAGE_FACTOR = 0.18f;

	/** 针贴图缩放，保留纤细感 */
	private static final float VISUAL_SCALE = 0.6f;

	{
		image = ItemSpriteSheet.SENBON;

		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1.2f;

		tier = 2;
		sticky = false;
		stackable = false;

		baseUses = 10;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	protected String throwInfo() {
		return Messages.get(this, "throw_info", tier, STRReq());
	}

	@Override
	public void cast(final Hero user, final int dst) {
		final int cell = throwPos(user, dst);
		if (throwReadyModification(user, cell)) return;

		user.sprite.zap(cell);
		//整轮扇形打完前阻塞英雄，避免后半程针还在出手时玩家已经行动
		user.playAnimationNoTime(null);
		float delay = castDelay(user, dst);
		launchThrow(user, cell, null, () -> {
			// 先解除动画阻塞，再按实际耗时交还回合。不能提前调用 ready()。
			user.animationBusy = false;
			spendThrowTime(user, user.applyLethalMomentum(delay));
		});
	}

	@Override
	protected void launchThrow(Hero user, int cell, Char enemy, Callback landed) {
		throwSound();
		int[] pending = { SHOTS };
		Callback onLanded = () -> {
			if (--pending[0] == 0) landed.call();
		};

		for (int i = 0; i < SHOTS; i++) {
			//第一枚立即出手，其余按固定间隔依次发射
			if (i == 0) {
				fireShot(user, cell, i, onLanded);
			} else {
				final int index = i;
				//只用画面上的计时器。此刻英雄还占着当前回合、Actor 线程在等它，
				//VirtualActor.delay 排进回合队列的延时永远轮不到，后面的针发不出去，英雄会一直卡在忙碌状态
				VirtualActor timer = new VirtualActor();
				timer.reset(SHOT_INTERVAL * i, () -> fireShot(user, cell, index, onLanded));
				user.sprite.parent.add(timer);
			}
		}

		decrementDurability();
		if (durabilityLeft() <= 0) {
			// 商店和整包嬗变可能一次给多束，消耗完一束后下一束从满耐久开始。
			if (quantity() > 1) {
				quantity(quantity() - 1);
				durability = MAX_DURABILITY;
			} else {
				detach(user.belongings.backpack);
			}
		}

		Item.updateQuickslot();
	}

	private void fireShot(Hero user, int targetCell, int index, Callback onLanded) {
		if (user.sprite != null && user.sprite.parent != null) {
			int w = Dungeon.level.width();
			int fx = user.pos % w;
			int fy = user.pos / w;
			double baseAngle = Math.atan2((targetCell / w) - fy, (targetCell % w) - fx);

			//在扇形范围内均匀分布，再加一点点随机抖动，避免完全对称
			double offset = SHOTS == 1 ? 0 : -SPREAD / 2 + SPREAD * index / (SHOTS - 1d);
			offset += (Random.Float() - 0.5f) * (SPREAD / SHOTS) * 0.6;
			fireOne(user, baseAngle + offset, onLanded);
		} else {
			//画面已经不在了，这一针发不出去，但仍要记作落地，否则回合永远结算不了
			onLanded.call();
		}
	}

	private void fireOne(Hero user, double angle, final Callback onLanded) {
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int fx = user.pos % w;
		int fy = user.pos / w;

		double dx = Math.cos(angle);
		double dy = Math.sin(angle);

		//沿射线一直延伸到地图边缘
		double xReach = dx > 0 ? (w - 1 - fx) / dx : dx < 0 ? -fx / dx : Double.MAX_VALUE;
		double yReach = dy > 0 ? (h - 1 - fy) / dy : dy < 0 ? -fy / dy : Double.MAX_VALUE;
		double reach = Math.min(xReach, yReach);
		reach = Math.max(0, reach);

		int endX = Math.max(0, Math.min(w - 1, fx + (int) Math.round(dx * reach)));
		int endY = Math.max(0, Math.min(h - 1, fy + (int) Math.round(dy * reach)));

		Ballistica line = new Ballistica(user.pos, endX + endY * w, Ballistica.STOP_SOLID);
		int impact = line.collisionPos != null ? line.collisionPos : endX + endY * w;

		//找到路径上第一个活着的敌人
		Char target = null;
		for (Integer c : line.subPath(0, line.dist)) {
			if (c == user.pos) {
				continue;
			}
			Char ch = Actor.findChar(c);
			if (ch != null && ch != user && ch.alignment != user.alignment && ch.isAlive()) {
				target = ch;
				impact = c;
				break;
			}
		}

		final int impactCell = impact;
		final Char hitTarget = target;
		final Hero hero = user;

		MissileSprite ms = (MissileSprite) user.sprite.parent.recycle(MissileSprite.class);
		ms.reset(user.sprite, impactCell, this, new Callback() {
			@Override
			public void call() {
				//针真正扎到身上时才结算伤害
				if (hitTarget != null && hitTarget.isAlive()) {
					int dmg = Math.max(1, Math.round(hero.projectileDamageRoll() * DAMAGE_FACTOR));
					hitTarget.damage(DamageInfo.physical(dmg, hero, Senbon.this));
				}
				CellEmitter.center(impactCell).burst(
						Speck.factory(hitTarget != null ? Speck.RED_LIGHT : Speck.WOOL),
						hitTarget != null ? 4 : 2);
				onLanded.call();
			}
		});
		ms.scale.set(VISUAL_SCALE, VISUAL_SCALE);
	}

}