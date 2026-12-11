package client.ashido.base.value.types;

import client.ashido.base.value.BaseValue;

public class SliderValue extends BaseValue
{
	private float value, minimum, maximum, increment;
	
	public SliderValue(String name, float value, float min, float max, float incr) {
		setName(name);
		setValue(value)
		.setMinimum(min)
		.setMaximum(max)
		.setIncrement(incr);
	}
	
	public float getValue() {
		return value;
	}

	public SliderValue setValue(float value) {
		this.value = value;
		return this;
	}

	public float getMinimum() {
		return minimum;
	}

	public SliderValue setMinimum(float minimum) {
		this.minimum = minimum;
		return this;
	}

	public float getMaximum() {
		return maximum;
	}

	public SliderValue setMaximum(float maximum) {
		this.maximum = maximum;
		return this;
	}

	public float getIncrement() {
		return increment;
	}

	public SliderValue setIncrement(float increment) {
		this.increment = increment;
		return this;
	}
}
