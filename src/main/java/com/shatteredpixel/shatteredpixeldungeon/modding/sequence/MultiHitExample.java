/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.sequence;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

/** 전용 이미지 없음. 0.2초 준비 후 0.15초 간격으로 6번 공격하고 0.4초 후 종료한다. */
public final class MultiHitExample {
    private MultiHitExample() {}
    public static SkillSequence cast(Hero hero, Char enemy) {
        if (hero == null || enemy == null || Dungeon.level == null || hero.isCharmedBy(enemy)
                || !enemy.isAlive() || enemy.alignment != Char.Alignment.ENEMY || enemy.invisible > 0
                || !Dungeon.level.heroFOV[enemy.pos] || !Dungeon.level.adjacent(hero.pos, enemy.pos)) return null;
        SkillTimeline.Builder plan = new SkillTimeline.Builder();
        plan.at(0, () -> {
            Invisibility.dispel(hero);
            if (hero.sprite != null) hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.POSITIVE, "연속 공격");
        });
        for (int i = 0; i < 6; i++) {
            plan.at(.2f + i * .15f, () -> {
                if (!enemy.isAlive() || !Dungeon.level.adjacent(hero.pos, enemy.pos)) return;
                // 콜백에서 기본 onAttackComplete/next를 호출하지 않는다. 시간 소모와 해제는 Sequence가 담당한다.
                if (hero.sprite != null) hero.sprite.attack(enemy.pos, () -> {});
                hero.attack(enemy, 1f, 0f, 1f);
            });
        }
        plan.endAt(.2f + 5 * .15f + .4f);
        return SkillSequence.start(hero, plan.build(), 1f);
    }
}
