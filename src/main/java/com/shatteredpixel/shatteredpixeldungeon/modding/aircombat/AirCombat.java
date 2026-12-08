/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.aircombat;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import java.util.ArrayList;

/** 캐릭터/스킬에서 호출하는 공개 연결부. 별도 마나·직업·이미지 파일을 요구하지 않는다. */
public final class AirCombat {
    private AirCombat() {}
    public enum HitKind { NORMAL, LAUNCH, CONTACT }

    public static void recordContact(Char target) {
        Aerial aerial = target == null ? null : target.buff(Aerial.class);
        if (aerial != null) aerial.recordContact();
    }

    /** 일반 공격은 콤보+밀침, 띄우기는 새 공중 상태 또는 콤보 유지, CONTACT는 적중 기록만. */
    public static void onHit(Char attacker, Char target, HitKind kind) {
        if (target == null || !target.isAlive()) return;
        Aerial aerial = target.buff(Aerial.class);
        if (aerial == null && kind == HitKind.LAUNCH) {
            aerial = Buff.affect(target, Aerial.class);
            if (aerial.target == target && target.buff(Aerial.class) == aerial) aerial.recordContact();
            return; // 최초 띄우기는 추가 공중 콤보에 포함하지 않는다.
        }
        if (aerial == null) return;
        if (kind == HitKind.CONTACT) { aerial.recordContact(); return; }
        if (kind == HitKind.LAUNCH) { aerial.launchHit(); return; }
        aerial.normalHit();
        if (target.buff(Aerial.class) == aerial && canMove(target) && aerial.takeKnockback())
            pushAway(attacker, target, 1);
    }

    /** 명중은 원래 Hero.attack의 일반 명중치(1f)에 맡긴다. false면 공중 판정도 적용하지 않는다. */
    public static boolean attack(Hero hero, Char target, float damageMultiplier, HitKind kind) {
        Invisibility.dispel(hero);
        boolean hit = hero.attack(target, damageMultiplier, 0f, 1f);
        if (hit) onHit(hero, target, kind);
        return hit;
    }

    public static void finishAction(Hero hero) {
        if (hero != Dungeon.hero || Dungeon.level == null) return;
        for (Char target : new ArrayList<>(Actor.chars())) {
            Aerial aerial = target.buff(Aerial.class);
            if (aerial != null) aerial.finishAction();
        }
    }

    private static boolean canMove(Char victim) {
        return victim.isAlive() && !victim.rooted && !Char.hasProp(victim, Char.Property.IMMOVABLE);
    }

    static void recoveryKnockback(Char center) {
        if (Dungeon.level == null) return;
        for (Char nearby : new ArrayList<>(Actor.chars())) {
            if (nearby != center && Dungeon.level.distance(center.pos, nearby.pos) == 1)
                pushAway(center, nearby, 2);
        }
    }

    public static void pushAway(Char source, Char victim, int distance) {
        Level level = Dungeon.level;
        if (level == null || source == null || !canMove(victim)) return;
        int w = level.width(), dx = Integer.compare(victim.pos % w, source.pos % w);
        int dy = Integer.compare(victim.pos / w, source.pos / w);
        if (dx == 0 && dy == 0) return;
        int from = victim.pos, to = from;
        for (int step = 0; step < distance; step++) {
            int x = to % w + dx, y = to / w + dy;
            if (x < 0 || x >= w || y < 0 || y >= level.height()) break;
            int cell = x + y * w;
            if ((!level.passable[cell] && !level.pit[cell]) || Actor.findChar(cell) != null
                    || (Char.hasProp(victim, Char.Property.LARGE) && !level.openSpace[cell])) break;
            to = cell;
            if (level.pit[cell]) break;
        }
        if (to == from) return;
        final int destination = to;
        Runnable commit = () -> {
            if (Dungeon.level == level && victim.isAlive() && victim.pos == from
                    && Actor.findChar(destination) == null) {
                victim.pos = destination;
                level.occupyCell(victim); // 함정·낭떠러지는 원래 엔진의 판정을 그대로 사용.
            } else if (Dungeon.level == level && victim.sprite != null) victim.sprite.place(victim.pos);
        };
        if (victim.sprite == null || victim.sprite.parent == null) commit.run();
        else Actor.add(new Pushing(victim, from, destination, commit::run));
    }
}
