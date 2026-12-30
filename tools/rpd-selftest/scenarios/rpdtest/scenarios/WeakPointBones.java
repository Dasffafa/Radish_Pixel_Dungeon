package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer.NecroSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RadishEnemy.ClusteredSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Skeleton;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultSkeleton;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ClothArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrisonArmor;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import rpdtest.H;
import rpdtest.Scenario;

public class WeakPointBones implements Scenario {

	public String describe() {
		return "弱点洞悉下骷髅爆炸的第一轮防御、区域下限、护盾与免疫";
	}

	private int explode(Mob mob, Object cause) {
		Hero hero = Dungeon.hero;
		mob.pos = hero.pos + 1;
		mob.EXP = 0;
		GameScene.add(mob);
		int before = hero.HP;
		mob.die(cause);
		return before - hero.HP;
	}

	public void run(H h) {
		Arena.start(h);
		h.world("紧邻的骷髅死亡，第一轮防御足以完全抵挡爆炸", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.weapon = null;
			ClothArmor heavy = new ClothArmor() {
				@Override public int DRMin(int lvl) { return 100; }
				@Override public int DRMax(int lvl) { return 100; }
			};
			hero.belongings.armor = heavy;
			Dungeon.depth = 7;
			h.require(Dungeon.challengeRegion() == 2 && hero.drRoll() >= 100, "二区高防御");
			h.check(explode(new Skeleton(), null) == 0, "挑战关闭时仍能挡完");
			Dungeon.challenges |= Challenges.BAD_POINT;
			Rat bystander = new Rat() {
				@Override public int drRoll() { return 100; }
			};
			bystander.pos = hero.pos + 2;
			GameScene.add(bystander);
			int hp = bystander.HP;
			h.check(explode(new Skeleton(), null) == 3, "二区普通骷髅至少三点");
			h.check(bystander.HP == hp, "同一场爆炸不会给旁边的怪物保底伤害");
			h.check(explode(new NecroSkeleton(), null) == 3, "死灵法师召唤的骷髅同样保底");
			h.check(explode(new Skeleton(), Chasm.class) == 0, "坠入深渊不引爆");
			Buff.affect(hero, Barrier.class).setShield(2);
			h.check(explode(new Skeleton(), null) == 1 && hero.shielding() == 0, "先保底，再扣护盾");
			Buff.detach(hero, Barrier.class);
			hero.talents.get(1).put(Talent.IRON_STOMACH, 2);
			Buff.affect(hero, Talent.WarriorFoodImmunity.class, 1f);
			h.check(explode(new Skeleton(), null) == 0, "钢铁之胃二级免疫");
			Buff.detach(hero, Talent.WarriorFoodImmunity.class);
			hero.belongings.armor = new ClothArmor() {
				@Override public int DRMin(int lvl) { return 2; }
				@Override public int DRMax(int lvl) { return 2; }
			};
			int before = hero.HP;
			Skeleton.damageFromBones(new Skeleton(), hero, 12);
			h.check(before - hero.HP == 8, "高于下限时仍掷两次防御");
			hero.belongings.armor = null;
			PrisonArmor uniform = new PrisonArmor();
			uniform.new myMask().attachTo(hero);
			h.require(hero.buff(PrisonArmor.myMask.class) != null, "制式警服的免疫生效");
			h.check(explode(new Skeleton(), null) == 0, "警服完全免疫骨片");
			Buff.detach(hero, PrisonArmor.myMask.class);
			hero.belongings.armor = heavy;
			Dungeon.depth = 19;
			h.check(explode(new VaultSkeleton(), null) == 10, "四区宝库骷髅按当前区域保底");
			Dungeon.depth = 7;
			Buff.affect(hero, AscensionChallenge.class);
			h.check(explode(new Skeleton(), null) == 15, "返程时提升到十五点");
			Buff.detach(hero, AscensionChallenge.class);
			h.check(explode(new ClusteredSkeleton(), null) == 3, "聚合骷髅爆炸同样保底");
		});
	}
}
