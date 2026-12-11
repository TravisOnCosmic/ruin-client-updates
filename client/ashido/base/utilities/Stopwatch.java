package client.ashido.base.utilities;

	public final class Stopwatch
	{
	    private static long ms;
	    
	    public Stopwatch() {
	        this.ms = this.getCurrentMS();
	    }
	    
	    private static long getCurrentMS() {
	        return System.currentTimeMillis();
	    }
	    
	    public final long getElapsedTime() {
	        return this.getCurrentMS() - this.ms;
	    }
	    
	    public final static boolean elapsed(final long milliseconds) {
	        return getCurrentMS() - ms > milliseconds;
	    }
	    
	    public static void reset() {
	        ms = getCurrentMS();
	    }
	}


