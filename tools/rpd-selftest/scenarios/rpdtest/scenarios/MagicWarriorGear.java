package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.definition.subclasses.MagicWarrior;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Shopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.events.AttackHitEvent;
import com.shatteredpixel.shatteredpixeldungeon.events.EventManager;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.LeatherArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.curses.AntiEntropy;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.secondary.BlackBelt;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.WeaponFamily;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.curses.DoubleEdged;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.*;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfFuror;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfMight;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndTradeItem;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndUseItem;
import com.watabou.noosa.Gizmo;
import com.watabou.utils.Point;
import java.util.ArrayList;
import java.util.List;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class MagicWarriorGear implements Scenario {
	public String describe() { return "魔武士卖出诅咒装备、转化与剑类加成"; }

	private static int hits;

	public static void onHit(AttackHitEvent e) {
		if (e.getAttacker() == Dungeon.hero && e.getDefender() instanceof HitRat) hits++;
	}

	public static class HitRat extends Rat {
		final List<DamageType> packets = new ArrayList<>();

		@Override
		public void damage(DamageInfo info) {
			packets.add(info.getType());
			super.damage(info);
		}
	}

	private void realHits(H h, Hero hero) {
		HitRat target = h.spawn(new HitRat(), Arena.c(11,10));
		h.world("主伤害和附加魔伤按顺序结算", () -> {
			hits = 0;
			EventManager.registerSubscriber(AttackHitEvent.class, MagicWarriorGear.class, "onHit", 1000);
			target.state = target.PASSIVE;
			target.HP = target.HT = 1000;
			int strength = hero.STR;
			hero.STR = 24;
			target.defenseSkill = 0;
			KindOfWeapon old = hero.belongings.weapon;
			hero.belongings.setWeapon(new Longsword());
			h.require(hero.attack(target, 1, 50, Char.INFINITE_ACCURACY), "长剑命中");
			h.check(target.packets.size()==2 && target.packets.get(0) != DamageType.MAGICAL
					&& target.packets.get(1)==DamageType.MAGICAL && hits==1,
					"长剑先结算主伤害，再附加一次魔伤 " + target.packets);
			target.HP = 1;
			target.packets.clear();
			h.require(hero.attack(target, 1, 50, Char.INFINITE_ACCURACY), "命中残血目标");
			h.check(!target.isAlive() && hits==2 && target.packets.size()==1
					&& target.packets.get(0)!=DamageType.MAGICAL, "主伤害击杀后仍发布一次命中事件，不对遗体追加魔伤 " + hits + target.packets);
			hero.belongings.setWeapon(old);
			hero.STR = strength;
		});
		h.frames(6);
	}

	private List<RedButton> inspect(H h, Item item, boolean selling, boolean offer) {
		h.world("展示装备", () -> GameScene.show(selling ? new WndTradeItem(item,null) : new WndUseItem(null,item)));
		h.frames(6);
		WndInfoItem w = h.findWindow(WndInfoItem.class);
		h.require(w!=null, "装备窗口");
		ScrollPane pane = h.get(() -> Reflect.get(w, "scroll"));
		if (pane != null) {
			h.world("窗口偏移后重新定位", () -> w.offset(0, 1));
			h.frames(3);
			Point start = h.get(() -> w.camera().cameraToScreen(40,pane.bottom()-4));
			Point mid = h.get(() -> w.camera().cameraToScreen(40,pane.bottom()-20));
			Point end = h.get(() -> w.camera().cameraToScreen(40,pane.top()+4));
			Feedback_ChallengeTouch.input(h,start,true);
			Feedback_ChallengeTouch.input(h,mid,true);
			Feedback_ChallengeTouch.input(h,end,true);
			Feedback_ChallengeTouch.input(h,end,false);
			h.frames(6);
			h.require(h.get(() -> w.parent != null && pane.content().camera.scroll.y > 0
					&& pane.content().camera.scroll.y + pane.height() >= pane.content().height()-0.5f),
					"拖动正文能读到最后一行，不误点按钮");
		}
		return h.get(() -> {
			List<Gizmo> children = Reflect.get(w,"members");
			List<RedButton> buttons = new ArrayList<>();
			int n = 0;
			for (Gizmo child : children) {
				if (!(child instanceof RedButton)) continue;
				RedButton btn = (RedButton)child;
				if (btn.text().equals(Messages.get(HeroSubClass.class,"magicwarrior_curse_convert"))) n++;
				h.check(btn.reqWidth() <= btn.width()+0.01f && btn.left() >= 0 && btn.right() <= w.camera.width,
						"按钮文字不越界 " + btn.text() + " " + btn.reqWidth() + "/" + btn.width());
				buttons.add(btn);
			}
			h.check(w.camera.height <= PixelScene.uiCamera.height && buttons.stream().allMatch(b ->
					b.bottom() <= w.camera.height && (pane == null || pane.bottom() <= b.top())),
					"底部操作与正文分开，整窗可见");
			h.check(n == (offer ? 1 : 0), "仅在已知诅咒的自有装备使用页提供转化");
			return buttons;
		});
	}

	private void click(H h, RedButton button) {
		Point center = h.get(() -> button.camera().cameraToScreen(button.left()+button.width()/2,button.top()+button.height()/2));
		Feedback_ChallengeTouch.tap(h,center);
		h.frames(6);
	}

	private void convert(H h,List<RedButton> buttons) {
		String label = Messages.get(HeroSubClass.class,"magicwarrior_curse_convert");
		click(h,buttons.stream().filter(b -> label.equals(b.text())).findFirst().orElseThrow());
		h.closeWindows();
	}

	@Override
	public void run(H h) {
		Arena.start(h, HeroClasses.WARRIOR);
		Hero hero = Dungeon.hero;
		Rat rat = new Rat();
		rat.state=rat.PASSIVE;
		rat.HP=rat.HT=2000;
		h.spawn(rat,Arena.c(12,10));
		h.world("逐件比较固定五十点命中后的魔伤", () -> {
			hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
			KindOfWeapon original = hero.belongings.weapon;
			for (Weapon w : new Weapon[]{new Sword(),new Shortsword(),new Longsword(),new Greatsword(),
					new Rapier(),new NamelessSword(),new Sickle(),new SilentPriceBlade(),new HolyDecree(),
					new CircleSword(),new Scimitar(), null}) {
				hero.belongings.setWeapon(w);
				boolean sword = w!=null && WeaponFamily.of(w).category()==WeaponFamily.Category.SWORD;
				int before=rat.HP;
				hero.subClass.onAttackProc(hero,rat,50,true,true);
				int actual=before-rat.HP;
				h.check(actual==(sword?20:10), (w==null?"徒手":w.name())+" 按面板剑类判定魔伤 "+actual);
			}
			hero.belongings.setWeapon(new Longsword());
			hero.belongings.attackingWithCard = true;
			int before = rat.HP;
			hero.subClass.onAttackProc(hero,rat,50,true,true);
			h.check(before-rat.HP == 10, "卡牌攻击不借主手剑加成");
			hero.belongings.attackingWithCard = false;
			for (int damage : new int[]{2, 3}) {
				before = rat.HP;
				hero.subClass.onAttackProc(hero, rat, damage, true, true);
				h.check(before-rat.HP == 1, "剑类加成先于取整，主伤害 " + damage + " 时追加 1 点");
			}
			MagicWarrior.gainCharge(hero);
			before = rat.HP;
			hero.subClass.onAttackProc(hero,rat,40,false,true);
			h.check(rat.HP == before && hero.buff(MagicWarrior.MagicWarriorCharge.class) != null,
					"未命中不消耗魔伤强化");
			hero.subClass.onAttackProc(hero,rat,40,true,true);
			h.check(before-rat.HP == 20 && hero.buff(MagicWarrior.MagicWarriorCharge.class) == null,
					"一层强化使长剑的额外魔伤从16提高到20，命中后清除");
			hero.belongings.setWeapon(original);
		});
		realHits(h, hero);
		EchoplexHammer hammer = h.give(new EchoplexHammer());
		h.world("带诅咒、等级未知的回音锤", () -> {
			hammer.enchant(new DoubleEdged());
			hammer.cursed=true;
			hammer.cursedKnown=false;
			hammer.levelKnown=false;
		});
		inspect(h,hammer,false,false);
		h.closeWindows();
		h.world("已知诅咒", () -> {
			h.check(!MagicWarrior.purgeCurseOnEquip(hero,hammer) && hammer.cursed, "未知诅咒不能转化");
			hammer.cursedKnown=true;
			BlackBelt belt = new BlackBelt();
			belt.cursedKnown = belt.cursed = true;
			hero.belongings.secondaryArmor = belt;
			h.check(MagicWarrior.canPurgeCurse(hero,belt), "能处理自有的次要护甲");
			hero.belongings.lostInventory(true);
			h.check(!MagicWarrior.canPurgeCurse(hero,belt) && !MagicWarrior.canPurgeCurse(hero,hammer),
					"遗失装备不能转化");
			hero.belongings.lostInventory(false);
			hero.belongings.secondaryArmor = null;
		});
		for (Languages lang : new Languages[]{Languages.CHINESE,Languages.ENGLISH}) {
			h.world("更换语言", () -> Messages.setup(lang));
			List<RedButton> sale = inspect(h,hammer,true,false);
			h.check(sale.size()==1,"只有卖出按钮 " + lang);
			h.screenshot("sale-"+lang);
			h.closeWindows();
			h.check(hammer.cursed && hero.belongings.contains(hammer) && hero.buff(MagicWarrior.CursePurgeCooldown.class)==null,
					"关闭出售界面不卖出也不消耗转化");
			inspect(h,hammer,false,true);
			h.screenshot("inventory-"+lang);
			h.closeWindows();
		}
		h.world("骰子主题", () -> hero.subClass = HeroSubClasses.DICE_MAGE);
		inspect(h, hammer, false, false);
		h.screenshot("inventory-dice");
		h.closeWindows();
		h.world("切回中文", () -> {
			Messages.setup(Languages.CHINESE);
			hero.subClass = HeroSubClasses.MAGIC_WARRIOR;
		});
		int gold = Dungeon.gold, price = Shopkeeper.buybackPrice(hammer);
		float saleTime=h.get(() -> Statistics.duration+Actor.now());
		List<RedButton> sale = inspect(h,hammer,true,false);
		click(h,sale.get(sale.size()-1));
		h.waitReady();
		float saleCost=h.get(() -> Statistics.duration+Actor.now()-saleTime);
		h.check(Math.abs(saleCost-1)<0.001f, "单件交易按原本的拾金耗时 "+saleCost);
		h.check(!hero.belongings.contains(hammer) && Dungeon.gold==gold+price && hammer.cursed
				&& hero.buff(MagicWarrior.CursePurgeCooldown.class)==null, "出售按原价结算，没有转化诅咒");
		h.closeWindows();
		h.world("离手后不能转化", () -> MagicWarrior.purgeCurseOnEquip(hero,hammer));
		h.check(hammer.cursed && hero.buff(MagicWarrior.CursePurgeCooldown.class)==null, "旧引用不生效");
		float time=h.get(() -> Statistics.duration+Actor.now());
		Sword sword=h.give(new Sword());
		LeatherArmor armor=h.give(new LeatherArmor());
		h.world("两件已知诅咒", () -> {
			sword.enchant(new DoubleEdged());
			sword.cursed = false;
			armor.inscribe(new AntiEntropy());
			armor.cursed = false;
			sword.cursedKnown=armor.cursedKnown=true;
		});
		convert(h,inspect(h,sword,false,true));
		h.check(!sword.cursed && sword.hasGoodEnchant() && hero.buff(MagicWarrior.CursePurgeCooldown.class)!=null
				&& hero.buff(MagicWarrior.CursePurgeCooldown.class).cooldown()==1000, "武器得到正面附魔并进入冷却");
		inspect(h,armor,false,false);
		h.closeWindows();
		h.world("冷却期间重复调用", () -> h.check(!MagicWarrior.purgeCurseOnEquip(hero,armor) && armor.hasCurseGlyph(), "冷却中不能再转化"));
		h.world("冷却后", () -> Buff.detach(hero,MagicWarrior.CursePurgeCooldown.class));
		convert(h,inspect(h,armor,false,true));
		h.check(!armor.cursed && armor.hasGoodGlyph(), "护甲得到正面刻印");
		RingOfFuror ring=h.give(new RingOfFuror());
		h.world("戒指只解除诅咒", () -> {
			Buff.detach(hero,MagicWarrior.CursePurgeCooldown.class);
			ring.cursed=ring.cursedKnown=true;
		});
		int level=ring.level();
		convert(h,inspect(h,ring,false,true));
		h.check(!ring.cursed && ring.level()==level, "戒指解除诅咒且不改变等级");
		h.check(h.get(() -> Math.abs(Statistics.duration+Actor.now()-time)<0.001f), "转化没有额外耗时");
		RingOfMight might = new RingOfMight();
		h.world("已穿戴的根骨之戒需要即时更新生命上限", () -> {
			Buff.detach(hero,MagicWarrior.CursePurgeCooldown.class);
			might.level(2);
			might.cursed = might.cursedKnown = true;
			hero.belongings.ring = might;
			might.activate(hero);
			hero.updateHT(false);
			hero.HP = 8;
			int cursedHT = hero.HT;
			h.require(MagicWarrior.purgeCurseOnEquip(hero,might), "解除已装备戒指的诅咒");
			int cleanHT = hero.HT;
			hero.updateHT(false);
			h.check(cleanHT > cursedHT && cleanHT == hero.HT && hero.HP == 8,
					"诅咒解除后上限即时更新，不回血 " + cursedHT + " → " + cleanHT + "，预期 " + hero.HT);
		});
	}
}
