package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Adrenaline;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FireImbue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Regeneration;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClasses;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishBoss.DragonCore;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.DesperateAdventurer;
import com.shatteredpixel.shatteredpixeldungeon.items.legacyItem.Muramasa;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.DragonOrb;
import rpdtest.H;
import rpdtest.Scenario;

public class DragonOrbActions implements Scenario {
	public String describe() { return "仅在实际消耗宝珠时触发物品联动，转身和禁止使用不会消耗"; }

	public void run(H h) {
		Arena.start(h, HeroClasses.MOONLIGHT);
		h.detach(Dungeon.hero, Regeneration.class);
		h.setHeroHP(100, 200);
		DesperateAdventurer mob = h.spawn(new DesperateAdventurer(), Arena.c(5, 10));
		DragonOrb orb = h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.world("圆球转向与禁用物品", () -> {
			mob.state = mob.PASSIVE;
			Dungeon.hero.skin = HeroClasses.MOONLIGHT_SKIN_SPHERE;
			Dungeon.hero.sphereAngle(90f);
			Buff.affect(Dungeon.hero, Muramasa.MuramasaMania.class);
		});
		h.use(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> Dungeon.hero.sphereAngle() == 90f && orb.quantity() == 3
				&& Dungeon.hero.HP == 100 && Dungeon.hero.buff(FireImbue.class) == null
				&& mob.buff(Adrenaline.class) == null), "禁止使用物品时不转身也不消耗");
		h.detach(Dungeon.hero, Muramasa.MuramasaMania.class);
		h.useAndWait(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> Dungeon.hero.sphereAngle() == 0f && orb.quantity() == 3
				&& Dungeon.hero.HP == 100 && Dungeon.hero.buff(FireImbue.class) == null
				&& mob.buff(Adrenaline.class) == null), "圆球第一次使用只转身");
		h.useAndWait(orb, DragonOrb.AC_USE);
		h.check(h.get(() -> orb.quantity() == 2 && Dungeon.hero.HP == 150 && mob.buff(Adrenaline.class) != null
				&& orb.info().contains("四分之一")),
				"面朝正面时自用一颗并触发消耗联动");
		h.detach(mob, Adrenaline.class);
		h.throwAt(orb, Arena.c(11, 10));
		h.check(h.get(() -> orb.quantity() == 1 && mob.buff(Adrenaline.class) == null),
				"投空的宝珠可以捡回，不算消耗");
		DragonCore core = h.spawn(new DragonCore(), Arena.c(10, 8));
		h.throwAt(orb, core.pos);
		h.check(h.get(() -> !Dungeon.hero.belongings.contains(orb) && !Dungeon.level.mobs.contains(core)
				&& mob.buff(Adrenaline.class) != null), "击碎龙核算作真正消耗宝珠");
		DragonOrb limited = h.give(new DragonOrb());
		h.give(new DragonOrb());
		h.world("开启伤痛难愈，清除已有火焰之力并转回正面", () -> {
			Dungeon.challenges |= Challenges.DAMAGE_NO;
			Buff.detach(Dungeon.hero, FireImbue.class);
			Dungeon.hero.sphereAngle(0f);
		});
		h.setHeroHP(100, 200);
		h.useAndWait(limited, DragonOrb.AC_USE);
		h.check(h.get(() -> limited.quantity() == 1 && Dungeon.hero.HP == 101
				&& Dungeon.hero.buff(FireImbue.class) != null && limited.info().contains("1点")
				&& !limited.info().contains("四分之一")), "伤痛难愈下消耗一颗宝珠，只回 1 点并获得火焰之力，说明吻合");
	}
}
