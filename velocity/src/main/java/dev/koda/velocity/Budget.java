package dev.koda.velocity;

public final class Budget {
    public int scale, particles, checks, culled;
    private int frames, slow, fast;
    private long sum;

    Budget(int start) { scale=start; }
    void frame(long nanos, int target, int maximum, boolean adapt) {
        particles=checks=culled=0;
        if (!adapt || nanos<=0 || nanos>250_000_000L) return;
        sum+=nanos;
        if (++frames<60) return;
        double ratio = sum * (double)target / (frames * 1e9);
        slow = ratio>1.12 ? slow+1 : 0;
        fast = ratio<.88 ? fast+1 : 0;
        if (slow>=2) { scale=Math.max(50,scale-5); slow=0; }
        if (fast>=3) { scale=Math.min(maximum,scale+5); fast=0; }
        sum=frames=0;
    }
}
