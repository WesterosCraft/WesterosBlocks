package com.westerosblocks.definition;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds JSON keys that no field reads. Gson skips such keys without a word, so a typo in a
 * definition would otherwise do nothing and say nothing.
 */
final class UnknownKeys {
    private UnknownKeys() {
    }

    static void check(JsonElement json, Type type, String where, List<String> problems) {
        if (json == null || json.isJsonNull()) {
            return;
        }
        if (type instanceof ParameterizedType generic) {
            Type[] args = generic.getActualTypeArguments();
            if (generic.getRawType() == List.class && json.isJsonArray()) {
                for (int i = 0; i < json.getAsJsonArray().size(); i++) {
                    check(json.getAsJsonArray().get(i), args[0], where + "[" + i + "]", problems);
                }
            } else if (generic.getRawType() == Map.class && json.isJsonObject()) {
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
                    check(entry.getValue(), args[1], where + "." + entry.getKey(), problems);
                }
            }
            return;
        }
        if (!(type instanceof Class<?> cls) || cls.getPackage() != UnknownKeys.class.getPackage()
                || !json.isJsonObject()) {
            return;
        }
        Map<String, Type> fields = new HashMap<>();
        for (Field field : cls.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers()) && !Modifier.isTransient(field.getModifiers())) {
                fields.put(field.getName(), field.getGenericType());
            }
        }
        JsonObject object = json.getAsJsonObject();
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            Type fieldType = fields.get(entry.getKey());
            if (fieldType == null) {
                problems.add(where + ": unknown key '" + entry.getKey() + "'");
            } else {
                check(entry.getValue(), fieldType, where + "." + entry.getKey(), problems);
            }
        }
    }
}
