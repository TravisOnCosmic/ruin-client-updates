package client.ashido.base.utilities;

import client.ashido.base.Client.ClientEventThread;

public class Timer
{
	private static long ms;
    private long prevMS;
    
    public Timer() {
        this.prevMS = 0L;
        this.ms = this.getCurrentMS();
    }
    
    public boolean delay(final double milliSec) {
        return this.getTime() - this.prevMS >= milliSec;
    }
    
    public boolean randDelay(final double min, final double max) {
        final double random = Math.random() * max + min;
        return this.getTime() - this.prevMS >= random;
    }
    
    public void reset() {
        this.prevMS = this.getTime();
    }

    
    private static long getCurrentMS() {
        return System.currentTimeMillis();
    }
    public long getTime() {
        return System.nanoTime() / 1000000L;
    }
    
    public long getDifference() {
        return this.getTime() - this.prevMS;
    }
    public final static boolean timeElapsed(final long milliseconds) {
        return getCurrentMS() - ms > milliseconds;
    }

    public boolean hasReached(final double milliseconds) {
        return this.getTime() - this.prevMS >= milliseconds;
    }
}
