package client.ashido.impl.modules;

import client.ashido.base.module.BaseModule;
import client.ashido.base.value.types.ModeValue;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;

public class ExampleModule extends BaseModule {
	
	public ExampleModule() {
		/* Required */
		setType(Type.COMBAT);
		
		/* Optional */
		setBind("");
		setEnabled(true);
		setSuffix("");
		setVisible(false);
		
		/* Required if module has values */
		addValue(sliderVal);
		addValue(optionVal);
		addValue(modeVal);
	}
	
	/* Slider Value                                 name value minimum maximum increment*/
	public SliderValue sliderVal = new SliderValue("NAME", 3, 0, 10, .5f);
	/* Option Value                                 name  enabled*/
	public OptionValue optionVal = new OptionValue("NAME", false);
	/* Mode Value */
	public ModeValue modeVal = new ModeValue("NAME", new String[] {"MODES1", "MODES2", "MODES3"}, "CURRENT_MODE");
	
}
