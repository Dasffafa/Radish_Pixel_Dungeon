package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.*;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.Dog;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.GiantWorm;
import com.shatteredpixel.shatteredpixeldungeon.items.Waterskin;
import com.shatteredpixel.shatteredpixeldungeon.items.Dewdrop;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import rpdtest.H;
import rpdtest.Scenario;

public class HealingSeal implements Scenario {
 public String describe() { return "犬咬禁疗、酊剂重复减时、水袋、用餐和吸血的边界"; }

 public void run(H h) {
  h.newGameInArena(HeroClasses.WARRIOR, "HOUNDSEAL");
  h.setHeroHP(82,100);
  Hero hero = Dungeon.hero;
  Waterskin flask = hero.belongings.getItem(Waterskin.class);
  Dog dog = h.spawn(new Dog(), h.xy(11, 10));
  h.world("有盾和无盾的咬伤", () -> {
   dog.state = dog.PASSIVE;
   Buff.detach(hero, Regeneration.class);
   Buff.affect(hero, TinctureBuff.class);
   Buff.affect(hero, Barrier.class).setShield(80);
   h.require(dog.attack(hero,1,6,Char.INFINITE_ACCURACY),"咬中护盾");
   h.check(!HealingBlocked.isBlocked(hero) && hero.HP == 82, "护盾全吸收不禁疗");
   Buff.detach(hero, Barrier.class);
   h.require(dog.attack(hero,1,6,Char.INFINITE_ACCURACY),"咬伤");
   HealingBlocked block = hero.buff(HealingBlocked.class);
   h.require(hero.HP < 82 && block != null, "确实受到犬咬并禁疗");
   h.check(block.cooldown() == 3, "酊剂将初次四回合缩为三回合，实测 " + block.cooldown());
   h.require(dog.attack(hero,1,6,Char.INFINITE_ACCURACY),"再次咬伤");
   h.check(block.cooldown() == 6, "两次禁疗都应减时，共六回合，实测 " + block.cooldown());
   flask.fill();
  });
  int hp = hero.HP;
  float now = h.now();
  h.screenshot("bite");
  h.use(flask, "DRINK");
  h.waitReady();
  h.frames(4);
  h.check(hero.HP == hp && flask.isFull() && h.now() == now,"禁疗时不白喝水袋，生命 " + hp + " → " + hero.HP + "，水袋 " + flask.status() + "，耗时 " + (h.now()-now));
  h.screenshot("drink");
  h.world("回复和消耗", () -> {
   hero.HP = 20;
   h.check(hero.heal(6) == 0 && hero.HP == 20, "禁疗时即时回血应为零，生命 " + hero.HP);
   hero.HP = 20;
   h.check(!Dewdrop.consumeDew(1,hero,false) && hero.HP == 20,"地面露珠不应被白吃");
   hero.HP = 20;
   h.check(Dewdrop.consumeDew(1,hero,true) && hero.HP == 20,"楼梯上可移除挡路露珠，但不能恢复生命");
   hero.HP = 20;
   hero.talents.get(0).put(Talent.HEARTY_MEAL, 2);
   Talent.onFoodEaten(hero, 300, new Food());
   h.check(hero.HP == 20,"丰盛一餐不绕过禁疗，生命 " + hero.HP);
   hero.HP = 20;
   Buff.affect(hero, Healing.class).setHeal(9,0,3);
  });
  GiantWorm worm = h.spawn(new GiantWorm(),h.xy(9,10));
  h.world("被禁疗的吸血怪",()->{
   worm.state = worm.PASSIVE;
   worm.HP = 7;
   HealingBlocked.block(worm, 10);
   worm.attackProc(hero, 1);
   h.check(worm.HP == 7,"巨型蠕虫命中不能吸血，生命 " + worm.HP);
   Buff.detach(worm, HealingBlocked.class);
   worm.HP = 7;
   worm.attackProc(hero, 1);
   h.check(worm.HP == 8,"禁疗解除后每次命中回复一点");
  });
  h.saveAndReload();
  h.world("读档后的治疗",()->{
   Hero a = Dungeon.hero;
   h.require(HealingBlocked.isBlocked(a),"读档后依旧处于禁疗");
   h.check(a.heal(6) == 0 && a.HP == 20, "读档后也拦截即时治疗");
   a.HP=20;
   a.buff(Healing.class).act();
   h.check(a.HP == 20 && a.buff(Healing.class).iconTextDisplay().equals("9"),"待结算治疗完整保留");
   Buff.detach(a, HealingBlocked.class);
   a.buff(Healing.class).act();
   h.check(a.HP == 23 && a.buff(Healing.class).iconTextDisplay().equals("6"),"解除后如常结算三点");
   h.check(a.heal(4) == 4 && a.HP == 27,"即时治疗恢复");
   h.check(Dewdrop.consumeDew(1,a,false) && a.HP == 32, "露珠恢复五点");
  });
 }
}
