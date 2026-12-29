package dev.sixik.sdmal.core.repository;

import com.google.gson.Gson;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonIOException;
import com.google.gson.JsonParseException;
import com.google.gson.JsonElement;
import com.google.gson.JsonSerializer;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.GenericArrayType;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/** Reads records through their canonical constructor on Minecraft's Gson 2.8.9. */
public final class LegacyRecordAdapterFactory implements TypeAdapterFactory {
    @Override
    public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
        Class<? super T> raw = type.getRawType();
        if (!raw.isRecord() || raw.isAnnotationPresent(JsonAdapter.class)) {
            return null;
        }

        var components = raw.getRecordComponents();
        var parameterTypes = new Class<?>[components.length];
        var defaults = new Object[components.length];
        Map<String, Binding> bindings = new HashMap<>();
        Map<TypeVariable<?>, Type> typeArguments = new HashMap<>();
        if (type.getType() instanceof ParameterizedType parameterized) {
            var variables = raw.getTypeParameters();
            var arguments = parameterized.getActualTypeArguments();
            for (int i = 0; i < variables.length; i++) {
                typeArguments.put(variables[i], arguments[i]);
            }
        }
        try {
            for (int i = 0; i < components.length; i++) {
                var component = components[i];
                var field = raw.getDeclaredField(component.getName());
                Class<?> parameterType = component.getType();
                parameterTypes[i] = parameterType;
                if (parameterType.isPrimitive()) {
                    defaults[i] = Array.get(Array.newInstance(parameterType, 1), 0);
                }
                TypeToken<?> fieldType = TypeToken.get(resolve(component.getGenericType(), typeArguments));
                var adapter = fieldAdapter(gson, fieldType, field.getAnnotation(JsonAdapter.class));
                var binding = new Binding(i, parameterType.isPrimitive(), adapter);
                var names = field.getAnnotation(SerializedName.class);
                addBinding(bindings, names == null ? field.getName() : names.value(), binding);
                if (names != null) {
                    for (String alias : names.alternate()) {
                        addBinding(bindings, alias, binding);
                    }
                }
            }
            Constructor<? super T> constructor = raw.getDeclaredConstructor(parameterTypes);
            if (!constructor.trySetAccessible()) {
                throw new JsonIOException("Cannot access record constructor: " + raw.getName());
            }
            TypeAdapter<T> writer = gson.getDelegateAdapter(this, type);
            return new TypeAdapter<T>() {
                @Override
                public void write(JsonWriter out, T value) throws IOException {
                    writer.write(out, value);
                }

                @Override
                @SuppressWarnings("unchecked")
                public T read(JsonReader in) throws IOException {
                    Object[] arguments = defaults.clone();
                    in.beginObject();
                    while (in.hasNext()) {
                        String name = in.nextName();
                        Binding binding = bindings.get(name);
                        if (binding == null) {
                            in.skipValue();
                            continue;
                        }
                        Object value = binding.adapter().read(in);
                        if (value == null && binding.primitive()) {
                            throw new JsonParseException("Null value for primitive record component: " + name);
                        }
                        arguments[binding.index()] = value;
                    }
                    in.endObject();
                    try {
                        return (T) constructor.newInstance(arguments);
                    } catch (ReflectiveOperationException failure) {
                        throw new JsonParseException("Cannot construct record: " + raw.getName(), failure);
                    }
                }
            }.nullSafe();
        } catch (NoSuchFieldException | NoSuchMethodException failure) {
            throw new JsonIOException("Cannot resolve record components: " + raw.getName(), failure);
        }
    }

    private static void addBinding(Map<String, Binding> bindings, String name, Binding binding) {
        if (bindings.putIfAbsent(name, binding) != null) {
            throw new IllegalArgumentException("Duplicate JSON field name on record: " + name);
        }
    }

    private static Type resolve(Type type, Map<TypeVariable<?>, Type> typeArguments) {
        if (type instanceof TypeVariable<?> variable) {
            return typeArguments.getOrDefault(variable, variable);
        }
        if (type instanceof ParameterizedType parameterized) {
            Type[] arguments = Arrays.stream(parameterized.getActualTypeArguments())
                    .map(argument -> resolve(argument, typeArguments)).toArray(Type[]::new);
            Type owner = resolve(parameterized.getOwnerType(), typeArguments);
            return new ParameterizedType() {
                @Override
                public Type[] getActualTypeArguments() {
                    return arguments.clone();
                }

                @Override
                public Type getRawType() {
                    return parameterized.getRawType();
                }

                @Override
                public Type getOwnerType() {
                    return owner;
                }
            };
        }
        if (type instanceof GenericArrayType array) {
            return TypeToken.getArray(resolve(array.getGenericComponentType(), typeArguments)).getType();
        }
        if (type instanceof WildcardType wildcard) {
            return resolve(wildcard.getUpperBounds()[0], typeArguments);
        }
        return type;
    }

    @SuppressWarnings("unchecked")
    private static <T> TypeAdapter<T> fieldAdapter(Gson gson, TypeToken<T> type, JsonAdapter annotation) {
        if (annotation == null) {
            return gson.getAdapter(type);
        }

        Object instance;
        try {
            var constructor = annotation.value().getDeclaredConstructor();
            if (!constructor.trySetAccessible()) {
                throw new JsonIOException("Cannot access @JsonAdapter constructor: " + annotation.value().getName());
            }
            instance = constructor.newInstance();
        } catch (ReflectiveOperationException failure) {
            throw new JsonIOException("Cannot construct @JsonAdapter: " + annotation.value().getName(), failure);
        }
        TypeAdapter<T> adapter;
        if (instance instanceof TypeAdapter<?> custom) {
            adapter = (TypeAdapter<T>) custom;
        } else if (instance instanceof TypeAdapterFactory factory) {
            adapter = factory.create(gson, type);
        } else if (instance instanceof JsonDeserializer<?> deserializer) {
            var json = gson.getAdapter(JsonElement.class);
            JsonDeserializationContext context = new JsonDeserializationContext() {
                @Override
                public <V> V deserialize(JsonElement value, Type target) {
                    return gson.fromJson(value, target);
                }
            };
            adapter = new TypeAdapter<T>() {
                @Override
                public void write(JsonWriter out, T value) throws IOException {
                    gson.getAdapter(type).write(out, value);
                }

                @Override
                public T read(JsonReader in) throws IOException {
                    return ((JsonDeserializer<T>) deserializer).deserialize(json.read(in), type.getType(), context);
                }
            };
        } else if (instance instanceof JsonSerializer<?>) {
            adapter = gson.getAdapter(type);
        } else {
            throw new IllegalArgumentException("Unsupported @JsonAdapter: " + annotation.value().getName());
        }
        if (adapter == null) {
            return gson.getAdapter(type);
        }
        return annotation.nullSafe() ? adapter.nullSafe() : adapter;
    }

    private record Binding(int index, boolean primitive, TypeAdapter<?> adapter) {}
}
