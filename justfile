# Commands for working on HWW. Run `just` to list them. Get just from https://just.systems
#
# The robot and check recipes call Gradle, and extra arguments go straight to it: `just build --offline`.
# The docs recipes and `just gif` run in a Python virtual environment, .venv, which they create the
# first time. `just preview` needs Node.js, and `just install` needs adb on the PATH.

set windows-shell := ["powershell.exe", "-NoLogo", "-NoProfile", "-Command"]

gradlew := if os_family() == "windows" { "./gradlew.bat" } else { "./gradlew" }
system_python := if os_family() == "windows" { "python" } else { "python3" }
python := if os_family() == "windows" { "./.venv/Scripts/python.exe" } else { "./.venv/bin/python" }

# The bytes of the animation depend on the Pillow version, so it is pinned here.
pillow := "pillow==13.0.0"

# The Android plugin version whose lint `just lint` uses. The lint in the plugin that HWW builds with can't
# read Kotlin 2.4 libraries such as Sloth and Panels, and prints an error for each of their files.
lint_version := "9.5.3"

[private]
default:
    @just --list --unsorted

# Build the robot app. This compiles Hww and TeamCode and runs HwwChecks.
[group('robot')]
build *args:
    {{ gradlew }} :TeamCode:assembleDebug {{ args }}

# Send TeamCode to the connected robot with Sloth. A change in Hww needs `just install`.
[group('robot')]
deploy *args:
    {{ gradlew }} :TeamCode:deploySloth {{ args }}

# Install the whole app on the connected robot and start it, as Android Studio's TeamCode button does.
[group('robot')]
install *args:
    adb get-state
    {{ gradlew }} :TeamCode:removeSlothRemote :TeamCode:installDebug {{ args }}
    adb shell am start -n com.qualcomm.ftcrobotcontroller/org.firstinspires.ftc.robotcontroller.internal.PermissionValidatorWrapper -a android.intent.action.MAIN -c android.intent.category.LAUNCHER

# Run HWW's unit tests.
[group('checks')]
test *args:
    {{ gradlew }} :Hww:testDebugUnitTest {{ args }}

# Format Hww's Java with Spotless.
[group('checks')]
format *args:
    {{ gradlew }} :Hww:spotlessApply {{ args }}

# Check Hww's formatting without changing a file, as CI does.
[group('checks')]
format-check *args:
    {{ gradlew }} :Hww:spotlessCheck {{ args }}

# Run Android lint on Hww and TeamCode. FtcRobotController is the SDK's code, so it's left out.
[group('checks')]
lint *args:
    {{ gradlew }} :Hww:lintDebug :TeamCode:lintDebug '-Pandroid.experimental.lint.version={{ lint_version }}' {{ args }}

# Turn on the commit hook that formats staged Hww files, for this clone.
[group('checks')]
hooks:
    git config --local hook.hww-format.command 'test ! -x .githooks/pre-commit || .githooks/pre-commit'
    git config --local hook.hww-format.event pre-commit

# Build the docs into site/ with the offline archive, as CI does. A broken link fails it.
[group('docs')]
docs: venv
    {{ python }} -m zensical build --clean --strict
    {{ python }} -c "import shutil; [shutil.copy(name, 'site') for name in ('LICENSE', 'LICENSE-FIRST', 'NOTICE')]"
    {{ python }} scripts/build_offline_docs.py

# Serve the docs on this computer and rebuild them when a file changes.
[group('docs')]
docs-serve *args: venv
    {{ python }} -m zensical serve {{ args }}

# Redraw the README's anatomy figure from docs/examples/MyRobot.java.
[group('readme')]
figures:
    {{ system_python }} scripts/build_readme_figures.py

# Redraw the README's animation from the files in docs/examples/score/.
[group('readme')]
gif *args: venv
    {{ python }} scripts/build_readme_animation.py {{ args }}

# Render README.md the way GitHub shows it, into build/readme-preview/.
[group('readme')]
preview:
    npm install --prefix scripts/readme-preview --no-package-lock --no-audit --no-fund --loglevel=error
    node scripts/readme-preview/render.mjs

# Create .venv, or update it after a version here or in requirements-docs.txt changes.
[group('other')]
setup:
    {{ system_python }} -m venv .venv
    {{ python }} -m pip install --quiet --disable-pip-version-check -r requirements-docs.txt {{ pillow }}

# Delete everything Gradle has built.
[group('other')]
clean *args:
    {{ gradlew }} clean {{ args }}

# Run any other Gradle task: `just gradle :TeamCode:lintDebug`.
[group('other')]
gradle +args:
    {{ gradlew }} {{ args }}

# Recipes that need .venv depend on this, which makes it the first time.
[private]
venv:
    {{ if path_exists(python) == "true" { "" } else { "just setup" } }}
