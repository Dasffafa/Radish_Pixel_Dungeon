package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Recipe;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfParalyticGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionPack;
import com.shatteredpixel.shatteredpixeldungeon.items.recipes.ArtificerRecipes;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Projecting;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.BreakBall;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.Senbon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingChain;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingClub;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingHammer;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;
import java.util.ArrayList;
import java.util.Arrays;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class PackedItems implements Scenario {
	private final Recipe chain = new ArtificerRecipes.MissileCombine();
	private final Recipe pack = new ArtificerRecipes.PotionCombine();

	public String describe() { return "奇械师炼金打包保留投武属性，预览不消耗，整包投掷一次结算"; }

	private ArrayList<Item> slots(Item... items) {
		return new ArrayList<>(Arrays.asList(items));
	}

	private boolean onFloor(int cell, Item item) {
		Heap heap = Dungeon.level.heaps.get(cell);
		return heap != null && heap.items.contains(item) && item.quantity() == 1;
	}

	private void stacks(H h) {
		ThrowingClub clubs = new ThrowingClub();
		clubs.quantity(5);
		clubs.level(1);
		clubs.repair(-37);
		h.check(chain.brew(slots(clubs, clubs)) == null && clubs.quantity() == 5, "同一个物品不能占两个材料格");
		h.check(chain.brew(slots(clubs, new ThrowingHammer().quantity(0))) == null && clubs.quantity() == 5, "空材料格不吞另一件");
		h.check(chain.cost(slots(clubs)) == 3, "单叠至多取三件");
		ThrowingChain partial = (ThrowingChain)chain.brew(slots(clubs));
		h.check(clubs.quantity() == 2 && clubs.durabilityLeft() == 63 && partial.missiles.size() == 3
				&& partial.missiles.stream().allMatch(m -> m.quantity() == 1 && m.trueLevel() == 1
				&& m.durabilityLeft() == 100 && Reflect.get(m, "parent") == null), "未用完整叠时磨损留在原叠");
		ThrowingChain rest = (ThrowingChain)chain.brew(slots(clubs));
		h.check(clubs.quantity() == 0 && rest.missiles.size() == 2 && rest.missiles.get(0).durabilityLeft() == 100
				&& rest.missiles.get(1).durabilityLeft() == 63, "整叠用尽只有最后一件继承磨损");

		Potion unknown = Reflection.newInstance(Potion.getUnknown().iterator().next());
		unknown.quantity(3);
		h.check(pack.sampleOutput(slots(unknown)) == null && pack.brew(slots(unknown)) == null
				&& !unknown.isIdentified() && unknown.quantity() == 3, "未鉴定药剂不预览也不消耗");
		Potion gas = new PotionOfToxicGas();
		Potion stun = new PotionOfParalyticGas();
		gas.identify().quantity(5);
		stun.identify().quantity(3);
		ArrayList<Item> mixed = slots(gas, stun);
		h.check(pack.cost(mixed) == 2 && pack.energyCost(mixed) == 0, "混合两格各取一瓶，应用奇械师折扣");
		PotionPack preview = (PotionPack)pack.sampleOutput(mixed);
		h.check(preview.potions.size() == 2 && preview.potions.get(1) instanceof PotionOfParalyticGas
				&& gas.quantity() == 5 && stun.quantity() == 3, "混合药水包预览与两格材料对应");
		PotionPack made = (PotionPack)pack.brew(mixed);
		h.check(gas.quantity() == 4 && stun.quantity() == 2 && made.potions.size() == 2
				&& made.potions.get(0) instanceof PotionOfToxicGas && made.potions.get(1) instanceof PotionOfParalyticGas,
				"消耗的药剂和装包的品种一致");
		PotionPack three = (PotionPack)pack.brew(slots(gas));
		h.check(gas.quantity() == 1 && three.potions.size() == 3 && pack.brew(slots(gas)) == null,
				"单叠四瓶仅取三瓶，不能用最后一瓶继续打包");
		h.require(made.collect(), "药水包放入背包");
	}

	private void properties(H h, ThrowingChain result, BreakBall original) {
		h.require(result != null && result.missiles.size() == 2 && result.missiles.get(0) instanceof BreakBall
				&& result.missiles.get(1) instanceof ThrowingClub, "两件武器顺序正确");
		BreakBall ball = (BreakBall)result.missiles.get(0);
		h.check(ball != original && ball.trueLevel() == 1 && ball.durabilityLeft() == 83
				&& ball.baseStrReq == 17 && ball.variant == BreakBall.VARIANT_EGG && ball.image().equals(original.image()),
				"保持等级、耐久、力量需求和球体外观");
		h.check(ball.enchantment instanceof Projecting && ball.enchantment != original.enchantment
				&& ball.enchantHardened && ball.augment == Weapon.Augment.DAMAGE && !ball.cursedKnown,
				"保存附魔、硬化、增幅与已知信息");
		h.check(result.missiles.stream().allMatch(m -> m.quantity() == 1 && Reflect.get(m, "parent") == null),
				"链内单件和原叠没有耐久关联");
	}

	private void craft(H h, ThrowingClub stack) {
		Hero hero = Dungeon.hero;
		BreakBall ball = new BreakBall();
		ball.setVariant(BreakBall.VARIANT_EGG);
		ball.baseStrReq = 17;
		ball.level(1);
		ball.repair(-17);
		ball.enchant(new Projecting());
		ball.enchantHardened = true;
		ball.augment = Weapon.Augment.DAMAGE;
		h.require(ball.collect(), "拥有附魔破坏球");
		ball.cursedKnown = false;
		stack.quantity(2);
		stack.repair(-43);
		ArrayList<Item> input = slots(ball.detach(hero.belongings.backpack), stack.detach(hero.belongings.backpack));
		h.require(Reflect.get(input.get(1), "parent") == stack && Recipe.findRecipes(input).stream()
				.anyMatch(ArtificerRecipes.MissileCombine.class::isInstance), "逐格从背包取下材料");
		Random.pushGenerator(761);
		long expected;
		try {
			expected = Random.Long();
		} finally {
			Random.popGenerator();
		}
		Random.pushGenerator(761);
		try {
			for (int i = 0; i < 2; i++) properties(h, (ThrowingChain)chain.sampleOutput(input), ball);
			h.check(Random.Long() == expected, "重复预览不消耗本局随机数");
		} finally {
			Random.popGenerator();
		}
		h.check(ball.quantity() == 1 && !ball.cursedKnown && input.get(1).quantity() == 1
				&& stack.quantity() == 1 && stack.durabilityLeft() == 57, "预览不改变已知状态和原叠");
		ThrowingChain made = (ThrowingChain)chain.brew(input);
		properties(h, made, ball);
		h.check(input.stream().allMatch(i -> i.quantity() == 0) && chain.brew(input) == null, "材料只结算一次");
		ThrowingChain saved = (ThrowingChain)made.duplicate();
		properties(h, saved, ball);
		h.require(saved.collect(), "重载后的投武链放入背包");
	}

	public void run(H h) {
		Arena.start(h);
		ThrowingClub stack = h.give(new ThrowingClub());
		h.world("核对配方和物品存读", () -> {
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.ARTIFICER;
			hero.STR = 30;
			Reflect.set(hero, "attackSkill", Char.INFINITE_ACCURACY);
			stacks(h);
			craft(h, stack);
		});

		HuntressHits.Target rat = h.spawn(new HuntressHits.Target(), Arena.c(14, 10));
		h.world("固定靶子", () -> {
			rat.state = rat.PASSIVE;
			rat.HP = rat.HT = 1000;
		});
		ThrowingChain hit = h.get(() -> Dungeon.hero.belongings.getItem(ThrowingChain.class));
		MissileWeapon ball = hit.missiles.get(0), club = hit.missiles.get(1);
		float start = h.now();
		h.throwAt(hit, Arena.c(14, 10));
		h.check(h.now() == start + 1 && h.get(() -> rat.main == 2 && hit.isEmpty()
				&& !Dungeon.hero.belongings.contains(hit)), "两件武器命中只过一个回合");
		h.check(h.get(() -> onFloor(Arena.c(14, 10), ball) && onFloor(Arena.c(14, 10), club)
				&& ball.durabilityLeft() == 83 - ball.durabilityPerUse() && club.durabilityLeft() == 100 - club.durabilityPerUse()
				&& stack.durabilityLeft() == 57), "每件命中扣自身一次耐久，地面不丢失，背包原叠不受影响");

		ThrowingChain miss = h.give(new ThrowingChain());
		ThrowingClub missed = new ThrowingClub();
		h.world("敌人闪避", () -> {
			rat.evasion = Char.INFINITE_EVASION;
			miss.add(missed);
			miss.add(new ThrowingHammer());
		});
		int cell = h.get(() -> rat.pos);
		h.throwAt(miss, cell);
		h.check(h.get(() -> rat.main == 2 && missed.durabilityLeft() == 100 && miss.isEmpty()
				&& Dungeon.level.heaps.get(cell).items.stream().anyMatch(i -> i instanceof ThrowingHammer
				&& ((MissileWeapon)i).durabilityLeft() == 100)), "闪避不额外扣耐久，未命中武器仍落地");

		ThrowingChain ground = h.give(new ThrowingChain());
		Senbon needles = new Senbon();
		ThrowingHammer hammer = new ThrowingHammer();
		h.world("向空地扔武器链", () -> {
			needles.repair(-23);
			ground.add(needles);
			ground.add(hammer);
		});
		int landing = Arena.c(7, 10);
		h.throwAt(ground, landing);
		h.check(h.get(() -> ground.isEmpty() && onFloor(landing, needles) && onFloor(landing, hammer)
				&& needles.durabilityLeft() == 77 && hammer.durabilityLeft() == 100), "投向空地整束千本落地，两件均不额外磨损");

		PotionPack gas = h.get(() -> Dungeon.hero.belongings.getItem(PotionPack.class));
		int cloud = Arena.c(10, 15);
		h.throwAt(gas, cloud);
		h.check(h.get(() -> gas.isEmpty() && Blob.volumeAt(cloud, ToxicGas.class) > 0
				&& Blob.volumeAt(cloud, ParalyticGas.class) > 0), "两瓶不同药剂在同一落点生效");
	}
}
