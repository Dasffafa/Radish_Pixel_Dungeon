package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blizzard;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.rector.RectorSkills;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DruidVines;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.HolyLand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.YetWand.WandOfCorret;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.BlizzardTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.InfernoTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.PathFinder;
import rpdtest.H;
import rpdtest.Reflect;
import rpdtest.Scenario;

public class ImpVaultEffects implements Scenario {
	public String describe() { return "宝库中的投掷、惩戒、圣地与藤蔓按主线入口结算"; }

	public void run(H h) {
		h.newGame(HeroClasses.WARRIOR, "CAVERN");
		ImpVault.openEntrance(h, 20);
		int entrance = h.get(() -> Dungeon.depth);
		h.require(entrance >= 20 && entrance <= 23, "主线城市委托层");
		int depth = Math.min(19, entrance - 3);
		int smite = 12 + depth;
		ImpVault.confirmEntrance(h);
		h.saveAndReload();
		h.require(h.get(() -> Imp.Quest.entranceDepth == entrance && Dungeon.depth == 1), "读档保留入口 " + entrance);
		int pos = h.get(() -> {
			for (int dir : PathFinder.NEIGHBOURS8) {
				int cell = Dungeon.hero.pos + dir;
				if (Dungeon.level.passable[cell] && Actor.findChar(cell) == null) return cell;
			}
			return -1;
		});
		h.require(pos >= 0, "主角身旁有测试空间");
		Rat target = h.spawn(new Rat(), pos);
		h.world("对照入口的实际伤害和技能说明", () -> {
			target.HP = target.HT = 200;
			Hero hero = Dungeon.hero;
			hero.subClass = HeroSubClasses.LITTLE_KNIGHT;
			ThrowingStone stone = new ThrowingStone();
			stone.proc(hero, target, 1);
			Poison poison = target.buff(Poison.class);
			h.check(poison != null && Reflect.<Float>get(poison, "left") == depth + 2, "小骑士投掷中毒 " + (depth + 2) + " 回合");
			Reflect.call(stone, "addBleedingEffect", new Class<?>[]{int.class}, pos);
			h.check(target.buff(Bleeding.class).level() == depth + 3, "投掷流血强度 " + (depth + 3));
			Buff.detach(target, Poison.class);
			Buff.detach(target, Bleeding.class);
			hero.subClass = HeroSubClasses.NONE;
			h.check(new WandOfCorret().min(0) == smite && new RectorSkills.CORRECT().desc().equals(
					Messages.get(RectorSkills.CORRECT.class, "desc", smite)), "惩戒面板和基础伤害一致");
			int before = target.HP;
			hero.WandOfCorrectNoTime(1, target);
			h.check(before - target.HP == smite, "额外惩戒伤害 " + smite);
			HolyLand.DemonDmage holy = Buff.affect(target, HolyLand.DemonDmage.class);
			before = target.HP;
			holy.act();
			String radius = Messages.get(RectorSkills.HOLYLAND.class, "radius0");
			String desc = Messages.get(RectorSkills.HOLYLAND.class, "desc", radius, 3);
			h.check(before - target.HP == 3 && desc.equals(new RectorSkills.HOLYLAND().desc()), "圣地伤害和说明一致");
			DruidVines vines = new DruidVines();
			vines.pos = hero.pos;
			before = target.HP;
			vines.defenseProc(target, 1);
			h.check(before - target.HP == 12 + depth / 3, "藤蔓反伤 " + (12 + depth / 3));
			hero.subClass = HeroSubClasses.BATTLEPREIST;
			h.check(new RectorSkills.CORRECT().desc().equals(Messages.get(RectorSkills.CORRECT.class, "desc_plus", smite)),
					"神罚时刻显示入口层基础伤害");
			new BlizzardTrap().set(pos).activate();
			new InfernoTrap().set(pos).activate();
			h.check(Blob.volumeAt(hero.pos, Blizzard.class) == 40 + depth && Blob.volumeAt(hero.pos, Inferno.class) == 60 + 2 * depth,
					"暴雪与炼狱的相邻格浓度按入口层计算");
		});
	}
}
