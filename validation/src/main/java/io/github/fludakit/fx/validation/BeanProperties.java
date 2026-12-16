package io.github.fludakit.fx.validation;

import javafx.beans.value.ObservableValue;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * Distinguishes JavaFX properties, which the caller binds, from plain properties copied out of a control.
 */
final class BeanProperties {

    private BeanProperties() {
    }

    static boolean isObservable(Object bean, String property) {
        Class<?> type = bean.getClass();
        String suffix = capitalize(property);
        for (String name : new String[] {property + "Property", "get" + suffix, "is" + suffix}) {
            try {
                Method method = type.getMethod(name);
                if (ObservableValue.class.isAssignableFrom(method.getReturnType())) {
                    return true;
                }
            } catch (NoSuchMethodException ignored) {
                // The next accessor may still expose an observable property.
            }
        }
        Class<?> current = type;
        while (current != null && current != Object.class) {
            try {
                Field field = current.getDeclaredField(property);
                return ObservableValue.class.isAssignableFrom(field.getType());
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return false;
    }

    static void copy(Object bean, String property, Object value) {
        Method setter = setter(bean.getClass(), property, value);
        if (setter == null) {
            return;
        }
        Object adapted = adapt(property, value, setter.getParameterTypes()[0]);
        setter.setAccessible(true);
        try {
            setter.invoke(bean, adapted);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot write " + property, exception);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Cannot write " + property, cause);
        }
    }

    private static Method setter(Class<?> type, String property, Object value) {
        String name = "set" + capitalize(property);
        Method fallback = null;
        for (Method method : type.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != 1) {
                continue;
            }
            Class<?> parameter = method.getParameterTypes()[0];
            if (accepts(value, parameter)) {
                return method;
            }
            if (fallback == null) {
                fallback = method;
            }
        }
        return fallback;
    }

    private static boolean accepts(Object value, Class<?> parameter) {
        if (value == null) {
            return !parameter.isPrimitive();
        }
        if (box(parameter).isInstance(value)) {
            return true;
        }
        return value instanceof Number && isNumeric(parameter);
    }

    private static Object adapt(String property, Object value, Class<?> parameter) {
        if (value == null) {
            if (parameter.isPrimitive()) {
                throw new IllegalArgumentException("Cannot copy null into primitive property " + property);
            }
            return null;
        }
        Class<?> boxed = box(parameter);
        if (boxed.isInstance(value)) {
            return value;
        }
        if (value instanceof Number number && isNumeric(parameter)) {
            if (boxed == Integer.class) {
                return number.intValue();
            }
            if (boxed == Long.class) {
                return number.longValue();
            }
            if (boxed == Double.class) {
                return number.doubleValue();
            }
            if (boxed == Float.class) {
                return number.floatValue();
            }
            if (boxed == Short.class) {
                return number.shortValue();
            }
            if (boxed == Byte.class) {
                return number.byteValue();
            }
        }
        throw new IllegalArgumentException("Cannot copy " + value.getClass().getName() + " into " + property);
    }

    private static boolean isNumeric(Class<?> parameter) {
        Class<?> boxed = box(parameter);
        return boxed == Integer.class
                || boxed == Long.class
                || boxed == Double.class
                || boxed == Float.class
                || boxed == Short.class
                || boxed == Byte.class;
    }

    private static Class<?> box(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) {
            return Integer.class;
        }
        if (type == long.class) {
            return Long.class;
        }
        if (type == double.class) {
            return Double.class;
        }
        if (type == float.class) {
            return Float.class;
        }
        if (type == boolean.class) {
            return Boolean.class;
        }
        if (type == short.class) {
            return Short.class;
        }
        if (type == byte.class) {
            return Byte.class;
        }
        if (type == char.class) {
            return Character.class;
        }
        return type;
    }

    private static String capitalize(String property) {
        if (property.isEmpty()) {
            throw new IllegalArgumentException("property name is empty");
        }
        return Character.toUpperCase(property.charAt(0)) + property.substring(1);
    }
}
