package dev.cjomaa.hww.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.HashMap;
import java.util.Map;

/** Builds the robot an opmode names in {@code extends RobotTeleOp<MyRobot>} or {@code RobotAuto<MyRobot>}. */
final class Robots {
    private Robots() {
    }

    @SuppressWarnings("unchecked")
    static <R extends Robot> R create(Class<?> opModeClass, Class<?> base, RobotContext context) {
        Class<?> robotClass = robotClassOf(opModeClass, base);
        String name = robotClass.getSimpleName();
        if (Modifier.isAbstract(robotClass.getModifiers())) {
            throw new IllegalStateException(
                    opModeClass.getSimpleName() + " names " + name + " as its robot, but " + name + " is abstract");
        }
        Constructor<?> constructor;
        try {
            constructor = robotClass.getDeclaredConstructor(RobotContext.class);
        } catch (NoSuchMethodException e) {
            String nested = robotClass.getEnclosingClass() != null && !Modifier.isStatic(robotClass.getModifiers())
                    ? " (a robot class inside another class must be static)" : "";
            throw new IllegalStateException(name + " needs a constructor taking a RobotContext: public " + name
                    + "(RobotContext context) { super(context); ... }" + nested);
        }
        try {
            constructor.setAccessible(true);
            return (R) constructor.newInstance(context);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;   // e.g. a missing device, with its own message
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new IllegalStateException("Building " + name + " failed", cause);
        } catch (InstantiationException | IllegalAccessException e) {
            throw new IllegalStateException("Couldn't build " + name, e);
        }
    }

    /** Finds the class given for {@code base}'s type parameter, following any classes in between. */
    static Class<?> robotClassOf(Class<?> opModeClass, Class<?> base) {
        Map<TypeVariable<?>, Type> bindings = new HashMap<>();
        Class<?> current = opModeClass;
        while (current != null && current != Object.class) {
            Type parent = current.getGenericSuperclass();
            if (!(parent instanceof ParameterizedType)) {
                current = current.getSuperclass();
                continue;
            }
            ParameterizedType parameterized = (ParameterizedType) parent;
            Class<?> raw = (Class<?>) parameterized.getRawType();
            TypeVariable<?>[] variables = raw.getTypeParameters();
            Type[] arguments = parameterized.getActualTypeArguments();
            for (int i = 0; i < variables.length; i++) {
                Type argument = arguments[i];
                while (argument instanceof TypeVariable && bindings.containsKey(argument)) {
                    argument = bindings.get(argument);
                }
                bindings.put(variables[i], argument);
            }
            if (raw == base) {
                Type robot = bindings.get(variables[0]);
                if (robot instanceof Class) {
                    return (Class<?>) robot;
                }
                if (robot instanceof ParameterizedType) {
                    return (Class<?>) ((ParameterizedType) robot).getRawType();
                }
                break;
            }
            current = raw;
        }
        throw new IllegalStateException(opModeClass.getSimpleName() + " needs to name its robot: extends "
                + base.getSimpleName() + "<YourRobot>");
    }
}
