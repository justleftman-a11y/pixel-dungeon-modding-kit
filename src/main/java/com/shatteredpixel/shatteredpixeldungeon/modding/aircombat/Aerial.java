/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.aircombat;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/** 행동 횟수로 유지되는 공중 상태. 게임 시간이 흐르는 것만으로는 착지하지 않는다. */
public class Aerial extends Buff {
    public static final int RECOVERY_HITS = 4;
    public static final int MISSED_ACTION_LIMIT = 2;
    public int comboCount;
    public int missedActions;
    private boolean hitThisAction, knockedBackThisAction;

    { type = buffType.NEGATIVE; announced = true; }

    @Override public boolean attachTo(Char target) {
        if (Char.hasProp(target, Char.Property.IMMOVABLE) || target.buff(Paralysis.class) != null) return false;
        if (!super.attachTo(target)) return false;
        target.paralysed++;
        return true;
    }

    @Override public void detach() {
        // Buff.detach()는 target을 null로 만들지 않으므로 중복 호출을 먼저 막는다.
        if (target == null || target.buff(Aerial.class) != this) return;
        Char victim = target;
        super.detach();
        victim.paralysed = Math.max(0, victim.paralysed - 1);
        Buff.detach(victim, AerialRecovery.class);
    }

    public void land() {
        if (target == null || target.buff(Aerial.class) != this) return;
        Char victim = target;
        boolean rebound = comboCount >= RECOVERY_HITS;
        detach();
        if (rebound && victim.isAlive()) AirCombat.recoveryKnockback(victim);
    }

    public void recordContact() { hitThisAction = true; }

    public void normalHit() {
        comboCount++;
        recordContact();
        updateRecovery();
    }

    public void launchHit() {
        comboCount++;
        missedActions = 0;
        recordContact();
        updateRecovery();
    }

    private void updateRecovery() {
        if (comboCount < RECOVERY_HITS) return;
        Buff.affect(target, AerialRecovery.class);
        if (Char.hasProp(target, Char.Property.BOSS)) land();
    }

    /** 플레이어의 완료된 행동마다 한 번만 호출한다. 0턴 행동도 직접 호출할 수 있다. */
    public void finishAction() {
        if (!hitThisAction && ++missedActions >= MISSED_ACTION_LIMIT) land();
        hitThisAction = false;
        knockedBackThisAction = false;
    }

    boolean takeKnockback() {
        if (knockedBackThisAction) return false;
        knockedBackThisAction = true;
        return true;
    }

    public int bonusEvasion(int base) {
        return Math.max(base, Math.min(15, base + Math.max(0, comboCount - 2)));
    }

    @Override public boolean act() { spend(Actor.TICK); return true; }
    @Override public int icon() { return BuffIndicator.LEVITATION; }
    @Override public String name() { return "공중"; }
    @Override public String desc() {
        return "공중에 떠 행동할 수 없습니다. 공중 추가 피격 " + comboCount
                + "회, 띄우기 이후 미피격 행동 " + missedActions + "회.";
    }
    @Override public void fx(boolean on) {
        if (target != null && target.sprite != null) {
            if (on) target.sprite.add(CharSprite.State.LEVITATING);
            else target.sprite.remove(CharSprite.State.LEVITATING);
        }
    }

    @Override public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put("combo", comboCount); bundle.put("missed", missedActions);
        bundle.put("hit", hitThisAction); bundle.put("pushed", knockedBackThisAction);
    }
    @Override public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        comboCount = bundle.getInt("combo"); missedActions = bundle.getInt("missed");
        hitThisAction = bundle.getBoolean("hit"); knockedBackThisAction = bundle.getBoolean("pushed");
    }
}
