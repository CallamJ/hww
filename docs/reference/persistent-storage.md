# PersistentStorage

`dev.cjomaa.hww.utilities.PersistentStorage`

Named settings in the Robot Controller app's shared preferences. Use a stable key and type for each setting. For a single autonomous-to-teleop transition use [MatchStateConfig](match-state-config.md).

## Initialization

### init

`static void init(HardwareMap hardwareMap)`

Opens the app preferences. HWW calls this before `onInitialize()`.

### isInitialized

`static boolean isInitialized()`

Returns whether this process has an initialized preference store.

## Typed values

### saveInt

`static void saveInt(String key, int value)`

Stores an integer under the key.

### getInt

`static int getInt(String key, int defaultValue)`

Returns the saved integer or the supplied default if absent.

### saveDouble

`static void saveDouble(String key, double value)`

Stores a double under the key.

### getDouble

`static double getDouble(String key, double defaultValue)`

Returns the saved double or the supplied default if absent.

### saveBoolean

`static void saveBoolean(String key, boolean value)`

Stores a boolean under the key.

### getBoolean

`static boolean getBoolean(String key, boolean defaultValue)`

Returns the saved boolean or the supplied default if absent.

### saveString

`static void saveString(String key, String value)`

Stores a string under the key.

### getString

`static String getString(String key, String defaultValue)`

Returns the saved string or the supplied default if absent.

### saveStringSet

`static void saveStringSet(String key, Set<String> value)`

Stores a set of strings under the key.

### getStringSet

`static Set<String> getStringSet(String key, Set<String> defaultValue)`

Returns the saved set or the supplied default if absent. Copy the returned set before modifying it.

## Objects and removal

### saveObject

`static void saveObject(String key, Object object)`

Serializes the object as JSON with Gson and stores it under the key.

### getObject

`static <T> T getObject(String key, Class<T> classType)`

`static <T> T getObject(String key, Type typeOfT)`

Deserializes the stored JSON or returns `null` if the key is missing or the JSON no longer fits the type. Supply a `Type` for a parameterized type.

### remove

`static void remove(String key)`

Deletes the entry for one key.

### clear

`static void clear()`

Deletes every entry in this preference store, including other opmodes' settings.

## Related pages

[Save persistent settings](../guides/persistent-storage.md) · [Class index](README.md) · [Method index](methods.md)
