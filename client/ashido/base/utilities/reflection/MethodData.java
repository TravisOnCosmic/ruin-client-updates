package client.ashido.base.utilities.reflection;

import java.lang.reflect.Method;

public class MethodData {

    private final Object source;

	private final Method target;

	private final byte priority;

	/**
	* Sets the values of the data.
	*
	* @param source
	*         The source Object of the data. Used by the VM to
	*         determine to which object it should send the call to.
	* @param target
	*         The targeted Method to which the Event should be send to.
	* @param priority
	*         The priority of this Method. Used by the registry to sort
	*         the data on.
	*/
	public MethodData(Object source, Method target, byte priority) {
		this.source = source;
	    this.target = target;
	    this.priority = priority;
	}

	/**
	* Gets the source Object of the data.
	*
	* @return Source Object of the targeted Method.
	*/
	public Object getSource() {
	    return source;
	}

	/**
	* Gets the targeted Method.
	*
	* @return The Method that is listening to certain Event calls.
	*/
	public Method getTarget() {
	    return target;
	}

	/**
	* Gets the priority value of the targeted Method.
	*
	* @return The priority value of the targeted Method.
	*/
	public byte getPriority() {
	    return priority;
	}
}
