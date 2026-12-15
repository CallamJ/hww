# Save persistent settings

[PersistentStorage](../reference/persistent-storage.md) stores settings in the Robot Controller app's shared preferences. Every opmode uses the same keys. Settings survive app restarts and power cycles. For measured state that expires after autonomous, use [MatchStateConfig](../between-opmodes.md).

## Read and write a setting

HWW initializes storage before `onInitialize()`. Access it in a hook or later. A saved value is immediately readable in the process. The app writes it to persistent storage in the background.

```java
PersistentStorage.saveDouble("liftHeight", 12.5);                    // kept across opmodes and app restarts
double liftHeight = PersistentStorage.getDouble("liftHeight", 0);    // 0 if it was never saved

PersistentStorage.saveBoolean("autoFinished", true);
boolean finished = PersistentStorage.getBoolean("autoFinished", false);

PersistentStorage.remove("liftHeight");
```

The example illustrates the key operations. Saved heights and completion flags have no expiry. A previous run's value is insufficient evidence of a mechanism's current position or the last auto result.

Use matching save and read methods for integers, doubles, booleans, strings and sets of strings. Reading a key with the wrong type can throw. Pick stable names that identify the mechanism and units.

## Store an object

Define a settings class for the fields you want to retain. `saveObject` serializes it as JSON. `getObject` returns `null` when the key is absent.

```java
Settings settings = new Settings();
PersistentStorage.saveObject("settings", settings);                           // any simple object, stored as JSON
Settings loaded = PersistentStorage.getObject("settings", Settings.class);    // null if it was never saved
```

`remove(key)` deletes one value. `clear()` deletes every setting in this store, including keys used by other opmodes.

## Static fields

```java
private static int runs;        // Shared across instances of the loaded class.
private int cycles;             // Starts at zero for each instance.
```

A static field can survive from one opmode to another until the app restarts or classes reload. Use an instance field for a counter that starts at zero on every run.
