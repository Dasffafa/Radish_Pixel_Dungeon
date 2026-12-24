package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Cripple;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Slow;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Cutterhead;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Darksword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class BladeStyles implements Scenario {

	public String describe() { return "绞刀首次命中、溅血与阵营，暗色长剑伏击、虚弱与不同负面计数"; }

	private float bleed(Char target) {
		Bleeding b = target.buff(Bleeding.class);
		return b == null ? 0 : b.level();
	}

	private void wording(H h, Cutterhead cutter, Darksword sword) {
		for (Languages lang : new Languages[]{Languages.CHINESE, Languages.ENGLISH}) {
			h.world("切换语言", () -> {
				Messages.setup(lang);
				sword.level(4);
				sword.levelKnown = false;
				h.check(sword.statsInfo().contains("12") && !sword.statsInfo().contains("24"), "未鉴定不透露强化等级");
				sword.identify();
				h.check(sword.statsInfo().contains("24") && sword.statsInfo().contains("3"), "已鉴定显示当前追伤和虚弱回合数");
				cutter.identify();
			});
			for (MeleeWeapon w : new MeleeWeapon[]{sword, cutter}) {
				h.world("打开装备页", () -> GameScene.show(new WndUseItem(null, w)));
				h.frames(7);
				WndUseItem win = h.findWindow(WndUseItem.class);
				h.check(win != null && win.camera.height <= PixelScene.uiCamera.height, "竖屏操作完整 " + w.name());
				h.screenshot(w.getClass().getSimpleName() + "-" + lang);
				h.closeWindows();
			}
		}
		h.world("恢复中文", () -> Messages.setup(Languages.CHINESE));
	}

	public void run(H h) {
		Arena.start(h);
		Hero hero = Dungeon.hero;
		Cutterhead cutter = new Cutterhead();
		Darksword sword = new Darksword();
		Rat foe = Arena.dummy(h, Arena.c(11,10));
		Rat beside = Arena.dummy(h, Arena.c(12,10));
		Rat diagonal = Arena.dummy(h, Arena.c(12,11));
		Rat beyond = Arena.dummy(h, Arena.c(13,10));
		Rat ally = Arena.dummy(h, Arena.c(10,9));
		Rat neutral = Arena.dummy(h, Arena.c(10,11));
		Skeleton bone = h.spawn(new Skeleton(), Arena.c(11,9));
		Rat guarded = h.spawn(new NamelessCombat.Guarded(), Arena.c(12,9));
		Rat miss = h.spawn(new NamelessCombat.Evasive(), Arena.c(11,11));
		h.world("溅血只在命中可流血的目标时触发", () -> {
			ally.alignment = Char.Alignment.ALLY;
			neutral.alignment = Char.Alignment.NEUTRAL;
			hero.STR = 25;
			hero.belongings.setWeapon(cutter);
			h.check(!hero.attack(miss) && bleed(foe) == 0 && bleed(miss) == 0, "闪避不触发");
			h.check(cutter.proc(hero, bone, 20) == 20 && bleed(bone) == 0 && bleed(foe) == 0, "无机主目标不溅血");
			h.check(cutter.proc(hero, foe, 0) == 0 && bleed(foe) == 0 && bleed(beside) == 0, "零伤害无流血");
			h.check(cutter.proc(hero, foe, 20) == 20 && bleed(foe) == 20, "主目标首次命中流血");
			h.check(bleed(beside) == 5 && bleed(diagonal) == 5 && bleed(beyond) == 0, "周围八格四分之一，不连锁");
			h.check(bleed(ally) == 0 && bleed(neutral) == 0 && bleed(hero) == 0, "友军、中立和自己不流血");
			h.check(bleed(bone) == 0 && bleed(guarded) == 0, "免疫和无敌邻居不受影响");
			h.check(beside.buff(Bleeding.class).getCauseChain().contains(hero), "流血保留伤害来源");
			int hp = foe.HP;
			cutter.proc(hero, foe, 8);
			h.check(foe.HP == hp && bleed(foe) == 20 && bleed(beside) == 5, "不引爆旧伤，不覆盖更强的流血");
			Buff.detach(beside, Bleeding.class);
			cutter.proc(hero, foe, 1);
			h.check(bleed(beside) == 1, "微量伤害至少溅出一点");
			Buff.detach(beside, Bleeding.class);
			Buff.detach(foe, Bleeding.class);
			foe.HP = 1;
			h.check(hero.attack(foe, 1, 30, Char.INFINITE_ACCURACY) && !foe.isAlive() && bleed(beside) > 0, "一击击杀仍能溅血");
		});
		h.frames(5);
		h.screenshot("bleed");
		Rat front = Arena.dummy(h, Arena.c(9,10));
		Rat ambush = Arena.dummy(h, Arena.c(9,11));
		h.world("暗色长剑首击与封顶", () -> {
			hero.belongings.setWeapon(sword);
			Reflect.set(front, "enemySeen", true);
			if (front.fieldOfView != null) front.fieldOfView[hero.pos] = true;
			h.require(!front.surprisedBy(hero) && ambush.surprisedBy(hero), "正面和偷袭");
			h.check(sword.proc(hero, front, 7) == 7 && front.buff(Weakness.class) != null
					&& front.buff(Weakness.class).cooldown() == 3, "正面无负面时只附加虚弱");
			h.check(sword.proc(hero, front, 7) == 19 && front.buff(Weakness.class).cooldown() == 3, "已有一种负面，不续虚弱");
			Buff.append(front, Weakness.class, 2);
			h.check(front.buffs(Weakness.class).size() == 2 && sword.proc(hero, front, 7) == 19, "同种负面只计一次");
			Buff.affect(front, Cripple.class, 4);
			Buff.affect(front, Slow.class, 4);
			h.check(sword.proc(hero, front, 7) == 31, "三种负面封顶两层");
			h.check(sword.proc(hero, ambush, 7) == 19 && ambush.buff(Weakness.class) == null, "偷袭第一刀就有加伤");
			Buff.affect(ambush, Cripple.class, 4);
			h.check(sword.proc(hero, ambush, 7) == 31, "偷袭与负面相加");
			sword.level(4);
			h.check(sword.proc(hero, ambush, 7) == 55, "强化后按当前等级计算每层");
			h.check(hero.attack(ambush, 1, 0, Char.INFINITE_ACCURACY) && ambush.buff(Weakness.class) == null, "实战命中已有负面者不附带虚弱");
		});
		h.frames(6);
		h.world("解除临时主手", () -> hero.belongings.setWeapon(null));
		h.give(cutter);
		h.give(sword);
		wording(h, cutter, sword);
	}
}
