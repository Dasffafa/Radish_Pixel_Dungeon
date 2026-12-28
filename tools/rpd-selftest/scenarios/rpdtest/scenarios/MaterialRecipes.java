package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.*;
import com.shatteredpixel.shatteredpixeldungeon.items.AlchemyMaterial.*;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.PotionBandolier;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.VelvetPouch;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.brews.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.elixirs.*;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.*;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.AlchemyScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.Reflection;
import com.shatteredpixel.shatteredpixeldungeon.ui.QuickRecipe;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;

public class MaterialRecipes implements Scenario {
	public String describe() { return "六种怪物材料的配方、挑战费用、炼金指南与绒布袋"; }

	private void verify(H h, AlchemyMaterial material, Item other, int cost, Class<?> result, int amount) {
		String label = material.name() + " + " + other.getClass().getSimpleName();
		other.identify().quantity(2);
		if (other instanceof Bomb) other.level(2);
		ArrayList<Item> items = new ArrayList<>(Arrays.asList(material, other));
		ArrayList<Recipe> recipes = Recipe.findRecipes(items);
		h.require(recipes.size() == 1 && (recipes.get(0) instanceof Formula || recipes.get(0) instanceof Bomb.EnhanceBomb), label + " 匹配唯一");
		Recipe recipe = recipes.get(0);
		Item sample = recipe.sampleOutput(items);
		h.check(recipe.energyCost(items) == cost && sample.getClass() == result && sample.quantity() == amount
				&& material.quantity() == 1 && other.quantity() == 2, label + " 预览与能量");
		Dungeon.challenges |= Challenges.ALCHEMY_APPRENTICE;
		h.check(recipe.energyCost(items) == cost + 2,
				label + " 炼金学徒只加价一次");
		HeroSubClass subClass = Dungeon.hero.subClass;
		Dungeon.hero.subClass = HeroSubClasses.ARTIFICER;
		h.check(recipe.energyCost(items) == cost, label + " 工匠抵消学徒加价");
		Dungeon.challenges = 0;
		h.check(recipe.energyCost(items) == Math.max(0, cost - 2), label + " 工匠的费用最低为零");
		Dungeon.hero.subClass = subClass;
		Collections.reverse(items);
		h.check(Recipe.findRecipes(items).contains(recipe), label + " 反序放入");
		Item actual = recipe.brew(items);
		h.check(actual.getClass() == result && actual.quantity() == amount && other.quantity() == 1
				&& material.quantity() == 0, label + " 各消耗一份");
		if (other instanceof Bomb) {
			h.check(actual.level() == 2 && sample.level() == 2, label + " 保留强化等级");
			Reflect.call(other, "makeTemporary", new Class<?>[0]);
			h.check(Recipe.findRecipes(new ArrayList<>(Arrays.asList(Reflection.newInstance(material.getClass()), other))).isEmpty(),
					"临时炸弹不能用于合成");
		}
		h.check(recipe.brew(items) == null && other.quantity() == 1, label + " 材料耗尽不重复扣除");
	}

	public void run(H h) {
		Arena.start(h);
		h.world("全部材料配方", () -> {
			Dungeon.challenges = 0;
			Potion.initColors();
			ArrayList<Item> unknown = new ArrayList<>(Arrays.asList(new LifeDew(), new PotionOfHealing()));
			h.require(!unknown.get(1).isIdentified(), "配料未鉴定");
			h.check(Recipe.findRecipes(unknown).isEmpty(), "不能通过试配透露药剂种类");
			verify(h, new LifeDew(), new PotionOfHealing(), 0, PotionOfShielding.class, 1);
			verify(h, new LifeDew(), new Bomb(), 3, RegrowthBomb.class, 1);
			verify(h, new SoulThread(), new PotionOfMindVision(), 0, PotionOfMagicalSight.class, 1);
			verify(h, new SoulThread(), new ScrollOfTeleportation(), 6, PhaseShift.class, 6);
			verify(h, new ChargedCoil(), new PotionOfParalyticGas(), 6, ShockingBrew.class, 1);
			verify(h, new ChargedCoil(), new Bomb(), 2, ShockBomb.class, 1);
			verify(h, new StoneMarrow(), new PotionOfParalyticGas(), 0, PotionOfEarthenArmor.class, 1);
			verify(h, new StoneMarrow(), new ThrowingStone(), 4, StoneOfBlast.class, 1);
			verify(h, new DragonBlood(), new PotionOfLiquidFlame(), 8, ElixirOfDragonsBlood.class, 1);
			verify(h, new DragonBlood(), new Bomb(), 1, Firebomb.class, 1);
			verify(h, new EmberHeart(), new PotionOfLiquidFlame(), 6, InfernalBrew.class, 1);
			verify(h, new EmberHeart(), new PotionOfFrost(), 8, AquaBrew.class, 8);
			h.check(Recipe.findRecipes(new ArrayList<>(Arrays.asList(new EmberHeart(), new LifeDew()))).isEmpty(),
					"任意两种材料不能合成");
			h.check(Recipe.findRecipes(new ArrayList<>(Arrays.asList(new PotionOfHealing()))).stream()
					.anyMatch(r -> r instanceof ExoticPotion.PotionToExotic), "原本的合剂配方仍可用");
			HashSet<String> rows = new HashSet<>();
			for (int page = 0; page <= 8; page++) {
				for (QuickRecipe row : QuickRecipe.getRecipes(page)) {
					if (row == null) continue;
					ArrayList<Item> in = Reflect.get(row, "ingredients");
					if (!in.isEmpty() && in.get(0) instanceof AlchemyMaterial) {
						rows.add(in.get(0).getClass().getName() + "/" + in.get(1).getClass().getName());
					}
					row.destroy();
				}
			}
			h.check(rows.size() == 12, "手册中12个配方组合可见");
			PotionBandolier bandolier = new PotionBandolier();
			h.require(bandolier.collect(), "获得药剂挎带");
			VelvetPouch bag = Dungeon.hero.belongings.getItem(VelvetPouch.class);
			if (bag == null) {
				bag = new VelvetPouch();
				h.require(bag.collect(), "获得绒布袋");
			}
			for (AlchemyMaterial material : materials()) {
				h.check(material.isIdentified() && !material.isUpgradable() && Shopkeeper.canSell(material)
						&& material.energyVal() == 3, material.name() + " 可出售和提炼");
				h.check(material.collect() && bag.contains(material) && !bandolier.canHold(material),
						material.name() + " 自动装入绒布袋");
				h.check(Catalog.MISC_CONSUMABLES.items().contains(material.getClass()) && Catalog.isSeen(material.getClass()),
						material.name() + " 拾取后记入消耗品图鉴");
			}
		});
		h.saveAndReload();
		for (Languages lang : new Languages[]{Languages.ENGLISH, Languages.CHINESE}) {
			h.world("切换语言", () -> Messages.setup(lang));
			for (AlchemyMaterial material : materials()) {
				h.world("材料说明", () -> {
					Item actual = Dungeon.hero.belongings.getItem(material.getClass());
					h.require(actual != null && Dungeon.hero.belongings.getItem(VelvetPouch.class).contains(actual),
							"绒布袋中的材料读档可取");
					String text = actual.desc();
					String expected = Messages.get(actual, "desc");
					if (actual instanceof LifeDew) expected += "\n\n" + Messages.get(actual, "healing");
					h.check(!actual.name().isEmpty() && text.split("\n\n").length == 2
							&& text.equals(expected) && !text.contains("!!!")
							&& !text.contains("NTF") && !text.contains("%")
							&& actual.actions(Dungeon.hero).contains(AlchemyMaterial.AC_USE)
							&& !actual.actionName(AlchemyMaterial.AC_USE, Dungeon.hero).contains("!!!"),
							lang + " 仅说明来历和用法，配方留在炼金手册 " + actual.name());
					GameScene.show(new WndInfoItem(actual));
				});
				h.frames(5);
				h.screenshot(lang.name() + "-" + material.getClass().getSimpleName());
				h.closeWindows();
			}
		}
		h.world("在炼金釜中实际合成", () -> {
			Dungeon.energy = 2;
			h.require(new PotionOfHealing().identify().collect(), "药剂放入挎带");
			Bomb bomb = new Bomb();
			bomb.level(2);
			h.require(bomb.collect(), "带入强化炸弹");
			Game.switchScene(AlchemyScene.class);
		});
		h.frames(40);
		h.get(() -> {
			Bomb bomb = new Bomb();
			bomb.level(2);
			((AlchemyScene)Game.scene()).populate(new ArrayList<>(Arrays.asList(new ChargedCoil(), bomb)),
					Dungeon.hero.belongings);
			return true;
		});
		h.frames(15);
		h.screenshot("coil-preview");
		h.check(h.get(() -> {
			Reflect.call(Game.scene(), "combine", new Class[]{int.class}, 0);
			ShockBomb result = Dungeon.hero.belongings.getItem(ShockBomb.class);
			return result != null && result.level() == 2 && Dungeon.energy == 0
					&& Dungeon.hero.belongings.getItem(ChargedCoil.class) == null;
		}), "绒布袋中取出线圈，扣2能量，保留炸弹强化");
		h.frames(8);
		h.screenshot("coil-result");
		h.get(() -> {
			Dungeon.challenges |= Challenges.ALCHEMY_APPRENTICE;
			AlchemyScene scene = (AlchemyScene) Game.scene();
			scene.populate(new ArrayList<>(Arrays.asList(new LifeDew(), new PotionOfHealing())), Dungeon.hero.belongings);
			Component[] buttons = Reflect.get(scene, "combines");
			h.check(buttons[0].visible && !buttons[0].active, "学徒零能量不可炼制");
			Dungeon.challenges = 0;
			Reflect.call(scene, "updateState", new Class<?>[0]);
			h.check(buttons[0].visible && buttons[0].active, "普通零能量可炼制");
			return true;
		});
		h.frames(5);
		h.screenshot("free-preview");
		h.check(h.get(() -> {
			Reflect.call(Game.scene(), "combine", new Class[]{int.class}, 0);
			return Dungeon.energy == 0 && Dungeon.hero.belongings.getItem(LifeDew.class) == null
					&& Dungeon.hero.belongings.getItem(PotionOfShielding.class) != null;
		}), "零能量炼成，消耗凝露且能量不透支");
	}

	private AlchemyMaterial[] materials() {
		return new AlchemyMaterial[]{new LifeDew(), new SoulThread(), new ChargedCoil(),
				new StoneMarrow(), new DragonBlood(), new EmberHeart()};
	}
}
