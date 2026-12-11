package client.ashido.base.utilities;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public final class MathUtils {

	public static double random(double min, double max) {
		return (Math.random() * max) + min;
	}

	public static double round(double value, int places) {
		if (places < 0) {
			throw new IllegalArgumentException();
		}
		BigDecimal bd = new BigDecimal(value);
		bd = bd.setScale(places, RoundingMode.HALF_UP);
		return bd.doubleValue();
	}

	public static int floor(double value) {
		int val = (int) value;
		return val > value ? val - 1 : val;
	}

	public static double clampValue(double value, double minimum, double maximum) {
		if (value < minimum)
			return minimum;
		
		if (value > maximum) 
			return maximum;
		
		return value;
	}

	public static double clampMinimum(double value, double minimum) {
		return value < minimum ? minimum : value;
	}
	
	public static double clampMaximum(double value, double maximum) {
		return value > maximum ? maximum : value;
	}
	
	public static double getAvgSum(Collection<Double> numberList) {
		double avg = 0;
		for (double current : numberList)
			avg = avg + current;
		return avg / numberList.size();
	}
	
	
	public static double contain(double value, double increment) {
		return Math.round(value * (1 / increment)) / (1 / increment);
	}
}
