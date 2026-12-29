package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior.StormAssaultTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackMissEvent;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModState;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.mods.ModType;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfArcana;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Propulsion;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CompositeCrossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Crossbow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MeleeWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Sword;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.darts.Dart;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

/** 实际攻击命中与反向未命中事件都经由选择窗口。只有成功突进才能获得护盾。 */
public class ArcanaRush implements Scenario {
	public String describe() { return "推进的接受与拒绝、落点、奥术护盾和最后一点回路耐久"; }

	private int shield(H h) {
		return h.get(() -> {
			Barrier barrier = Dungeon.hero.buff(Barrier.class);
			return barrier == null ? 0 : barrier.shielding();
		});
	}

	private void prompt(H h, Rat rat, boolean miss) {
		h.input("远程交锋", () -> {
			Hero hero = Dungeon.hero;
			if (miss) Propulsion.onAttackMiss(new AttackMissEvent(rat, hero, null, hero.belongings.weapon, null));
			else h.require(hero.attack(rat, 1, 0, Char.INFINITE_ACCURACY), "固定命中");
		});
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "出现突进询问");
	}

	private void shoot(H h, Rat rat, MeleeWeapon bow) {
		h.input("弩射击", () -> {
			Buff.detach(Dungeon.hero, Barrier.class);
			h.require(Dungeon.hero.shoot(rat, bow instanceof CompositeCrossbow
					? ((CompositeCrossbow) bow).combinedArrow() : new Dart()), "弩发射命中");
		});
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "弩命中后可选突进");
		accept(h);
	}

	private void accept(H h) {
		h.chooseOption(0);
		h.frames(4);
	}

	@Override
	public void run(H h) {
		Arena.start(h);
		final int origin = h.heroPos();
		Rat rat = Arena.dummy(h, Arena.c(14,10));
		Sword sword = new Sword();
		Propulsion enchant = new Propulsion();
		RingOfArcana ring = new RingOfArcana();
		h.world("装备推进", () -> {
			sword.identify();
			sword.enchant(enchant);
			Dungeon.hero.belongings.weapon = sword;
		});
		float start = h.get(Actor::now);
		prompt(h, rat, false);
		accept(h);
		h.check(h.get(() -> Dungeon.level.adjacent(Dungeon.hero.pos, rat.pos)) && shield(h) == 0, "无增强仍能突进，不送盾");
		h.placeHero(origin);
		h.world("佩戴未知奥术", () -> {
			ring.level(4);
			Dungeon.hero.belongings.ring = ring;
			ring.activate(Dungeon.hero);
			h.check(enchant.weaponDesc(sword).equals(enchant.desc()), "不泄露未知戒指强度");
			ring.identify();
			h.check(!enchant.weaponDesc(sword).equals(enchant.desc()), "已鉴定武器显示实际增幅");
		});
		prompt(h, rat, true);
		h.screenshot("ask");
		h.chooseOption(1);
		h.frames(4);
		h.check(h.heroPos() == origin && shield(h) == 0, "拒绝不移动不送盾");
		prompt(h, rat, true);
		h.input("突进前定身", () -> Dungeon.hero.rooted = true);
		accept(h);
		h.check(h.heroPos() == origin && shield(h) == 0, "定身时不送盾");
		h.world("封死落点", () -> {
			Dungeon.hero.rooted = false;
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(rat.pos + offset, Terrain.WALL);
		});
		prompt(h, rat, true);
		accept(h);
		h.check(h.heroPos() == origin && shield(h) == 0, "无空位不能凭空获得护盾");
		h.world("恢复场地", () -> {
			for (int offset : PathFinder.NEIGHBOURS8) Level.set(rat.pos + offset, Terrain.EMPTY);
			Dungeon.observe();
		});
		prompt(h, rat, true);
		accept(h);
		h.check(h.get(() -> Dungeon.level.adjacent(Dungeon.hero.pos, rat.pos)) && shield(h) == 5,
				"被攻击未命中，成功突进给五点盾 " + shield(h));
		h.screenshot("rush");
		h.placeHero(origin);
		prompt(h, rat, false);
		accept(h);
		h.check(shield(h) == 5 && h.get(Actor::now) == start, "不叠盾，不额外耗时");
		h.placeHero(origin);
		h.world("低强化", () -> {
			Buff.detach(Dungeon.hero, Barrier.class);
			ring.level(0);
		});
		prompt(h, rat, false);
		accept(h);
		h.check(shield(h) == 1, "零级奥术给一点盾");
		h.placeHero(origin);
		h.world("诅咒戒指", () -> {
			Buff.detach(Dungeon.hero, Barrier.class);
			ring.cursed = true;
		});
		prompt(h, rat, false);
		accept(h);
		h.check(shield(h) == 0 && h.heroPos() != origin, "诅咒戒指不送护盾也不阻止正常突进");
		h.placeHero(origin);
		h.world("恢复强化", () -> {
			ring.cursed = false;
			ring.level(12);
		});
		prompt(h, rat, true);
		h.input("选择前卸下武器", () -> Dungeon.hero.belongings.weapon = null);
		accept(h);
		h.check(h.heroPos() == origin && shield(h) == 0, "武器已离手时旧选项不生效");
		h.world("更换主手", () -> Dungeon.hero.belongings.weapon = sword);
		h.input("投掷飞镖", () -> Dungeon.hero.shoot(rat, new Dart()));
		h.frames(5);
		h.require(h.findWindow(WndOptions.class) != null, "远程攻击也能读取主手推进");
		accept(h);
		h.check(shield(h) == 5 && h.heroPos() != origin, "高强化的主手投掷仍然封顶五点");
		h.placeHero(origin);
		h.world("保留原护盾", () -> Buff.affect(Dungeon.hero, Barrier.class).setShield(13));
		prompt(h, rat, true);
		accept(h);
		h.check(shield(h) == 13, "不覆盖更高的原护盾");
		h.placeHero(origin);
		h.world("最后一点导能", () -> {
			Hero hero = Dungeon.hero;
			Buff.detach(hero, Barrier.class);
			ring.onLoss(hero);
			hero.belongings.ring = null;
			ModType type = ModType.WEAPON_CONDUIT;
			ModState.ensure(sword).add(type, type.life, type.parts, type.energy > 0).left = 1;
		});
		prompt(h, rat, false);
		accept(h);
		h.check(shield(h) == 4 && h.get(() -> !ModState.has(sword, ModType.WEAPON_CONDUIT)), "本次突进保留最后一点回路的强度");
		h.placeHero(origin);
		for (MeleeWeapon bow : new MeleeWeapon[]{new Crossbow(), new CompositeCrossbow()}) {
			h.input("用最后一点导能射击", () -> {
				Hero hero = Dungeon.hero;
				Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
				bow.enchant(new Propulsion());
				hero.belongings.setWeapon(bow);
				ModType type = ModType.WEAPON_CONDUIT;
				ModState.ensure(bow).add(type, type.life, type.parts, type.energy > 0).left = 1;
			});
			shoot(h, rat, bow);
			h.check(shield(h) == 4 && h.get(() -> !ModState.has(bow, ModType.WEAPON_CONDUIT)),
					bow.getClass().getSimpleName() + " 射击先计盾再扣耐久，实际 " + shield(h));
			h.placeHero(origin);
			shoot(h, rat, bow);
			h.check(shield(h) == 0 && h.heroPos() != origin, "下一击不沿用上次回路强度");
			h.placeHero(origin);
		}
		for (boolean modded : new boolean[]{false, true}) {
			Crossbow bow = new Crossbow();
			h.world("骤雨攻势第四层", () -> {
				Hero hero = Dungeon.hero;
				hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
				hero.talents.get(2).put(Talent.STORM_ASSAULT, 2);
				Buff.detach(hero, StormAssaultTracker.class);
				StormAssaultTracker tracker = Buff.affect(hero, StormAssaultTracker.class);
				for (int n = 0; n < 4; n++) tracker.onHit();
				bow.enchant(new Propulsion());
				hero.belongings.setWeapon(bow);
				if (modded) ModState.ensure(bow);
			});
			shoot(h, rat, bow);
			h.check(shield(h) == 5, "第五次攻防的推进不受空改装栏影响 " + modded + " 盾 " + shield(h));
			h.placeHero(origin);
		}
		h.world("魔免不触发附魔", () -> {
			Dungeon.hero.belongings.setWeapon(sword);
			Buff.affect(Dungeon.hero, Barrier.class).setShield(4);
			Buff.affect(Dungeon.hero, MagicImmune.class, 5);
			Propulsion.onAttackMiss(new AttackMissEvent(rat, Dungeon.hero, null, sword, null));
		});
		h.frames(5);
		h.check(h.findWindow(WndOptions.class) == null, "魔免不弹出推进询问");
		h.closeWindows();
		h.world("解除魔免", () -> Buff.detach(Dungeon.hero, MagicImmune.class));
		int before = shield(h);
		prompt(h, rat, true);
		h.input("目标消失", rat::banish);
		accept(h);
		h.check(h.heroPos() == origin && shield(h) == before, "目标消失不位移，不额外叠盾");
	}
}
