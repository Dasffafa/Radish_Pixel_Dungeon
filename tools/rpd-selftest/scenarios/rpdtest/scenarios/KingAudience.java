package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.Ratmogrify;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DwarfKing.KingDamager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.KingAltars;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KingsCrown;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.RatKingsGift;
import com.shatteredpixel.shatteredpixeldungeon.levels.CityBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIcon;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndQuest;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import static rpdtest.scenarios.KingRituals.*;
import static rpdtest.scenarios.RegionBossSupport.*;

public class KingAudience implements Scenario {
	public String describe() { return "鼠王会面、选格取消、敌鼠与友鼠、破盾、读档和战后换冠"; }

	static RatKing visitor() { return find(RatKing.class); }
	static RatKingsGift gift() { return Dungeon.hero.belongings.getItem(RatKingsGift.class); }
	static int bombs() {
		int amount = 0;
		for (Bomb bomb : Dungeon.hero.belongings.getAllItems(Bomb.class)) amount += bomb.quantity();
		return amount;
	}

	static void talk(H h) {
		h.input("楼梯口与鼠王交谈", () -> GameScene.handleCell(visitor().pos));
		h.frames(12);
		h.checkFatal(h.findWindow(WndQuest.class) != null, "鼠王对话已打开");
	}

	static void choose(H h, int index) {
		h.use(h.get(KingAudience::gift), "CAST");
		h.frames(5);
		h.checkFatal(h.findWindow(WndOptions.class) != null, "鼠化术选择两种用法");
		if (index == 0) h.screenshot("choice");
		h.chooseOption(index);
		h.frames(3);
	}

	static boolean badge(Mob mob) {
		KingDamager mark = mob.buff(KingDamager.class);
		BuffIcon icon = mark == null ? null : Reflect.get(mark, "badge");
		return icon != null && icon.visible && icon.alive && icon.parent != null;
	}

	static void enterCourt(H h) {
		int door = Reflect.getStatic(CityBossLevel.class, "bottomDoor");
		move(h, door);
		h.world("进入王座厅", () -> {
			Dungeon.hero.move(door - Dungeon.level.width());
			Reflect.set(king(), "summonCooldown", 1000f);
			Reflect.set(king(), "abilityCooldown", 1000f);
		});
		advance(h, 1);
		h.world("二阶段隔离两名破盾爪牙与两名额外士兵", () -> {
			h.require(fire() != null, "祭坛已激活");
			hit(king(), 9999);
			king().time = Actor.now() + 100;
			int near = Dungeon.hero.pos - Dungeon.level.width()*2;
			Mob fighter = new DwarfKing.DKMonk();
			put(fighter, near-1);
			Buff.affect(fighter, KingDamager.class);
			put(new KingAltars.Bones(), near+1);
			Mob guard = new DwarfKing.DKGolem();
			put(guard, near);
			guard.HT = 128;
			guard.HP = 103;
			Buff.affect(guard, KingDamager.class);
			put(new KingAltars.Caster(), near-2);
		});
		h.frames(10);
	}

	@Override
	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "THRONERAT");
		h.setHeroHP(2000, 2000);
		h.gotoLevel(24, CityBossLevel.class);
		int wait = h.get(() -> visitor().pos);
		h.check(h.get(() -> count(RatKing.class) == 1 && visitor().atCourt() && visitor().distance(Dungeon.hero) == 1
				&& wait != Dungeon.level.entrance()), "楼梯旁等待，不占楼梯");
		int n = h.get(KingAudience::bombs);
		advance(h, 3);
		h.check(h.get(() -> visitor().pos == wait), "鼠王不会离开");
		talk(h);
		h.screenshot("audience");
		h.closeWindows();
		h.checkFatal(h.get(() -> bombs() == n + 2 && gift() != null && gift().status().equals("3")), "送两枚炸弹和三次鼠化");
		h.saveAndReload();
		talk(h);
		h.closeWindows();
		h.check(h.get(() -> visitor().pos == wait && bombs() == n+2
				&& Dungeon.hero.belongings.getAllItems(RatKingsGift.class).size() == 1), "重载后赠礼只发一次");
		h.input("检视体验道具", () -> GameScene.show(new WndInfoItem(gift())));
		h.frames(8);
		h.screenshot("trial");
		h.closeWindows();
		h.use(h.get(KingAudience::gift), "CAST");
		h.check(h.get(() -> GameScene.defaultCellSelection() && gift().status().equals("3")), "开战前不能施法");
		enterCourt(h);
		int left = h.get(() -> find(DwarfKing.DKMonk.class).pos);
		int right = h.get(() -> find(KingAltars.Bones.class).pos);
		int center = h.get(() -> find(DwarfKing.DKGolem.class).pos);
		h.check(h.get(() -> badge(find(DwarfKing.DKMonk.class)) && badge(find(DwarfKing.DKGolem.class))
				&& !badge(find(KingAltars.Bones.class))), "只有真正能破盾的目标显示金边小盾");
		h.screenshot("bonds");
		float before = h.get(Actor::now);
		choose(h, 0);
		h.input("国王和自己均不合法", () -> {
			GameScene.handleCell(king().pos);
			GameScene.handleCell(Dungeon.hero.pos);
		});
		h.input("选择同一个目标两次", () -> {
			GameScene.handleCell(left);
			GameScene.handleCell(left);
		});
		h.frames(6);
		h.screenshot("pending");
		h.check(h.get(() -> !GameScene.defaultCellSelection() && count(KingAltars.CourtRat.class) == 0),
				"第二个目标必须不同，未选好前不变身");
		h.input("取消第二个目标", GameScene::cancelCellSelector);
		h.check(h.get(() -> Actor.now() == before && gift().status().equals("3") && king().shielding() == 300),
				"取消不耗时、不扣次数、不破盾");
		choose(h, 0);
		h.input("选第一名", () -> GameScene.handleCell(left));
		h.selectCell(right);
		h.frames(10);
		h.checkFatal(h.get(() -> gift().status().equals("2") && count(KingAltars.CourtRat.class) == 2
				&& king().shielding() == 300 && Actor.now() == before + 1), "两只敌鼠只耗一次一回合，变身保留护盾");
		h.check(h.get(() -> badge((Mob) Actor.findChar(left)) && !badge((Mob) Actor.findChar(right))
				&& Actor.findChar(left).HT == 8 && Actor.findChar(right).alignment == Char.Alignment.ENEMY), "普通敌鼠保留各自的破盾资格");
		h.screenshot("pair");
		int attack = h.get(() -> find(DwarfKing.DKGolem.class).attackSkill(Dungeon.hero));
		choose(h, 1);
		h.selectCell(center);
		h.frames(8);
		h.checkFatal(h.get(() -> gift().status().equals("1") && king().shielding() == 275
				&& count(KingAltars.Companion.class) == 1), "友鼠生效时解除一次联结");
		h.screenshot("companion");
		h.saveAndReload();
		h.frames(8);
		h.world("鼠化读档后再检查", () -> {
			KingAltars.Companion ally = find(KingAltars.Companion.class);
			h.check(gift().status().equals("1") && ally.alignment == Char.Alignment.ALLY
					&& ally.HT == 128 && ally.attackSkill(Dungeon.hero) == attack && ally.buff(KingDamager.class) == null,
					"友鼠保留战斗数值和阵营，施法次数不重置");
			Mob rat = (Mob) Actor.findChar(left);
			h.check(badge(rat) && !KingAltars.canRatify(rat) && !KingAltars.canRatify(ally), "重载后联结仍可见，不能重复鼠化");
			int pending = value("pendingBones");
			rat.die(Dungeon.hero);
			h.check(king().shielding() == 250 && value("pendingBones") == pending, "敌鼠死亡只破一次盾，不再召骷髅");
			king().forcedExecute(Dungeon.hero);
		});
		h.frames(10);
		h.closeWindows();
		h.check(h.get(() -> gift() == null && count(KingAltars.CourtRat.class) + count(KingAltars.Companion.class) == 0
				&& count(RatKing.class) == 1 && items(KingsCrown.class) == 1), "战后清除鼠化和剩余次数，保留鼠王和王冠");
		h.world("拾取王冠", () -> {
			for (Heap heap : Dungeon.level.heaps.valueList()) {
				if (heap.peek() instanceof KingsCrown) {
					heap.pickUp().collect();
					break;
				}
			}
		});
		move(h, h.get(() -> Dungeon.level.entrance()));
		h.input("带王冠返回", () -> GameScene.handleCell(visitor().pos));
		h.frames(15);
		h.checkFatal(h.findWindow(WndOptions.class) != null, "沿用王冠交换");
		h.screenshot("trade");
		h.chooseOption(0);
		h.frames(12);
		h.check(h.get(() -> Dungeon.hero.armorAbility instanceof Ratmogrify
				&& Dungeon.hero.belongings.getItem(KingsCrown.class) == null), "用真王冠换取正式鼠化术");
	}
}
