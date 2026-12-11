package hww.lint;

import com.android.tools.lint.detector.api.Category;
import com.android.tools.lint.detector.api.Detector;
import com.android.tools.lint.detector.api.Implementation;
import com.android.tools.lint.detector.api.Issue;
import com.android.tools.lint.detector.api.JavaContext;
import com.android.tools.lint.detector.api.Location;
import com.android.tools.lint.detector.api.Position;
import com.android.tools.lint.detector.api.Scope;
import com.android.tools.lint.detector.api.Severity;
import com.android.tools.lint.detector.api.SourceCodeScanner;
import com.intellij.psi.PsiClass;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiField;

import org.jetbrains.uast.UClass;
import org.jetbrains.uast.UClassInitializer;
import org.jetbrains.uast.UElement;
import org.jetbrains.uast.UExpression;
import org.jetbrains.uast.UField;
import org.jetbrains.uast.ULambdaExpression;
import org.jetbrains.uast.UMethod;
import org.jetbrains.uast.UObjectLiteralExpression;
import org.jetbrains.uast.USimpleNameReferenceExpression;
import org.jetbrains.uast.visitor.AbstractUastVisitor;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The lint form of HwwChecks' {@code UsedBeforeInitCheck}: reports an opmode that uses
 * {@code robot}, {@code hardware}, {@code display} or a gamepad in a field's starting value, an
 * initializer block or a constructor. That class's documentation has the why and the rules; keep
 * the two the same, including {@link #MADE_AT_INIT} and the wording of the messages.
 *
 * <p>Lint turns the rule off for anything marked {@code @SuppressWarnings("HwwUsedBeforeInit")}
 * by itself.
 */
public final class UsedBeforeInitDetector extends Detector implements SourceCodeScanner {
    private static final String CORE_PACKAGE = "org.firstinspires.ftc.teamcode.core";

    /** The same names as {@code UsedBeforeInitCheck.MADE_AT_INIT} in HwwChecks. */
    private static final Set<String> MADE_AT_INIT =
            new HashSet<>(Arrays.asList("robot", "hardware", "display", "gamepad1", "gamepad2"));

    public static final Issue ISSUE = Issue.create(
            "HwwUsedBeforeInit",
            "Used before INIT",
            "`robot`, `hardware`, `display` and the gamepads are null until INIT, so an opmode can't use them in a field's "
                    + "starting value, an initializer block or a constructor. Set the field in `onInitialize()` instead:\n"
                    + "```\n"
                    + "SmartMotor lift;\n"
                    + "\n"
                    + "@Override\n"
                    + "protected void onInitialize() {\n"
                    + "    lift = hardware.motor(\"lift\");\n"
                    + "}\n"
                    + "```\n"
                    + "Inside a lambda is fine: `() -> gamepad1.leftStickY`.",
            Category.CORRECTNESS, 10, Severity.ERROR,
            new Implementation(UsedBeforeInitDetector.class, Scope.JAVA_FILE_SCOPE));

    @Override
    public List<String> applicableSuperClasses() {
        return Collections.singletonList(CORE_PACKAGE + ".OpModeCore");
    }

    @Override
    public void visitClass(JavaContext context, UClass declaration) {
        if (isInCorePackage(declaration.getJavaPsi())) {
            return;   // HWW's own base classes are what make these members
        }
        for (UField field : declaration.getFields()) {
            UExpression value = field.getUastInitializer();
            if (value != null && !field.isStatic()) {
                value.accept(new SetupCode(context, NULL_UNTIL_INIT + " Set `" + field.getName() + "` in `onInitialize()`.", true));
            }
        }
        for (UClassInitializer block : declaration.getInitializers()) {
            if (!block.isStatic()) {
                block.getUastBody().accept(new SetupCode(context, NULL_UNTIL_INIT + MOVE_IT, false));
            }
        }
        for (UMethod method : declaration.getMethods()) {
            if (method.isConstructor() && method.getUastBody() != null) {
                method.getUastBody().accept(new SetupCode(context, NULL_UNTIL_INIT + MOVE_IT, false));
            }
        }
    }

    // The message follows the member's name, with lint's backticks around code. It says the same
    // as UsedBeforeInitCheck's in HwwChecks.
    private static final String NULL_UNTIL_INIT = " is null until INIT.";
    private static final String MOVE_IT = " Move this into `onInitialize()`.";

    /** @return whether {@code type}, or the class it's nested in, is directly in HWW's core package. */
    private static boolean isInCorePackage(PsiClass type) {
        PsiClass outer = type;
        while (outer != null && outer.getContainingClass() != null) {
            outer = outer.getContainingClass();
        }
        String name = outer == null ? null : outer.getQualifiedName();
        return name != null && name.startsWith(CORE_PACKAGE + ".") && name.indexOf('.', CORE_PACKAGE.length() + 1) < 0;
    }

    /** Reports the {@link #MADE_AT_INIT} members used in code that runs straight away. */
    private static final class SetupCode extends AbstractUastVisitor {
        private final JavaContext context;
        private final String problem;   // follows the member's name
        private final boolean oneReport;   // a field's whole value gets one report; other code, one a line
        private final Set<Integer> reportedLines = new HashSet<>();

        SetupCode(JavaContext context, String problem, boolean oneReport) {
            this.context = context;
            this.problem = problem;
            this.oneReport = oneReport;
        }

        @Override
        public boolean visitLambdaExpression(ULambdaExpression node) {
            return true;   // runs later
        }

        @Override
        public boolean visitObjectLiteralExpression(UObjectLiteralExpression node) {
            for (UExpression argument : node.getValueArguments()) {
                argument.accept(this);
            }
            return true;   // an anonymous class's body runs later, but its arguments are read now
        }

        @Override
        public boolean visitClass(UClass node) {
            return true;   // a local class's body runs later
        }

        @Override
        public boolean visitSimpleNameReferenceExpression(USimpleNameReferenceExpression node) {
            if (MADE_AT_INIT.contains(node.getIdentifier())) {
                PsiElement target = node.resolve();
                if (target instanceof PsiField && isInCorePackage(((PsiField) target).getContainingClass())) {
                    Location location = context.getLocation((UElement) node);
                    Position start = location.getStart();
                    int line = oneReport || start == null ? 0 : start.getLine() + 1;
                    if (reportedLines.add(line)) {   // otherwise already said, and the fix is the same
                        context.report(ISSUE, (UElement) node, location, "`" + node.getIdentifier() + "`" + problem);
                    }
                }
            }
            return false;
        }
    }
}
