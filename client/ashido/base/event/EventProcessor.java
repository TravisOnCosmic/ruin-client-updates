package client.ashido.base.event;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import client.ashido.base.Client;
import client.ashido.base.utilities.reflection.MethodData;

public class EventProcessor {
	
	/**
	 * HashMap containing all the registered MethodData sorted on the event parameters of the methods.
	 */
	public static final Map<Class<? extends BaseEvent>, List<MethodData>> REGISTRY_MAP = new HashMap<Class<? extends BaseEvent>, List<MethodData>>();
	
	/**
	 * All methods in this class are static so there would be no reason to create an object of the EventManager class.
	 */
	private EventProcessor() {
	}
	
  
    public static void register(Object object) {
        for (final Method method : object.getClass().getDeclaredMethods()) {
            if (isMethodBad(method)) {
                continue;
            }

            register(method, object);
        }
        Client.print("Hooked " + object.getClass().getSimpleName() + " successfully.");
    }

    /**
     * Registers the methods marked with the EventTarget annotation and that require
     * the specified Event as the parameter in the class of the given Object.
     *
     * @param object
     *         Object that contains the Method you want to register.
     * @param Parameter
     *         class for the marked method we are looking for.
     */
    public static void register(Object object, Class<? extends BaseEvent> eventClass) {
        for (final Method method : object.getClass().getDeclaredMethods()) {
            if (isMethodBad(method, eventClass)) {
                continue;
            }

            register(method, object);
        }
    }

    /**
     * Unregisters all the methods inside the Object that are marked with the EventTarget annotation.
     *
     * @param object
     *         Object of which you want to unregister all Methods.
     */
    public static void unregister(Object object) {
        for (final List<MethodData> dataList : REGISTRY_MAP.values()) {
            for (final MethodData data : dataList) {
                if (data.getSource().equals(object)) {
                    dataList.remove(data);
                }
            }
        }

        cleanMap(true);
    }

    /**
     * Unregisters all the methods in the given Object that have the specified class as a parameter.
     *
     * @param object
     *         Object that implements the Listener interface.
     * @param Parameter
     *         class for the method to remove.
     */
    public static void unregister(Object object, Class<? extends BaseEvent> eventClass) {
        if (REGISTRY_MAP.containsKey(eventClass)) {
            for (final MethodData data : REGISTRY_MAP.get(eventClass)) {
                if (data.getSource().equals(object)) {
                	REGISTRY_MAP.get(eventClass).remove(data);
                }
            }

            cleanMap(true);
        }
    }

    private static void register(Method method, Object object) {
    		Class<? extends BaseEvent> indexClass = (Class<? extends BaseEvent>) method.getParameterTypes()[0];
    		final MethodData data = new MethodData(object, method, method.getAnnotation(EventImpl.class).value());
    	
    		if (!data.getTarget().isAccessible()) {
    			data.getTarget().setAccessible(true);
    		}
    		
    		if (REGISTRY_MAP.containsKey(indexClass)) {
    			if (!REGISTRY_MAP.get(indexClass).contains(data)) {
    				REGISTRY_MAP.get(indexClass).add(data);
    				sortListValue(indexClass);
    			}
    		} else {
    			REGISTRY_MAP.put(indexClass, new CopyOnWriteArrayList<MethodData>() {
    				{
    					add(data);
    				}
    			});
    		}
    }

    public static void removeEntry(Class<? extends BaseEvent> indexClass) {
        Iterator<Map.Entry<Class<? extends BaseEvent>, List<MethodData>>> mapIterator = REGISTRY_MAP.entrySet().iterator();

        while (mapIterator.hasNext()) {
            if (mapIterator.next().getKey().equals(indexClass)) {
                mapIterator.remove();
                break;
            }
        }
    }

    public static void cleanMap(boolean onlyEmptyEntries) {
        Iterator<Map.Entry<Class<? extends BaseEvent>, List<MethodData>>> mapIterator = REGISTRY_MAP.entrySet().iterator();

        while (mapIterator.hasNext()) {
            if (!onlyEmptyEntries || mapIterator.next().getValue().isEmpty()) {
                mapIterator.remove();
            }
        }
    }

    private static void sortListValue(Class<? extends BaseEvent> indexClass) {
        List<MethodData> sortedList = new CopyOnWriteArrayList<MethodData>();

        for (final byte priority : new byte[] {0, 1, 2, 3, 4}) {
            for (final MethodData data : REGISTRY_MAP.get(indexClass)) {
                if (data.getPriority() == priority) {
                    sortedList.add(data);
                }
            }
        }

        /** Overwriting the existing entry */
        REGISTRY_MAP.put(indexClass, sortedList);
    }

    private static boolean isMethodBad(Method method) {
        return method.getParameterTypes().length != 1 || !method.isAnnotationPresent(EventImpl.class);
    }


    private static boolean isMethodBad(Method method, Class<? extends BaseEvent> eventClass) {
        return isMethodBad(method) || !method.getParameterTypes()[0].equals(eventClass);
    }
}
