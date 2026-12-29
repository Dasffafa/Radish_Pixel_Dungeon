package rpdtest.scenarios;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.quest.vault.VaultBossElemental;
import com.shatteredpixel.shatteredpixeldungeon.damage.AttackBundle;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageInfo;
import com.shatteredpixel.shatteredpixeldungeon.damage.DamageType;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.Dagger;
import com.shatteredpixel.shatteredpixeldungeon.levels.VaultLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.vault.VaultFinalRoom;
import rpdtest.H;
import rpdtest.Scenario;

public class ImpVaultStrikes implements Scenario {
	public String describe() { return "巨型元素按双重打击拆分后的各段计算形态抗性"; }

	public void run(H h) {
		ImpVault.enter(h, "VAULT", 20);
		h.world("在宝库最后房间唤醒巨型元素", () -> {
			VaultFinalRoom room = ((VaultLevel)Dungeon.level).finalRoom();
			Dungeon.hero.pos = Dungeon.level.pointToCell(room.lockedDoor);
			room.processHeroStep(Dungeon.hero);
		});
		h.frames(5);
		h.world("电形态受到两段近战伤害", () -> {
			Hero hero = Dungeon.hero;
			hero.belongings.weapon = new Dagger();
			VaultBossElemental boss = (VaultBossElemental) Dungeon.level.mobs.stream()
					.filter(VaultBossElemental.class::isInstance).findFirst().orElseThrow();
			boss.setElementalForm(VaultBossElemental.ElementalForm.SHOCK);
			int hp = boss.HP;
			DamageInfo damage = new DamageInfo(20, DamageType.PHYSICAL_NO_ARMOR, hero, hero.belongings.weapon, hero);
			AttackBundle hit = new AttackBundle(hero, boss, damage, hero.belongings.weapon, null, null, null);
			hit.doubleStrike(65);
			hit.applyToTarget();
			h.note("elemental=" + (hp - boss.HP));
			h.check(hp - boss.HP == 6, "电形态对两次13点近战伤害各扣到3点");
		});
	}
}
