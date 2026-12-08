/* SPDX-License-Identifier: GPL-3.0-or-later */
package com.shatteredpixel.shatteredpixeldungeon.modding.mana;

import com.watabou.utils.Bundlable;
import com.watabou.utils.Bundle;

/** Hero가 소유하는 MP. 화면 프레임이 아닌 실제 소모한 게임 시간으로 회복한다. */
public class ManaPool implements Bundlable {
    public static final float DEFAULT_MAXIMUM = 100f;
    private float maximum = DEFAULT_MAXIMUM, current = DEFAULT_MAXIMUM, recoveryPerTurn = 1f;

    /** Bundle 복원을 위해 인자 없는 public 생성자를 유지한다. */
    public ManaPool() {}
    public ManaPool(float maximum) { check(maximum); this.maximum = this.current = maximum; }

    public synchronized float current() { return current; }
    public synchronized float maximum() { return maximum; }
    public synchronized float recoveryPerTurn() { return recoveryPerTurn; }
    public synchronized Snapshot snapshot() { return new Snapshot(current, maximum); }

    /** 표시용 정수가 아닌 내부 float로 비용을 검사한다. 부족하면 값을 바꾸지 않는다. */
    public synchronized boolean trySpend(float amount) {
        check(amount);
        if (current < amount) return false;
        current = Math.max(0, current - amount);
        return true;
    }
    public synchronized void recover(float amount) { check(amount); current = Math.min(maximum, current + amount); }
    public synchronized void fill() { current = maximum; }
    public synchronized void setCurrent(float amount) { check(amount); current = Math.min(maximum, amount); }
    public synchronized void setMaximum(float amount) { check(amount); maximum = amount; current = Math.min(current, amount); }
    public synchronized void setRecoveryPerTurn(float amount) { check(amount); recoveryPerTurn = amount; }
    public synchronized void recoverTime(float actualTurns) {
        check(actualTurns);
        current = Math.min(maximum, current + recoveryPerTurn * actualTurns);
    }

    private static void check(float value) {
        if (!Float.isFinite(value) || value < 0) throw new IllegalArgumentException("Expected a finite, nonnegative value");
    }

    public static final class Snapshot {
        public final float current, maximum;
        private Snapshot(float current, float maximum) { this.current = current; this.maximum = maximum; }
        public float ratio() { return maximum > 0 ? Math.max(0, Math.min(1, current / maximum)) : 0; }
        public String label() { return "MP " + (int)Math.floor(current) + "/" + (int)Math.floor(maximum); }
    }

    @Override public synchronized void storeInBundle(Bundle b) {
        b.put("maximum", maximum); b.put("current", current); b.put("recoveryPerTurn", recoveryPerTurn);
    }
    @Override public synchronized void restoreFromBundle(Bundle b) {
        float max = b.contains("maximum") ? b.getFloat("maximum") : DEFAULT_MAXIMUM;
        maximum = Float.isFinite(max) && max >= 0 ? max : DEFAULT_MAXIMUM;
        float value = b.contains("current") ? b.getFloat("current") : maximum;
        current = Float.isFinite(value) ? Math.max(0, Math.min(maximum, value)) : maximum;
        float recovery = b.contains("recoveryPerTurn") ? b.getFloat("recoveryPerTurn") : 1f;
        recoveryPerTurn = Float.isFinite(recovery) && recovery >= 0 ? recovery : 1f;
    }
}
