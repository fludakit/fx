package io.github.fludakit.fx.validation;

import javafx.beans.property.Property;
import javafx.beans.value.ObservableValue;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;

/**
 * Reads and writes model properties, including nested paths, and converts control values.
 */
final class ModelProperties {

    private ModelProperties() {
    }

    static boolean known(Object bean, String path) {
        try {
            resolve(bean, path, false);
            return true;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    static Object read(Object bean, String path) {
        Resolved resolved = resolve(bean, path, false);
        if (resolved.owner() == null) {
            return null;
        }
        return invoke(resolved.owner(), getter(resolved.owner().getClass(), resolved.leaf()));
    }

    static Class<?> type(Object bean, String path) {
        Resolved resolved = resolve(bean, path, false);
        Class<?> ownerType = resolved.owner() == null ? resolved.ownerType() : resolved.owner().getClass();
        Method getter = getter(ownerType, resolved.leaf());
        Class<?> returned = getter.getReturnType();
        if (ObservableValue.class.isAssignableFrom(returned)) {
            ObservableValue<?> observable = resolved.owner() == null ? null : observable(bean, path);
            if (observable != null && observable.getValue() != null) {
                return observable.getValue().getClass();
            }
        }
        return returned;
    }

    static ObservableValue<?> observable(Object bean, String path) {
        Resolved resolved = resolve(bean, path, false);
        if (resolved.owner() == null) {
            return null;
        }
        Class<?> type = resolved.owner().getClass();
        String leaf = resolved.leaf();
        try {
            Method property = type.getMethod(leaf + "Property");
            Object value = invoke(resolved.owner(), property);
            if (value instanceof ObservableValue<?> observable) {
                return observable;
            }
        } catch (NoSuchMethodException ignored) {
            // A plain getter may still return an observable value.
        }
        Object value = invoke(resolved.owner(), getter(type, leaf));
        if (value instanceof ObservableValue<?> observable) {
            return observable;
        }
        return null;
    }

    static Property<?> writableProperty(Object bean, String path) {
        ObservableValue<?> observable = observable(bean, path);
        if (observable instanceof Property<?> property) {
            return property;
        }
        return null;
    }

    /**
     * Writes {@code raw} into the model.
     *
     * @return {@code null} when the write succeeded, otherwise a conversion error message
     */
    static String write(Object bean, String path, Object raw) {
        Resolved resolved = resolve(bean, path, true);
        if (resolved.owner() == null) {
            return "Cannot write " + path + " because a parent value is missing";
        }
        Class<?> target = targetType(resolved.owner(), resolved.leaf());
        Converted converted = convert(raw, target);
        if (converted.error() != null) {
            return converted.error();
        }
        Object value = converted.value();
        Property<?> property = writableProperty(bean, path);
        if (property != null) {
            @SuppressWarnings("unchecked")
            Property<Object> writable = (Property<Object>) property;
            writable.setValue(value);
            return null;
        }
        Method setter = setter(resolved.owner().getClass(), resolved.leaf(), target);
        if (setter == null) {
            return null;
        }
        if (value == null && setter.getParameterTypes()[0].isPrimitive()) {
            return null;
        }
        invoke(resolved.owner(), setter, value);
        return null;
    }

    private static Class<?> targetType(Object owner, String leaf) {
        Property<?> property = null;
        try {
            Method propertyMethod = owner.getClass().getMethod(leaf + "Property");
            Object value = invoke(owner, propertyMethod);
            if (value instanceof Property<?> writable) {
                property = writable;
            }
        } catch (NoSuchMethodException ignored) {
            // Fall through to the setter or getter type.
        }
        if (property != null && property.getValue() != null) {
            return property.getValue().getClass();
        }
        Method setter = setter(owner.getClass(), leaf, null);
        if (setter != null) {
            Class<?> parameter = setter.getParameterTypes()[0];
            if (!ObservableValue.class.isAssignableFrom(parameter)) {
                return parameter;
            }
        }
        Class<?> returned = getter(owner.getClass(), leaf).getReturnType();
        if (ObservableValue.class.isAssignableFrom(returned)) {
            return Object.class;
        }
        return returned;
    }

    private static Converted convert(Object raw, Class<?> target) {
        Class<?> boxed = box(target);
        if (raw == null) {
            if (target.isPrimitive()) {
                return Converted.ok(null);
            }
            return Converted.ok(null);
        }
        if (boxed != Object.class && boxed.isInstance(raw)) {
            return Converted.ok(raw);
        }
        if (raw instanceof String text) {
            return convertText(text, boxed, target.isPrimitive());
        }
        if (raw instanceof Number number && isNumeric(boxed)) {
            return Converted.ok(numberValue(number, boxed));
        }
        if (target == Object.class || boxed == Object.class) {
            return Converted.ok(raw);
        }
        return Converted.error("Cannot convert " + raw.getClass().getSimpleName() + " to " + boxed.getSimpleName());
    }

    private static Converted convertText(String text, Class<?> boxed, boolean primitive) {
        String trimmed = text.trim();
        if (boxed == String.class || boxed == Object.class) {
            return Converted.ok(text);
        }
        if (trimmed.isEmpty()) {
            if (primitive) {
                return Converted.error("must be a number");
            }
            return Converted.ok(null);
        }
        try {
            if (boxed == Integer.class) {
                return Converted.ok(Integer.valueOf(trimmed));
            }
            if (boxed == Long.class) {
                return Converted.ok(Long.valueOf(trimmed));
            }
            if (boxed == Double.class) {
                return Converted.ok(Double.valueOf(trimmed));
            }
            if (boxed == Float.class) {
                return Converted.ok(Float.valueOf(trimmed));
            }
            if (boxed == Short.class) {
                return Converted.ok(Short.valueOf(trimmed));
            }
            if (boxed == Byte.class) {
                return Converted.ok(Byte.valueOf(trimmed));
            }
            if (boxed == BigDecimal.class) {
                return Converted.ok(new BigDecimal(trimmed));
            }
            if (boxed == BigInteger.class) {
                return Converted.ok(new BigInteger(trimmed));
            }
        } catch (NumberFormatException exception) {
            return Converted.error("must be a number");
        }
        if (boxed == Boolean.class) {
            if ("true".equalsIgnoreCase(trimmed) || "false".equalsIgnoreCase(trimmed)) {
                return Converted.ok(Boolean.valueOf(trimmed));
            }
            return Converted.error("must be true or false");
        }
        if (boxed == LocalDate.class) {
            try {
                return Converted.ok(LocalDate.parse(trimmed));
            } catch (RuntimeException exception) {
                return Converted.error("must be a date");
            }
        }
        if (boxed.isEnum()) {
            try {
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object value = Enum.valueOf((Class) boxed, trimmed);
                return Converted.ok(value);
            } catch (IllegalArgumentException exception) {
                return Converted.error("must be a valid value");
            }
        }
        return Converted.error("Cannot convert text to " + boxed.getSimpleName());
    }

    private static Object numberValue(Number number, Class<?> boxed) {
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
        if (boxed == BigDecimal.class) {
            return new BigDecimal(number.toString());
        }
        if (boxed == BigInteger.class) {
            return BigInteger.valueOf(number.longValue());
        }
        return number;
    }

    private static boolean isNumeric(Class<?> boxed) {
        return boxed == Integer.class
                || boxed == Long.class
                || boxed == Double.class
                || boxed == Float.class
                || boxed == Short.class
                || boxed == Byte.class
                || boxed == BigDecimal.class
                || boxed == BigInteger.class;
    }

    private static Resolved resolve(Object bean, String path, boolean writing) {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("property path is empty");
        }
        String[] parts = path.split("\\.");
        Object owner = bean;
        Class<?> ownerType = bean.getClass();
        for (int index = 0; index < parts.length - 1; index++) {
            String part = parts[index];
            if (part.isBlank()) {
                throw new IllegalArgumentException("property path is empty");
            }
            if (owner == null) {
                getter(ownerType, part);
                return new Resolved(null, ownerType, parts[parts.length - 1]);
            }
            ownerType = getter(owner.getClass(), part).getReturnType();
            owner = read(owner, part);
        }
        String leaf = parts[parts.length - 1];
        if (owner != null) {
            getter(owner.getClass(), leaf);
        } else if (!writing) {
            getter(ownerType, leaf);
        }
        return new Resolved(owner, ownerType, leaf);
    }

    private static Method getter(Class<?> type, String property) {
        String suffix = capitalize(property);
        for (String name : new String[] {"get" + suffix, "is" + suffix, property, property + "Property"}) {
            try {
                Method method = type.getMethod(name);
                if (method.getParameterCount() == 0) {
                    return method;
                }
            } catch (NoSuchMethodException ignored) {
                // Try the next JavaBean accessor.
            }
        }
        throw new IllegalArgumentException("Unknown property " + property + " on " + type.getName());
    }

    private static Method setter(Class<?> type, String property, Class<?> preferred) {
        String name = "set" + capitalize(property);
        Method fallback = null;
        for (Method method : type.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != 1) {
                continue;
            }
            if (preferred != null && box(method.getParameterTypes()[0]).isAssignableFrom(box(preferred))) {
                return method;
            }
            if (fallback == null) {
                fallback = method;
            }
        }
        return fallback;
    }

    private static Object invoke(Object target, Method method, Object... arguments) {
        try {
            return method.invoke(target, arguments);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot access " + method.getName(), exception);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("Cannot access " + method.getName(), cause);
        }
    }

    private static String capitalize(String property) {
        if (property.isEmpty()) {
            throw new IllegalArgumentException("property name is empty");
        }
        return Character.toUpperCase(property.charAt(0)) + property.substring(1);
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

    private record Resolved(Object owner, Class<?> ownerType, String leaf) {
    }

    private record Converted(Object value, String error) {

        static Converted ok(Object value) {
            return new Converted(value, null);
        }

        static Converted error(String message) {
            return new Converted(null, message);
        }
    }
}
