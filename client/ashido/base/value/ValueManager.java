package client.ashido.base.value;

import java.io.FileReader;
import java.io.IOException;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonReader;

import client.ashido.base.Client;
import client.ashido.base.module.BaseModule;
import client.ashido.base.module.ModuleManager;
import client.ashido.base.utilities.StringUtils;
import client.ashido.base.value.types.OptionValue;
import client.ashido.base.value.types.SliderValue;
import client.ashido.base.value.types.ModeValue;

public final class ValueManager {
	private static List<BaseValue> valueList = new ArrayList<BaseValue>(512);

	public static void init() {
		for (BaseModule mod : ModuleManager.getModules()) {
			for (BaseValue val : mod.getValues()) {
				val.setParentModule(mod);
				valueList.add(val);
			}
		}
	}

	public static BaseValue getValue(String name, Class<?> parentMod) {
		/** Returns a list of all values */
		return getValueList()
				/** Converts the list to a parallel stream */
				.parallelStream()
				/** Filters the values based off whether the argument matches the value name */
				.filter(val -> (val.getName().equalsIgnoreCase(name)))
				/**
				 * Finds the first value that matches the predicate and returns it (there should
				 * be only one value left)
				 */
				.findFirst().get();
	}

	public static List<BaseValue> getValueList() {
		return valueList;
	}
}
