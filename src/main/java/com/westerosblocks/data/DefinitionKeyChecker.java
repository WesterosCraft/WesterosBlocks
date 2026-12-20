package com.westerosblocks.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.annotations.SerializedName;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds keys in the definitions file that no field reads. Gson skips an unknown key without a
 * word, so a typo ({@code "hardnes"}) or a key whose code was removed would silently do nothing;
 * this check turns each one into a load error instead.
 *
 * <p>It walks the parsed JSON next to the Java classes Gson fills: a JSON object must only hold
 * keys that are serialized fields of its class (by {@link SerializedName} value or alternate),
 * and lists and maps are checked element by element.
 */
final class DefinitionKeyChecker {
    private static final String DATA_PACKAGE = DefinitionKeyChecker.class.getPackageName();
    private static final Map<Class<?>, Map<String, Field>> FIELDS = new HashMap<>();

    /**
     * Keys nothing reads that are kept until Jacob decides to wire each up or delete it (see the
     * "Ignored fields" decision in the block definitions redesign). Remove an entry once its
     * decision is carried out.
     */
    private static final Map<Class<?>, java.util.Set<String>> AWAITING_DECISION = Map.of(
        // 8 snow and muddy snow block sets. In 1.18.2, false made the block non-occluding.
        BlockSetDefinition.class, java.util.Set.of("ambientOcclusion"));

    private DefinitionKeyChecker() {}

    /**
     * Checks a list section such as {@code "blocks"}; each error names the entry by
     * {@code nameKey} (for example {@code blockName}).
     */
    static void checkSection(JsonObject root, String section, Class<?> type, String nameKey, List<String> errors) {
        JsonElement list = root.get(section);
        if (list == null || !list.isJsonArray()) {
            return;
        }
        JsonArray array = list.getAsJsonArray();
        for (int i = 0; i < array.size(); i++) {
            JsonElement entry = array.get(i);
            String where = section + "[" + i + "]";
            if (entry.isJsonObject()) {
                JsonElement name = entry.getAsJsonObject().get(nameKey);
                if (name != null && name.isJsonPrimitive()) {
                    where = "'" + name.getAsString() + "'";
                }
            }
            check(entry, type, where, "", errors);
        }
    }

    private static void check(JsonElement json, Type type, String where, String path, List<String> errors) {
        if (json == null || json.isJsonNull()) {
            return;
        }
        if (type instanceof ParameterizedType parameterized) {
            Class<?> raw = (Class<?>) parameterized.getRawType();
            Type[] args = parameterized.getActualTypeArguments();
            if (Collection.class.isAssignableFrom(raw) && json.isJsonArray()) {
                JsonArray array = json.getAsJsonArray();
                for (int i = 0; i < array.size(); i++) {
                    check(array.get(i), args[0], where, path + "[" + i + "]", errors);
                }
            } else if (Map.class.isAssignableFrom(raw) && json.isJsonObject()) {
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject().entrySet()) {
                    check(e.getValue(), args[1], where, path + "." + e.getKey(), errors);
                }
            }
            return;
        }
        if (!(type instanceof Class<?> cls)) {
            return;
        }
        if (cls.isArray() && json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();
            for (int i = 0; i < array.size(); i++) {
                check(array.get(i), cls.getComponentType(), where, path + "[" + i + "]", errors);
            }
            return;
        }
        // Only our own data classes are checked: strings, numbers, enums and the like hold no keys.
        if (!json.isJsonObject() || cls.isEnum() || !cls.getPackageName().equals(DATA_PACKAGE)) {
            return;
        }
        Map<String, Field> fields = fieldsOf(cls);
        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject().entrySet()) {
            String key = e.getKey();
            String keyPath = path.isEmpty() ? key : path + "." + key;
            Field field = fields.get(key);
            if (field == null) {
                if (AWAITING_DECISION.getOrDefault(cls, java.util.Set.of()).contains(key)) {
                    continue;
                }
                errors.add(where + ": unknown key '" + keyPath + "'; nothing reads it");
            } else {
                check(e.getValue(), field.getGenericType(), where, keyPath, errors);
            }
        }
    }

    /** The JSON names Gson accepts for {@code cls}, with their fields. */
    static synchronized Map<String, Field> fieldsOf(Class<?> cls) {
        return FIELDS.computeIfAbsent(cls, c -> {
            Map<String, Field> names = new LinkedHashMap<>();
            for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
                for (Field field : k.getDeclaredFields()) {
                    int mods = field.getModifiers();
                    if (Modifier.isStatic(mods) || Modifier.isTransient(mods) || field.isSynthetic()) {
                        continue;
                    }
                    SerializedName serialized = field.getAnnotation(SerializedName.class);
                    List<String> keys = new ArrayList<>();
                    if (serialized != null) {
                        keys.add(serialized.value());
                        keys.addAll(List.of(serialized.alternate()));
                    } else {
                        keys.add(field.getName());
                    }
                    for (String key : keys) {
                        names.putIfAbsent(key, field);
                    }
                }
            }
            return names;
        });
    }
}
