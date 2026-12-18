package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.effects.EnchantmentEffect;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.Annoying;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Shuriken;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.utils.Random;
import java.util.ArrayList;
import java.util.HashSet;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class EnchantVisuals implements Scenario {
	public String describe() { return "附魔弧光、箭矢来源、命中与挥空、战斗随机数、视野与复用"; }

	static EnchantmentEffect active() {
		Group group = Reflect.get(Game.scene(), "effects");
		ArrayList<Gizmo> list = Reflect.get(group, "members");
		for (Gizmo g : list) if (g instanceof EnchantmentEffect && g.alive) return (EnchantmentEffect)g;
		return null;
	}

	private static boolean matches(Weapon item, Weapon source) {
		EnchantmentEffect.Look look = EnchantmentEffect.look(item, Dungeon.hero);
		return look != null && Reflect.<Integer>get(look, "color") == source.glowing().color;
	}

	public void run(H h) {
		Arena.start(h);
		h.timeScale(0.25f);
		Rat rat = Arena.dummy(h, Arena.c(11, 10));
		Sword sword = new Sword();
		h.world("普通武器和未识别的诅咒", () -> {
			h.check(EnchantmentEffect.look(sword, Dungeon.hero) == null, "普通武器无附魔效果");
			sword.enchant(new Annoying());
			sword.cursedKnown = false;
			h.check(EnchantmentEffect.look(sword, Dungeon.hero) == null, "未知诅咒不显示");
			sword.cursedKnown = true;
			h.check(matches(sword, sword), "已识别的诅咒使用原有颜色");
			SpiritBow bow = new SpiritBow();
			bow.enchant(new Blazing());
			h.check(matches(bow.knockArrow(), bow) && matches(bow.altknockArrow(), bow), "两种灵能箭都取发射弓的颜色");
			bow.enchant(new Annoying());
			bow.cursedKnown = false;
			h.check(EnchantmentEffect.look(bow.knockArrow(), Dungeon.hero) == null, "弓的未识别诅咒不泄露");
			CompositeCrossbow composite = new CompositeCrossbow();
			composite.enchant(new Shocking());
			h.check(matches(composite.combinedArrow(), composite), "复合弩箭取发射弩的颜色");
			Crossbow crossbow = new Crossbow();
			crossbow.enchant(new Chilling());
			Dungeon.hero.belongings.weapon = crossbow;
			Dart dart = new Dart();
			dart.throwPos(Dungeon.hero, rat.pos);
			h.check(matches(dart, crossbow), "飞镖与弩使用同一附魔");
			Dungeon.hero.belongings.weapon = sword;
			h.check(EnchantmentEffect.look(dart, Dungeon.hero) == null, "换武器后不取旧弩的附魔");
			sword.enchant(new Projecting());
			Dungeon.hero.STR = 30;
			Reflect.set(Dungeon.hero, "attackSkill", Char.INFINITE_ACCURACY);
		});
		h.world("主线攻击命中", () -> {
			int before = rat.HP;
			h.check(Dungeon.hero.attack(rat) && rat.HP < before, "实际出手成功扣血");
		});
		h.frames(4);
		EnchantmentEffect swing = h.get(EnchantVisuals::active);
		h.check(swing != null && Reflect.<Boolean>get(swing, "landed") && Reflect.<Boolean>get(swing, "melee"),
				"近战命中显示弧光和散点");
		h.screenshot("enchanted-swing");
		h.timeScale(1);
		h.frames(45);
		h.check(h.get(EnchantVisuals::active) == null, "出手动画自然结束");

		h.frames(30);
		h.timeScale(0.25f);
		h.world("挥空", () -> {
			int before = rat.HP;
			rat.defenseSkill = Char.INFINITE_EVASION;
			Reflect.set(rat, "enemySeen", true);
			rat.fieldOfView = null;
			h.check(!Dungeon.hero.attack(rat) && rat.HP == before, "挥空不扣血");
		});
		h.frames(4);
		h.check(h.get(EnchantVisuals::active) == swing && swing != null && !Reflect.<Boolean>get(swing, "landed"),
				"复用时挥空不显示命中散点");
		h.screenshot("enchanted-miss");
		h.get(() -> { Dungeon.level.heroFOV[rat.pos] = false; return true; });
		h.frames(3);
		h.check(h.get(EnchantVisuals::active) == null, "视野消失后停止绘制");
		h.get(() -> {
			EnchantmentEffect.strike(Dungeon.hero, rat, sword, true);
			Dungeon.level.heroFOV[rat.pos] = true;
			Buff.affect(Dungeon.hero, MagicImmune.class, 2);
			EnchantmentEffect.strike(Dungeon.hero, rat, sword, true);
			Buff.detach(Dungeon.hero, MagicImmune.class);
			return true;
		});
		h.frames(3);
		h.check(h.get(EnchantVisuals::active) == null, "视野外和魔免下不生成新特效");

		h.timeScale(3f);
		h.frames(40);
		Weapon.Enchantment[] patterns = {new Blazing(), new Chilling(), new Shocking(), new Blooming(),
				new Vampiric(), new Grim(), new Lucky(), new Kinetic()};
		MissileSprite[] shots = new MissileSprite[patterns.length];
		int[] arrived = {0};
		h.timeScale(0.18f);
		h.world("八种附魔同屏", () -> {
			HashSet<Object> styles = new HashSet<>();
			for (int i = 0; i < patterns.length; i++) {
				MissileSprite m = shots[i] = new MissileSprite();
				Dungeon.hero.sprite.parent.add(m);
				Shuriken star = new Shuriken();
				star.enchant(patterns[i]);
				int row = i < 4 ? 3 + 2*i : 11 + 2*(i - 4);
				m.reset(Arena.c(7, row), Arena.c(13, row), star, () -> arrived[0]++);
				EnchantmentEffect.Look look = Reflect.get(m, "trail");
				if (look != null) styles.add(Reflect.get(look, "shape"));
			}
			h.check(styles.size() == patterns.length, "八种不同的拖尾形状");
		});
		h.require(h.waitUntil(() -> shots[0].x > 174 && shots[0].alive, 200), "在视野中截取飞行帧");
		h.screenshot("eight-trails");
		h.timeScale(1);
		h.frames(40);
		h.check(arrived[0] == shots.length, "投射物回调各执行一次");
		Rat[] targets = new Rat[patterns.length];
		for (int i = 0; i < targets.length; i++) {
			targets[i] = Arena.dummy(h, Arena.c(i%2 == 0 ? 8 : 12, 5 + 3*(i/2)));
		}
		h.timeScale(0.25f);
		h.world("八种命中特效同屏", () -> {
			for (int i = 0; i < targets.length; i++) {
				Shuriken star = new Shuriken();
				star.enchant(patterns[i]);
				EnchantmentEffect.strike(Dungeon.hero, targets[i], star, true);
			}
		});
		h.frames(24);
		h.check(h.get(EnchantVisuals::active) != null, "附魔命中动画播放中");
		h.screenshot("eight-impacts");
		h.timeScale(1);
		h.frames(40);
		h.check(h.get(EnchantVisuals::active) == null, "命中特效回收");
		h.world("回收后复用飞行精灵", () -> {
			SpiritBow bow = new SpiritBow();
			bow.enchant(new Blazing());
			shots[0].reset(Arena.c(7, 11), Arena.c(13, 11), bow.knockArrow(), () -> arrived[0]++);
			h.check(Reflect.get(shots[0], "trail") != null, "灵能弓发射时生成弓的拖尾");
			bow.enchant(new Annoying());
			bow.cursedKnown = false;
			shots[1].reset(Arena.c(7, 12), Arena.c(13, 12), bow.knockArrow(), () -> arrived[0]++);
			h.check(Reflect.get(shots[1], "trail") == null, "未知诅咒的箭复用后无拖尾");
			Random.pushGenerator(712L);
			int expected;
			try {
				expected = Random.Int();
			} finally {
				Random.popGenerator();
			}
			Random.pushGenerator(712L);
			try {
				EnchantmentEffect.Look look = EnchantmentEffect.look(sword, Dungeon.hero);
				look.trail(120, 120, 170, 160, 1);
				EnchantmentEffect.strike(Dungeon.hero, rat, sword, true);
				h.check(Random.Int() == expected, "绘制与出手不改变战斗随机序列");
			} finally {
				Random.popGenerator();
			}
		});
		h.frames(50);
		h.check(arrived[0] == shots.length+2 && h.get(EnchantVisuals::active) == null, "箭矢和弧光正常结束");
	}
}
